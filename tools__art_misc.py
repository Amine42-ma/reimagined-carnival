#!/usr/bin/env python3
"""Materials, food and small things for the icon atlas."""
import math
import numpy as np
from tools__art_lib import *
from tools__art_weapons import fit, new


def _flat(ic, m, rp, i):
    ic.add(m, rp, flat=i, sep=False)


def stick(k=1.0):
    ic, f = new(k)
    ic.add(f.rect(4, 68, -2.3, 2.3), MAT['wood'], cap=2.0)
    ic.paint(f.rect(20, 23, -2.3, -0.6), MAT['wood'][1])
    ic.paint(f.rect(44, 46, 0.4, 2.3), MAT['wood'][1])
    ic.add(f.poly([(34, 1.5), (42, 7.5), (45, 6.5), (39, 0.8)]), MAT['wood'], cap=1.4)
    return ic.render()


def coal(k=1.0):
    B = Box(k=k)
    ic = Icon()
    m = B.poly([(14, 38), (18, 24), (28, 14), (40, 14), (50, 22), (53, 36), (46, 49), (32, 53), (20, 49)])
    ic.add(m, MAT['coal'], cap=5.0, light=(-0.5, -0.8))
    for x, y, r in ((26, 24, 2.4), (41, 30, 1.8), (30, 40, 1.4)):
        ic.paint(B.circle(x, y, r) & erode(m, 2), MAT['coal'][4])
    ic.paint(B.poly([(22, 34), (28, 30), (26, 38)]) & erode(m, 2), MAT['coal'][1])
    return ic.render()


def ingot(rp, k=1.0):
    B = Box(k=k)
    ic = Icon()
    top = B.poly([(8, 30), (20, 18), (58, 18), (46, 30)])
    front = B.rect(8, 30, 46, 46)
    side = B.poly([(46, 30), (58, 18), (58, 34), (46, 46)])
    ic.add(top, rp, flat=3, sep=False)
    ic.add(front, rp, flat=2, sep=False)
    ic.add(side, rp, flat=1, sep=False)
    ic.paint(B.poly([(10, 31), (20, 20), (24, 20), (14, 31)]), rp[4])
    ic.paint(B.rect(9, 31, 46, 33), rp[4])
    ic.paint(B.rect(9, 44, 46, 46), rp[0])
    return ic.render()


def iron_ingot(k=1.0):
    return ingot(MAT['iron'], k)


def gold_ingot(k=1.0):
    return ingot(MAT['gold'], k)


def gem(rp, k=1.0):
    B = Box(k=k)
    ic = Icon()
    outer = B.poly([(32, 6), (50, 20), (56, 34), (32, 58), (8, 34), (14, 20)])
    ic.add(outer, rp, flat=2, sep=False)
    ic.paint(B.poly([(32, 6), (50, 20), (32, 24), (14, 20)]), rp[3])
    ic.paint(B.poly([(14, 20), (32, 24), (32, 58), (8, 34)]), rp[2])
    ic.paint(B.poly([(32, 24), (50, 20), (56, 34), (32, 58)]), rp[1])
    ic.paint(B.poly([(32, 8), (40, 14), (32, 18), (24, 14)]), rp[4])
    ic.paint(B.poly([(14, 21), (24, 24), (16, 33)]), rp[3])
    return ic.render()


def diamond(k=1.0):
    return gem(MAT['diamond'], k)


def emerald(k=1.0):
    return gem(MAT['emerald'], k)


def raw_meat(k=1.0):
    B = Box(k=k)
    ic = Icon()
    ic.add(B.poly([(6, 50), (14, 44), (20, 50), (13, 56), (6, 56)]), MAT['bone'], cap=2.0)
    ic.add(B.curve([(14, 48), (22, 40)], 4.0), MAT['bone'], cap=2.0)
    m = B.ellipse(36, 30, 22, 17, -0.4)
    ic.add(m, MAT['meat'], cap=5.0)
    ic.paint(B.curve([(24, 28), (34, 22), (44, 26)], 1.4) & erode(m, 2), MAT['meat'][4])
    ic.paint(B.curve([(30, 38), (40, 34), (50, 36)], 1.3) & erode(m, 2), MAT['meat'][4])
    return ic.render()


