#!/usr/bin/env python3
"""Bows, crossbows, arrows and shields for the icon atlas."""
import math
import numpy as np
from tools__art_lib import *
from tools__art_weapons import fit, new, TIERS, MAT, hrp


def _bow(k, T, belly, wood, grip_rp, tip_rp, string=(236, 232, 214), seg=False):
    ic, f = new(k)
    pts = []
    n = 24
    for j in range(n + 1):
        t = -T + 2 * T * j / n
        pts.append((30 + belly - belly * (t / T) ** 2, t))
    # limb: thicker in the middle, thin at the tips
    for j in range(n):
        u0, u1 = abs(pts[j][1]) / T, abs(pts[j + 1][1]) / T
        w0, w1 = 4.2 - 2.4 * u0, 4.2 - 2.4 * u1
        ic.add(f.seg(pts[j][0], pts[j][1], pts[j + 1][0], pts[j + 1][1], w0, w1), wood, cap=1.8, sep=False)
    if seg:
        for t in (-T * 0.55, T * 0.55):
            sj = 30 + belly - belly * (t / T) ** 2
            ic.paint(f.circle(sj, t, 2.0), tip_rp[1])
    ic.add(f.rect(30 + belly - 3.6, 30 + belly + 3.6, -6.5, 6.5), grip_rp, cap=2.0)
    for sg in (-1, 1):
        sj = 30 + belly - belly * 1.0
        ic.add(f.circle(sj, sg * T, 1.6), tip_rp, cap=1.4)
    ic.paint(f.seg(30, -T, 30, T, 0.9, 0.9, False), string)
    return ic.render()


def bow(k=1.0):
    return _bow(k, 29.0, 13.0, MAT['wood'], MAT['leather'], MAT['steel'])


def longbow(k=1.0):
    return _bow(k, 34.0, 10.0, MAT['darkwood'], MAT['red'], MAT['gold'])


def bone_bow(k=1.0):
    return _bow(k, 30.0, 14.0, MAT['bone'], MAT['leather'], MAT['bone'], string=(180, 150, 110), seg=True)


def _crossbow(k, wood, metal, T, heavy):
    ic, f = new(k)
    # stock
    ic.add(f.poly([(4, -3.0), (10, -3.8), (46, -2.6), (56, -2.0), (56, 2.0), (46, 2.6), (10, 3.8), (4, 3.0)]), wood, cap=2.6)
    ic.add(f.poly([(4, -3.0), (4, 3.0), (-1, 4.5), (-1, -4.5)]) if False else f.rect(2, 9, -4.5, 4.5), wood, cap=2.0)
    # limbs curve forward
    pts = []
    n = 20
    for j in range(n + 1):
        t = -T + 2 * T * j / n
        pts.append((52 + 0.016 * t * t, t))
    for j in range(n):
        u0, u1 = abs(pts[j][1]) / T, abs(pts[j + 1][1]) / T
        ic.add(f.seg(pts[j][0], pts[j][1], pts[j + 1][0], pts[j + 1][1], 4.6 - 2.0 * u0, 4.6 - 2.0 * u1), metal, cap=1.6, sep=False)
    ic.add(f.rect(48, 56, -4.2, 4.2), metal, cap=1.8)
    # string
    sx = 52 + 0.016 * T * T
    ic.paint(f.seg(sx, -T, 36, 0, 0.9, 0.9, False), (236, 232, 214))
    ic.paint(f.seg(sx, T, 36, 0, 0.9, 0.9, False), (236, 232, 214))
    # loaded bolt
    ic.add(f.poly([(36, -0.9), (66, -0.9), (66, 0.9), (36, 0.9)]), MAT['wood'], cap=1.0, flat=3)
    ic.add(f.poly([(64, -2.8), (74, 0), (64, 2.8)]), MAT['iron'], cap=1.6)
    # trigger and stirrup
    ic.add(f.curve([(24, 2), (20, 6), (16, 5)], 1.6), metal, cap=1.4)
    ic.add(f.ellipse(60, 0, 3.4, 2.4) if False else f.circle(61, 0, 2.0), metal, cap=1.4)
    if heavy:
        ic.add(f.circle(22, 0, 4.0), MAT['gold'], cap=2.0)
        ic.paint(f.circle(22, 0, 1.4), (40, 26, 8))
        ic.add(f.rect(34, 42, -3.6, 3.6), MAT['gold'], cap=1.6)
    return ic.render()


def crossbow(k=1.0):
    return _crossbow(k, MAT['wood'], MAT['darkwood'], 24.0, False)


def heavy_crossbow(k=1.0):
    return _crossbow(k, MAT['darkwood'], MAT['steel'], 27.0, True)


def _arrow(k, head_rp, fletch_rp, shaft_rp=None, glow=False):
    ic, f = new(k)
    sr = shaft_rp or MAT['wood']
    ic.add(f.rect(8, 66, -1.1, 1.1), sr, cap=1.2, sep=False)
    ic.add(f.poly([(62, -4.4), (70, -4.6), (80, 0), (70, 4.6), (62, 4.4), (65, 0)]), head_rp, cap=2.6)
    if glow:
        ic.paint(f.rect(66, 76, -0.5, 0.5), head_rp[4])
    # fletching: two feathers each side
    for s0 in (8, 14):
        for sg in (-1, 1):
            ic.add(f.poly([(s0, 0), (s0 + 3, sg * 5.4), (s0 + 8, sg * 5.4), (s0 + 6, 0)]), fletch_rp, cap=1.4, sep=False)
    ic.add(f.rect(4, 9, -1.4, 1.4), sr, cap=1.2, sep=False)
    return ic.render()


