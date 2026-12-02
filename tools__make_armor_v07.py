#!/usr/bin/env python3
"""
BlockWorld v0.7: draws the 20 armor icons with tools__icons2.py and places them in atlas slots 200..219
(200 + material * 4 + piece;  materials: leather iron gold diamond scale;  pieces: helmet chest legs boots).
It also writes tools__newtex__200..219.png so that tools__apply_newtex.py keeps the same result later.
Usage:  python3 tools__make_armor_v07.py [BASE_ATLAS.png] [OUT_ATLAS.png]
Needs numpy, scipy and Pillow.
"""
import importlib.util
import os
import sys

import numpy as np
from PIL import Image

here = os.path.dirname(os.path.abspath(__file__))
spec = importlib.util.spec_from_file_location('icons2', os.path.join(here, 'tools__icons2.py'))
ic = importlib.util.module_from_spec(spec)
spec.loader.exec_module(ic)

default_atlas = os.path.join(here, 'app__src__main__assets__atlas.png')
base = sys.argv[1] if len(sys.argv) > 1 else default_atlas
out = sys.argv[2] if len(sys.argv) > 2 else default_atlas

img = np.asarray(Image.open(base).convert('RGBA')).copy()
assert img.shape == (1024, 1024, 4), 'atlas must be 1024 x 1024'

for mi, mat in enumerate(ic.ARMOR_RAMP):
    for piece in range(4):
        idx = 200 + mi * 4 + piece
        tile = ic.armor(mat, piece).tile()
        Image.fromarray(tile, 'RGBA').save(os.path.join(here, 'tools__newtex__%03d.png' % idx))
        ty, tx = divmod(idx, 16)
        img[ty * 64:(ty + 1) * 64, tx * 64:(tx + 1) * 64] = tile

Image.fromarray(img, 'RGBA').save(out, optimize=True)
print('wrote', out)
