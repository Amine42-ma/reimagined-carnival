#!/usr/bin/env python3
"""
Draws the tiles added in v0.6 and writes them as tools__newtex__NNN.png (64 x 64, NNN = tile number):
  142..150  crafting table, furnace, chest (top / side / front)
  151       torch (cut-out, drawn as crossed quads)
  160..176  items: stick, coal, ingots, gems, meat, hide, bone, tooth, claw, apple, arrow, bow, special swords
  180..199  tools  (180 + tier * 4 + kind)   tier: wood stone iron gold diamond   kind: pickaxe axe shovel sword
  200..219  armor  (200 + tier * 4 + piece)  tier: leather iron gold diamond scale  piece: helmet chest legs boots
  220..239  spears, hammers, battle axes (5 tiers each), crossbow, shield, golden apple, feather, scale
  240..244  iron / gold / diamond / coal blocks, lantern
Usage:  python3 tools__make_items.py ATLAS.png      (ATLAS is only read, for the planks / cobble textures)
Then:   python3 tools__apply_newtex.py ATLAS.png NEW_ATLAS.png
"""
import math, os, sys
import numpy as np
from PIL import Image

here = os.path.dirname(os.path.abspath(__file__))
atlas_path = sys.argv[1] if len(sys.argv) > 1 else os.path.join(here, 'app__src__main__assets__atlas.png')
atlas = np.asarray(Image.open(atlas_path).convert('RGBA'))


def base_tile(idx):
    ty, tx = divmod(idx, 16)
    return atlas[ty * 64:(ty + 1) * 64, tx * 64:(tx + 1) * 64].copy()


def save(idx, arr):
    Image.fromarray(arr.astype(np.uint8), 'RGBA').save(os.path.join(here, 'tools__newtex__%03d.png' % idx))


# ------------------------------------------------------------------ 16 x 16 sprites
class Sprite:
    def __init__(self):
        self.px = {}

    def put(self, x, y, c):
        if 0 <= x < 16 and 0 <= y < 16:
            self.px[(x, y)] = c

    def has(self, x, y):
        return (x, y) in self.px

    def outline(self, col=(24, 20, 28)):
        add = {}
        for (x, y) in self.px:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                p = (x + dx, y + dy)
                if p not in self.px and 0 <= p[0] < 16 and 0 <= p[1] < 16:
                    add[p] = col
        self.px.update(add)

    def shade(self, light, dark, only=None):
        """Lightens pixels whose upper-left neighbour is empty, darkens those whose lower-right neighbour is empty."""
        out = {}
        for (x, y), c in self.px.items():
            if only is not None and c not in only:
                continue
            up = (x, y - 1) not in self.px or (x - 1, y) not in self.px
            dn = (x, y + 1) not in self.px or (x + 1, y) not in self.px
            if up and not dn:
                out[(x, y)] = light
            elif dn and not up:
                out[(x, y)] = dark
        self.px.update(out)

    def to_tile(self):
        img = np.zeros((64, 64, 4), np.uint8)
        for (x, y), c in self.px.items():
            r, g, b = c[0], c[1], c[2]
            img[y * 4:(y + 1) * 4, x * 4:(x + 1) * 4] = (r, g, b, 255)
        return img


TIERS = {
    'wood': ((150, 108, 58), (190, 144, 84), (98, 66, 32)),
    'stone': ((138, 138, 144), (182, 182, 188), (90, 90, 98)),
    'iron': ((206, 206, 212), (244, 244, 250), (146, 146, 158)),
    'gold': ((246, 206, 52), (255, 242, 128), (196, 142, 18)),
    'diamond': ((78, 224, 214), (166, 252, 246), (28, 150, 166)),
}
TIER_ORDER = ['wood', 'stone', 'iron', 'gold', 'diamond']
HANDLE = ((120, 84, 42), (156, 112, 60), (80, 54, 26))