def cooked_meat(k=1.0):
    B = Box(k=k)
    ic = Icon()
    ic.add(B.poly([(6, 50), (14, 44), (20, 50), (13, 56), (6, 56)]), MAT['bone'], cap=2.0)
    ic.add(B.curve([(14, 48), (22, 40)], 4.0), MAT['bone'], cap=2.0)
    m = B.ellipse(36, 30, 22, 17, -0.4)
    ic.add(m, MAT['cooked'], cap=5.0)
    ic.paint(B.curve([(24, 27), (34, 21), (44, 25)], 1.5) & erode(m, 2), MAT['cooked'][4])
    ic.paint(B.curve([(30, 38), (40, 34), (50, 36)], 1.3) & erode(m, 2), MAT['cooked'][1])
    return ic.render()


def hide(k=1.0):
    B = Box(k=k)
    ic = Icon()
    m = B.poly([(8, 16), (20, 10), (32, 14), (44, 10), (56, 16), (52, 30), (57, 42), (46, 54), (32, 50), (18, 55), (8, 44), (12, 30)])
    ic.add(m, MAT['leather'], cap=4.4)
    ic.paint(ring(m, 5) & ~ring(m, 4) & (np.add.outer(np.arange(W), np.arange(W)) % 3 == 0), MAT['leather'][4])
    ic.paint(B.circle(24, 28, 4.0) & erode(m, 2), MAT['leather'][1])
    ic.paint(B.circle(40, 38, 5.0) & erode(m, 2), MAT['leather'][3])
    return ic.render()


def bone(k=1.0):
    ic, f = new(k)
    b = MAT['bone']
    ic.add(f.rect(14, 60, -2.8, 2.8), b, cap=2.4)
    for s in (14, 60):
        for sg in (-1, 1):
            ic.add(f.circle(s - (3 if s < 30 else -3), sg * 3.6, 4.0), b, cap=2.4)
    return ic.render()


def tooth(k=1.0):
    B = Box(k=k)
    ic = Icon()
    m = B.poly([(14, 8), (50, 8), (52, 18), (44, 36), (36, 54), (30, 58), (24, 44), (14, 24)])
    ic.add(m, MAT['bone'], cap=4.4)
    ic.paint(B.rect(14, 8, 52, 14) & m, MAT['bone'][3])
    ic.paint(B.poly([(22, 18), (24, 40), (28, 52)]) & erode(m, 1), MAT['bone'][1])
    return ic.render()


def claw(k=1.0):
    B = Box(k=k)
    ic = Icon()
    ic.add(B.curve([(16, 10), (28, 10), (42, 18), (50, 32), (50, 54)], 13.0, 2.0), MAT['coal'], cap=3.0)
    ic.paint(B.curve([(18, 8), (29, 8), (41, 15)], 2.0) , MAT['coal'][4])
    ic.add(B.rect(8, 4, 20, 18), MAT['bone'], cap=2.4)
    return ic.render()


def apple(rp=None, k=1.0, golden=False):
    B = Box(k=k)
    ic = Icon()
    rp = MAT['gold'] if golden else MAT['red']
    m = B.circle(26, 36, 17) | B.circle(40, 36, 17) | B.rect(26, 22, 40, 48)
    m |= B.poly([(20, 44), (46, 44), (40, 54), (26, 54)])
    ic.add(m, rp, cap=6.0)
    ic.paint(B.ellipse(21, 29, 3.0, 5.0, 0.5) & erode(m, 2), rp[4])
    ic.paint(B.rect(32, 14, 34, 26), MAT['darkwood'][2])
    ic.add(B.ellipse(42, 16, 8, 4, -0.5), MAT['green'], cap=2.0)
    if golden:
        for x, y in ((50, 26), (14, 44)):
            ic.paint(B.rect(x - 0.7, y - 4, x + 0.7, y + 4) | B.rect(x - 4, y - 0.7, x + 4, y + 0.7), (255, 252, 200))
    return ic.render()


def gold_apple(k=1.0):
    return apple(k=k, golden=True)


