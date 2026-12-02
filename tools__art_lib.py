#!/usr/bin/env python3
"""
BlockWorld icon toolkit (v0.9).
Draws 64 x 64 pixel-art item icons from shapes: every part is a mask that is shaded like a small bevelled
object (light from the upper left), then the parts are stacked and a dark outline is added.
No file here is needed by the game itself, only by the scripts that rebuild the icon atlas.
"""
import math
import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage as ndi

S = 64
W = 96
SS = 4
R2 = 1.0 / math.sqrt(2.0)
OUTLINE = (27, 19, 33)


# ------------------------------------------------------------------ masks
def _draw(fn):
    im = Image.new('L', (W * SS, W * SS), 0)
    fn(ImageDraw.Draw(im))
    a = np.asarray(im, dtype=np.float32).reshape(W, SS, W, SS).mean(axis=(1, 3))
    return a >= 127.5


def poly(pts):
    P = [(x * SS, y * SS) for x, y in pts]
    return _draw(lambda d: d.polygon(P, fill=255))


def ellipse(cx, cy, rx, ry, rot=0.0, n=72):
    c, s = math.cos(rot), math.sin(rot)
    pts = []
    for i in range(n):
        a = 2 * math.pi * i / n
        x, y = rx * math.cos(a), ry * math.sin(a)
        pts.append((cx + x * c - y * s, cy + x * s + y * c))
    return poly(pts)


def circle(cx, cy, r):
    return ellipse(cx, cy, r, r)


def rect(x0, y0, x1, y1):
    return poly([(x0, y0), (x1, y0), (x1, y1), (x0, y1)])


def seg(p0, p1, w0, w1=None, caps=True):
    """A thick line from p0 to p1 whose width goes from w0 to w1."""
    if w1 is None:
        w1 = w0
    dx, dy = p1[0] - p0[0], p1[1] - p0[1]
    L = math.hypot(dx, dy) or 1.0
    nx, ny = -dy / L, dx / L
    pts = [(p0[0] + nx * w0 / 2, p0[1] + ny * w0 / 2), (p1[0] + nx * w1 / 2, p1[1] + ny * w1 / 2),
           (p1[0] - nx * w1 / 2, p1[1] - ny * w1 / 2), (p0[0] - nx * w0 / 2, p0[1] - ny * w0 / 2)]
    m = poly(pts)
    if caps:
        m |= circle(p0[0], p0[1], w0 / 2) | circle(p1[0], p1[1], w1 / 2)
    return m


def curve(pts, w0, w1=None, caps=True):
    """A thick polyline through pts; width goes from w0 to w1 along it."""
    if w1 is None:
        w1 = w0
    m = np.zeros((W, W), bool)
    n = len(pts) - 1
    for i in range(n):
        a = w0 + (w1 - w0) * i / n
        b = w0 + (w1 - w0) * (i + 1) / n
        m |= seg(pts[i], pts[i + 1], a, b, caps)
    return m


def erode(m, n=1):
    return ndi.binary_erosion(m, structure=np.ones((3, 3), bool), iterations=n, border_value=0)


def dilate(m, n=1):
    return ndi.binary_dilation(m, structure=np.ones((3, 3), bool), iterations=n)


def ring(m, n):
    return m & ~erode(m, n)


def shift(m, dx, dy):
    out = np.zeros_like(m)
    ys, xs = np.nonzero(m)
    xs2, ys2 = xs + dx, ys + dy
    ok = (xs2 >= 0) & (xs2 < W) & (ys2 >= 0) & (ys2 < W)
    out[ys2[ok], xs2[ok]] = True
    return out


class Frame:
    """Diagonal frame: s runs along the item (towards the upper right), t across it (towards the lower right)."""

    def __init__(self, ox=14.0, oy=80.0, k=1.0):
        self.ox, self.oy, self.k = ox, oy, k

    def p(self, s, t):
        k = self.k
        return (self.ox + (s + t) * R2 * k, self.oy - (s - t) * R2 * k)

    def poly(self, pts):
        return poly([self.p(s, t) for s, t in pts])

    def rect(self, s0, s1, t0, t1):
        return self.poly([(s0, t0), (s1, t0), (s1, t1), (s0, t1)])

    def seg(self, s0, t0, s1, t1, w0, w1=None, caps=True):
        k = self.k
        return seg(self.p(s0, t0), self.p(s1, t1), w0 * k, (w1 if w1 is not None else w0) * k, caps)

    def curve(self, pts, w0, w1=None, caps=True):
        k = self.k
        return curve([self.p(s, t) for s, t in pts], w0 * k, (w1 if w1 is not None else w0) * k, caps)

    def circle(self, s, t, r):
        x, y = self.p(s, t)
        return circle(x, y, r * self.k)

    def ellipse(self, s, t, rs, rt):
        x, y = self.p(s, t)
        return ellipse(x, y, rs * self.k, rt * self.k, rot=-math.pi / 4)