def handle_line(sp, x0, x1):
    for x in range(x0, x1 + 1):
        sp.put(x, 15 - x, HANDLE[0])
        sp.put(x, 16 - x, HANDLE[2]) if x > x0 else None
    for x in range(x0, x1 + 1):
        if (x + 1, 15 - x) in sp.px and sp.px[(x + 1, 15 - x)] == HANDLE[0]:
            pass


def tool(tier, kind):
    base, light, dark = TIERS[TIER_ORDER[tier]] if isinstance(tier, int) else TIERS[tier]
    sp = Sprite()
    # handle: x + y = 15 (diagonal from lower-left to upper-right)
    if kind == 3:
        hx0, hx1 = 1, 4
    else:
        hx0, hx1 = 1, 10
    for x in range(hx0, hx1 + 1):
        sp.put(x, 15 - x, HANDLE[0])
        sp.put(x + 1, 15 - x, HANDLE[1])
    head = {}
    if kind == 0:  # pickaxe: arc around centre (6, 9)
        cx, cy = 5.5, 9.5
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - cx, y - cy)
                a = math.degrees(math.atan2(cy - y, x - cx))
                if 4.6 <= d <= 6.7 and -25 <= a <= 112:
                    head[(x, y)] = base
    elif kind == 1:  # axe: blade on the upper-left side
        for y in range(16):
            for x in range(16):
                s = x - y          # along the handle
                w = x + y - 15     # across the handle
                if -7 <= w <= -1 and 0 <= s <= 7:
                    spread = 2.2 + (-w - 1) * 0.55
                    if abs(s - 3.5) <= spread and (-w) >= 1:
                        head[(x, y)] = base
    elif kind == 2:  # shovel: rounded blade at the end of the handle
        for y in range(16):
            for x in range(16):
                s = x - y
                w = x + y - 15
                if 3 <= s <= 9 and abs(w) <= 2:
                    if abs(w) == 2 and (s == 3 or s == 9):
                        continue
                    head[(x, y)] = base
    elif kind == 3:  # sword: blade along x + y = 15 / 14, guard, handle
        for x in range(5, 16):
            for y in (15 - x, 14 - x):
                if 0 <= y < 16:
                    head[(x, y)] = base
        for k in range(-2, 4):  # cross guard across the diagonal
            head[(4 + k, 11 + k)] = HANDLE[2] if k in (-2, 3) else (110, 80, 50)
            head[(3 + k, 11 + k)] = HANDLE[0]
        for x in range(1, 4):
            sp.put(x, 15 - x, HANDLE[0])
    for p, c in head.items():
        sp.put(p[0], p[1], c)
    sp.shade(light, dark, only=[base])
    # a lighter stripe on blades / heads
    if kind == 3:
        for x in range(6, 15):
            if (x, 14 - x) in sp.px:
                sp.px[(x, 14 - x)] = dark if x < 14 else dark
            if (x, 15 - x) in sp.px:
                sp.px[(x, 15 - x)] = light
        sp.put(15, 0, light)
    sp.outline()
    return sp


def blob(sp, cx, cy, rx, ry, col, light=None, dark=None):
    for y in range(16):
        for x in range(16):
            if ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1.0:
                sp.put(x, y, col)
    if light:
        sp.shade(light, dark, only=[col])


def item_stick():
    sp = Sprite()
    for x in range(2, 14):
        sp.put(x, 15 - x, HANDLE[0])
        sp.put(x + 1, 15 - x, HANDLE[1])
    sp.outline()
    return sp


def item_coal():
    sp = Sprite()
    blob(sp, 7.5, 8.5, 5.2, 4.6, (44, 44, 50), (96, 96, 108), (20, 20, 24))
    sp.put(5, 6, (130, 130, 144))
    sp.put(9, 10, (70, 70, 80))
    sp.outline()
    return sp


def item_ingot(c):
    base, light, dark = c
    sp = Sprite()
    for y in range(5, 12):
        for x in range(2, 14):
            if x - (11 - y) // 2 >= 2 and x - (11 - y) // 2 <= 11 + 1:
                sp.put(x, y, base)
    for x in range(3, 14):
        sp.put(x, 5, light)
    sp.shade(light, dark, only=[base])
    sp.outline()
    return sp


