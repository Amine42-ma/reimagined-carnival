#!/usr/bin/env python3
"""Tools and melee weapons for the icon atlas (tier: 0 wood, 1 stone, 2 iron, 3 gold, 4 diamond, 5 obsidian, 6 emerald)."""
import math
import numpy as np
from tools__art_lib import *

TIERS = ['wood', 'stone', 'iron', 'gold', 'diamond', 'obsidian', 'emerald']
ACC = ['steel', 'steel', 'gold', 'red', 'gold', 'purple', 'gold']


def fit(fn, *a, **kw):
    k = 1.0
    while True:
        try:
            return fn(*a, k=k, **kw)
        except ValueError:
            k -= 0.03
            if k < 0.6:
                raise


def new(k):
    return Icon(), Frame(14.0, 80.0, k)


def hrp(tier):
    return MAT['darkwood'] if tier == 0 else MAT['wood']


# ------------------------------------------------------------------ parts
def shaft(ic, f, s0, s1, tier, hw=2.0):
    ic.add(f.rect(s0, s1, -hw, hw), hrp(tier), cap=2.0)


def grip(ic, f, s0, s1, hw=2.2, rp=None, step=2.6):
    rp = rp or MAT['leather']
    ic.add(f.rect(s0, s1, -hw, hw), rp, cap=2.0)
    s = s0 + 1.0
    while s < s1 - 0.8:
        ic.paint(f.rect(s, s + 0.8, -hw, hw), rp[1])
        s += step


def pommel(ic, f, s, r, rp):
    ic.add(f.circle(s, 0, r), rp, cap=2.4)


def cross_guard(ic, f, s0, s1, hw, rp):
    ic.add(f.poly([(s0, -hw + 1.4), (s0 + 0.8, -hw), (s1 - 0.8, -hw), (s1, -hw + 1.4),
                   (s1, hw - 1.4), (s1 - 0.8, hw), (s0 + 0.8, hw), (s0, hw - 1.4)]), rp, cap=2.4)


def blade_poly(f, s0, s1, hw, tip=11.0, hw1=None, shoulder=0.0):
    hw1 = hw if hw1 is None else hw1
    return f.poly([(s0, -hw), (s1 - tip, -hw1), (s1, 0), (s1 - tip, hw1), (s0, hw)])


def vein(ic, f, s0, s1, tier, w=0.55):
    rp = MAT[TIERS[tier]]
    if tier == 5:
        col = MAT['purple'][3]
    elif tier == 4:
        col = MAT['diamond'][4]
    elif tier == 6:
        col = MAT['emerald'][4]
    else:
        col = darker(rp[1], 0.25)
    ic.paint(f.rect(s0, s1, -w, w), col)


def collar(ic, f, s0, s1, hw, tier):
    ic.add(f.rect(s0, s1, -hw, hw), MAT['leather'] if tier < 2 else MAT['steel'], cap=1.6)


# ------------------------------------------------------------------ basic tools
def pickaxe(tier, k=1.0):
    ic, f = new(k)
    rp = MAT[TIERS[tier]]
    shaft(ic, f, 0, 58, tier)
    grip(ic, f, 2, 20, 2.1)
    T = 25.0
    po, pi = [], []
    for j in range(0, 33):
        t = -T + 2 * T * j / 32
        th = 8.4 * (1 - (t / (T + 1.5)) ** 2) ** 0.8 + 0.8
        so = 61.0 - 0.0165 * t * t
        po.append((so, t))
        pi.append((so - th, t))
    ic.add(f.poly(po + pi[::-1]), rp, cap=3.4)
    collar(ic, f, 54.5, 60.5, 3.4, tier)
    if tier == 5:
        ic.paint(f.curve([(so - 3.6, t) for (so, t) in po[6:27]], 0.9), MAT['purple'][3])
    return ic.render()


