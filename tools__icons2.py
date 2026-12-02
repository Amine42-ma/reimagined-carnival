#!/usr/bin/env python3
"""
BlockWorld v0.7 icon toolkit.  Every icon is drawn on a 32 x 32 grid (4x the detail of the old 16 x 16 sprites)
and written as a 64 x 64 tile (each pixel doubled).  Shapes are rasterised as masks, shaded with a
light from the upper left (bevel look), then given a dark outline.
"""
import math
import numpy as np
from PIL import Image, ImageDraw
from scipy.ndimage import gaussian_filter, binary_dilation

S = 32
SS = 8  # supersampling for shape masks
OUTLINE = (22, 18, 28)

RAMPS = {
    'wood': [(60, 38, 18), (104, 70, 34), (150, 106, 56), (190, 144, 86), (222, 180, 120)],
    'stone': [(50, 52, 60), (88, 90, 100), (136, 138, 148), (176, 178, 188), (214, 216, 224)],
    'iron': [(52, 58, 76), (96, 106, 126), (150, 160, 178), (200, 210, 224), (244, 248, 254)],
    'gold': [(120, 70, 8), (184, 124, 14), (240, 190, 40), (255, 226, 98), (255, 250, 196)],
    'diamond': [(12, 84, 110), (30, 150, 172), (64, 214, 208), (142, 244, 238), (228, 255, 252)],
    'leather': [(54, 30, 16), (96, 58, 28), (140, 90, 48), (184, 126, 72), (218, 164, 104)],
    'scale': [(16, 68, 52), (34, 114, 84), (66, 170, 122), (122, 216, 162), (192, 246, 210)],
    'grip': [(40, 24, 14), (70, 42, 22), (104, 64, 34), (140, 92, 50), (176, 124, 72)],
    'bone': [(120, 108, 88), (178, 166, 142), (226, 218, 196), (246, 242, 228), (255, 255, 250)],
    'ruby': [(90, 8, 24), (160, 18, 40), (224, 40, 60), (255, 110, 120), (255, 200, 200)],
    'sapphire': [(14, 30, 120), (30, 70, 200), (70, 120, 255), (150, 190, 255), (230, 240, 255)],
    'amber': [(120, 50, 4), (190, 90, 10), (244, 150, 30), (255, 208, 90), (255, 240, 180)],
    'emerald': [(8, 80, 36), (16, 140, 64), (50, 206, 100), (130, 244, 160), (220, 255, 230)],
    'obsidian': [(10, 6, 20), (30, 18, 54), (58, 36, 100), (110, 70, 170), (190, 150, 240)],
    'flame': [(130, 20, 6), (210, 60, 10), (255, 130, 20), (255, 200, 60), (255, 246, 170)],
    'brass': [(100, 66, 14), (160, 110, 24), (212, 164, 52), (244, 206, 100), (255, 238, 170)],
    'steel_dark': [(24, 26, 36), (46, 50, 66), (78, 84, 104), (118, 126, 148), (170, 180, 200)],
    'cloth': [(100, 14, 20), (160, 24, 34), (206, 44, 52), (240, 90, 90), (255, 150, 140)],
}

TIER_RAMP = ['wood', 'stone', 'iron', 'gold', 'diamond']
ARMOR_RAMP = ['leather', 'iron', 'gold', 'diamond', 'scale']


def poly_mask(points):
    im = Image.new('L', (S * SS, S * SS), 0)
    d = ImageDraw.Draw(im)
    d.polygon([(x * SS, y * SS) for x, y in points], fill=255)
    return _down(im)


def ellipse_mask(cx, cy, rx, ry):
    im = Image.new('L', (S * SS, S * SS), 0)
    d = ImageDraw.Draw(im)
    d.ellipse([(cx - rx) * SS, (cy - ry) * SS, (cx + rx) * SS, (cy + ry) * SS], fill=255)
    return _down(im)


def rect_mask(x0, y0, x1, y1):
    im = Image.new('L', (S * SS, S * SS), 0)
    d = ImageDraw.Draw(im)
    d.rectangle([x0 * SS, y0 * SS, x1 * SS - 1, y1 * SS - 1], fill=255)
    return _down(im)


