#!/usr/bin/env python3
"""Tiny PowerPC (Xbox 360, big-endian) disassembler for reading a few functions (common opcodes only)."""
import struct, sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import map_waw_tu7 as M

R = ["r%d" % i for i in range(32)]

def s16(v): return v - 0x10000 if v & 0x8000 else v

def dis(w, addr):
    op = w >> 26
    if op == 14:  # addi
        rt, ra, imm = (w >> 21) & 31, (w >> 16) & 31, s16(w & 0xFFFF)
        return "addi %s,%s,%d" % (R[rt], R[ra] if ra else "0", imm)
    if op == 15:  # addis
        rt, ra, imm = (w >> 21) & 31, (w >> 16) & 31, w & 0xFFFF
        return "lis %s,0x%X" % (R[rt], imm)
    if op == 24:  # ori
        rs, ra, imm = (w >> 21) & 31, (w >> 16) & 31, w & 0xFFFF
        return "ori %s,%s,0x%X" % (R[ra], R[rs], imm)
    if op == 31:
        xo = (w >> 1) & 0x3FF
        rt, ra, rb = (w >> 21) & 31, (w >> 16) & 31, (w >> 11) & 31
        if xo == 266: return "add %s,%s,%s" % (R[rt], R[ra], R[rb])
        if xo == 40: return "subf %s,%s,%s" % (R[rt], R[ra], R[rb])
        if xo == 28: return "and %s,%s,%s" % (R[ra], R[rt], R[rb])
        if xo == 444: return "or %s,%s,%s" % (R[ra], R[rt], R[rb])
        if xo == 23: return "lwzx %s,%s,%s" % (R[rt], R[ra], R[rb])
        if xo == 151: return "stwx %s,%s,%s" % (R[rt], R[ra], R[rb])
        if xo == 19: return "mfcr %s" % R[rt]
        if xo == 339: return "mfspr %s" % R[rt]
        if xo == 467: return "mtspr %s" % R[rt]
        if xo == 0: return "cmp %s,%s,%s" % (R[ra], R[rt], R[rb])
        if xo == 32: return "cmpl %s,%s,%s" % (R[ra], R[rt], R[rb])
        if xo == 792: return "sraw %s,%s,%s" % (R[ra], R[rt], R[rb])
        if xo == 824: return "srawi %s,%s,%d" % (R[ra], R[rt], (w >> 11) & 31)
        if xo == 24: return "slw %s,%s,%s" % (R[ra], R[rt], R[rb])
        if xo == 28: return "and %s,%s,%s" % (R[ra], R[rt], R[rb])
        if xo == 104: return "neg %s,%s" % (R[rt], R[ra])
        if xo == 235: return "mullw %s,%s,%s" % (R[rt], R[ra], R[rb])
        if xo == 459: return "divwu %s,%s,%s" % (R[rt], R[ra], R[rb])
        return ".long 0x%08X (xo=%d)" % (w, xo)
    if op == 32:  # lwz
        rt, ra, imm = (w >> 21) & 31, (w >> 16) & 31, s16(w & 0xFFFF)
        return "lwz %s,%d(%s)" % (R[rt], imm, R[ra] if ra else "0")
    if op == 36:  # stw
        rs, ra, imm = (w >> 21) & 31, (w >> 16) & 31, s16(w & 0xFFFF)
        return "stw %s,%d(%s)" % (R[rs], imm, R[ra] if ra else "0")
    if op == 34:  # lbz
        rt, ra, imm = (w >> 21) & 31, (w >> 16) & 31, s16(w & 0xFFFF)
        return "lbz %s,%d(%s)" % (R[rt], imm, R[ra] if ra else "0")
    if op == 33:  # lhz
        rt, ra, imm = (w >> 21) & 31, (w >> 16) & 31, s16(w & 0xFFFF)
        return "lhz %s,%d(%s)" % (R[rt], imm, R[ra] if ra else "0")
    if op == 11:  # cmpi
        ra, imm = (w >> 16) & 31, s16(w & 0xFFFF)
        return "cmpwi cr%d,%s,%d" % ((w >> 23) & 7, R[ra], imm)
    if op == 10:  # cmpli
        ra, imm = (w >> 16) & 31, w & 0xFFFF
        return "cmplwi cr%d,%s,0x%X" % ((w >> 23) & 7, R[ra], imm)
    if op == 18:  # b
        d = w & 0x03FFFFFC
        if d & 0x02000000: d -= 0x04000000
        t = d if (w & 2) else addr + d
        if w & 1:
            lk = " (bl)" if w & 1 else ""
            return "bl 0x%08X" % t
        return "b 0x%08X" % t
    if op == 16:  # bc
        bo = (w >> 21) & 31
        d = w & 0x0000FFFC
        if d & 0x8000: d -= 0x10000
        return "bc bo=%d %s 0x%08X%s" % (bo, "cr%d" % ((w >> 18) & 7), addr + d, " (bl)" if w & 1 else "")
    if op == 19:
        xo = (w >> 1) & 0x3FF
        if xo == 16: return "bclr%s" % (" (blr)" if ((w >> 21) & 31) == 20 else "")
        if xo == 528: return "bcctr%s" % (" (bctr)" if ((w >> 21) & 31) == 20 else "")
        if xo == 150: return "isync"
        return ".long 0x%08X (op19 xo=%d)" % (w, xo)
    if op == 20: return "rlwimi"
    if op == 21: return "rlwinm %s,%s,%d,%d,%d" % (R[(w >> 16) & 31], R[(w >> 21) & 31], (w >> 11) & 31, (w >> 6) & 31, (w >> 1) & 31)
    if op == 23: return "rlwnm"
    if op == 27: return "addis."
    if op == 13: return "addic"
    if op == 7: return "mulli %s,%s,%d" % (R[(w >> 21) & 31], R[(w >> 16) & 31], s16(w & 0xFFFF))
    if op == 46: return "lmw"
    if op == 44: return "stmw"
    if op == 63 or op == 59: return "fp"
    if op == 4: return "vector"
    return ".long 0x%08X (op=%d)" % (w, op)

def main():
    pe, start, size = sys.argv[1], int(sys.argv[2], 16), int(sys.argv[3], 16)
    img = M.Image(pe)
    for i in range(size // 4):
        a = start + i * 4
        w = img.word(a)
        print("%08X: %08X  %s" % (a, w, dis(w, a)))

if __name__ == "__main__":
    main()
