// The zombie-levels mod (World at War): a mod the mods screen installs, whose
// folder being on in mods.txt turns this on -- every zombie the player kills
// raises their level by one, and the app shows it in green over the game
// (GameActivity reads the state file this writes).
//
// The title runs no script compiler (docs/mods.md), so a mod cannot count
// kills in script. The zombies' own player fields do the counting instead:
// the script's client fields include score, kills, headshots, downs, revives
// and assists -- the zombies leaderboard's own stats -- which the zombies'
// scripts write per player on every kill. Where they sit in a gclient comes
// from the title's own client-field table (the game's data, found once and
// described in docs/mods.md): score at +0x20BC and kills at +0x20C0.
//
// No fixed address is used. A gclient lives in memory the title allocates at
// run time, and a modified executable moves everything anyway; so the file
// finds the local player's score by what it does, not where it is: Nazi
// Zombies starts every game at 500 points, and every award is a multiple of
// ten (a hit 10, a kill 60 or more, a weapon purchase takes points away).
// The scanner looks for the 500 over the title's memory -- as a whole number
// and as a float (the script field's type says float; both are looked for) --
// keeps what moves by a plausible amount and stays still between events, and
// locks onto the first candidate that has changed twice -- a menu's counters
// change every frame and drop out at once. From then on the file reads one
// address, and the kills field beside the score says the kill count the game
// keeps itself.
#include "log.h"
#include "guest_memory.h"
#include "kernel/kernel.h"
#include "waw_zombie_levels.h"

#include <algorithm>
#include <atomic>
#include <cmath>
#include <cstdint>
#include <cstdlib>
#include <cstring>
#include <fstream>
#include <string>
#include <thread>
#include <vector>

#if defined(WAW_TITLE) && !defined(WAW_TITLE_MP)

namespace zombie_levels
{
    namespace
    {
        // Everything the title's memory can hold: the image (where the
        // campaign's single player's client may sit in static storage), its
        // lookup table, the general heap and the physical one (guest_memory.h).
        constexpr uint32_t kScanFrom = 0x82000000u;
        constexpr uint32_t kScanTo = 0xC0000000u;

        // Nazi Zombies starts every game at 500 points, and every award and
        // purchase is a multiple of ten (docs/mods.md, zombie-levels).
        constexpr int32_t kStartScore = 500;
        constexpr float kStartScoreFloat = 500.0f;
        constexpr uint32_t kStartScoreFloatBits = 0x43FA0000u;
        constexpr int32_t kPointsStep = 10;
        constexpr int32_t kKillPoints = 50;   // a kill is worth at least this much (a hit is 10)
        constexpr int32_t kScoreMaxMove = 100000;

        // The client-field table's offsets for the local player (docs/mods.md).
        constexpr uint32_t kFieldScore = 0x20BCu;
        constexpr uint32_t kFieldKills = 0x20C0u;
        constexpr uint32_t kFieldHeadshots = 0x20D0u;

        // A gclient is 0x20DC bytes in the campaign's executable: the score
        // fields of the whole client array stand this far apart (seen in the
        // candidates' addresses). A place that moves plausibly twice with
        // none of the array around it is a counter, not a player's score.
        constexpr uint32_t kGClientStride = 0x20DCu;

        // The mods folder's own name, which turns this on (docs/mods.md).
        constexpr char kModName[] = "zombie-levels";

        std::atomic<bool> g_started{false};
        std::atomic<bool> g_reset{false};
        std::atomic<bool> g_zombies{false};   // a zombies level is running

        std::string LevelPath()
        {
            return (kernel::GameRoot() / ".zombie-levels").string();
        }

        // Whether mods.txt names this mod (the same file the runtime's file
        // layer reads at start; docs/mods.md).
        bool Enabled()
        {
            std::ifstream file(kernel::GameRoot() / "mods" / "mods.txt");
            std::string line;
            while (std::getline(file, line))
            {
                const size_t first = line.find_first_not_of(" \t\r\n");
                if (first == std::string::npos || line[first] == '#') continue;
                const size_t last = line.find_last_not_of(" \t\r\n");
                // One mod is on at a time on the phone (ModsActivity): a mod
                // named before this one is the one the game reads.
                return line.substr(first, last - first + 1) == kModName;
            }
            return false;
        }

        // Guest memory is PowerPC's big-endian; this host reads it little-endian
        // (the runtime's own loaders byte-swap). A word is swapped before use,
        // in the scan and in every read after.
        uint32_t ReadGuestBits(uint32_t address)
        {
            uint32_t bits = 0;
            std::memcpy(&bits, guest::Translate(address), sizeof bits);
            return __builtin_bswap32(bits);
        }