def axe(tier, k=1.0):
    ic, f = new(k)
    rp = MAT[TIERS[tier]]
    shaft(ic, f, 0, 56, tier)
    grip(ic, f, 2, 20, 2.1)
    # flared head: straight top and bottom edges, slightly curved cutting edge
    pts = [(58.5, -1.6), (61, -5), (68.5, -20), (66.5, -23.5), (60, -25.6), (52, -26.4), (44, -25.4), (38, -22.5), (36.5, -19),
           (42, -9), (45, -4.5), (47, -1.6)]
    head = f.poly(pts)
    ic.add(head, rp, cap=4.6)
    # bright bevel along the cutting edge
    edge = f.poly([(66.5, -23.5), (60, -25.6), (52, -26.4), (44, -25.4), (38, -22.5), (36.5, -19), (41.4, -19.5), (46, -21.2),
                   (52, -22.4), (58, -21.6), (63, -19.6), (68.5, -20)])
    ic.add(edge & head, [rp[1], rp[2], rp[3], rp[4], rp[4]], sep=False, flat=3)
    # eye of the axe
    ic.paint(f.circle(52, -9, 1.7) & head, darker(rp[1], 0.25))
    collar(ic, f, 46, 59, 3.3, tier)
    return ic.render()


def shovel(tier, k=1.0):
    ic, f = new(k)
    rp = MAT[TIERS[tier]]
    shaft(ic, f, 0, 52, tier)
    grip(ic, f, 2, 18, 2.1)
    ic.add(f.rect(49, 54, -4.2, 4.2), hrp(tier), cap=1.6)
    pts = [(53, -4.2), (57, -8.2), (64, -9.6), (71, -8.0), (76, -3.6), (79, 0), (76, 3.6), (71, 8.0), (64, 9.6), (57, 8.2), (53, 4.2)]
    head = f.poly(pts)
    ic.add(head, rp, cap=3.6)
    ic.paint(f.rect(58, 74, -0.5, 0.5) & head, darker(rp[1], 0.15))
    collar(ic, f, 51.5, 58, 3.1, tier)
    return ic.render()


def sword(tier, k=1.0):
    ic, f = new(k)
    rp = MAT[TIERS[tier]]
    acc = MAT[ACC[tier]]
    ic.add(blade_poly(f, 25, 77, 4.8, 12), rp, cap=3.2)
    vein(ic, f, 30, 62, tier)
    cross_guard(ic, f, 19, 25, 10, acc)
    grip(ic, f, 6, 19, 2.3)
    pommel(ic, f, 3.4, 3.7, acc)
    return ic.render()


# ------------------------------------------------------------------ spear, hammer, battle axe
def spear(tier, k=1.0):
    ic, f = new(k)
    rp = MAT[TIERS[tier]]
    shaft(ic, f, 0, 62, tier, 1.9)
    grip(ic, f, 4, 18, 2.0)
    ic.add(f.poly([(57, -2.6), (62, -2.6), (62, 2.6), (57, 2.6)]), MAT['steel'], cap=1.6)
    head = f.poly([(60, -6.2), (66, -7.0), (73, -4.4), (82, 0), (73, 4.4), (66, 7.0), (60, 6.2), (62.5, 0)])
    ic.add(head, rp, cap=3.2)
    vein(ic, f, 63, 76, tier, 0.5)
    # little cloth tie under the head
    ic.add(f.poly([(54, -1.8), (47, -8.5), (45, -6.4), (51, 0), (45, 4.6), (47, 7.4), (54, 1.8)]), MAT['cloth'], cap=1.4)
    return ic.render()


def hammer(tier, k=1.0):
    ic, f = new(k)
    rp = MAT[TIERS[tier]]
    shaft(ic, f, 0, 60, tier)
    grip(ic, f, 2, 20, 2.1)
    head = f.poly([(51, -14.5), (68, -14.5), (68, 14.5), (51, 14.5)])
    ic.add(head, rp, cap=4.0)
    for sgn in (-1, 1):
        ic.add(f.rect(49.5, 69.5, sgn * 11.5, sgn * 15.5), MAT['steel'] if tier != 3 else MAT['gold'], cap=1.8)
    ic.add(f.rect(55.5, 63.5, -2.6, 2.6), MAT['steel'] if tier < 5 else MAT['purple'], cap=1.8)
    return ic.render()


def _blade_side(sg, tier, f):
    """One half of the double axe head; sg is -1 or +1."""
    pts = [(54, 0), (58, sg * 6), (66, sg * 10.5), (69, sg * 19), (61, sg * 23.5), (52, sg * 21.5), (44, sg * 14), (44, sg * 7), (50, sg * 3.5)]
    return f.poly(pts)


