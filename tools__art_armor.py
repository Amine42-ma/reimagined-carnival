#!/usr/bin/env python3
"""Armor icons: helmet, chestplate, leggings, boots for every set."""
import math
import numpy as np
from tools__art_lib import *

DARK = (30, 22, 40)

# name: style
SETS = {
    'leather':  dict(main='leather', trim='steel', acc=None, pat='stitch', helm='coif', arms=True),
    'chain':    dict(main='chain', trim='leather', acc=None, pat='chain', helm='coif', arms=True),
    'bone':     dict(main='bone', trim='leather', acc=None, pat='ribs', helm='skull', arms=True),
    'iron':     dict(main='iron', trim='steel', acc='red', pat='rivets', helm='great', crest='red', arms=True),
    'gold':     dict(main='gold', trim='gold', acc='red', pat='rivets', helm='great', crest='red', arms=True),
    'amber':    dict(main='amber', trim='darkwood', acc='amber', pat='amber', helm='great', spikes=True, arms=True),
    'frost':    dict(main='frost', trim='white', acc='frost', pat='ice', helm='horned', hornrp='frost', arms=True),
    'scale':    dict(main='scale', trim='bone', acc='bone', pat='scales', helm='horned', hornrp='bone', arms=True),
    'diamond':  dict(main='diamond', trim='gold', acc='diamond', pat='facets', helm='great', arms=True),
    'emerald':  dict(main='emerald', trim='gold', acc='emerald', pat='facets', helm='great', crest='gold', arms=True),
    'obsidian': dict(main='obsidian', trim='steel', acc='purple', pat='cracks', helm='great', spikes=True, arms=True),
}
SET_ORDER = ['leather', 'chain', 'bone', 'iron', 'gold', 'amber', 'frost', 'scale', 'diamond', 'emerald', 'obsidian']


def inner(m, n):
    return erode(m, n)


def ring(m, n):
    return m & ~erode(m, n)


def edge_trim(ic, B, m, tr, w=2):
    ic.add(ring(m, w), tr, flat=3, sep=False)


