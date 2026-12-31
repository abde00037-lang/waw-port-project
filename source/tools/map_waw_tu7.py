#!/usr/bin/env python3
"""Call of Duty: World at War: find the disc executables' hooked functions, data and helpers in title update 7's.

The disc's executables (waw/tu0/) and the ones the update's patches make of them (waw/tu7/, written by
XenonRecomp's patcher: tools/xexpatch.cpp) are the same program patched: every function the port keeps for the
disc build (config/WAW*.toml's main block, the WAW blocks of runtime/title.h) is found again here by the
function it names, not by a shift:

    python tools/map_waw_tu7.py            # report: each name, the disc's address, the update's, how it was found
    python tools/map_waw_tu7.py --config   # and write config/WAW.tu7.toml and config/WAWMP.tu7.toml
    python tools/map_waw_tu7.py --title-h  # and print the WAW_TITLE_TU7 blocks for runtime/title.h

How a function is found: its words with every branch displacement and immediate blanked (the linker moves those)
are compared with every function of the other executable's .pdata; one match is `found`; several are told apart
by the functions on both sides of them (`found/ctx`); with none, the most similar function by shared word
triples is offered as `similar` (read both before trusting it). Data is found from the code that uses it: the
functions that load its address in the disc's executable are laid beside their twins in the update's and the
address pair the twin loads at the same place is read (`data`, with its votes); the kernel's import records are
found by their (library, ordinal) words; the exception handlers that stand in front of functions are the two most
common words of .pdata's functions at eight bytes before them. The flat images are tools/xexdump.py's.

Nothing of the game is written but addresses.
"""
import argparse
import collections
import hashlib
import os
import re
import struct
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
BASE = 0x82000000
IMMEDIATE_OPS = {14, 15, 24, 25, 32, 33, 34, 35, 36, 37, 38, 39, 40, 41, 42, 43, 44, 45, 48, 49, 50, 51, 52, 53, 54, 55, 58, 62}


def blank(word):
    """The word with what the linker fills in removed: a branch's target, an immediate or a displacement."""
    op = word >> 26
    if op == 18:
        return word & 0xFC000003
    if op == 16:
        return word & 0xFFFF0003
    if op in IMMEDIATE_OPS:
        return word & 0xFFFF0000
    return word