def battleaxe(tier, k=1.0):
    ic, f = new(k)
    rp = MAT[TIERS[tier]]
    shaft(ic, f, 0, 66, tier)
    grip(ic, f, 2, 20, 2.1)
    for sg in (-1, 1):
        m = _blade_side(sg, tier, f)
        ic.add(m, rp, cap=4.2)
    ic.add(f.rect(48, 62, -3.0, 3.0), MAT['steel'] if tier >= 2 else MAT['leather'], cap=1.6)
    ic.add(f.poly([(60, -2), (72, 0), (60, 2)]), rp, cap=1.5)
    return ic.render()


# ------------------------------------------------------------------ new families (7 tiers)
def dagger(tier, k=1.0):
    ic, f = new(k)
    rp = MAT[TIERS[tier]]
    acc = MAT[ACC[tier]]
    ic.add(f.poly([(22, -4.0), (30, -4.4), (50, -3.6), (63, 0), (50, 3.6), (30, 4.4), (22, 4.0)]), rp, cap=3.0)
    vein(ic, f, 25, 50, tier, 0.45)
    ic.add(f.poly([(17.5, -7.5), (22, -7.5), (22.8, -5), (22.8, 5), (22, 7.5), (17.5, 7.5), (16.8, 5), (16.8, -5)]), acc, cap=2.2)
    grip(ic, f, 6.5, 17.5, 2.3)
    pommel(ic, f, 4.2, 3.4, acc)
    return ic.render()


def rapier(tier, k=1.0):
    ic, f = new(k)
    rp = MAT[TIERS[tier]]
    acc = MAT[ACC[tier]]
    ic.add(f.poly([(27, -1.7), (70, -1.5), (82, 0), (70, 1.5), (27, 1.7)]), rp, cap=2.0)
    # cup guard and knuckle bow
    ic.add(f.ellipse(26.5, 0, 3.4, 9.6), acc, cap=3.0)
    ic.add(f.curve([(25, 7.5), (17, 9.6), (9, 6.5), (6, 1.5)], 1.7), acc, cap=1.6)
    grip(ic, f, 7, 24, 1.9)
    pommel(ic, f, 4.0, 3.2, acc)
    return ic.render()


def scimitar(tier, k=1.0):
    ic, f = new(k)
    rp = MAT[TIERS[tier]]
    acc = MAT[ACC[tier]]
    s0, s1 = 24.0, 77.0
    L, R = [], []
    n = 28
    for j in range(n + 1):
        u = j / n
        s = s0 + (s1 - s0) * u
        tc = -16.0 * u ** 1.9
        hw = 3.3 + 3.6 * min(1.0, u / 0.7) ** 1.3 if u < 0.78 else (3.3 + 3.6) * (1 - ((u - 0.78) / 0.22) ** 1.2) + 0.3
        hw = max(hw, 0.4)
        L.append((s, tc - hw))
        R.append((s, tc + hw))
    ic.add(f.poly(L + R[::-1]), rp, cap=3.0)
    ic.paint(f.curve([(s0 + 5 + (s1 - s0 - 18) * j / 12.0, -16.0 * ((5 + (s1 - s0 - 18) * j / 12.0) / (s1 - s0)) ** 1.9 + 0.6) for j in range(13)], 0.9), darker(rp[1], 0.2) if tier not in (4, 5, 6) else vein_col(tier))
    ic.add(f.poly([(18.5, -8.5), (24, -8.5), (24.8, -6), (24.8, 6), (24, 8.5), (18.5, 8.5), (17.7, 6), (17.7, -6)]), acc, cap=2.2)
    grip(ic, f, 6, 18.5, 2.3)
    pommel(ic, f, 3.4, 3.5, acc)
    return ic.render()


def vein_col(tier):
    return {4: MAT['diamond'][4], 5: MAT['purple'][3], 6: MAT['emerald'][4]}.get(tier, MAT['iron'][1])


def mace(tier, k=1.0):
    ic, f = new(k)
    rp = MAT[TIERS[tier]]
    shaft(ic, f, 0, 52, tier, 2.1)
    grip(ic, f, 2, 20, 2.2)
    cx = 60.0
    for j in range(8):
        a = j * math.pi / 4 + math.pi / 8
        tipx, tipy = cx + 14.5 * math.cos(a), 14.5 * math.sin(a)
        bx0, by0 = cx + 6.5 * math.cos(a - 0.5), 6.5 * math.sin(a - 0.5)
        bx1, by1 = cx + 6.5 * math.cos(a + 0.5), 6.5 * math.sin(a + 0.5)
        ic.add(f.poly([(bx0, by0), (tipx, tipy), (bx1, by1)]), MAT['steel'] if tier != 3 else MAT['iron'], cap=1.5)
    ic.add(f.circle(cx, 0, 9.0), rp, cap=4.4)
    ic.paint(f.circle(cx, 0, 2.4), darker(rp[1], 0.2))
    collar(ic, f, 49, 54, 3.0, tier)
    return ic.render()