def line_mask(p0, p1, w):
    im = Image.new('L', (S * SS, S * SS), 0)
    d = ImageDraw.Draw(im)
    d.line([p0[0] * SS, p0[1] * SS, p1[0] * SS, p1[1] * SS], fill=255, width=max(1, int(w * SS)))
    return _down(im)


def _down(im):
    a = np.asarray(im, dtype=float).reshape(S, SS, S, SS).mean(axis=(1, 3))
    return a >= 127.5


class Spr:
    def __init__(self):
        self.c = np.zeros((S, S, 3), np.uint8)
        self.a = np.zeros((S, S), bool)

    def put(self, x, y, col):
        x, y = int(x), int(y)
        if 0 <= x < S and 0 <= y < S:
            self.c[y, x] = col
            self.a[y, x] = True

    def fill(self, mask, col):
        self.c[mask] = col
        self.a |= mask

    def shade(self, mask, ramp, sigma=1.15, gain=2.6, base=2, light=(-0.7, -0.7), clip_to=None):
        """Bevel shading: edges facing the light get lighter tones, edges facing away darker ones."""
        if clip_to is not None:
            mask = mask & clip_to
        h = gaussian_filter(mask.astype(float), sigma)
        gy, gx = np.gradient(h)
        l = -(gx * light[0] + gy * light[1])
        m = np.abs(l[mask]).max() if mask.any() else 1.0
        l = l / (m if m > 1e-6 else 1.0)
        idx = np.clip(np.rint(base + l * gain), 0, 4).astype(int)
        r = np.array(ramp, np.uint8)
        out = r[idx]
        self.c[mask] = out[mask]
        self.a |= mask

    def line_px(self, p0, p1, col):
        n = int(max(abs(p1[0] - p0[0]), abs(p1[1] - p0[1])) * 2) + 1
        for i in range(n + 1):
            t = i / n
            self.put(round(p0[0] + (p1[0] - p0[0]) * t - 0.01), round(p0[1] + (p1[1] - p0[1]) * t - 0.01), col)

    def outline(self, col=OUTLINE):
        grown = binary_dilation(self.a, structure=np.array([[0, 1, 0], [1, 1, 1], [0, 1, 0]], bool))
        edge = grown & ~self.a
        self.c[edge] = col
        self.a |= edge

    def tile(self):
        img = np.zeros((64, 64, 4), np.uint8)
        big = np.repeat(np.repeat(self.c, 2, axis=0), 2, axis=1)
        ab = np.repeat(np.repeat(self.a, 2, axis=0), 2, axis=1)
        img[:, :, :3] = big
        img[:, :, 3] = np.where(ab, 255, 0)
        return img


def ramp_of(name):
    return RAMPS[name]


def mix(a, b, t):
    return tuple(int(a[i] * (1 - t) + b[i] * t) for i in range(3))


def mirror(mask):
    return mask[:, ::-1]


# ---------------------------------------------------------------- armor
def surface_detail(sp, mat, mask):
    """A small surface pattern on top of the bevel shading, different for every material."""
    r = RAMPS[mat]
    ys, xs = np.nonzero(mask)
    for x, y in zip(xs, ys):
        if mat == 'leather':
            if (x * 7 + y * 13) % 11 == 0:
                sp.put(x, y, r[1])
        elif mat == 'iron':
            if (x + y) % 9 == 0 and tuple(sp.c[y, x]) == tuple(r[2]):
                sp.put(x, y, r[3])
        elif mat == 'gold':
            if (x * 5 + y * 3) % 13 == 0:
                sp.put(x, y, r[3])
        elif mat == 'diamond':
            if (x - y) % 8 == 0 and tuple(sp.c[y, x]) == tuple(r[2]):
                sp.put(x, y, r[3])
        elif mat == 'scale':
            yy = y // 2
            if y % 2 == 1 and (x + (yy % 2) * 2) % 4 in (0, 1):
                if tuple(sp.c[y, x]) in (tuple(r[2]), tuple(r[1])):
                    sp.put(x, y, r[1])
            elif y % 2 == 0 and (x + (yy % 2) * 2) % 4 == 2:
                if tuple(sp.c[y, x]) == tuple(r[2]):
                    sp.put(x, y, r[3])