class Box:
    """Plain frame for front-view things: design in 0..64 coordinates (scaled about the middle), centred on the work canvas."""

    def __init__(self, ox=16.0, oy=16.0, k=1.0):
        self.ox, self.oy, self.k = ox, oy, k

    def p(self, x, y):
        k = self.k
        return (32 + (x - 32) * k + self.ox, 32 + (y - 32) * k + self.oy)

    def poly(self, pts):
        return poly([self.p(x, y) for x, y in pts])

    def rect(self, x0, y0, x1, y1):
        return self.poly([(x0, y0), (x1, y0), (x1, y1), (x0, y1)])

    def circle(self, x, y, r):
        px, py = self.p(x, y)
        return circle(px, py, r * self.k)

    def ellipse(self, x, y, rx, ry, rot=0.0):
        px, py = self.p(x, y)
        return ellipse(px, py, rx * self.k, ry * self.k, rot)

    def seg(self, x0, y0, x1, y1, w0, w1=None, caps=True):
        return seg(self.p(x0, y0), self.p(x1, y1), w0 * self.k, (w1 if w1 is not None else w0) * self.k, caps)

    def curve(self, pts, w0, w1=None, caps=True):
        return curve([self.p(x, y) for x, y in pts], w0 * self.k, (w1 if w1 is not None else w0) * self.k, caps)


# ------------------------------------------------------------------ colour
def C(h):
    h = h.lstrip('#')
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16))


def ramp(*cols):
    return [tuple(c) if not isinstance(c, str) else C(c) for c in cols]