class Image:
    """A flat PE image (file offset = address - 0x82000000) and the functions its .pdata describes."""

    def __init__(self, path):
        self.path = path
        self.data = open(path, "rb").read()
        d = self.data
        pe = struct.unpack_from("<I", d, 0x3C)[0]
        count = struct.unpack_from("<H", d, pe + 6)[0]
        optional = struct.unpack_from("<H", d, pe + 20)[0]
        self.sections = {}
        for i in range(count):
            o = pe + 24 + optional + i * 40
            name = d[o:o + 8].rstrip(b"\0").decode("latin-1")
            size, rva = struct.unpack_from("<II", d, o + 8)
            self.sections[name] = (BASE + rva if rva < BASE else rva, size)
        pdata, size = self.sections[".pdata"]
        self.functions = []                       # (address, bytes)
        for i in range(size // 8):
            address, info = struct.unpack_from(">II", d, pdata - BASE + i * 8)
            if not address:
                break
            self.functions.append((address, ((info >> 8) & 0x3FFFFF) * 4))
        self.functions.sort()
        self.starts = [a for a, _ in self.functions]
        self.size_of = dict(self.functions)
        self.index = {a: i for i, (a, _) in enumerate(self.functions)}
        self._shape = {}
        self._table = None

    def word(self, address):
        return struct.unpack_from(">I", self.data, address - BASE)[0]

    def words(self, address, count):
        return struct.unpack_from(">%dI" % count, self.data, address - BASE)

    def shape(self, address):
        """The blanked words of the function at address, as a tuple (None when .pdata has no function there)."""
        if address not in self._shape:
            size = self.size_of.get(address)
            self._shape[address] = None if not size else tuple(blank(w) for w in self.words(address, size // 4))
        return self._shape[address]

    def digest(self, address):
        shape = self.shape(address)
        return None if shape is None else hashlib.md5(struct.pack(">%dI" % len(shape), *shape)).digest()

    def table(self):
        """blanked-words digest -> [addresses] over every function."""
        if self._table is None:
            self._table = collections.defaultdict(list)
            for a, _ in self.functions:
                self._table[self.digest(a)].append(a)
        return self._table

    def neighbour(self, address, step):
        i = self.index.get(address)
        j = None if i is None else i + step
        return self.functions[j][0] if j is not None and 0 <= j < len(self.functions) else None

    def text(self):
        a, n = self.sections[".text"]
        return a, self.data[a - BASE:a - BASE + n]


def find_function(disc, update, address):
    """(status, [addresses], note) of the disc's function at address, in the update's image."""
    digest = disc.digest(address)
    if digest is None:
        return "no-pdata", [], "the disc's .pdata has no function here"
    hits = update.table().get(digest, [])
    if len(hits) == 1:
        return "found", hits, ""
    if len(hits) > 1:
        before, after = disc.neighbour(address, -1), disc.neighbour(address, 1)
        score = []
        for h in hits:
            s = 0
            for want, got in ((before, update.neighbour(h, -1)), (after, update.neighbour(h, 1))):
                if want is not None and got is not None and disc.digest(want) == update.digest(got):
                    s += 1
            score.append(s)
        best = max(score)
        top = [h for h, s in zip(hits, score) if s == best]
        if len(top) == 1 and best > 0:
            return "found/ctx", top, "%d twins, told apart by the neighbours" % len(hits)
        return "ambiguous", hits, "%d twins" % len(hits)
    # nothing the same: the most similar function by shared word triples
    shape = disc.shape(address)
    grams = {hash(shape[i:i + 3]) for i in range(len(shape) - 2)}
    best = []
    for a, size in update.functions:
        if not (0.5 * len(shape) * 4 <= size <= 2.0 * len(shape) * 4):
            continue
        other = update.shape(a)
        theirs = {hash(other[i:i + 3]) for i in range(len(other) - 2)}
        union = len(grams | theirs)
        if union:
            best.append((len(grams & theirs) / union, a))
    best.sort(reverse=True)
    top = best[:3]
    return "similar", [a for _, a in top], ", ".join("%08X %.2f" % (a, s) for s, a in top)


def loaded_addresses(image, address, size):
    """{effective address: [word index]} that the code of one function builds with lis + addi/ori or a load/store
    displacement (a register that holds a lis result and is used once more by a D-form instruction)."""
    out = collections.defaultdict(list)
    held = {}
    for i, w in enumerate(image.words(address, size // 4)):
        op = w >> 26
        rt, ra, imm = (w >> 21) & 31, (w >> 16) & 31, w & 0xFFFF
        if op == 15 and ra == 0:                  # lis rt, imm
            held[rt] = (imm << 16, i)
        elif op in (14, 24, 32, 34, 36, 38, 40, 44, 48, 50, 52, 54) and ra in held:
            base, at = held[ra]
            lo = imm - 0x10000 if (imm & 0x8000 and op != 24) else imm
            out[(base + lo) & 0xFFFFFFFF].append((at, i))
            if op in (14, 24) and rt == ra:
                held.pop(ra, None)
        elif op in (14, 24, 32) and rt in held and rt != ra:
            held.pop(rt, None)
    return out


def find_data(disc, update, target, limit=60):
    """(address in the update's image, votes, total) of a data address, read from the functions that load it."""
    votes = collections.Counter()
    looked = 0
    for address, size in disc.functions:
        if size > 4000 or size < 24:
            continue
        loads = loaded_addresses(disc, address, size)
        uses = [pairs for eff, pairs in loads.items() if eff == target]
        if not uses:
            continue
        status, hits, _ = find_function(disc, update, address)
        if status not in ("found", "found/ctx"):
            continue
        twin = hits[0]
        looked += 1
        words = update.words(twin, update.size_of[twin] // 4)
        for pairs in uses:
            for at, using in pairs:
                if at < len(words) and using < len(words):
                    hi = words[at]
                    lo = words[using] & 0xFFFF
                    lo = lo - 0x10000 if lo & 0x8000 else lo
                    votes[((hi & 0xFFFF) << 16) + lo & 0xFFFFFFFF] += 1
        if looked >= limit:
            break
    if not votes:
        return None, 0, looked
    value, n = votes.most_common(1)[0]
    return value, n, looked


def find_import(update, library_ordinal):
    """The address of the kernel import record that holds (library << 16 | ordinal) word, if there is exactly one."""
    hits = []
    pattern = struct.pack(">I", library_ordinal)
    first, size = update.sections[".rdata"]
    area = update.data[first - BASE:first - BASE + size]
    i = 0
    while True:
        i = area.find(pattern, i)
        if i < 0:
            break
        if i % 4 == 0:
            hits.append(first + i)
        i += 4
    return hits


def handlers(image):
    """The two exception handler words that stand eight bytes before most functions."""
    counts = collections.Counter()
    for a, _ in image.functions:
        w = image.word(a - 8)
        if 0x82000000 <= w < 0x84000000 and w % 4 == 0:
            counts[w] += 1
    return counts.most_common(2)


def entry_point(xex_path):
    d = open(xex_path, "rb").read()
    count = struct.unpack_from(">I", d, 0x14)[0]
    for i in range(count):
        key, value = struct.unpack_from(">II", d, 0x18 + i * 8)
        if key == 0x10100:
            return value
    return None


def title_blocks():
    """{block: {name: ('fn'|'data', address)}} of the disc's WAW blocks of runtime/title.h: 'mp' and 'sp'."""
    text = open(os.path.join(ROOT, "runtime", "title.h"), encoding="utf-8").read().splitlines()
    blocks = {}
    for name, head in (("mp", "#elif defined(WAW_TITLE) && defined(WAW_TITLE_MP)"), ("sp", "#elif defined(WAW_TITLE)")):
        i = next(n for n, l in enumerate(text) if l.strip() == head)
        j = next(n for n in range(i + 1, len(text)) if text[n].startswith(("#elif", "#else", "#endif")))
        entries = collections.OrderedDict()
        for line in text[i:j]:
            m = re.match(r"#define (T_\w+)\s+([0-9A-F]{8})\b", line)
            if m:
                entries[m.group(1)] = ("fn", int(m.group(2), 16))
                continue
            m = re.match(r"#define (T_DATA_\w+)\s+0x([0-9A-Fa-f]{8})u", line)
            if m:
                entries[m.group(1)] = ("data", int(m.group(2), 16))
        blocks[name] = entries
    return blocks


IMPORTS = {"T_DATA_TimeStampBundlePtr": 0x000100AD, "T_DATA_DebugMonitorPtr": 0x00010059, "T_DATA_ModuleHandlePtr": 0x00010193}

# Functions the digest search could not name (no .pdata entry, or the update recompiled them a little
# differently), read by their instructions (tools/probe_waw_tu7.py) and confirmed by their callers: every
# mapped caller of the disc's function calls this one in the update (T_Com_Error: the function with the most
# callers, 476 in the multiplayer's update against 472 in the disc's; the UI's are the ones its mapped
# RunOperator calls). T_DATA_ScrVmFrame is 0x85BB3F98 + 0xC in the disc and 0x85AF2F98 + 0xC in the update.
OVERRIDES = {
    "sp": {
        "T_Com_Error": 0x8224FC70,
        "T_D3D_GetCounter": 0x82377028,
        "T_R_SetEffectLimit": 0x82182F68,
        "T_G_FinishSaveRequest": 0x821E1A58,
        "T_CL_ControllerOf": 0x822E5A08,
        "T_Gamepad_Settings": 0x822ABBD8,
        "T_UI_RunOperator": 0x82262B20,
        "T_UI_StatRead": 0x822BBDD0,
        "T_UI_StatWrite": 0x822BC058,
        "T_Stats_Init": 0x822BE3B8,
        "T_CG_ServerCommand": 0x821362F8,
    },
    "mp": {
        "T_Com_Error": 0x82272068,
        "T_SV_BotFrameBegin": 0x82286510,
        "T_SV_Cmd_TokenizeString": 0x82270800,
        "T_SV_Cmd_EndTokenizedString": 0x82270820,
        "T_SV_DirectConnect": 0x822853C8,
        "T_SV_SendClientGameState": 0x82283E90,
        "T_CL_ControllerOf": 0x821B47E8,
        "T_Gamepad_Settings": 0x822DAB58,
        "T_UI_RunOperator": 0x82295F08,
        "T_UI_StatRead": 0x822EB9C8,
        "T_UI_StatWrite": 0x822EBC50,
        "T_Stats_Init": 0x822EE1C0,
        "T_CG_ServerCommand": 0x8218C780,
        "T_SV_GetClientStat": 0x822836B8,
        "T_D3D_GetCounter": 0x820DD338,
        "T_R_SetEffectLimit": 0x822014F0,
        "T_DATA_ScrVmFrame": 0x85AF2FA4,
    },
}


def main():
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--disc", default=os.path.join(ROOT, "waw", "tu0"))
    ap.add_argument("--update", default=os.path.join(ROOT, "waw", "tu7"))
    ap.add_argument("--config", action="store_true", help="write config/WAW.tu7.toml and config/WAWMP.tu7.toml")
    ap.add_argument("--title-h", action="store_true", help="print the WAW_TITLE_TU7 blocks")
    args = ap.parse_args()

    result = {}
    for block, exe, cfg in (("sp", "default", "WAW"), ("mp", "default_mp", "WAWMP")):
        disc = Image(os.path.join(args.disc, exe + ".pe"))
        update = Image(os.path.join(args.update, exe + ".pe"))
        print("== %s (%s): %d functions in the disc's .pdata, %d in the update's" % (block, exe, len(disc.functions), len(update.functions)))
        mapped = {}
        entries = title_blocks()[block]
        for name, (kind, old) in entries.items():
            if name == "T_ENTRY_POINT":
                continue
            if name in IMPORTS:
                hits = find_import(update, IMPORTS[name])
                new, how = (hits[0], "import") if len(hits) == 1 else (None, "import %s" % [hex(h) for h in hits])
            elif kind == "fn":
                status, hits, note = find_function(disc, update, old)
                new, how = (hits[0] if status in ("found", "found/ctx") else None), "%s %s" % (status, note)
                if new is None and hits:
                    how += " -> " + ", ".join("%08X" % h for h in hits)
            else:
                new, votes, looked = find_data(disc, update, old)
                how = "data %d votes of %d functions" % (votes, looked)
            mapped[name] = new
            if name in OVERRIDES[block]:
                new = OVERRIDES[block][name]
                mapped[name] = new
                how = "override (instructions + callers)"
            print("  %-26s %08X  ->  %s   %s" % (name, old, "????????" if new is None else "%08X" % new, how))
        entry = entry_point(os.path.join(args.update, exe + ".xex"))
        print("  %-26s %08X  ->  %08X   header" % ("T_ENTRY_POINT", entries.get("T_ENTRY_POINT", ("", 0))[1], entry or 0))
        text = open(os.path.join(ROOT, "config", cfg + ".toml"), encoding="utf-8", newline="").read()
        cut = text.find("\n# Leaf functions")
        main_block = text if cut < 0 else text[:cut]
        new_text = main_block
        text_start, text_size = update.text()
        for key, value in re.findall(r"^(\w+_address)\s*=\s*(0x[0-9A-Fa-f]+)", main_block, re.M):
            old = int(value, 16)
            size = disc.size_of.get(old)
            if size:
                status, hits, note = find_function(disc, update, old)
            else:
                status, hits, note = None, [], ""
            if not hits or status not in ("found", "found/ctx"):
                want = disc.words(old, 40)
                chunk = struct.unpack(">%dI" % (len(update.text()[1]) // 4), update.text()[1][: len(update.text()[1]) // 4 * 4])
                hits = []
                for exact in (True, False):
                    pattern = want if exact else tuple(blank(w) for w in want)
                    probe = chunk if exact else tuple(blank(w) for w in chunk)
                    first = pattern[0]
                    hits = [text_start + 4 * i for i in range(len(probe) - 40) if probe[i] == first and probe[i:i + 40] == tuple(pattern)]
                    status = "exact" if exact else "blanked"
                    if len(hits) == 1:
                        break
            ok = len(hits) == 1
            print("  %-26s %08X  ->  %s   %s" % (key, old, "%08X" % hits[0] if ok else "????????", status))
            if ok:
                new_text = re.sub(r"(?m)^(%s\s*=\s*)0x[0-9A-Fa-f]+" % key, lambda m, v=hits[0]: "%s0x%08X" % (m.group(1), v), new_text)
        old_handlers = [int(x, 16) for x in re.findall(r"invalid_instructions = \[\s*\{ data = (0x[0-9A-Fa-f]+)[^}]*\},\s*\{ data = (0x[0-9A-Fa-f]+)", main_block, re.S)[0]]
        found_handlers = handlers(update)
        new_handlers = [w for w, _ in found_handlers]
        print("  exception handlers: %s -> %s" % (["%08X" % h for h in old_handlers], ["%08X (%d)" % h for h in found_handlers]))
        for o, n in zip(old_handlers, new_handlers):
            new_text = new_text.replace("0x%08X" % o, "0x%08X" % n)
        new_text = re.sub(r"\(\d+ times [0-9A-F]{8}, \d+ times [0-9A-F]{8}\)",
                          "(%d times %08X, %d times %08X)" % (found_handlers[0][1], new_handlers[0], found_handlers[1][1], new_handlers[1]), new_text)
        result[cfg] = (new_text, exe, mapped, entry)

    if args.config:
        for cfg, exe, low, out in (("WAW", "default", "waw", "ppc_waw_tu7"), ("WAWMP", "default_mp", "wawmp", "ppc_waw_mp_tu7")):
            text, _, _, _ = result[cfg]
            text = text.replace("../waw/tu0/%s.xex" % exe, "../waw/tu7/%s.xex" % exe)
            text = re.sub(r'out_directory_path = "[^"]*"', 'out_directory_path = "../%s"' % out, text)
            text = re.sub(r'switch_table_file_path = "[^"]*"', 'switch_table_file_path = "%s_switch_tables.tu7.toml"' % low, text)
            header = ("# Call of Duty: World at War as title update 7 makes it (the update's %s.xexp applied to the disc's\n"
                      "# %s.xex, docs/WAW-BRINGUP.md), which the downloadable content needs. Every address was found again by\n"
                      "# tools/map_waw_tu7.py from the disc's executable (config/%s.toml): the function each helper is, not a shift.\n\n"
                      % (exe, exe, cfg))
            body = text[text.index("[main]"):]
            with open(os.path.join(ROOT, "config", "%s.tu7.toml" % cfg), "w", encoding="utf-8", newline="\n") as f:
                f.write(header + body.rstrip("\n") + "\n")
            print("wrote config/%s.tu7.toml" % cfg)

    if args.title_h:
        for cfg, label in (("WAWMP", "mp"), ("WAW", "sp")):
            _, _, mapped, entry = result[cfg]
            print("\n===== %s (entry %08X) =====" % (cfg, entry or 0))
            for name, value in mapped.items():
                print("  %-28s %s" % (name, "????????" if value is None else ("0x%08X" % value if name.startswith("T_DATA") else "%08X" % value)))


if __name__ == "__main__":
    main()