def item_gem(c):
    base, light, dark = c
    sp = Sprite()
    pts = [(8, 2), (13, 7), (8, 14), (3, 7)]
    for y in range(16):
        for x in range(16):
            if abs(x - 8) / 5.0 + abs(y - 8) / 6.0 <= 1.0:
                sp.put(x, y, base)
    for y in range(3, 8):
        for x in range(16):
            if (x, y) in sp.px and x < 8:
                sp.px[(x, y)] = light
    for y in range(8, 14):
        for x in range(16):
            if (x, y) in sp.px and x >= 8:
                sp.px[(x, y)] = dark
    sp.put(6, 5, (255, 255, 255))
    sp.outline()
    return sp


def item_meat(raw):
    sp = Sprite()
    if raw:
        col, light, dark = (214, 84, 92), (240, 130, 136), (150, 44, 54)
    else:
        col, light, dark = (150, 84, 44), (190, 124, 70), (96, 50, 26)
    blob(sp, 8.5, 8, 5.4, 4.4, col, light, dark)
    for (x, y) in ((6, 6), (7, 7), (9, 9), (10, 8)):
        sp.put(x, y, light if raw else (206, 150, 96))
    # bone sticking out
    sp.put(3, 12, (236, 230, 214))
    sp.put(2, 13, (236, 230, 214))
    sp.put(2, 12, (200, 194, 178))
    sp.put(3, 13, (200, 194, 178))
    for x in range(4, 6):
        sp.put(x, 11, (236, 230, 214))
    sp.outline()
    return sp


def item_hide():
    sp = Sprite()
    col, light, dark = (150, 98, 54), (190, 134, 80), (100, 62, 32)
    for y in range(3, 13):
        for x in range(2, 14):
            inset = 1 if (y in (3, 12)) else 0
            if x < 2 + inset or x > 13 - inset:
                continue
            sp.put(x, y, col)
    for p in ((3, 5), (11, 4), (12, 9), (4, 11), (10, 11)):
        sp.put(p[0], p[1], light)
    sp.put(2, 6, None) if False else None
    sp.shade(light, dark, only=[col])
    for y in (7, 8):
        sp.put(7, y, dark)
        sp.put(8, y, dark)
    sp.outline()
    return sp


def item_bone():
    sp = Sprite()
    w, ws = (240, 236, 220), (190, 184, 164)
    for x in range(4, 12):
        sp.put(x, 15 - x + 0, w)
        sp.put(x + 1, 15 - x, ws)
    for (x, y) in ((3, 12), (2, 12), (3, 13), (2, 11), (4, 13), (12, 3), (13, 3), (12, 2), (13, 4), (11, 2)):
        sp.put(x, y, w)
    sp.outline()
    return sp


def item_tooth():
    sp = Sprite()
    w, ws = (244, 240, 226), (196, 188, 166)
    for y in range(2, 14):
        half = max(0, 3.4 - (y - 2) * 0.28)
        for x in range(16):
            if abs(x - (8 + (y - 2) * 0.18)) <= half:
                sp.put(x, y, w)
    sp.shade(w, ws, only=[w])
    sp.outline()
    return sp


def item_claw():
    sp = Sprite()
    c, cl, cd = (70, 62, 58), (128, 118, 110), (34, 30, 28)
    for t in range(0, 15):
        a = t / 14.0 * 1.9
        x = 3 + 9 * math.sin(a)
        y = 13 - 11 * (1 - math.cos(a)) * 1.1 - t * 0.0
        w = max(0.4, 2.2 * (1 - t / 15.0))
        for yy in range(16):
            for xx in range(16):
                if math.hypot(xx - x, yy - y) <= w:
                    sp.put(xx, yy, c)
    sp.shade(cl, cd, only=[c])
    sp.outline()
    return sp