def halberd(tier, k=1.0):
    ic, f = new(k)
    rp = MAT[TIERS[tier]]
    shaft(ic, f, 0, 70, tier, 1.9)
    grip(ic, f, 3, 18, 2.0)
    # axe blade on the upper left, joined to the pole by two broad arms
    blade = f.poly([(63, -1.8), (70.5, -14), (68, -19.5), (57, -22), (47, -19.5), (43, -13), (46.5, -5), (48, -1.8)])
    ic.add(blade, rp, cap=4.0)
    edge = f.poly([(70.5, -14), (68, -19.5), (57, -22), (47, -19.5), (43, -13), (47.5, -14.5), (51, -17.5), (57, -18.6), (63, -17), (66, -14.6)])
    ic.add(edge & blade, [rp[1], rp[2], rp[3], rp[4], rp[4]], sep=False, flat=3)
    # back hook
    ic.add(f.poly([(51, 1.5), (56, 5.5), (59, 10.5), (55, 9), (50, 4.5)]), MAT['steel'], cap=1.6)
    # spear tip
    ic.add(f.poly([(64, -3.4), (70, -4.0), (76, -2.2), (84, 0), (76, 2.2), (70, 4.0), (64, 3.4)]), rp, cap=2.6)
    ic.add(f.rect(61, 65, -2.8, 2.8), MAT['steel'], cap=1.6)
    ic.add(f.rect(47, 51, -2.8, 2.8), MAT['steel'], cap=1.6)
    return ic.render()


def greatsword(tier, k=1.0):
    ic, f = new(k)
    rp = MAT[TIERS[tier]]
    acc = MAT[ACC[tier]]
    ic.add(f.poly([(26, -6.4), (68, -6.0), (76, -4.4), (84, 0), (76, 4.4), (68, 6.0), (26, 6.4)]), rp, cap=3.8)
    vein(ic, f, 30, 70, tier, 0.9)
    cross_guard(ic, f, 20, 26.5, 13, acc)
    ic.add(f.poly([(20, -13), (14, -9), (20, -8)]), acc, cap=1.6)
    ic.add(f.poly([(20, 13), (14, 9), (20, 8)]), acc, cap=1.6)
    grip(ic, f, 6, 20, 2.5)
    pommel(ic, f, 3.2, 4.2, acc)
    return ic.render()


# ------------------------------------------------------------------ the old special weapons and the new dino ones
def tooth_sword(k=1.0):
    ic, f = new(k)
    bone = MAT['bone']
    # a long blade of tooth with jagged edges
    pts = [(25, -5.2)]
    s = 30.0
    jag = -1
    L, R = [], []
    for j in range(0, 9):
        s = 26 + j * 6.0
        w = 5.2 - 0.38 * j
        L.append((s, -(w + (1.4 if j % 2 else 0))))
        R.append((s, (w + (1.4 if j % 2 else 0))))
    L.append((79, 0))
    ic.add(f.poly(L + R[::-1]), bone, cap=3.2)
    ic.paint(f.rect(30, 66, -0.5, 0.5), bone[1])
    cross_guard(ic, f, 20, 26, 9.5, MAT['leather'])
    grip(ic, f, 6, 20, 2.3, MAT['darkwood'])
    pommel(ic, f, 3.4, 3.7, MAT['bone'])
    return ic.render()