def pattern(ic, m, st, B, kind='body'):
    p = st['pat']
    rp = MAT[st['main']]
    yy, xx = np.mgrid[0:W, 0:W]
    ins = erode(m, 2)
    if p == 'rivets':
        for (x, y) in kind_rivets(kind):
            c = B.circle(x, y, 1.3) & ins
            ic.paint(c, rp[4])
    elif p == 'stitch':
        r = ring(m, 4) & ~ring(m, 3)
        dots = ((xx + yy) % 3 == 0) & r
        ic.paint(dots, MAT['leather'][4])
    elif p == 'chain':
        lx = (xx + 2 * ((yy // 3) % 2)) % 4
        ly = yy % 3
        hole = (lx == 1) & (ly == 1) & ins
        hi = (lx == 3) & (ly == 0) & ins
        ic.paint(hole, rp[0])
        ic.paint(hi, rp[4])
    elif p == 'ribs':
        pass
    elif p == 'amber':
        for (x, y) in kind_rivets(kind)[:3]:
            ic.paint(B.circle(x, y, 1.2) & ins, MAT['amber'][4])
        ic.paint(((xx - yy) % 11 == 0) & ins, MAT['amber'][3])
    elif p == 'ice':
        ic.paint(((xx + yy) % 13 == 0) & ins, MAT['frost'][4])
        ic.paint(((xx - yy) % 17 == 0) & ins, MAT['frost'][1])
    elif p == 'facets':
        ic.paint(((xx - yy) % 15 == 3) & ins, rp[4])
        ic.paint(((xx - yy) % 15 == 4) & ins, rp[3])
    elif p == 'cracks':
        pass
    elif p == 'scales':
        ys, xs = np.nonzero(m)
        y0, y1, x0, x1 = ys.min(), ys.max(), xs.min(), xs.max()
        for row, y in enumerate(range(int(y0) + 2, int(y1), 5)):
            for x in range(int(x0) + 1 + (row % 2) * 3, int(x1), 6):
                ic.add(ellipse(x + 3, y + 2.5, 3.6, 3.4) & ins, rp, cap=1.8)


def kind_rivets(kind):
    return {'body': [(24, 24), (40, 24), (24, 42), (40, 42)], 'helm': [(20, 24), (44, 24)],
            'legs': [(20, 22), (44, 22), (20, 44), (44, 44)], 'boot': [(10, 20), (18, 20)]}.get(kind, [])


def gem(ic, B, x, y, r, acc):
    if acc is None:
        return
    ic.add(B.circle(x, y, r), MAT[acc], cap=2.0)
    ic.paint(B.circle(x - r * 0.3, y - r * 0.3, max(0.8, r * 0.3)), MAT[acc][4])


# ------------------------------------------------------------------ helmet
def helmet(name, k=1.0):
    st = SETS[name]
    B = Box(k=k)
    ic = Icon()
    rp, tr = MAT[st['main']], MAT[st['trim']]
    shell = B.ellipse(32, 28, 19, 20) | B.poly([(13, 28), (51, 28), (51, 44), (46, 52), (38, 56), (26, 56), (18, 52), (13, 44)])
    helm = st['helm']
    if helm == 'horned':
        hr = MAT[st.get('hornrp', 'bone')]
        for sg in (-1, 1):
            cx = 32 + sg * 1
            pts = [(32 + sg * 17, 26), (32 + sg * 27, 18), (32 + sg * 30, 8), (32 + sg * 24, 13), (32 + sg * 14, 15)]
            ic.add(B.poly(pts), hr, cap=2.6)
    if st.get('crest'):
        cr = MAT[st['crest']]
        ic.add(B.poly([(20, 14), (25, 6), (33, 2), (43, 7), (45, 15), (38, 9), (30, 11)]), cr, cap=2.6)
    if st.get('spikes'):
        sr = MAT['amber'] if name == 'amber' else MAT['steel']
        for x, h in ((24, 6), (32, 0), (40, 6)):
            ic.add(B.poly([(x - 3.6, 14), (x, h), (x + 3.6, 14)]), sr, cap=1.6)
    ic.add(shell, rp, cap=5.0)
    pattern(ic, shell, st, B, 'helm')
    if helm == 'great' or helm == 'horned':
        ic.paint(B.rect(17, 30, 47, 37), DARK)
        ic.add(B.rect(30, 29, 34, 49), rp, cap=1.6)
        for x in (20, 24, 40, 44):
            ic.paint(B.rect(x, 43, x + 2, 45), DARK)
        ic.add(B.rect(13, 22, 51, 27), tr, cap=1.6)
        gem(ic, B, 32, 24.5, 2.6, st['acc'])
    elif helm == 'coif':
        op = B.poly([(23, 32), (41, 32), (41, 44), (37, 50), (27, 50), (23, 44)])
        ic.paint(dilate(op, 2) & shell & ~op, tr[3] if st['trim'] != 'steel' else MAT['steel'][3])
        ic.paint(op, DARK)
        ic.paint(B.rect(24, 33, 40, 35), (50, 36, 56))
        ic.add(B.rect(13, 22, 51, 26), tr, cap=1.6)
    elif helm == 'skull':
        ic.paint(B.ellipse(24, 34, 5.0, 4.6), DARK)
        ic.paint(B.ellipse(40, 34, 5.0, 4.6), DARK)
        ic.paint(B.poly([(32, 39), (29, 46), (35, 46)]), DARK)
        for x in range(22, 44, 4):
            ic.paint(B.rect(x, 50, x + 1.4, 55), DARK)
        ic.add(B.rect(13, 22, 51, 26), tr, cap=1.6)
    if name == 'obsidian':
        crack(ic, B, shell, [(22, 12), (25, 18), (21, 24)], [(42, 10), (39, 17), (43, 22)])
    return ic.render()


def crack(ic, B, mask, *lines):
    glow = MAT['purple'][3]
    for pts in lines:
        ic.paint(B.curve(list(pts), 1.3) & erode(mask, 1), glow)


# ------------------------------------------------------------------ chestplate
def chestplate(name, k=1.0):
    st = SETS[name]
    B = Box(k=k)
    ic = Icon()
    rp, tr = MAT[st['main']], MAT[st['trim']]
    arm_rp = [rp[0], rp[1], rp[1], rp[2], rp[3]] if False else rp
    if st.get('arms'):
        for sg in (-1, 1):
            x0 = 32 + sg * 26
            pts = [(32 + sg * 17, 16), (32 + sg * 27, 20), (32 + sg * 26, 38), (32 + sg * 19, 38)]
            ic.add(B.poly(pts), rp, cap=3.4)
            ic.add(B.rect(min(32 + sg * 26.5, 32 + sg * 19), 35, max(32 + sg * 26.5, 32 + sg * 19), 40), tr, cap=1.6)
    body = B.poly([(17, 11), (25, 9), (29, 14), (35, 14), (39, 9), (47, 11), (48, 24), (46, 38), (49, 53), (40, 56), (32, 54), (24, 56), (15, 53), (18, 38), (16, 24)])
    ic.add(body, rp, cap=4.4)
    pattern(ic, body, st, B, 'body')
    if st['pat'] == 'ribs':
        bone = MAT['bone']
        ic.add(B.rect(30.5, 12, 33.5, 52), bone, cap=1.8)
        for y in (17, 24, 31, 38):
            for sg in (-1, 1):
                pts = [(32 + sg * 2, y), (32 + sg * 9, y - 1.5), (32 + sg * 14, y + 2), (32 + sg * 15, y + 6)]
                ic.add(B.curve(pts, 2.6, 2.0) & body, bone, cap=1.4, sep=False)
        ic.paint(body & ~B.rect(18, 12, 46, 54), DARK) if False else None
    # shoulders
    for sg in (-1, 1):
        cx = 32 + sg * 20
        sh = B.ellipse(cx, 15, 9.5, 8.0)
        ic.add(sh, rp, cap=3.6)
        if st['pat'] in ('rivets', 'amber', 'ice', 'facets', 'scales', 'cracks'):
            ic.paint(B.circle(cx + sg * 1, 15, 1.3) & sh, rp[4])
        ic.paint(ring(sh, 2) & B.rect(0, 15, 64, 30), tr[3])
    if st['pat'] == 'ice':
        for sg in (-1, 1):
            ic.add(B.poly([(32 + sg * 17, 8), (32 + sg * 21, 0), (32 + sg * 24, 9)]), MAT['frost'], cap=1.6)
    # neckline
    ic.paint(B.poly([(26, 10), (38, 10), (35, 17), (29, 17)]), DARK)
    ic.paint(ring(B.poly([(26, 10), (38, 10), (35, 17), (29, 17)]), 1), tr[3]) if False else None
    # belt
    belt = B.rect(16, 44, 48, 49) & body
    ic.add(belt, MAT['leather'] if name not in ('gold', 'amber', 'emerald', 'diamond') else MAT['darkwood'], cap=1.6)
    ic.add(B.rect(29, 43, 35, 50), MAT['gold'], cap=1.6)
    # emblem
    if st['acc'] and name not in ('bone',):
        gem(ic, B, 32, 27, 4.0, st['acc'])
    if name == 'scale':
        pass
    if name == 'obsidian':
        crack(ic, B, body, [(22, 20), (25, 27), (21, 34)], [(42, 22), (39, 30), (43, 36)], [(30, 38), (34, 42), (31, 48)])
    return ic.render()


# ------------------------------------------------------------------ leggings
def leggings(name, k=1.0):
    st = SETS[name]
    B = Box(k=k)
    ic = Icon()
    rp, tr = MAT[st['main']], MAT[st['trim']]
    legs = []
    for sg in (-1, 1):
        pts = [(32 + sg * 0.8, 16), (32 + sg * 18.4, 16), (32 + sg * 17.2, 40), (32 + sg * 15.2, 57), (32 + sg * 3, 57), (32 + sg * 1.5, 40)]
        m = B.poly(pts)
        legs.append(m)
        ic.add(m, rp, cap=3.8)
        pattern(ic, m, st, B, 'legs')
        kx = 32 + sg * 9.5
        kn = B.ellipse(kx, 38, 6.2, 5.4)
        ic.add(kn, tr if st['trim'] not in ('leather',) else rp, cap=2.6)
        ic.paint(B.circle(kx, 38, 1.3), rp[4])
        ic.paint(B.rect(32 + sg * 3.5 - 1.5, 52, 32 + sg * 3.5 + 1.5, 53) if False else B.rect(kx - 6, 52, kx + 6, 54), tr[2])
    if st['pat'] == 'ribs':
        for sg in (-1, 1):
            for y in (24, 32, 46):
                ic.paint(B.rect(32 + sg * 9 - 5, y, 32 + sg * 9 + 5, y + 1.2) & legs[0 if sg < 0 else 1], MAT['bone'][1])
    belt = B.rect(14, 8, 50, 18)
    ic.add(belt, MAT['leather'] if name not in ('gold', 'diamond', 'emerald', 'amber') else MAT['darkwood'], cap=2.4)
    for x in range(19, 48, 8):
        ic.paint(B.rect(x, 9, x + 1.3, 17), MAT['leather'][1] if name not in ('gold', 'diamond', 'emerald', 'amber') else MAT['darkwood'][1])
    ic.add(B.rect(28, 7, 36, 19), MAT['gold'], cap=2.0)
    ic.paint(B.rect(30.5, 10.5, 33.5, 15.5), (40, 26, 8))
    if name == 'obsidian':
        for sg in (-1, 1):
            crack(ic, B, legs[0 if sg < 0 else 1], [(32 + sg * 8, 20), (32 + sg * 10, 28), (32 + sg * 7, 34)], [(32 + sg * 9, 44), (32 + sg * 7, 50)])
    return ic.render()


# ------------------------------------------------------------------ boots
def boots(name, k=1.0):
    st = SETS[name]
    B = Box(k=k)
    ic = Icon()
    rp, tr = MAT[st['main']], MAT[st['trim']]
    for x0 in (5, 34):
        pts = [(x0, 12), (x0 + 17, 12), (x0 + 17, 38), (x0 + 23, 40), (x0 + 26, 45), (x0 + 26, 55), (x0, 55)]
        m = B.poly(pts)
        ic.add(m, rp, cap=3.8)
        pattern(ic, m, st, B, 'boot')
        if st['pat'] == 'ribs':
            for y in (24, 30, 36):
                ic.paint(B.rect(x0 + 2, y, x0 + 15, y + 1.2) & m, MAT['bone'][1])
        # cuff
        ic.add(B.rect(x0 - 1, 11, x0 + 18, 20) & (m | B.rect(x0 - 1, 11, x0 + 18, 20)), tr if st['trim'] != 'steel' else MAT['steel'], cap=2.2)
        ic.paint(B.rect(x0 + 2, 15, x0 + 15, 16), tr[1] if False else darker(tr[2], 0.3))
        # sole
        ic.add(B.rect(x0, 51, x0 + 26, 56) & m, MAT['darkwood'], cap=1.4, sep=False)
        gem(ic, B, x0 + 8.5, 28, 2.2, st['acc'] if name not in ('bone',) else None)
        if name == 'obsidian':
            crack(ic, B, m, [(x0 + 4, 24), (x0 + 8, 31), (x0 + 6, 37)])
        if name == 'frost':
            ic.add(B.poly([(x0 + 4, 12), (x0 + 8, 5), (x0 + 12, 12)]), MAT['frost'], cap=1.4)
    return ic.render()


PIECES = [helmet, chestplate, leggings, boots]

if __name__ == '__main__':
    import sys
    from tools__art_weapons import fit
    names = sys.argv[1:] or SET_ORDER
    arrs = []
    for n in names:
        for fn in PIECES:
            arrs.append(fit(lambda k=1.0, fn=fn, n=n: fn(n, k)))
    sheet(arrs, 8, 'proto5.png', scale=3)