def item_apple():
    sp = Sprite()
    blob(sp, 8, 9.5, 5.2, 4.8, (206, 40, 44), (248, 112, 100), (132, 18, 28))
    sp.put(8, 5, (150, 24, 30))
    sp.put(8, 4, (90, 58, 30))
    sp.put(8, 3, (90, 58, 30))
    for (x, y) in ((9, 3), (10, 3), (10, 2), (11, 2)):
        sp.put(x, y, (70, 160, 56))
    sp.put(6, 7, (255, 220, 210))
    sp.outline()
    return sp


def item_arrow():
    sp = Sprite()
    for x in range(2, 13):
        sp.put(x, 15 - x, HANDLE[0])
    for (x, y) in ((13, 2), (12, 2), (13, 3), (14, 1), (11, 1), (14, 4)):
        sp.put(x, y, (170, 172, 180))
    sp.put(13, 2, (230, 232, 240))
    for (x, y) in ((2, 13), (3, 14), (1, 12), (3, 12), (2, 14), (4, 13), (1, 14)):
        sp.put(x, y, (232, 232, 236))
    sp.outline()
    return sp


def item_bow():
    sp = Sprite()
    cx, cy = 3.0, 12.5
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            a = math.degrees(math.atan2(cy - y, x - cx))
            if 8.2 <= d <= 9.8 and 5 <= a <= 85:
                sp.put(x, y, HANDLE[0] if d < 9.1 else HANDLE[1])
    for t in range(0, 13):
        x = 3 + t
        y = 12 - t * 1.0
    # string
    ex1 = (3 + 9.0 * math.cos(math.radians(85)), 12.5 - 9.0 * math.sin(math.radians(85)))
    ex2 = (3 + 9.0 * math.cos(math.radians(5)), 12.5 - 9.0 * math.sin(math.radians(5)))
    for i in range(0, 21):
        t = i / 20.0
        x = int(round(ex1[0] + (ex2[0] - ex1[0]) * t))
        y = int(round(ex1[1] + (ex2[1] - ex1[1]) * t))
        if (x, y) not in sp.px:
            sp.put(x, y, (226, 226, 226))
    sp.outline()
    return sp


def item_tooth_sword():
    sp = tool('wood', 3)
    sp.px = {}
    base, light, dark = (244, 240, 226), (255, 255, 250), (190, 182, 160)
    for x in range(1, 4):
        sp.put(x, 15 - x, HANDLE[0])
    for k in range(-2, 4):
        sp.put(4 + k, 11 + k, (110, 80, 50))
        sp.put(3 + k, 11 + k, HANDLE[0])
    for x in range(5, 16):
        sp.put(x, 15 - x, light)
        sp.put(x, 14 - x, base)
        if x % 3 == 0:
            sp.put(x - 1, 16 - x, dark)
            sp.put(x - 2, 16 - x, dark)
    sp.outline()
    return sp


def item_claw_dagger():
    sp = Sprite()
    for x in range(1, 5):
        sp.put(x, 15 - x, HANDLE[0])
    for k in range(-2, 3):
        sp.put(5 + k, 10 + k, (110, 80, 50))
    c, cl, cd = (64, 58, 56), (128, 120, 114), (30, 28, 26)
    for t in range(0, 11):
        x = 6 + t
        y = 9 - t - (t * t) * 0.03
        w = max(0.5, 1.8 * (1 - t / 11.0))
        for yy in range(16):
            for xx in range(16):
                if math.hypot(xx - x, yy - y) <= w:
                    sp.put(xx, yy, c)
    sp.shade(cl, cd, only=[c])
    sp.outline()
    return sp


# ------------------------------------------------------------------ armor
ARMOR_COL = {
    'leather': ((150, 98, 54), (196, 140, 86), (96, 58, 28)),
    'iron': TIERS['iron'],
    'gold': TIERS['gold'],
    'diamond': TIERS['diamond'],
    'scale': ((64, 168, 128), (132, 226, 180), (28, 100, 80)),
}
ARMOR_ORDER = ['leather', 'iron', 'gold', 'diamond', 'scale']


