#!/usr/bin/env python3
"""
Eye tiles for the 0.9.2 dinosaurs (64 x 64, drawn in code, 4 x supersampled):
  tools__newtex__152.png  TREX_EYE   (amber iris, vertical slit pupil, heavy lid)
  tools__newtex__153.png  RAPTOR_EYE (orange iris, round pupil, dark ring)
Usage:  python3 tools__eyes_v092.py      (writes the two tiles next to this file)
Needs numpy and Pillow.
"""
import os
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
S = 256           # supersampled size
N = 64


def hexrgb(h):
    h = h.lstrip('#')
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], dtype=float)


def mix(a, b, t):
    t = np.clip(t, 0, 1)[..., None]
    return a * (1 - t) + b * t


def base_grid():
    yy, xx = np.mgrid[0:S, 0:S].astype(float)
    return (xx + 0.5) / S, (yy + 0.5) / S   # 0..1


def eye(iris_out, iris_in, pupil_slit, lid, rng_seed):
    x, y = base_grid()
    cx, cy = 0.5, 0.5
    dx, dy = (x - cx) / 0.42, (y - cy) / 0.30          # an almond shape, wider than tall
    r = np.hypot(dx, dy)
    almond = np.clip((1.0 - r) * 40, 0, 1)             # 1 inside the almond
    rgb = np.zeros((S, S, 3))
    # white of the eye (sclera) with a faint warm shade near the lids
    sclera = hexrgb('#e9e2cf')
    shade = np.clip(1 - np.abs(dy) * 0.9, 0, 1)
    rgb[:] = mix(hexrgb('#b9ab8a'), sclera, shade)
    # iris
    ir = np.hypot((x - cx) / 0.205, (y - cy) / 0.205)   # circle, radius 0.205 of the tile
    iris_mask = np.clip((1.0 - ir) * 60, 0, 1)
    ang = np.arctan2(y - cy, x - cx)
    rays = 0.5 + 0.5 * np.cos(ang * 22 + rng_seed)
    iris_col = mix(hexrgb(iris_in), hexrgb(iris_out), np.clip(ir + 0.25 * rays - 0.1, 0, 1))
    rgb = mix(rgb, iris_col, iris_mask)
    # pupil
    if pupil_slit:
        pr = np.hypot((x - cx) / 0.035, (y - cy) / 0.19)
    else:
        pr = np.hypot((x - cx) / 0.10, (y - cy) / 0.10)
    pupil_mask = np.clip((1.0 - pr) * 60, 0, 1)
    rgb = mix(rgb, hexrgb('#0a0604'), pupil_mask)
    # specular highlight (upper left)
    hl = np.hypot((x - 0.42) / 0.045, (y - 0.40) / 0.045)
    rgb = mix(rgb, hexrgb('#ffffff'), np.clip((1.0 - hl) * 40, 0, 1) * 0.95)
    # heavy upper lid and dark rim, outside the almond is the skin
    lidm = np.clip((y - (0.5 - 0.23 * (1 - (x - 0.5) ** 2 * 4))) * 60, 0, 1)
    rgb = mix(rgb, hexrgb(lid), lidm * 0.85)
    rim = np.clip((almond - 0.0) * 0 + (np.abs(1 - r) < 0.05) * 1.0, 0, 1)
    rgb = mix(rgb, hexrgb('#1a1008'), rim * 0.8)
    skin = np.zeros((S, S, 3))
    skin[:] = hexrgb(lid)
    out = mix(skin, rgb, almond)
    out = np.clip(out, 0, 255).astype(np.uint8)
    img = Image.fromarray(out, 'RGB').resize((N, N), Image.LANCZOS).convert('RGBA')
    return img


if __name__ == '__main__':
    trex = eye('#c88a1a', '#f2c24a', True, '#3a2a14', 0.0)
    raptor = eye('#8a3a14', '#e06a2a', False, '#2a1a10', 1.3)
    trex.save(os.path.join(HERE, 'tools__newtex__152.png'))
    raptor.save(os.path.join(HERE, 'tools__newtex__153.png'))
    print('wrote 152 and 153')