def gem(sp, cx, cy, kind, size=1):
    r = RAMPS[kind]
    if size == 1:
        for p, t in (((0, -1), 3), ((-1, 0), 3), ((0, 0), 2), ((1, 0), 1), ((0, 1), 1)):
            sp.put(cx + p[0], cy + p[1], r[t])
        sp.put(cx - 1, cy - 1, r[4]) if False else None
    else:
        for dy in range(-2, 3):
            for dx in range(-2, 3):
                if abs(dx) + abs(dy) <= 2:
                    t = 2
                    if dx + dy < 0:
                        t = 3
                    if dx + dy > 0:
                        t = 1
                    sp.put(cx + dx, cy + dy, r[t])
        sp.put(cx - 1, cy - 1, r[4])


def accent_for(m):
    return {'leather': 'brass', 'iron': 'ruby', 'gold': 'ruby', 'diamond': 'sapphire', 'scale': 'amber'}[m]


def helmet(m):
    r = RAMPS[m]
    sp = Spr()
    acc = RAMPS[accent_for(m)]
    # crest / plume behind the dome
    if m in ('iron', 'gold'):
        crest = poly_mask([(15, 1.5), (17.5, 2.5), (22, 5), (26.5, 11), (24, 9.5), (20, 6.5), (16, 5), (11, 5)])
        sp.shade(crest, RAMPS['cloth'], sigma=0.9)
    elif m == 'diamond':
        crest = poly_mask([(14, 5.5), (16, 0.5), (18, 5.5)])
        sp.shade(crest, RAMPS['sapphire'], sigma=0.7)
        for s_ in (-1, 1):
            f = poly_mask([(16 + s_ * 3, 6.5), (16 + s_ * 6.5, 2), (16 + s_ * 6, 8)])
            sp.shade(f, RAMPS['sapphire'], sigma=0.7)
    elif m == 'scale':
        for s_ in (-1, 1):
            horn = poly_mask([(16 + s_ * 7, 9), (16 + s_ * 9.5, 3), (16 + s_ * 11, 1.5), (16 + s_ * 10.5, 6), (16 + s_ * 10.5, 11)])
            sp.shade(horn, RAMPS['bone'], sigma=0.8)
        fin = poly_mask([(13, 6), (14.5, 1.5), (16, 4), (17.5, 1.5), (19, 6)])
        sp.shade(fin, RAMPS['amber'], sigma=0.7)
    # dome + face guard
    dome = ellipse_mask(16, 13.5, 10.2, 9.8)
    face = poly_mask([(5.8, 13.5), (26.2, 13.5), (25.6, 21), (22.5, 26.5), (19, 28), (13, 28), (9.5, 26.5), (6.4, 21)])
    shell = dome | face
    sp.shade(shell, r, sigma=1.3, gain=2.8)
    # brow band
    band = rect_mask(6, 11.6, 26, 13.4) & shell
    sp.shade(band, RAMPS['brass'] if m in ('leather', 'iron', 'diamond') else RAMPS['gold'], sigma=0.7, gain=2.0)
    # eye slit and nose guard
    slit = rect_mask(8.5, 14.6, 23.5, 17.6) & shell
    sp.fill(slit, RAMPS['steel_dark'][0])
    for x in range(9, 23):
        sp.put(x, 17, RAMPS['steel_dark'][1]) if sp.a[17, x] else None
    guard = rect_mask(14.6, 13.8, 17.4, 25.2)
    sp.shade(guard, r, sigma=0.8, gain=2.6)
    # breathing holes
    for (x, y) in ((10, 21), (11, 23), (12, 21), (20, 21), (21, 23), (22, 21)):
        sp.put(x, y, RAMPS['steel_dark'][0])
    # rim line
    for x in range(8, 24):
        if sp.a[26, x]:
            sp.put(x, 26, r[1])
    # rivets
    for (x, y) in ((8, 9), (24, 9), (16, 5)):
        sp.put(x, y, r[4])
    sp.put(16, 8, acc[3])
    sp.put(15, 8, acc[2])
    sp.put(17, 8, acc[2])
    surface_detail(sp, m, shell & ~slit)
    if m == 'leather':
        for x in range(8, 25, 2):
            sp.put(x, 12, RAMPS['leather'][0])
    sp.outline()
    return sp