def armor(mat, piece):
    base, light, dark = ARMOR_COL[mat]
    sp = Sprite()
    if piece == 0:  # helmet
        for y in range(3, 12):
            for x in range(2, 14):
                top = y - 3
                if top < 3 and (x < 2 + (3 - top) or x > 13 - (3 - top)):
                    continue
                if y >= 9 and 5 <= x <= 10:
                    continue
                sp.put(x, y, base)
    elif piece == 1:  # chestplate
        for y in range(2, 15):
            for x in range(1, 15):
                if y < 6:
                    if not (x <= 4 or x >= 11):
                        if y < 3 and 6 <= x <= 9:
                            continue
                        if y >= 3 and 6 <= x <= 9 and y < 5:
                            continue
                    sp.put(x, y, base)
                elif 3 <= x <= 12 and y < 15:
                    sp.put(x, y, base)
        for y in range(6, 8):
            for x in range(1, 3):
                sp.put(x, y, base)
                sp.put(x + 12, y, base)
    elif piece == 2:  # leggings
        for y in range(2, 15):
            for x in range(3, 13):
                if y < 6:
                    sp.put(x, y, base)
                elif x < 7 or x > 8:
                    sp.put(x, y, base)
    else:  # boots
        for y in range(7, 14):
            for x in range(1, 15):
                if x < 7 or x > 8:
                    if y < 11 and (x < 3 or (7 < x < 10) or x > 12):
                        continue
                    sp.put(x, y, base)
    sp.shade(light, dark, only=[base])
    if mat == 'leather':
        for p in list(sp.px.keys()):
            if (p[0] + p[1]) % 5 == 0 and sp.px[p] == base:
                sp.px[p] = (170, 112, 64)
    sp.outline()
    return sp


# ------------------------------------------------------------------ block tiles
def planks():
    return base_tile(8)


def darken(t, k):
    o = t.copy()
    o[:, :, :3] = np.clip(o[:, :, :3].astype(float) * k, 0, 255)
    return o


def rect(t, x0, y0, x1, y1, col):
    t[y0:y1, x0:x1, 0] = col[0]
    t[y0:y1, x0:x1, 1] = col[1]
    t[y0:y1, x0:x1, 2] = col[2]
    t[y0:y1, x0:x1, 3] = 255


def frame(t, x0, y0, x1, y1, col, w=2):
    rect(t, x0, y0, x1, y0 + w, col)
    rect(t, x0, y1 - w, x1, y1, col)
    rect(t, x0, y0, x0 + w, y1, col)
    rect(t, x1 - w, y0, x1, y1, col)


def table_top():
    t = planks()
    t = darken(t, 0.82)
    frame(t, 0, 0, 64, 64, (92, 62, 30), 3)
    for i in (21, 42):
        rect(t, i, 3, i + 2, 61, (88, 58, 28))
        rect(t, 3, i, 61, i + 2, (88, 58, 28))
    for gx in range(3):
        for gy in range(3):
            rect(t, 5 + gx * 19, 5 + gy * 19, 19 + gx * 19, 19 + gy * 19, (178, 138, 82))
    return t


def table_side():
    t = planks()
    rect(t, 0, 0, 64, 16, (96, 64, 30))
    rect(t, 0, 14, 64, 17, (60, 40, 18))
    frame(t, 0, 0, 64, 64, (92, 62, 30), 2)
    # a saw and a hammer hanging on the front
    rect(t, 10, 24, 30, 30, (190, 190, 200))
    rect(t, 10, 30, 30, 33, (130, 130, 140))
    rect(t, 6, 24, 10, 36, (110, 74, 36))
    rect(t, 40, 22, 54, 32, (120, 120, 130))
    rect(t, 45, 32, 49, 54, (124, 86, 44))
    return t


def table_front():
    t = table_side()
    rect(t, 8, 42, 24, 56, (70, 46, 22))
    rect(t, 10, 44, 22, 54, (150, 112, 62))
    rect(t, 34, 40, 56, 50, (180, 70, 50))
    rect(t, 34, 50, 56, 53, (120, 40, 30))
    return t


