# Mods (Modern Warfare 3 and World at War)

A mods folder for both Modern Warfare 3 titles: game scripts (`.gsc`) and raw
files of your own, laid over the ones in the fastfiles. The idea is CoD Xe's
(a plugin for the console); the code is this port's (`runtime/mods.cpp`), and
the script compiler is [gsc-tool](https://github.com/xensik/gsc-tool) by
xensik (GPL-3.0, `runtime/mods_gsc.cpp`, [THIRD_PARTY.md](../THIRD_PARTY.md)).

World at War has the same `mods` folder, with one difference: its executable
has no script compiler at all and its scripts travel compiled inside
fastfiles, so a World at War mod is files, not `.gsc` (see
[World at War](#world-at-war) below). Its executable is also taken as it is,
modified or not, so a patched XEX can be played (the hash and version checks
of the other games are off for it).

**Status: experimental.** See [What is verified](#what-is-verified-and-what-is-not).
On Android the `hello` example was run in a multiplayer match on an AYN Thor.

## Installing a mod

    <game>/mods/mods.txt        the mods that are on, one folder name a line
    <game>/mods/hello/...       a mod

- A mod is on when `mods.txt` names its folder. Lines starting with `#` are
  comments. When two mods have the same file, the one listed first wins.
  Nothing is read from a folder `mods.txt` does not name.
- The desktop launcher's MODS entry does this for you: choose a mod's folder
  and it is copied to `<game>/mods/` and added to `mods.txt`; choose its
  folder inside `<game>/mods/` again to turn it off (and again, on).
- On Android, copy the folder into the game folder's `mods/` with a file
  manager and edit `mods.txt`.
- `MW2_MOD_DIR=<folder>` names a mods folder elsewhere ([switches.md](switches.md)).
- Scripts run on the host. In a match somebody else hosts, your mods do nothing.

`mods-examples/hello/` is a complete small mod for the multiplayer.

## World at War

World at War has no script compiler on the device: its scripts are compiled
inside its fastfiles, so a mod is a folder of the game's own files of your
own (`runtime/kernel/files.cpp`, `ModFolders`). It uses the same layout as
the Modern Warfare 3 mods above:

    <game>/mods/mods.txt        the mods that are on, one folder name a line
    <game>/mods/<name>/...      a file here stands for the game's file of its path

| file | what it does |
|---|---|
| `default_mp.ff`, `patch_mp.ff`, `common_mp.ff`, `ui_mp.ff`, `code_post_gfx_mp.ff` | replaces that fastfile of the game (a zone the game loads) |
| `mp_my_map.ff`, `mp_my_map_load.ff`, `mp_my_map_patch.ff` | a map of the mod's own, loaded with the console's `map`/`devmap` |
| `highmip/...`, `sfx/...`, `stream/...` | replaces a raw file of the game (textures, sounds, streams) |
| `dvar_defaults.cfg`, any other raw file | replaces that raw file the game reads |
| `autoexec.cfg` | `set`/`seta` lines only, at most 64 of at most 190 characters: queued for the title's console a few seconds in (after the title's own config files have run, whose stock defaults would come after an earlier command and reset what it set). The log says each line and the count: `mods: <name>'s autoexec: <command>`, `mods: <name> queued <n> autoexec command(s)` |
| a `.gsc` | not compiled here: the log says so and the game's own script is used |

- A mod is on when `mods.txt` names its folder (lines starting with `#` are
  comments); nothing is read from a folder `mods.txt` does not name. The
  basic mods screen on the phone keeps that file to one name: one mod is on
  at a time, and a change there is in the game when it starts again. When
  two mods hold the same file, the one listed first wins.
- On Android the launcher's MODS entry (World at War) is that screen
  (`ModsActivity`): the mods in `game/mods` as rows, one on at a time (a
  row's dot filled; the first row is no mod at all), a mod installed in
  whole from the phone's storage (its folder, or a zip archive — the file
  browser lists archives for this screen), a mod's details and its removal
  on a long press (its files by kind, the autoexec's command count, a
  readme it carries), and the note that a change is in the game when it
  starts again — the game reads `mods.txt` once, at its start.
- A mod's file is looked up before the game's own file on every read-only
  device (the disc, the title update's `update:` drive and the map packs'
  `mappack*:` drives), so a mod can replace a file of a map pack as well.
- The log says what is on and what each mod replaces:
  `mods: <name> is on, <n> file(s)` and `mods: <name> replaces the game's file <path>`.
- `MW2_MOD_DIR=<folder>` names a mods folder elsewhere (as on the other
  titles). `mods-examples/` has no World at War example: a World at War mod
  is a fastfile, which is the game's own data and is not shipped here.
- World at War's executable is taken whatever its bytes are, as long as it
  is an Xbox 360 executable (`XEX2`), so a patched XEX in the game folder is
  used and the game code is built again from it. The title update's patch
  may be the player's own too.

Verified on an Infinix X6885 (Android 16, Mali-G57 MC2):

- a test mod holding a `dvar_defaults.cfg` of its own in
  `<game>/mods/testmod/`, named in `mods.txt`, was read in place of the
  game's missing file (the log showed `mods: testmod is on, 1 file(s)` and
  `mods: testmod replaces the game's file dvar_defaults.cfg`), and the game
  went on to its main menu; without `mods.txt` nothing in the folder was
  read;
- a replaced fastfile: `code_post_gfx_mp.ff` copied into the mod was opened
  from the mod's folder (`open D:\code_post_gfx_mp.ff ->
  .../files/game/mods/testmod/code_post_gfx_mp.ff (read-only)`) and the
  multiplayer loaded it; the same name holding 64 zero bytes gave
  `ERROR: Dirty disk` where the disc's file loads, so the game reads the
  mod's file and not the disc's;
- a modified disc executable (one byte changed in its header padding) was
  taken, the game code was rebuilt from it on the device and the game
  reached its title screen; the same for the multiplayer's executable
  (`default_mp.xex`, its header byte changed): the app rebuilt the
  multiplayer's game code on the device and the game reached its
  MULTIPLAYER menu.

Not verified: a map of a mod's own (a fastfile built for World at War with
another name), and a modified title update executable (a player's own
`default.xexp`/`default_mp.xexp`).

## Zombie levels (a mod of the phone's mods screen)

`mods-examples/zombie-levels/` is a mod whose name is a switch: while its
folder is the one on in `mods.txt`, the runtime counts the zombies the
player kills in Nazi Zombies and raises their level by one per kill; the
game screen shows it in green at the top (a view of `GameActivity`, as the
FPS counter is). The mod carries no game data: World at War has no script
compiler here, so the logic is the runtime's (`runtime/waw_zombie_levels.cpp`,
the campaign's executable only) and the mod folder only turns it on.

How the kills are found:

- The title's own client-field table (the script's player fields, the
  zombies leaderboard's stats) has `score` at gclient +0x20BC, `kills` at
  +0x20C0, and `headshots`, `downs`, `revives`, `assists` beside them (the
  campaign TU7 executable's table, read from `waw/tu7/default.pe`). A gclient
  is 0x20DC bytes there; the whole client array's score fields held 500
  together when a map loaded. No fixed address of the table or of a gclient
  is used: a gclient lives in memory the title allocates at run time, and a
  modified executable moves everything anyway.
- Guest memory is PowerPC's big-endian and the host reads it little-endian:
  every word the scanner reads is byte-swapped first (the runtime's own
  loaders do the same). Without that, 500 in guest memory (`00 00 01 F4`)
  reads as `0xF4010000` and is never found -- the first device runs locked
  on junk 500s and missed the real score.
- The scanner finds the local player's score by what it does. Nazi Zombies
  starts every game at 500 points and every award and purchase is a
  multiple of ten (a hit 10, a kill 60 or more, a purchase takes points
  away). It looks for the 500 over the title's whole memory -- the image,
  the general heap and the physical one (`guest_memory.h`), 0x82000000 to
  0xC0000000 -- as a whole number and as a float (both are looked for),
  keeps what moves by a plausible amount and stays still between events,
  and locks on the first candidate that has moved twice **and sits in the
  client array** (three or more candidates within 0x40000 of it, and the
  kills field beside it holding 0..50) -- a menu's counters change every
  frame and drop out at once, and a lone counter that moves plausibly twice
  (a loading-time value did, on the device) is not a player's score.
- From then on it reads the score, the game's own `kills` field and its
  `headshots` field beside it five times a second. The level is experience:
  a kill the game's own kills field counts is one, a headshot kill is two
  (the game's own headshots counter says so; the score cannot tell, a
  hit's ten is a kill's ten apart). Nothing the kills field does not move
  counts, so no counter beside the game can raise the level. A locked
  address that later reads something no score can be, changes at nearly
  every poll (a timer inside the client array did, on the device: +500 a
  poll), or sees three kill events in its score with the kills field never
  moving, is dropped and the next candidate that has moved twice takes the
  lock.
- The best level ever reached is kept in the state file (`best=`) and
  survives the game; a new map starts the level at 0 but keeps the best.
- The mods screen keeps every mod the player tapped on in `mods.txt` (a mod
  can stand beside another: the runtime reads every line, and an earlier
  mod's file wins). `kernel::ModsNamed(name)` (kernel.cpp) is the check any
  feature mod uses -- the zombie-levels gate among them.
- The mods' `autoexec.cfg` lines run when the game starts **and again
  after a map has loaded** (`kernel::QueueModAutoexecLater`, called from the
  title's command hook at a map's `map`/`devmap`, 12 s and 26 s out): a
  map's own config files reset a setting made before it, and `r_fullbright`
  is cheat-locked until `devmap` has opened it.
- A new zombies map (`map`/`devmap nazi_zombie...` seen on the title's
  command queue, `runtime/waw_zombies.cpp`) starts the search again and
  the level at 0. A campaign map stops it.
- The runtime writes `<game>/.zombie-levels` (`level=`, `kills=`, `score=`,
  `best=`, `game=1`) while the game runs and the mod is on, and `game=0`
  when the map is no longer a zombies one; the app shows the level while
  the file is fresh (8 s) and hides it otherwise. The level view grows and
  the phone shivers once at every level up, and the best level stands
  under it.

Verified on an Infinix X6885 (Android 16, Mali-G57 MC2, v0.1.23): the
scanner locked on the player's client entry, a wrong candidate (a timer
that moved at nearly every poll) was dropped on its own and the next one
took the lock (`locked on 82ABCCBC (score 430, kills 2)`), a kill gave
`level 1 (score +70, kills +1, headshots +0)` and a headshot kill gave
`level 3 (score +100, kills +1, headshots +1)` -- two for one -- and the
green level showed at the top of the game screen with the best level
under it.

## Lite graphics (a side mod)

`mods-examples/lite-graphics/` is a side mod that takes the picture's
extra pixel work out: no specular highlight, no glow or bloom, no blur,
no film post and no motion blur, and the runtime leaves the shadow maps
out entirely. The map's own lighting stays as it is. On a phone's GPU
those are the heaviest pixel passes there is, so the frame rate goes up.

- It is turned on beside the other mods: the screen keeps every mod the
  player tapped on in `mods.txt`, and the runtime reads them all.
- Its `autoexec.cfg` holds the game's own switches, which run when the game
  starts and again after the map has loaded (above): `r_fullbright 0` (the
  map's own lighting stays; a fullbright picture would wash it out),
  `r_specularColorScale 0`, `r_specularMap 0`, `r_glow 0`,
  `r_blur_allowed 0`, `r_filmEnable 0`, `r_motionblur_enable 0` (all dvar
  names read from the campaign TU7 executable's own dvar strings).
- The shadow maps are the runtime's own switch: `renderer.cpp` starts
  without one when `mods.txt` names `lite-graphics`
  (`kernel::ModsNamed("lite-graphics")` beside `MW2_NO_SHADOW`), which
  drops the shadow pass and the 512 MB of shadow memory with it.
- To go back to the full picture, tap the mod's row again and start the
  map again.

Not verified yet on the device: the frame-rate gain and the look of the
picture (the mod landed in v0.1.24 and the device run is to come).

Not verified or limited: a game already in play when the mod is turned on
(the score is no longer 500, so the search does not find it -- restart the
map); co-op with more than one player (the scanner locks on the first
client entry that passes, which may be any player's; the level follows
that player).

## Writing a mod

A file in a mod stands for the game's asset of the same path.

| file | what it does |
|---|---|
| `maps/mp/gametypes/war.gsc` | replaces that stock script (any script path works) |
| `scripts/x.gsc`, `scripts/mp/**.gsc` (multiplayer), `scripts/sp/**.gsc` (campaign) | a script of your own that starts by itself (below) |
| any other `.gsc`, e.g. `scripts/lib/util.gsc` | a script of your own, reached from other scripts: `scripts\lib\util::f()` or `#include` |
| `x.gscbin` | the same, already compiled with gsc-tool (`-g iw5 -s xb`); the `.gsc` wins when both exist |
| any other path, e.g. `mp/basemaps.arena` | replaces that raw file |

Scripts that start by themselves:

- Multiplayer: `main()` runs after the game type's own `main()` and before
  the map's; `init()` runs once the game type has started.
- Campaign: `main()` runs before the level's `main()`; `init()` after the
  level's has run to its first wait.

The folders are read again at every level load, so an edited script runs from
the next match. A script that does not compile is reported in the log
(`mods: ... does not compile: <file>:<line>: ...`) and the game's own is used.
A script's path is at most 59 characters.

`#include` and `path::function()` reach the game's own scripts as well as the
mod's.

### Seeing the game's own scripts and files

- `MW2_SCRIPT_DUMP=<folder>` writes every stock script a level loads there as
  source (decompiled; local variables are `var_0`...), and every raw file
  the game reads as it is. Start a match once and you have the files to
  read, or to copy into a mod and change. They are the game's: do not
  publish them.
- `MW2_TRACE_MODS=1` logs each script and raw file the game asks for, once:
  the paths a mod can replace.

### Built-ins

The built-in functions and methods are this build's own; none are added.
gsc-tool's lists name them (`src/gsc/engine/iw5_xb_func.cpp`, `..._meth.cpp`:
455 functions, 779 methods across both titles; each title has its own share).
In the multiplayer these exist but do nothing (development-only on the
console): `print3d`, `line`, `createprintchannel`, `setprintchannel`,
`openfile`, `closefile`, `fprintln`, `fprintfields`, `freadln`, `fgetarg`,
`logstring`, `logprint`, `addtestclient`, `setarchive`, `matchend`,
`endparty`; methods `noclip`, `ufo`, `setreverb`, `deactivatereverb`,
`setviewangleresistance`, `setturretaccuracy`, `setmotionblur*scale`,
`updateplayermodelwithweapons`. So Bot Warfare's file and bot built-ins are
not there; bots are the port's own ([switches.md](switches.md), `MW2_BOTS`).

## How it works

- The executable has no script compiler. Its loader (multiplayer
  `sub_822BA050`) asks the asset database for a `scriptfile` (type 0x25:
  name, compressedLen, len, bytecodeLen, buffer, bytecode) and a raw file is
  type 0x24. `DB_FindXAssetHeader` and `DB_IsXAssetDefault` are hooked; for a
  path a mod has, the answer is an asset made by the runtime. A stock script
  is asked for by its number (`308`), which gsc-tool's table turns into its
  path.
- A `.gsc` is compiled by gsc-tool's IW5 Xbox 360 target. Includes of stock
  scripts are read from the fastfiles' compiled copies in memory.
- The title runs code only out of its 2 MB script pool (a function handle is
  an offset into it, a call into another script a 22-bit distance), and the
  pool's unused room is lent to the streamed textures. Taking room from it
  during a level load went wrong in this port (code written there unasked
  was under a texture seconds later; asked for through the title's
  allocator at that point, matches crashed in the title's audio code). So
  the mods' room is taken once, with the title's own `PMem_Alloc`, inside
  one of the title's own brackets. In the multiplayer that is the start-up's
  `$init`: before any fastfile is loaded or anything streamed, below every
  zone's scripts, and never given back. In the campaign it is the bracket of
  `common.ff`, right above that zone's scripts: a saved game holds every
  script thread's position as its distance from the pool's start, so room
  below the game's own scripts moved them all, and Resume Game on a save
  made without a mod never left the black screen after the briefing when a
  mod was on (v0.1.2 and before; an AYN Thor, the multiplayer-only `hello`
  on). The level's own scripts come down from the pool's high end and are
  not moved either way.
- Own scripts are loaded while the title's loader is open and their `main`
  and `init` run through `Scr_ExecThread`, as the title runs its own.
- Addresses and the evidence for each: `runtime/title.h`, "Mods".

## What is verified, and what is not

On the PC build of the multiplayer (Team Deathmatch on two disc maps, System
Link, host, 3 bots):

- the shipped `mods-examples/hello`: three runs of 150 s each played to
  their end with the HUD line on screen through kills, deaths and respawns,
  and nothing in the log;
- an own script's `main()` and `init()`, custom fields on `level` and the
  player, `#include` of a stock script and calls into stock scripts;
- a replaced stock script (`maps/mp/gametypes/war`, from its dump, with a
  line added) compiled, was loaded in place of the game's and the match
  played;
- a replaced raw file (`maps/mp/gametypes/war.txt` holding
  `dm.txt`'s three lines): the loading screen read "Free-for-all";
- `MW2_SCRIPT_DUMP` wrote 271 stock scripts and the raw files asked for;
  `MW2_TRACE_MODS` listed them.

Not verified, or limits:

- The mods' scripts share 384 KB of compiled code, set aside when the game
  starts and only when a mod is on then: turn a mod on, then start the game.
  It comes out of the 2 MB all scripts share (a Team Deathmatch on a disc
  map leaves 1260 KB unused); a map or mode with far more script than those
  was not tried with mods on.
- A large mod was not tried, nor a second match in one run, nor another
  game type.
- The campaign: its hooks were found by the same code patterns; a replaced
  stock script and a replaced raw file were not tried there.
- Android: `mods-examples/hello` ran in multiplayer matches on an AYN Thor, in
  the app and in the multiplayer test copy; nothing larger was tried there.
  The app's MODS entry only explains the folder.
- The launcher's script-mod install compiles; it was not run.
- Map entities (`.ents`) are not replaced.
- A campaign save holds script state. The game's own scripts lie where they
  do with no mod, so a save made with no mod resumes with one on (Black
  Tuesday on an AYN Thor); a save made while a mod's own threads ran needs
  the same mod at the same size, and loading one without it is untested.
- The campaign on Android: an own script in `scripts/sp/` ran its `main()`
  and `init()` in Black Tuesday started from Mission Select (a line printed
  every three seconds); nothing larger was tried.
