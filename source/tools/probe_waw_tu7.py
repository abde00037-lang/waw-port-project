#!/usr/bin/env python3
"""Probe unresolved WAW TU7 addresses: exact/blanked word search of the disc's code in the update's .text."""
import struct, sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import map_waw_tu7 as M

ROOT = M.ROOT

def probe(disc, update, old, words=60):
    a, n = update.text()
    chunk = struct.unpack(">%dI" % (len(n) // 4), n[: len(n) // 4 * 4])
    for count in (words, 40, 24, 16, 10):
        try:
            want = disc.words(old, count)
        except Exception:
            continue
        for exact in (True, False):
            pattern = want if exact else tuple(M.blank(w) for w in want)
            probe = chunk if exact else tuple(M.blank(w) for w in chunk)
            first = pattern[0]
            hits = [a + 4 * i for i in range(len(probe) - count) if probe[i] == first and probe[i:i + count] == pattern]
            if len(hits) == 1:
                return hits[0], "%s %d words" % ("exact" if exact else "blanked", count)
            if len(hits) > 1 and count >= 16:
                return None, "%s %d words: %d hits %s" % ("exact" if exact else "blanked", count, len(hits), ",".join("%08X" % h for h in hits[:6]))
    return None, "no match"

def main():
    disc_sp = M.Image(os.path.join(ROOT, "waw/tu0/default.pe"))
    upd_sp = M.Image(os.path.join(ROOT, "waw/tu7/default.pe"))
    disc_mp = M.Image(os.path.join(ROOT, "waw/tu0/default_mp.pe"))
    upd_mp = M.Image(os.path.join(ROOT, "waw/tu7/default_mp.pe"))
    blocks = M.title_blocks()
    todo = {
        "sp": ["T_Com_Error", "T_D3D_GetCounter", "T_R_SetEffectLimit", "T_G_FinishSaveRequest",
               "T_CL_ControllerOf", "T_Gamepad_Settings", "T_UI_RunOperator", "T_UI_StatRead",
               "T_UI_StatWrite", "T_Stats_Init", "T_CG_ServerCommand"],
        "mp": ["T_Com_Error", "T_SV_BotFrameBegin", "T_SV_Cmd_TokenizeString", "T_SV_Cmd_EndTokenizedString",
               "T_SV_DirectConnect", "T_SV_SendClientGameState", "T_CL_ControllerOf", "T_Gamepad_Settings",
               "T_UI_RunOperator", "T_UI_StatRead", "T_UI_StatWrite", "T_Stats_Init", "T_CG_ServerCommand",
               "T_SV_GetClientStat", "T_D3D_GetCounter", "T_R_SetEffectLimit"],
    }
    for block, disc, upd in (("sp", disc_sp, upd_sp), ("mp", disc_mp, upd_mp)):
        print("=====", block)
        for name in todo[block]:
            kind, old = blocks[block][name]
            hit, how = probe(disc, upd, old)
            print("  %-28s %08X -> %s  %s" % (name, old, "%08X" % hit if hit else "????????", how))

if __name__ == "__main__":
    main()