def furnace_top():
    t = darken(base_tile(10), 0.78)
    frame(t, 6, 6, 58, 58, (60, 60, 66), 4)
    rect(t, 14, 14, 50, 50, (30, 30, 34))
    return t


def furnace_side():
    return darken(base_tile(10), 0.92)


def furnace_front():
    t = darken(base_tile(10), 0.92)
    rect(t, 12, 8, 52, 20, (44, 44, 50))
    rect(t, 14, 10, 50, 18, (24, 24, 28))
    rect(t, 12, 28, 52, 56, (50, 50, 56))
    rect(t, 16, 32, 48, 54, (18, 14, 12))
    rect(t, 20, 42, 44, 54, (214, 92, 24))
    rect(t, 26, 46, 38, 54, (250, 196, 60))
    rect(t, 30, 48, 34, 54, (255, 244, 170))
    return t


def chest_top():
    t = darken(planks(), 0.74)
    frame(t, 0, 0, 64, 64, (56, 36, 16), 3)
    rect(t, 3, 20, 61, 23, (66, 42, 20))
    return t


def chest_side():
    t = darken(planks(), 0.74)
    frame(t, 0, 0, 64, 64, (56, 36, 16), 3)
    rect(t, 3, 24, 61, 28, (50, 32, 14))
    return t


def chest_front():
    t = chest_side()
    rect(t, 26, 22, 38, 38, (150, 150, 160))
    rect(t, 28, 24, 36, 36, (210, 210, 220))
    rect(t, 30, 28, 34, 34, (60, 60, 70))
    rect(t, 3, 24, 61, 27, (50, 32, 14))
    return t


def torch():
    t = np.zeros((64, 64, 4), np.uint8)
    rect(t, 28, 26, 36, 62, (116, 80, 38))
    rect(t, 28, 26, 31, 62, (150, 108, 56))
    rect(t, 33, 26, 36, 62, (84, 56, 24))
    rect(t, 26, 12, 38, 28, (250, 150, 30))
    rect(t, 28, 6, 36, 24, (255, 206, 70))
    rect(t, 30, 10, 34, 20, (255, 246, 190))
    rect(t, 30, 2, 34, 8, (255, 160, 40))
    return t



def spear(tier):
    base, light, dark = TIERS[TIER_ORDER[tier]]
    sp = Sprite()
    for x in range(1, 13):
        sp.put(x, 15 - x, HANDLE[0])
        sp.put(x + 1, 15 - x, HANDLE[1])
    for (x, y) in ((12, 3), (13, 2), (14, 1), (13, 3), (12, 2), (14, 2), (13, 1), (15, 0), (14, 0), (11, 2), (13, 4)):
        sp.put(x, y, base)
    sp.put(14, 1, light)
    sp.put(13, 2, light)
    sp.put(15, 0, light)
    sp.put(13, 4, dark)
    sp.put(12, 3, dark)
    sp.outline()
    return sp


def hammer(tier):
    base, light, dark = TIERS[TIER_ORDER[tier]]
    sp = Sprite()
    for x in range(1, 11):
        sp.put(x, 15 - x, HANDLE[0])
        sp.put(x + 1, 15 - x, HANDLE[1])
    for y in range(16):
        for x in range(16):
            s_ = x - y
            w = x + y - 15
            if 2 <= s_ <= 9 and -5 <= w <= 4:
                sp.put(x, y, base)
    sp.shade(light, dark, only=[base])
    sp.outline()
    return sp


def battle_axe(tier):
    base, light, dark = TIERS[TIER_ORDER[tier]]
    sp = Sprite()
    for x in range(1, 12):
        sp.put(x, 15 - x, HANDLE[0])
        sp.put(x + 1, 15 - x, HANDLE[1])
    for y in range(16):
        for x in range(16):
            s_ = x - y
            w = x + y - 15
            if 0 <= s_ <= 7 and 1 <= abs(w) <= 7:
                spread = 1.8 + (abs(w) - 1) * 0.55
                if abs(s_ - 3.5) <= spread:
                    sp.put(x, y, base)
    sp.shade(light, dark, only=[base])
    sp.outline()
    return sp