def arrow(k=1.0):
    return _arrow(k, MAT['bone'], MAT['white'])


def iron_arrow(k=1.0):
    return _arrow(k, MAT['iron'], MAT['red'])


def diamond_arrow(k=1.0):
    return _arrow(k, MAT['diamond'], MAT['diamond'], glow=True)


# ------------------------------------------------------------------ shields (front view)
def _shield_shape(B):
    return B.poly([(9, 6), (32, 3), (55, 6), (55, 30), (51, 42), (42, 52), (32, 59), (22, 52), (13, 42), (9, 30)])


def _rim(B, m, w=3):
    return m & ~erode(m, w)


def shield_wood(k=1.0):
    B = Box()
    ic = Icon()
    m = _shield_shape(B)
    ic.add(m, MAT['wood'], cap=4.0)
    inner = erode(m, 3)
    for x in (22, 32, 42):
        ic.paint(B.rect(x - 0.5, 8, x + 0.5, 54) & inner, MAT['wood'][1])
    ic.add(_rim(B, m, 3), MAT['steel'], cap=1.8, sep=False)
    ic.add(B.circle(32, 28, 7.0), MAT['iron'], cap=3.2)
    ic.paint(B.circle(32, 28, 2.4), MAT['iron'][4])
    return ic.render()


def shield_iron(k=1.0):
    B = Box()
    ic = Icon()
    m = _shield_shape(B)
    ic.add(m, MAT['iron'], cap=4.4)
    ic.add(_rim(B, m, 3), MAT['steel'], cap=1.8, sep=False)
    ic.paint(B.rect(30, 9, 34, 51) & erode(m, 3), MAT['iron'][3])
    ic.paint(B.rect(15, 24, 49, 28) & erode(m, 3), MAT['iron'][3])
    ic.add(B.circle(32, 26, 6.5), MAT['gold'], cap=3.0)
    for x, y in ((14, 11), (50, 11), (14, 36), (50, 36), (32, 53)):
        ic.paint(B.circle(x, y, 1.5), MAT['gold'][3])
    return ic.render()


def shield_scale(k=1.0):
    B = Box()
    ic = Icon()
    m = _shield_shape(B)
    ic.add(m, MAT['scale'], cap=4.0)
    inner = erode(m, 3)
    for row, y in enumerate(range(10, 56, 6)):
        for x in range(12 + (row % 2) * 4, 56, 8):
            sc = B.ellipse(x, y + 3, 4.2, 4.0) & inner
            ic.add(sc, MAT['scale'], cap=1.8, bias=0)
    ic.add(_rim(B, m, 3), MAT['bone'], cap=1.8, sep=False)
    ic.add(B.circle(32, 28, 5.8), MAT['bone'], cap=2.6)
    ic.paint(B.circle(32, 28, 2.2), MAT['scale'][1])
    return ic.render()


def shield_diamond(k=1.0):
    B = Box()
    ic = Icon()
    m = _shield_shape(B)
    ic.add(m, MAT['diamond'], cap=4.4)
    ic.add(_rim(B, m, 3), MAT['gold'], cap=1.8, sep=False)
    inner = erode(m, 4)
    ic.add(B.poly([(32, 12), (44, 28), (32, 48), (20, 28)]) & inner, [MAT['diamond'][i] for i in (1, 2, 3, 4, 4)], cap=2.6)
    ic.paint(B.poly([(32, 16), (38, 28), (32, 34)]) & inner, MAT['diamond'][4])
    return ic.render()


def shield_obsidian(k=1.0):
    B = Box()
    ic = Icon()
    m = _shield_shape(B)
    ic.add(m, MAT['obsidian'], cap=4.4)
    ic.add(_rim(B, m, 3), MAT['steel'], cap=1.8, sep=False)
    inner = erode(m, 3)
    glow = MAT['purple'][3]
    for pts in (((32, 10), (30, 20), (35, 28), (31, 38), (33, 52)), ((31, 24), (22, 29), (17, 27)), ((34, 32), (43, 36), (47, 33))):
        ic.paint(B.curve(list(pts), 1.3) & inner, glow)
    ic.add(B.circle(32, 28, 4.6), MAT['purple'], cap=2.2)
    for x, y in ((9, 6), (55, 6), (9, 30), (55, 30)):
        ic.add(B.poly([(x - 2, y - 2), (x + (-4 if x < 30 else 4), y - 5), (x + 2, y + 2)]), MAT['steel'], cap=1.0)
    return ic.render()


if __name__ == '__main__':
    fns = [bow, longbow, bone_bow, crossbow, heavy_crossbow, arrow, iron_arrow, diamond_arrow,
           shield_wood, shield_iron, shield_scale, shield_diamond, shield_obsidian]
    arrs = [fit(fn) for fn in fns]
    sheet(arrs, 5, 'proto4.png', scale=4)