def mix(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def darker(c, t):
    return mix(c, (10, 6, 18), t)


def lighter(c, t):
    return mix(c, (255, 255, 255), t)


def make_ramp(base, dark_mul=1.0, light_mul=1.0):
    """5 tones (line, shadow, base, light, highlight) from one base colour."""
    return [darker(base, 0.72), darker(base, 0.42), base, lighter(base, 0.28), lighter(base, 0.62)]


MAT = {
    'wood':     ramp('#3a2212', '#6b4423', '#9a6a36', '#c18f52', '#e2b878'),
    'darkwood': ramp('#241408', '#4a2c14', '#6e4422', '#8f5f30', '#b98650'),
    'stone':    ramp('#2c2e36', '#5a5d68', '#8a8d98', '#b4b7c2', '#dcdee6'),
    'iron':     ramp('#262a3a', '#606878', '#98a2b6', '#cfd6e4', '#f6f9ff'),
    'steel':    ramp('#20242f', '#4a5264', '#7a8498', '#aab4c8', '#e2e8f4'),
    'gold':     ramp('#5e3406', '#b06c0c', '#eeaa1c', '#ffd44c', '#fff6a8'),
    'diamond':  ramp('#0a3e58', '#14869c', '#3cd0d0', '#8ef2ea', '#e0fffc'),
    'obsidian': ramp('#140a26', '#34205a', '#58398a', '#8460b8', '#c0a0f0'),
    'emerald':  ramp('#06381e', '#0c7a3c', '#22b45c', '#6ee08c', '#cdfcd8'),
    'bone':     ramp('#5a4a38', '#a08e72', '#d8c8a6', '#f0e6cc', '#fffaf0'),
    'amber':    ramp('#5e2a04', '#b45e0a', '#f09a1a', '#ffc84a', '#fff0a0'),
    'frost':    ramp('#244c7c', '#4c8cc0', '#92cef0', '#cae9ff', '#f6fcff'),
    'leather':  ramp('#341c0c', '#623a1c', '#8f5c2c', '#b88048', '#dca870'),
    'scale':    ramp('#0c3828', '#16643e', '#2a9658', '#62cc86', '#b4f0b8'),
    'chain':    ramp('#222634', '#505868', '#838c9e', '#b2bccc', '#e0e8f4'),
    'red':      ramp('#4a0a10', '#8e1420', '#cc2832', '#ee5a54', '#ffa89a'),
    'cloth':    ramp('#3c1018', '#7a2030', '#b83648', '#dc6272', '#f6a8b0'),
    'white':    ramp('#4a4e5c', '#9096a8', '#d0d4e0', '#eceef6', '#ffffff'),
    'coal':     ramp('#0a0a10', '#22222c', '#3c3c4a', '#5c5c6e', '#8c8ca0'),
    'meat':     ramp('#4a0e14', '#982238', '#d4505e', '#f08a90', '#ffd0cc'),
    'cooked':   ramp('#3a1a0a', '#7a3a14', '#b66a2a', '#dc9a50', '#f6cf88'),
    'green':    ramp('#0e3a14', '#1e7428', '#3aa840', '#78d86c', '#c4f8a8'),
    'purple':   ramp('#2a0c3e', '#5a1e84', '#9438c8', '#c46af0', '#eab4ff'),
}


# ------------------------------------------------------------------ shading
def shade(mask, rp, light=(-0.55, -0.70), cap=3.0, gain=1.0, t1=0.10, t2=0.34, smooth=0.55, flat=None, bias=0):
    """Colours every pixel of mask from the 5-tone ramp rp, as if the shape were a small bevelled cushion."""
    out = np.zeros(mask.shape + (3,), np.uint8)
    if not mask.any():
        return out
    base = 2 + bias
    if flat is not None:
        out[:] = rp[flat]
        return out
    d = ndi.distance_transform_edt(np.pad(mask, 1))[1:-1, 1:-1]
    h = np.minimum(d, cap)
    h = ndi.gaussian_filter(h, smooth)
    gy, gx = np.gradient(h)
    nz = np.ones_like(h)
    nx, ny = -gx * gain, -gy * gain
    n = np.sqrt(nx * nx + ny * ny + nz * nz)
    lx, ly = light
    lz = 0.62
    ln = math.sqrt(lx * lx + ly * ly + lz * lz)
    dot = (nx * (lx / ln) + ny * (ly / ln) + nz * (lz / ln)) / n
    rel = dot - lz / ln
    idx = np.full(mask.shape, base, int)
    idx += (rel > t1).astype(int) + (rel > t2).astype(int)
    idx -= (rel < -t1).astype(int) + (rel < -t2 * 1.4).astype(int)
    idx = np.clip(idx, 1, 4)
    for k in range(5):
        out[idx == k] = rp[k]
    return out


class Icon:
    def __init__(self):
        self.layers = []

    def add(self, mask, rp, sep=True, **kw):
        self.layers.append((mask, rp, sep, kw))
        return self

    def paint(self, mask, color):
        """A flat single colour part."""
        self.layers.append((mask, [color] * 5, False, {'flat': 2}))
        return self

    def render(self, outline=OUTLINE, ow=2, center=True, dx=0, dy=0):
        rgb = np.zeros((W, W, 3), np.uint8)
        alpha = np.zeros((W, W), bool)
        for i, (m, rp, sep, kw) in enumerate(self.layers):
            col = shade(m, rp, **kw)
            if sep and alpha.any():
                edge = m & dilate(alpha & ~m, 1)
                col[edge] = rp[0]
            rgb[m] = col[m]
            alpha |= m
        if not alpha.any():
            return np.zeros((S, S, 4), np.uint8)
        full = dilate(alpha, ow)
        ring = full & ~alpha
        img = np.zeros((W, W, 4), np.uint8)
        img[..., :3][ring] = outline
        img[..., 3][ring] = 255
        img[..., :3][alpha] = rgb[alpha]
        img[..., 3][alpha] = 255
        ys, xs = np.nonzero(img[..., 3])
        x0, x1, y0, y1 = xs.min(), xs.max(), ys.min(), ys.max()
        bw, bh = x1 - x0 + 1, y1 - y0 + 1
        if bw > S - 2 or bh > S - 2:
            raise ValueError('icon too big: %d x %d' % (bw, bh))
        ox = (S - bw) // 2 + dx if center else x0 + dx
        oy = (S - bh) // 2 + dy if center else y0 + dy
        out = np.zeros((S, S, 4), np.uint8)
        ox = max(0, min(S - bw, ox))
        oy = max(0, min(S - bh, oy))
        out[oy:oy + bh, ox:ox + bw] = img[y0:y1 + 1, x0:x1 + 1]
        return out


def put(img, x, y, c, a=255):
    if 0 <= x < S and 0 <= y < S:
        img[y, x, :3] = c
        img[y, x, 3] = a


def to_image(arr):
    return Image.fromarray(arr.astype(np.uint8), 'RGBA')


def sheet(arrs, cols, path, scale=3, bg=(58, 68, 88), labels=None):
    rows = (len(arrs) + cols - 1) // cols
    W = S * scale
    out = Image.new('RGBA', (cols * W, rows * W), bg + (255,))
    d = ImageDraw.Draw(out)
    for i, a in enumerate(arrs):
        im = to_image(a).resize((W, W), Image.NEAREST)
        out.alpha_composite(im, ((i % cols) * W, (i // cols) * W))
        if labels:
            d.text(((i % cols) * W + 2, (i // cols) * W + 1), str(labels[i]), fill=(255, 255, 0, 255))
    out.save(path)