def claw_dagger(k=1.0):
    ic, f = new(k)
    dk = MAT['coal']
    L, R = [], []
    n = 22
    for j in range(n + 1):
        u = j / n
        s = 22 + 44 * u
        tc = -10.0 * u ** 1.8
        hw = (5.2 * (1 - u) ** 0.8) + 0.4
        L.append((s, tc - hw))
        R.append((s, tc + hw))
    ic.add(f.poly(L + R[::-1]), dk, cap=3.0)
    ic.paint(f.curve([(24 + 36 * j / 10.0, -10.0 * ((2 + 36 * j / 10.0) / 44.0) ** 1.8 + 0.4) for j in range(11)], 0.8), MAT['coal'][4])
    cross_guard(ic, f, 16.5, 22, 7.5, MAT['leather'])
    grip(ic, f, 5, 16.5, 2.3, MAT['darkwood'])
    pommel(ic, f, 3.0, 3.4, MAT['bone'])
    return ic.render()


def bone_sword(k=1.0):
    ic, f = new(k)
    bone = MAT['bone']
    # a blade shaped like a long bone: knuckles at the grip, flat jagged blade
    L, R = [], []
    for j in range(0, 12):
        s = 26 + j * 4.2
        w = 4.8 - 0.2 * j + (1.0 if j % 3 == 1 else 0)
        L.append((s, -w))
        R.append((s, w))
    L.append((78, 0))
    ic.add(f.poly(L + R[::-1]), bone, cap=3.2)
    ic.paint(f.rect(29, 68, -0.5, 0.5), bone[1])
    ic.add(f.circle(24.5, -6.2, 3.6), bone, cap=2.4)
    ic.add(f.circle(24.5, 6.2, 3.6), bone, cap=2.4)
    grip(ic, f, 6, 22, 2.2, MAT['leather'])
    ic.add(f.circle(4, -2.6, 3.0), bone, cap=2.2)
    ic.add(f.circle(4, 2.6, 3.0), bone, cap=2.2)
    return ic.render()


def bone_club(k=1.0):
    ic, f = new(k)
    bone = MAT['bone']
    ic.add(f.poly([(4, -3.0), (40, -2.6), (56, -4.6), (66, -5.4), (72, -3.5), (72, 3.5), (66, 5.4), (56, 4.6), (40, 2.6), (4, 3.0)]), bone, cap=3.2)
    for sg in (-1, 1):
        ic.add(f.circle(77, sg * 4.0, 5.0), bone, cap=3.0)
        ic.add(f.circle(1, sg * 3.8, 3.8), bone, cap=2.6)
    ic.paint(f.rect(10, 30, -3.2, 3.2), MAT['leather'][2])
    s = 11.0
    while s < 30:
        ic.paint(f.rect(s, s + 1.0, -3.2, 3.2), MAT['leather'][1])
        s += 3.0
    return ic.render()


def tooth_axe(k=1.0):
    ic, f = new(k)
    shaft(ic, f, 0, 56, 1)
    grip(ic, f, 2, 20, 2.1)
    # big curved tooth as the axe head, tied on with hide
    L, R = [], []
    n = 20
    for j in range(n + 1):
        u = j / n
        t = -2 - 26 * u
        sc = 52 + 12 * math.sin(math.pi * u * 0.9) - 6 * u
        hw = 7.0 * (1 - u) ** 0.8 + 0.5
        L.append((sc - hw, t))
        R.append((sc + hw, t))
    ic.add(f.poly(L + R[::-1]), MAT['bone'], cap=3.6)
    ic.add(f.rect(44, 58, -4, 3.4), MAT['leather'], cap=2.0)
    for s in (47, 51, 55):
        ic.paint(f.rect(s, s + 1.0, -4, 3.4), MAT['leather'][1])
    return ic.render()


def claw_sickle(k=1.0):
    ic, f = new(k)
    ic.add(f.rect(0, 44, -2.0, 2.0), MAT['darkwood'], cap=2.0)
    grip(ic, f, 2, 22, 2.1)
    L, R = [], []
    n = 26
    for j in range(n + 1):
        u = j / n
        t = -1.0 - 30 * u ** 1.15
        s = 46 + 24 * math.sin(math.pi * u * 0.72)
        hw = 7.0 * (1 - u) ** 0.65 + 0.4
        L.append((s + hw, t - 0.2 * hw))
        R.append((s - hw * 0.9, t + 0.2 * hw))
    ic.add(f.poly(L + R[::-1]), MAT['bone'], cap=3.4)
    ic.add(f.rect(41, 49, -3.8, 3.8), MAT['leather'], cap=1.8)
    return ic.render()