def feather(k=1.0):
    ic, f = new(k)
    L, R = [], []
    n = 24
    for j in range(n + 1):
        u = j / n
        s = 16 + 54 * u
        hw = 8.0 * math.sin(math.pi * (u ** 0.8)) ** 0.8 + 0.4
        L.append((s, -hw * 0.8))
        R.append((s, hw))
    ic.add(f.poly(L + R[::-1]), MAT['white'], cap=3.0)
    ic.paint(f.rect(10, 72, -0.7, 0.7), MAT['white'][1])
    for s in range(24, 66, 6):
        ic.paint(f.rect(s, s + 0.8, 1.0, 5.5), MAT['white'][1])
        ic.paint(f.rect(s, s + 0.8, -5.0, -1.0), MAT['white'][1])
    return ic.render()


def dino_scale(k=1.0):
    B = Box(k=k)
    ic = Icon()
    m = B.poly([(32, 6), (52, 18), (52, 40), (32, 58), (12, 40), (12, 18)])
    ic.add(m, MAT['scale'], cap=5.0)
    ic.paint(B.poly([(32, 12), (32, 52)]) if False else B.rect(31, 12, 33, 52) & m, MAT['scale'][1])
    for y in (20, 30, 40):
        ic.paint(B.curve([(14, y - 4), (32, y + 4), (50, y - 4)], 1.2) & erode(m, 2), MAT['scale'][1])
    ic.paint(B.poly([(18, 18), (30, 12), (26, 20)]) & erode(m, 1), MAT['scale'][4])
    return ic.render()


def iron_ring(k=1.0):
    B = Box(k=k)
    ic = Icon()
    for (x, y) in ((24, 32), (40, 32)):
        outer = B.circle(x, y, 14.0)
        hole = B.circle(x, y, 7.0)
        ic.add(outer & ~hole, MAT['chain'], cap=3.0)
    return ic.render()


def frost_shard(k=1.0):
    B = Box(k=k)
    ic = Icon()
    ic.add(B.poly([(12, 56), (14, 30), (22, 16), (30, 34), (28, 56)]), MAT['frost'], cap=3.0)
    ic.add(B.poly([(26, 58), (28, 24), (36, 4), (46, 26), (46, 58)]), MAT['frost'], cap=3.4)
    ic.add(B.poly([(44, 58), (46, 36), (54, 28), (58, 42), (56, 58)]), MAT['frost'], cap=3.0)
    ic.paint(B.poly([(36, 10), (34, 30), (31, 30)]), MAT['frost'][4])
    return ic.render()


def obsidian_shard(k=1.0):
    B = Box(k=k)
    ic = Icon()
    m = B.poly([(14, 50), (10, 28), (24, 8), (34, 20), (50, 12), (54, 34), (46, 54), (30, 58)])
    ic.add(m, MAT['obsidian'], cap=4.6)
    ic.paint(B.poly([(24, 12), (28, 26), (22, 34)]) & erode(m, 1), MAT['obsidian'][4])
    ic.paint(B.curve([(36, 26), (40, 38), (34, 48)], 1.2) & erode(m, 2), MAT['purple'][3])
    return ic.render()


def amber_shard(k=1.0):
    B = Box(k=k)
    ic = Icon()
    m = B.poly([(14, 46), (12, 24), (26, 10), (44, 12), (54, 28), (50, 48), (34, 56)])
    ic.add(m, MAT['amber'], cap=5.0)
    ic.paint(B.ellipse(24, 22, 4.0, 7.0, 0.5) & erode(m, 2), MAT['amber'][4])
    ic.paint(B.ellipse(38, 36, 3.0, 1.2, 0.2) & erode(m, 2), MAT['amber'][0])
    return ic.render()


MISC = {
    100: stick, 101: coal, 102: iron_ingot, 103: gold_ingot, 104: diamond, 105: emerald,
    106: raw_meat, 107: cooked_meat, 108: hide, 109: bone, 110: tooth, 111: claw, 112: apple,
    117: iron_ring, 118: frost_shard, 119: obsidian_shard, 177: gold_apple, 178: feather, 179: dino_scale,
    180: amber_shard,
}

if __name__ == '__main__':
    ids = sorted(MISC)
    arrs = [fit(MISC[i]) for i in ids]
    sheet(arrs, 7, 'proto6.png', scale=3, labels=ids)