def chestplate(m):
    r = RAMPS[m]
    sp = Spr()
    acc = accent_for(m)
    body = poly_mask([(9.5, 7), (22.5, 7), (23.5, 12), (22.5, 17), (23.5, 28), (8.5, 28), (9.5, 17), (8.5, 12)])
    sp.shade(body, r, sigma=1.4, gain=2.6)
    # upper arm guards
    for s_ in (0, 1):
        arm = poly_mask([(2.3, 13), (8.2, 12), (8.2, 21.5), (6.5, 24), (2.8, 22.5)])
        if s_:
            arm = mirror(arm)
        sp.shade(arm, r, sigma=1.0, gain=2.6)
        cuff = rect_mask(2.5, 20.5, 8.2, 22.3) if not s_ else rect_mask(23.8, 20.5, 29.5, 22.3)
        sp.shade(cuff & (arm), RAMPS['brass'] if m != 'gold' else RAMPS['iron'], sigma=0.6, gain=1.5)
    # shoulder plates (pauldrons)
    for s_ in (0, 1):
        pa = ellipse_mask(6.2, 10.2, 5.4, 4.4)
        if s_:
            pa = mirror(pa)
        sp.shade(pa, r, sigma=1.1, gain=3.0)
        ridge = ellipse_mask(6.2, 10.2, 3.0, 2.3)
        if s_:
            ridge = mirror(ridge)
        sp.shade(ridge, r, sigma=0.9, gain=3.0, base=2)
    # neck hole
    neck = ellipse_mask(16, 6.4, 3.8, 2.2)
    sp.fill(neck, RAMPS['steel_dark'][0])
    rim = ellipse_mask(16, 6.4, 4.8, 3.2) & ~neck
    sp.shade(rim, r, sigma=0.8, gain=2.4)
    # centre ridge of the breastplate
    for y in range(10, 24):
        sp.put(15, y, r[3])
        sp.put(16, y, r[1])
    # waist bands
    for y, t in ((22, 1), (25, 1)):
        for x in range(9, 24):
            if sp.a[y, x]:
                sp.put(x, y, r[t])
                if sp.a[y + 1, x]:
                    sp.put(x, y + 1, r[3])
    # belt
    belt = rect_mask(8.8, 26, 23.4, 28)
    sp.shade(belt, RAMPS['leather'] if m != 'leather' else RAMPS['grip'], sigma=0.6, gain=1.6)
    sp.fill(rect_mask(14.5, 25.6, 17.6, 28.4), RAMPS['brass'][2])
    sp.put(15, 26, RAMPS['brass'][4])
    # emblem
    gem(sp, 16, 13, acc, size=2)
    # rivets
    for (x, y) in ((11, 10), (21, 10), (11, 19), (21, 19), (4, 8), (28, 8)):
        sp.put(x, y, r[4])
        sp.put(x + 1, y, r[1])
    surface_detail(sp, m, body)
    if m == 'leather':
        for y in range(9, 27, 2):
            sp.put(10, y, RAMPS['leather'][4])
            sp.put(22, y, RAMPS['leather'][4])
    sp.outline()
    return sp