def amber_sword(k=1.0):
    ic, f = new(k)
    rp = MAT['amber']
    ic.add(blade_poly(f, 25, 77, 5.2, 12), rp, cap=3.6)
    ic.paint(f.rect(30, 62, -0.55, 0.55), MAT['amber'][4])
    # a tiny trapped insect
    ic.paint(f.ellipse(46, 1.0, 2.6, 1.0), MAT['amber'][0])
    ic.paint(f.rect(45, 47, -3.0, -1.4), MAT['amber'][1])
    ic.paint(f.rect(45, 47, 1.6, 3.2), MAT['amber'][1])
    cross_guard(ic, f, 19, 25, 10, MAT['gold'])
    grip(ic, f, 6, 19, 2.3, MAT['leather'])
    pommel(ic, f, 3.4, 3.8, MAT['amber'])
    return ic.render()


def frost_blade(k=1.0):
    ic, f = new(k)
    rp = MAT['frost']
    # icy crystal blade with side spikes
    ic.add(f.poly([(25, -4.6), (36, -4.6), (40, -8.8), (46, -4.8), (54, -5), (59, -9.4), (64, -4.6), (70, -3.4), (80, 0),
                   (70, 3.4), (64, 4.6), (58, 8.2), (53, 4.8), (46, 4.6), (41, 8.6), (36, 4.6), (25, 4.6)]), rp, cap=3.4)
    ic.paint(f.rect(30, 70, -0.55, 0.55), MAT['frost'][4])
    cross_guard(ic, f, 19, 25, 10, MAT['steel'])
    grip(ic, f, 6, 19, 2.3, MAT['darkwood'])
    pommel(ic, f, 3.4, 3.8, MAT['frost'])
    return ic.render()


def trident(tier=4, k=1.0):
    ic, f = new(k)
    rp = MAT[TIERS[tier]]
    shaft(ic, f, 0, 66, 1, 1.9)
    grip(ic, f, 3, 18, 2.0)
    ic.add(f.curve([(58, 0), (60, -9), (66, -10)], 2.8), rp, cap=2.2)
    ic.add(f.curve([(58, 0), (60, 9), (66, 10)], 2.8), rp, cap=2.2)
    ic.add(f.poly([(66, -11.6), (74, -10.6), (80, -9.8), (73, -8.3), (66, -8.4)]), rp, cap=2.0)
    ic.add(f.poly([(66, 11.6), (74, 10.6), (80, 9.8), (73, 8.3), (66, 8.4)]), rp, cap=2.0)
    ic.add(f.poly([(58, -2.6), (68, -2.6), (74, -1.6), (84, 0), (74, 1.6), (68, 2.6), (58, 2.6)]), rp, cap=2.6)
    ic.add(f.rect(55, 59, -3.6, 3.6), MAT['gold'], cap=1.8)
    return ic.render()


def shears(k=1.0):
    ic = Icon()
    f = Frame(14.0, 80.0, k)
    st = MAT['steel']
    for sg in (-1, 1):
        # handle arm from the loop through the pivot, then the blade to the other side
        ic.add(f.curve([(12, sg * 9), (20, sg * 5), (31, 0)], 3.0), MAT['red'], cap=2.0)
    for sg in (-1, 1):
        ic.add(f.poly([(31, -sg * 2.2), (50, -sg * 5.4), (68, -sg * 9.2), (70, -sg * 7.6), (52, -sg * 1.2), (33, sg * 2.2)]), st, cap=2.6)
    for sg in (-1, 1):
        ic.add(f.ellipse(9, sg * 10.5, 6.0, 4.4), MAT['red'], cap=2.4)
        ic.paint(f.ellipse(9, sg * 10.5, 3.0, 1.9), (30, 22, 40))
    ic.paint(f.circle(31, 0, 2.2), MAT['gold'][3])
    return ic.render()


FAMILIES_5 = {'pickaxe': pickaxe, 'axe': axe, 'shovel': shovel, 'sword': sword,
              'spear': spear, 'hammer': hammer, 'battleaxe': battleaxe,
              'dagger': dagger, 'rapier': rapier, 'scimitar': scimitar, 'mace': mace,
              'halberd': halberd, 'greatsword': greatsword}

if __name__ == '__main__':
    import sys
    arrs = []
    names = sys.argv[1:] or list(FAMILIES_5)
    for n in names:
        for t in range(7):
            arrs.append(fit(FAMILIES_5[n], t))
    sheet(arrs, 7, 'proto2.png', scale=3)