        int32_t ReadGuest(uint32_t address)
        {
            return int32_t(ReadGuestBits(address));
        }

        float ReadGuestFloat(uint32_t address)
        {
            const uint32_t bits = ReadGuestBits(address);
            float value = 0.0f;
            std::memcpy(&value, &bits, sizeof value);
            return value;
        }

        void WriteFile(int level, int kills, int score, int best, bool playing)
        {
            std::ofstream file(LevelPath(), std::ios::trunc);
            if (!file) return;
            file << "level=" << level << "\nkills=" << kills << "\nscore=" << score << "\nbest=" << best << "\ngame=" << (playing ? 1 : 0) << "\n";
        }

        // The best level earlier games reached, from the state file the app
        // also reads; 0 when there is none yet.
        int ReadBest()
        {
            std::ifstream file(LevelPath());
            std::string line;
            while (std::getline(file, line))
            {
                if (line.rfind("best=", 0) == 0)
                {
                    const int value = std::atoi(line.c_str() + 5);
                    return value > 0 ? value : 0;
                }
            }
            return 0;
        }

        // A multiple of ten, and not so large that noise explains it.
        bool PlausibleMove(int32_t delta)
        {
            if (delta > kScoreMaxMove || delta < -kScoreMaxMove) return false;
            if (delta == 0) return false;
            return delta % kPointsStep == 0;
        }

        bool PlausibleMoveFloat(float delta)
        {
            if (!(delta > -float(kScoreMaxMove) && delta < float(kScoreMaxMove))) return false;   // NaN too
            if (delta == 0.0f) return false;
            const float rest = std::fmod(delta, float(kPointsStep));
            return rest == 0.0f;
        }

        // A place that held the starting score and has moved since only by
        // plausible amounts. `changes` counts the moves seen; the lock takes
        // the first to two of them.
        struct Candidate
        {
            uint32_t address;
            bool isFloat;
            int32_t lastInt;
            float lastFloat;
            int changes;
        };

        // Whether [address] sits in the client array: the whole array's score
        // fields held 500 together, so a member has several candidates close
        // by (the array spans a few hundred KB); a counter out on its own has
        // none. The kills field beside it must also hold a number a game just
        // started keeps (0 until the first kill).
        bool InClientArray(const std::vector<Candidate>& candidates, uint32_t address)
        {
            int near = 0;
            for (const Candidate& other : candidates)
            {
                if (other.address == address) continue;
                const uint32_t apart = other.address > address ? other.address - address : address - other.address;
                if (apart <= 0x40000u) near++;
            }
            if (near < 3) return false;
            const int32_t kills = ReadGuest(address + kFieldKills - kFieldScore);
            return kills >= 0 && kills <= 50;
        }

