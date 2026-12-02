#!/usr/bin/env python3
"""
Draws a side view (and a top view) of one creature model from Creatures.kt, at rest pose, so the
shape can be checked without building the Android app.
Usage:  python3 tools__preview_creature.py TREX out.png
Needs Pillow. It reads the @NAME blocks of MODELS in app__src__main__java__com__blockworld__game__Creatures.kt.
Syntax understood (same as the game):  kind cx cy cz sx sy sz TILE FRONT [amp phase [pvx pvy pvz]] [~front:back]
"""
import math, os, re, sys
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(HERE, 'app__src__main__java__com__blockworld__game__Creatures.kt')

COLOR = {  # rough colours per texture tile name, only for the preview
    'SKIN': (70, 120, 80), 'FACE': (120, 70, 60), 'TEETH': (235, 230, 215), 'CLAW': (60, 55, 50),
    'BELLY': (200, 170, 120), 'HORN': (210, 200, 170), 'FUR': (140, 110, 80), '-': None,
}

def load_models(name):
    text = open(SRC, encoding='utf-8').read()
    m = re.search(r'MODELS = """(.*?)"""', text, re.S)
    cur, out = None, []
    for raw in m.group(1).splitlines():
        line = raw.strip()
        if not line or line.startswith('#'):
            continue
        if line.startswith('@'):
            cur = line[1:].strip()
            continue
        if cur == name:
            out.append(line)
    return out

def parse(lines):
    parts = []
    for line in lines:
        t = line.split()
        taper = (1.0, 1.0)
        if t[-1].startswith('~'):
            f, b = t[-1][1:].split(':')
            taper = (float(f), float(b))
            t = t[:-1]
        kind = t[0]
        n = len(t)
        cx, cy, cz = float(t[1]), float(t[2]), float(t[3])
        hx, hy, hz = float(t[4]) / 2, float(t[5]) / 2, float(t[6]) / 2
        tile = t[7]
        front = tile if t[8] == '-' else t[8]
        amp = float(t[9]) if n >= 11 else 0.0
        if n >= 14:
            pv = (float(t[11]), float(t[12]), float(t[13]))
        else:
            pv = (cx, cy + (hy * 2) * 0.5 if kind == 'leg' else cy, cz)
        parts.append(dict(kind=kind, c=(cx, cy, cz), h=(hx, hy, hz), tile=tile, front=front,
                          amp=amp, pv=pv, taper=taper))
    return parts

def corners(p, rest=True):
    cx, cy, cz = p['c']; hx, hy, hz = p['h']
    sF, sB = p['taper']
    pts = []
    for k in range(8):
        lx = cx + (hx if k & 1 else -hx)
        ly = cy + (hy if k & 2 else -hy)
        lz = cz + (hz if k & 4 else -hz)
        t = (lz - (cz - hz)) / (2 * hz)
        f = sF + (sB - sF) * t
        lx = cx + (lx - cx) * f
        ly = cy + (ly - cy) * f
        pts.append((lx, ly, lz))
    return pts

FACES = [(0, 1, 3, 2), (4, 6, 7, 5), (0, 4, 5, 1), (2, 3, 7, 6), (0, 2, 6, 4), (1, 5, 7, 3)]
# face index in the game: 0 = -X? only used for shade here
SHADE = [0.80, 0.80, 0.62, 0.95, 0.70, 0.90]

def draw(parts, path, view):
    W, H, S = 900, 460, 72
    allz = [z for p in parts for (_, _, z) in corners(p)]
    zc = (max(allz) + min(allz)) / 2
    img = Image.new('RGB', (W, H), (150, 190, 230))
    d = ImageDraw.Draw(img)
    d.rectangle([0, H - 40, W, H], fill=(90, 150, 70))
    polys = []
    for p in parts:
        pts = corners(p)
        if view == 'side':   # screen x = -z (forward -Z points left), screen y = up
            proj = [(W / 2 - (z - zc) * S, H - 60 - y * S) for (x, y, z) in pts]
            depth = sum(x for x, _, _ in pts) / 8   # camera on +X side: larger x is closer
        else:                # top view: screen x = -z, screen y = x
            proj = [(W / 2 - (z - zc) * S, H / 2 - x * S) for (x, y, z) in pts]
            depth = sum(y for _, y, _ in pts) / 8
        col = COLOR_OF(p['tile'])
        for fi, f in enumerate(FACES):
            poly = [proj[i] for i in f]
            polys.append((depth + (0.01 * fi), poly, col, SHADE[fi]))
    polys.sort(key=lambda t: t[0])
    for _, poly, col, sh in polys:
        c = tuple(int(v * sh) for v in col)
        d.polygon(poly, fill=c, outline=(c[0] // 2, c[1] // 2, c[2] // 2))
    img.save(path)

def COLOR_OF(tile):
    for k, v in COLOR.items():
        if k != '-' and k in tile:
            return v
    return (120, 120, 120)

if __name__ == '__main__':
    name = sys.argv[1] if len(sys.argv) > 1 else 'TREX'
    out = sys.argv[2] if len(sys.argv) > 2 else name.lower() + '_preview.png'
    parts = parse(load_models(name))
    base = os.path.splitext(out)[0]
    draw(parts, base + '_side.png', 'side')
    draw(parts, base + '_top.png', 'top')
    print('parts', len(parts), 'written', base + '_side.png', base + '_top.png')