def crossbow():
    sp = Sprite()
    for x in range(2, 13):
        sp.put(x, 15 - x, HANDLE[0])
        sp.put(x + 1, 15 - x, HANDLE[1])
    for y in range(16):
        for x in range(16):
            s_ = x - y
            w = x + y - 15
            if 3 <= s_ <= 5 and abs(w) <= 6:
                sp.put(x, y, (90, 90, 100))
    for i in range(-6, 7):
        x = int(round(4.0 + i * 0.5))
        y = int(round(11.0 + i * 0.5))
        for (cx, cy) in ((4 + i // 2, 11 - (i + 1) // 2),):
            pass
    for k in range(-6, 7):
        sp.put(8 + k // 2 + (1 if k > 0 else 0), 7 + (k + 1) // 2 * 0 + k // 2 * 1, (226, 226, 226)) if False else None
    sp.put(9, 5, (80, 160, 90))
    sp.put(10, 4, (180, 180, 190))
    sp.outline()
    return sp


def shield():
    sp = Sprite()
    for y in range(1, 15):
        half = 6 if y < 9 else max(0, 6 - (y - 8))
        for x in range(8 - half, 8 + half):
            sp.put(x, y, (150, 108, 58))
    for (x, y) in list(sp.px.keys()):
        edge = (x, y - 1) not in sp.px or (x - 1, y) not in sp.px or (x + 1, y) not in sp.px or (x, y + 1) not in sp.px
        if edge:
            sp.px[(x, y)] = (186, 186, 196)
    for y in range(4, 11):
        sp.put(7, y, (186, 186, 196))
        sp.put(8, y, (150, 150, 162))
    for x in range(4, 12):
        sp.put(x, 6, (186, 186, 196))
    sp.put(7, 6, (230, 200, 60))
    sp.put(8, 6, (200, 160, 30))
    sp.outline()
    return sp


def gold_apple():
    sp = item_apple()
    sp.px = {}
    blob(sp, 8, 9.5, 5.2, 4.8, (246, 206, 52), (255, 244, 150), (196, 142, 18))
    sp.put(8, 5, (180, 120, 10))
    sp.put(8, 4, (90, 58, 30))
    sp.put(8, 3, (90, 58, 30))
    for (x, y) in ((9, 3), (10, 3), (10, 2), (11, 2)):
        sp.put(x, y, (70, 160, 56))
    sp.put(6, 7, (255, 255, 235))
    sp.outline()
    return sp


def feather():
    sp = Sprite()
    for t in range(0, 14):
        x = 2 + t
        y = 13 - t
        sp.put(x, y, (226, 226, 232))
        sp.put(x + 1, y, (236, 236, 240))
        if 2 < t < 12:
            sp.put(x - 1, y, (196, 196, 206))
            sp.put(x + 2, y, (236, 236, 240))
            sp.put(x + 1, y - 1, (210, 210, 220))
    for t in range(0, 4):
        sp.put(1 + t, 14 - t, (130, 100, 70))
    sp.outline()
    return sp


def dino_scale():
    sp = Sprite()
    base, light, dark = ARMOR_COL['scale']
    for y in range(16):
        for x in range(16):
            if abs(x - 7.5) / 5.5 + abs(y - 8.0) / 6.5 <= 1.0 and not (y > 11 and abs(x - 7.5) < (y - 11) * 0.8 + 0.5) or (y == 12 and abs(x - 7.5) < 2):
                sp.put(x, y, base)
    for y in range(3, 12):
        sp.put(7, y, dark)
        sp.put(8, y, dark)
    for k in range(1, 5):
        sp.put(7 - k, 6 + k // 2, dark)
        sp.put(8 + k, 6 + k // 2, dark)
    sp.shade(light, dark, only=[base])
    sp.outline()
    return sp


def metal_block(col, light, dark):
    t = np.zeros((64, 64, 4), np.uint8)
    t[:, :, :3] = col
    t[:, :, 3] = 255
    rng = np.random.RandomState(int(col[0]) * 7 + int(col[1]))
    noise = rng.randint(-10, 11, (64, 64, 1))
    t[:, :, :3] = np.clip(t[:, :, :3].astype(int) + noise, 0, 255)
    frame(t, 0, 0, 64, 64, dark, 3)
    frame(t, 3, 3, 61, 61, light, 2)
    for i in (21, 42):
        rect(t, i, 5, i + 2, 59, dark)
        rect(t, 5, i, 59, i + 2, dark)
    for gx in range(3):
        for gy in range(3):
            rect(t, 7 + gx * 21, 7 + gy * 21, 11 + gx * 21, 11 + gy * 21, light)
    return t


def coal_block():
    t = np.zeros((64, 64, 4), np.uint8)
    rng = np.random.RandomState(5)
    base = rng.randint(24, 52, (64, 64, 1))
    t[:, :, :3] = base
    t[:, :, 3] = 255
    for _ in range(26):
        x, y = rng.randint(2, 60), rng.randint(2, 60)
        rect(t, x, y, x + 4, y + 3, (88, 88, 98))
    frame(t, 0, 0, 64, 64, (14, 14, 18), 3)
    return t


def lantern():
    t = np.zeros((64, 64, 4), np.uint8)
    t[:, :, 3] = 255
    t[:, :, :3] = (46, 40, 36)
    frame(t, 0, 0, 64, 64, (24, 20, 20), 4)
    rect(t, 10, 10, 54, 54, (255, 214, 96))
    rect(t, 16, 16, 48, 48, (255, 240, 170))
    rect(t, 24, 24, 40, 40, (255, 252, 226))
    rect(t, 30, 8, 34, 56, (46, 40, 36))
    rect(t, 8, 30, 56, 34, (46, 40, 36))
    return t


# ------------------------------------------------------------------ write everything
save(142, table_top())
save(143, table_side())
save(144, table_front())
save(145, furnace_top())
save(146, furnace_side())
save(147, furnace_front())
save(148, chest_top())
save(149, chest_side())
save(150, chest_front())
save(151, torch())

items = {
    160: item_stick(),
    161: item_coal(),
    162: item_ingot(TIERS['iron']),
    163: item_ingot(TIERS['gold']),
    164: item_gem(TIERS['diamond']),
    165: item_gem(((60, 214, 100), (140, 244, 160), (20, 130, 56))),
    166: item_meat(True),
    167: item_meat(False),
    168: item_hide(),
    169: item_bone(),
    170: item_tooth(),
    171: item_claw(),
    172: item_apple(),
    173: item_arrow(),
    174: item_bow(),
    175: item_tooth_sword(),
    176: item_claw_dagger(),
}
for k, sp in items.items():
    save(k, sp.to_tile())

for ti, t in enumerate(TIER_ORDER):
    for kind in range(4):
        save(180 + ti * 4 + kind, tool(t, kind).to_tile())
for mi, m in enumerate(ARMOR_ORDER):
    for piece in range(4):
        save(200 + mi * 4 + piece, armor(m, piece).to_tile())
for ti in range(5):
    save(220 + ti, spear(ti).to_tile())
    save(225 + ti, hammer(ti).to_tile())
    save(230 + ti, battle_axe(ti).to_tile())
save(235, crossbow().to_tile())
save(236, shield().to_tile())
save(237, gold_apple().to_tile())
save(238, feather().to_tile())
save(239, dino_scale().to_tile())
save(240, metal_block((206, 206, 212), (240, 240, 246), (120, 120, 132)))
save(241, metal_block((246, 206, 52), (255, 244, 150), (170, 120, 10)))
save(242, metal_block((78, 224, 214), (170, 252, 246), (24, 120, 136)))
save(243, coal_block())
save(244, lantern())
print('items written')