        void Run()
        {
            std::vector<Candidate> candidates;
            // Junk that locked once and then failed the sanity check: never
            // locked on again.
            std::vector<uint32_t> rejected;

            int level = 0;
            int kills = 0;
            int best = ReadBest();
            int32_t lastScore = kStartScore;
            int32_t lastKills = 0;
            int32_t lastHeadshots = 0;
            bool locked = false;
            bool scoreIsFloat = false;
            uint32_t scoreAddress = 0;
            bool playing = false;
            unsigned pass = 0;
            unsigned dropped = 0;
            unsigned polls = 0;
            unsigned moves = 0;
            unsigned scoreEvents = 0;
            unsigned killEvents = 0;

            // Takes the lock on [candidate]: its values as they are now are
            // the baseline the moves are measured against.
            auto LockOn = [&](const Candidate& candidate)
            {
                locked = true;
                scoreIsFloat = candidate.isFloat;
                scoreAddress = candidate.address;
                lastScore = candidate.isFloat ? int32_t(std::lround(ReadGuestFloat(candidate.address))) : ReadGuest(candidate.address);
                lastKills = ReadGuest(candidate.address + kFieldKills - kFieldScore);
                lastHeadshots = ReadGuest(candidate.address + kFieldHeadshots - kFieldScore);
                polls = 0;
                moves = 0;
                scoreEvents = 0;
                killEvents = 0;
                LOGI("zombie-levels: locked on %08X (score %d, kills %d, headshots %d)", scoreAddress, lastScore, lastKills, lastHeadshots);
            };

            // The next candidate that has changed twice and is not rejected
            // takes the lock; false when there is none yet.
            auto TryRotate = [&]() -> bool
            {
                for (const Candidate& candidate : candidates)
                {
                    if (candidate.changes < 2) continue;
                    if (std::find(rejected.begin(), rejected.end(), candidate.address) != rejected.end()) continue;
                    if (!InClientArray(candidates, candidate.address)) continue;
                    LockOn(candidate);
                    return true;
                }
                return false;
            };

            while (true)
            {
                // A new map starts a new game: the score goes back to 500 and
                // the level to nothing.
                if (g_reset.exchange(false))
                {
                    candidates.clear();
                    locked = false;
                    level = 0;
                    kills = 0;
                    lastScore = kStartScore;
                    lastKills = 0;
                    lastHeadshots = 0;
                    best = ReadBest();
                    playing = g_zombies.load();
                    WriteFile(level, kills, lastScore, best, playing);
                }

                if (!g_zombies.load())
                {
                    if (playing)
                    {
                        playing = false;
                        WriteFile(level, kills, lastScore, best, false);
                    }
                    std::this_thread::sleep_for(std::chrono::seconds(1));
                    continue;
                }
                playing = true;

                if (!locked)
                {
                    // The candidates that still hold what they last held, and
                    // a fresh look for the starting score elsewhere.
                    std::vector<Candidate> kept;
                    for (const Candidate& candidate : candidates)
                    {
                        if (candidate.isFloat)
                        {
                            const float now = ReadGuestFloat(candidate.address);
                            if (now == candidate.lastFloat)
                            {
                                kept.push_back(candidate);
                            }
                            else if (PlausibleMoveFloat(now - candidate.lastFloat))
                            {
                                kept.push_back({candidate.address, true, 0, now, candidate.changes + 1});
                                LOGI("zombie-levels: %08X float moved %+.1f to %.1f (change %d)", candidate.address, double(now - candidate.lastFloat), double(now), candidate.changes + 1);
                                if (candidate.changes + 1 >= 2 && !locked) LockOn(kept.back());
                            }
                            else if (dropped++ < 5)
                            {
                                LOGI("zombie-levels: %08X float %d -> %d dropped", candidate.address, int(candidate.lastFloat), int(now));
                            }
                        }
                        else
                        {
                            const int32_t now = ReadGuest(candidate.address);
                            if (now == candidate.lastInt)
                            {
                                kept.push_back(candidate);
                            }
                            else if (PlausibleMove(now - candidate.lastInt))
                            {
                                kept.push_back({candidate.address, false, now, 0.0f, candidate.changes + 1});
                                LOGI("zombie-levels: %08X moved %+d to %d (change %d)", candidate.address, now - candidate.lastInt, now, candidate.changes + 1);
                                if (candidate.changes + 1 >= 2 && !locked && InClientArray(candidates, candidate.address)) LockOn(kept.back());
                            }
                            else if (dropped++ < 5)
                            {
                                LOGI("zombie-levels: %08X %d -> %d dropped", candidate.address, candidate.lastInt, now);
                            }
                        }
                        // Anything else was noise: dropped.
                    }
                    candidates = kept;

                    if (!locked)
                    {
                        // A fresh look for the starting score, whole and float,
                        // over the title's memory: a word-at-a-time pass.
                        const uint32_t* words = static_cast<const uint32_t*>(guest::Translate(kScanFrom));
                        const size_t count = size_t(kScanTo - kScanFrom) / 4;
                        unsigned foundInt = 0;
                        unsigned foundFloat = 0;
                        for (size_t i = 0; i < count; ++i)
                        {
                            const uint32_t word = __builtin_bswap32(words[i]);
                            const bool asInt = word == uint32_t(kStartScore);
                            if (!asInt && word != kStartScoreFloatBits) continue;
                            const uint32_t address = kScanFrom + uint32_t(i * 4);
                            if (std::find(rejected.begin(), rejected.end(), address) != rejected.end()) continue;
                            const bool known = std::any_of(candidates.begin(), candidates.end(), [address](const Candidate& c) { return c.address == address; });
                            if (known) continue;
                            if (asInt)
                            {
                                candidates.push_back({address, false, kStartScore, 0.0f, 0});
                                foundInt++;
                            }
                            else
                            {
                                candidates.push_back({address, true, 0, kStartScoreFloat, 0});
                                foundFloat++;
                            }
                        }
                        pass++;
                        if (pass <= 3 || pass % 20 == 0)
                            LOGI("zombie-levels: pass %u: +%u int, +%u float (candidates %zu)", pass, foundInt, foundFloat, candidates.size());
                        std::this_thread::sleep_for(std::chrono::seconds(3));
                        continue;
                    }
                    LOGI("zombie-levels: the score is at %08X; the game's kills field is watched beside it", scoreAddress);
                }

                // Locked: the score, the game's own kills field and its
                // headshots, a few times a second -- kills counted per write
                // of the game's own never merge, however many died at once.
                const int32_t score = scoreIsFloat ? int32_t(std::lround(ReadGuestFloat(scoreAddress))) : ReadGuest(scoreAddress);
                const int32_t gameKills = ReadGuest(scoreAddress + (kFieldKills - kFieldScore));
                const int32_t gameHeadshots = ReadGuest(scoreAddress + (kFieldHeadshots - kFieldScore));
                if (score < -1000 || score > 2000000 || gameKills < 0 || gameKills > 2000000 || gameHeadshots < 0 || gameHeadshots > 2000000)
                {
                    // Not a score: a junk address that moved plausibly twice.
                    LOGW("zombie-levels: %08X is no score after all (%d, %d, %d); looking again", scoreAddress, score, gameKills, gameHeadshots);
                    rejected.push_back(scoreAddress);
                    locked = false;
                    if (!TryRotate()) continue;
                }
                else
                {
                    const int32_t scoreMove = score - lastScore;
                    const int32_t killsMove = gameKills - lastKills;
                    const int32_t headshotMove = gameHeadshots - lastHeadshots;

                    // A timer in the client array (the device showed one moving
                    // +500 a poll) passes the lock's checks and never stops: it
                    // changes at nearly every poll, which a score does not -- a
                    // horde's kills and hits still leave most polls quiet. A
                    // window of polls says which this is; the timer is dropped
                    // and the next eligible candidate takes the lock.
                    if (scoreMove != 0 || killsMove != 0 || headshotMove != 0) moves++;
                    if (scoreMove >= kKillPoints) scoreEvents++;
                    if (killsMove > 0) killEvents++;
                    // A timer changes at nearly every poll; a wrong address
                    // the player's kills move misses sees kill events in the
                    // score and none in the kills field. Either is dropped
                    // and the next eligible candidate takes the lock.
                    if (++polls >= 12 && ((moves * 5 > polls * 4) || (scoreEvents >= 3 && killEvents == 0)))
                    {
                        LOGW("zombie-levels: %08X changes at nearly every poll (%u of %u) -- no score; the next candidate takes it", scoreAddress, moves, polls);
                        rejected.push_back(scoreAddress);
                        locked = false;
                        if (!TryRotate()) continue;
                    }
                    else if (killsMove > 0)
                    {
                        // The level is the game's own kill count: a kill is
                        // one, a headshot kill is two (the game's own
                        // headshots counter says so; the score cannot tell, a
                        // hit's ten is a kill's ten apart). Nothing the kills
                        // field does not move counts, so no counter beside
                        // the game can raise the level.
                        int gained = killsMove;
                        if (headshotMove > 0 && headshotMove <= killsMove) gained += headshotMove;
                        level += gained;
                        kills += killsMove;
                        if (level > best) best = level;
                        LOGI("zombie-levels: level %d (score %+d, kills %+d, headshots %+d)", level, scoreMove, killsMove, headshotMove);
                        lastScore = score;
                        lastKills = gameKills;
                        lastHeadshots = gameHeadshots;
                        WriteFile(level, kills, score, best, playing);
                    }
                    else
                    {
                        lastScore = score;
                        lastKills = gameKills;
                        lastHeadshots = gameHeadshots;
                        // Touched so the app knows the game is still at it (it
                        // hides the level when the file goes stale).
                        static int touch = 0;
                        if (++touch >= 5) { touch = 0; WriteFile(level, kills, score, best, playing); }
                    }
                }
                std::this_thread::sleep_for(std::chrono::milliseconds(200));
            }
        }
    }

    // Called from the title's command hook (waw_zombies.cpp) for every map the
    // console is told to load: the zombies' own maps are the ones this follows.
    void MapStarted(const std::string& level)
    {
        if (!g_started.exchange(true))
        {
            if (!Enabled()) return;
            std::thread(Run).detach();
        }
        const bool zombies = level.rfind("nazi_zombie", 0) == 0;
        g_zombies.store(zombies);
        if (zombies) g_reset.store(true);
    }
}

#endif