def leggings(m):
    r = RAMPS[m]
    sp = Spr()
    acc = accent_for(m)
    left = poly_mask([(7, 8), (15.4, 8), (15.4, 14), (14.6, 29), (8.2, 29), (7.2, 18)])
    legs = left | mirror(left)
    top = rect_mask(6.8, 7.6, 25.2, 14)
    sp.shade(legs | top, r, sigma=1.3, gain=2.6)
    # belt
    belt = rect_mask(6.6, 5.6, 25.4, 9.6)
    sp.shade(belt, RAMPS['leather'] if m != 'leather' else RAMPS['grip'], sigma=0.7, gain=2.2)
    sp.fill(rect_mask(13.8, 5.2, 18.2, 10), RAMPS['brass'][2])
    sp.shade(rect_mask(13.8, 5.2, 18.2, 10), RAMPS['brass'], sigma=0.7, gain=2.4)
    sp.fill(rect_mask(15, 6.6, 17, 8.4), RAMPS['steel_dark'][1])
    # thigh plates
    for s_ in (0, 1):
        pl = poly_mask([(7.6, 11), (14.8, 11), (14.8, 16.2), (7.8, 16.2)])
        if s_:
            pl = mirror(pl)
        sp.shade(pl, r, sigma=0.8, gain=3.0)
    # knee guards
    for s_ in (0, 1):
        kn = ellipse_mask(11, 19.6, 3.9, 3.2)
        if s_:
            kn = mirror(kn)
        sp.shade(kn, r, sigma=1.0, gain=3.0)
    gem(sp, 11, 19, acc)
    gem(sp, 21, 19, acc)
    # greave bands
    for y in (25, 27):
        for x in range(8, 25):
            if sp.a[y, x] and not (15 <= x <= 16):
                sp.put(x, y, r[1])
                sp.put(x, y + 1, r[3]) if sp.a[y + 1, x] else None
    # centre gap line
    for y in range(13, 30):
        if sp.a[y, 15] or sp.a[y, 16]:
            pass
    surface_detail(sp, m, legs | top)
    if m == 'leather':
        for y in range(12, 28, 2):
            sp.put(8, y, RAMPS['leather'][4])
            sp.put(23, y, RAMPS['leather'][4])
    sp.outline()
    return sp


def boots(m):
    r = RAMPS[m]
    sp = Spr()
    acc = accent_for(m)
    boot = poly_mask([(3.4, 4), (12.2, 4), (12.2, 16.4), (14.8, 17.6), (15.6, 20.6), (15.6, 25.6), (3.4, 25.6)])
    sole = rect_mask(3.2, 24, 15.8, 26.4)
    for off in (0, 13):
        b = np.roll(boot, off, axis=1) if off else boot
        so = np.roll(sole, off, axis=1) if off else sole
        if off:
            b[:, :off] = False
            so[:, :off] = False
        sp.shade(b, r, sigma=1.2, gain=2.8)
        sp.shade(so & ~(b & ~so), RAMPS['steel_dark'] if m != 'leather' else RAMPS['grip'], sigma=0.6, gain=1.6)
        # cuff band + buckle
        cuff = np.roll(rect_mask(3.2, 4, 12.4, 7.4), off, axis=1) if off else rect_mask(3.2, 4, 12.4, 7.4)
        if off:
            cuff[:, :off] = False
        sp.shade(cuff, RAMPS['brass'] if m in ('leather', 'iron', 'diamond') else RAMPS['iron'], sigma=0.6, gain=1.8)
        bx = 7 + off
        gem(sp, bx, 10, acc)
        # toe cap
        toe = np.roll(ellipse_mask(13.4, 22, 2.4, 2.6), off, axis=1) if off else ellipse_mask(13.4, 22, 2.4, 2.6)
        if off:
            toe[:, :off] = False
        sp.shade(toe & b, r, sigma=0.7, gain=3.0)
        # straps
        for yy in (13, 15):
            for xx in range(4 + off, 12 + off):
                if 0 <= xx < S and sp.a[yy, xx]:
                    sp.put(xx, yy, r[1])
    surface_detail(sp, m, sp.a & ~binary_dilation(np.zeros_like(sp.a)))
    if m == 'leather':
        for xx in list(range(4, 12, 2)) + list(range(17, 25, 2)):
            sp.put(xx, 17, RAMPS['leather'][4]) if sp.a[17, xx] else None
    sp.outline()
    return sp


def armor(m, piece):
    return [helmet, chestplate, leggings, boots][piece](m)


if __name__ == '__main__':
    sheet = Image.new('RGBA', (4 * 5 * 128 + 60, 128 + 20), (62, 66, 80, 255))
    i = 0
    for m in ARMOR_RAMP:
        for p in range(4):
            t = Image.fromarray(armor(m, p).tile(), 'RGBA').resize((128, 128), Image.NEAREST)
            sheet.paste(t, (i * 128 + 4 * (i // 4), 10), t)
            i += 1
    sheet.save('/home/claude/armor_preview.png')
    print('ok')
