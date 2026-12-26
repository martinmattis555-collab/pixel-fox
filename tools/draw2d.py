"""Outils de dessin 2D a plat (style encre) : formes irregulieres, tremblement du trait, grain, tuiles sans raccord."""
import math
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from scipy.ndimage import map_coordinates, gaussian_filter

# glyphes runiques inventes : listes de traits dans un carre 0..1
RUNES = [
    [[(0.2, 0.1), (0.2, 0.9)], [(0.2, 0.1), (0.7, 0.4), (0.2, 0.6)], [(0.5, 0.75), (0.8, 0.9)]],
    [[(0.5, 0.05), (0.25, 0.35), (0.75, 0.6), (0.5, 0.95)], [(0.2, 0.62), (0.45, 0.78)]],
    [[(0.5, 0.1), (0.8, 0.4), (0.5, 0.7), (0.2, 0.4), (0.5, 0.1)], [(0.5, 0.7), (0.5, 0.95)]],
    [[(0.5, 0.95), (0.5, 0.1)], [(0.2, 0.4), (0.5, 0.1), (0.8, 0.4)], [(0.3, 0.7), (0.7, 0.7)]],
    [[(0.2, 0.15), (0.8, 0.85)], [(0.8, 0.15), (0.2, 0.85)], [(0.08, 0.5), (0.34, 0.5)]],
    [[(0.5, 0.95), (0.5, 0.3)], [(0.2, 0.08), (0.2, 0.45), (0.8, 0.45), (0.8, 0.08)]],
    [[(0.25, 0.9), (0.25, 0.1), (0.75, 0.9), (0.75, 0.1)]],
    [[(0.3, 0.1), (0.72, 0.1), (0.72, 0.52), (0.3, 0.52), (0.3, 0.9), (0.76, 0.9)]],
]


def tnoise(n, beta=2.0, seed=0):
    """Bruit fractal sans raccord, valeurs 0..1."""
    rs = np.random.RandomState(seed)
    f = np.fft.fftfreq(n)
    fx, fy = np.meshgrid(f, f)
    r = np.hypot(fx, fy)
    r[0, 0] = 1
    spec = (rs.randn(n, n) + 1j * rs.randn(n, n)) / r ** (beta / 2)
    spec[0, 0] = 0
    x = np.fft.ifft2(spec).real
    return (x - x.min()) / (x.max() - x.min())


def blob_pts(cx, cy, r, rs, n=48, rough=0.22, harm=4):
    """Contour ferme irregulier."""
    ph = rs.rand(harm) * 2 * math.pi
    am = rs.rand(harm) * rough / np.arange(1, harm + 1) ** 0.7
    pts = []
    for i in range(n):
        a = 2 * math.pi * i / n
        rr = r * (1 + sum(am[k] * math.sin((k + 2) * a + ph[k]) for k in range(harm)))
        pts.append((cx + rr * math.cos(a), cy + rr * math.sin(a)))
    return pts


def walk(x, y, ang, n, step, rs, jit=0.5):
    """Ligne brisee aleatoire (fissure, racine)."""
    pts = [(x, y)]
    for _ in range(n):
        ang += (rs.rand() - 0.5) * 2 * jit
        x += math.cos(ang) * step
        y += math.sin(ang) * step
        pts.append((x, y))
    return pts


class Tile:
    """Toile sans raccord : chaque forme est dessinee 9 fois (decalages d'une tuile)."""

    def __init__(self, size, ss=2, bg=(128, 128, 128)):
        self.size = size
        self.ss = ss
        self.S = size * ss
        self.im = Image.new('RGB', (self.S, self.S), bg)
        self.d = ImageDraw.Draw(self.im)

    def _each(self, pts):
        s = self.ss
        for dx in (-self.size, 0, self.size):
            for dy in (-self.size, 0, self.size):
                q = [((x + dx) * s, (y + dy) * s) for x, y in pts]
                xs = [p[0] for p in q]
                ys = [p[1] for p in q]
                if max(xs) < -40 or min(xs) > self.S + 40 or max(ys) < -40 or min(ys) > self.S + 40:
                    continue
                yield q

    def poly(self, pts, fill=None, outline=None, width=1):
        for q in self._each(pts):
            if fill is not None:
                self.d.polygon(q, fill=fill)
            if outline is not None:
                self.d.line(q + [q[0], q[1]], fill=outline, width=max(1, int(width * self.ss)), joint='curve')

    def line(self, pts, fill, width=1):
        for q in self._each(pts):
            self.d.line(q, fill=fill, width=max(1, int(width * self.ss)), joint='curve')
            if width * self.ss >= 4:
                r = width * self.ss / 2
                for (x, y) in (q[0], q[-1]):
                    self.d.ellipse([x - r, y - r, x + r, y + r], fill=fill)

    def taper(self, pts, fill, w0, w1):
        """Trait d'epaisseur variable."""
        n = len(pts) - 1
        for i in range(n):
            w = w0 + (w1 - w0) * i / max(1, n - 1)
            self.line([pts[i], pts[i + 1]], fill, w)

    def circle(self, cx, cy, r, fill=None, outline=None, width=1):
        pts = [(cx + r * math.cos(2 * math.pi * i / 40), cy + r * math.sin(2 * math.pi * i / 40)) for i in range(40)]
        self.poly(pts, fill, outline, width)

    def finish(self, wobble=2.2, grain=0.045, seed=0, tone=0.05):
        a = np.asarray(self.im).astype(np.float32) / 255.0
        S = self.S
        if wobble > 0:
            dx = (tnoise(S, 2.6, seed + 1) - 0.5) * 2 * wobble * self.ss * 2.2
            dy = (tnoise(S, 2.6, seed + 2) - 0.5) * 2 * wobble * self.ss * 2.2
            fx = (tnoise(S, 1.2, seed + 3) - 0.5) * 2 * 0.5 * self.ss
            yy, xx = np.mgrid[0:S, 0:S].astype(np.float32)
            a = np.stack([map_coordinates(a[..., i], [yy + dy + fx, xx + dx + fx], order=1, mode='wrap') for i in range(3)], axis=-1)
        a = a.reshape(self.size, self.ss, self.size, self.ss, 3).mean(axis=(1, 3))
        g = tnoise(self.size, 0.6, seed + 4) - 0.5
        lo = tnoise(self.size, 2.4, seed + 5) - 0.5
        a = a * (1 + grain * 2 * g[..., None] * 1.6 + tone * 2 * lo[..., None])
        return Image.fromarray((np.clip(a, 0, 1) * 255 + 0.5).astype(np.uint8))


def sprite(size, ss=4):
    """Image RGBA supersamplee pour un petit sprite ; renvoie (image, draw, echelle)."""
    im = Image.new('RGBA', (size * ss, size * ss), (0, 0, 0, 0))
    return im, ImageDraw.Draw(im), ss


def down(im, ss=4, wobble=0.0, seed=0):
    """Reduit l'image supersamplee (avec tremblement optionnel du trait)."""
    a = np.asarray(im).astype(np.float32) / 255.0
    a[..., :3] *= a[..., 3:4]
    n = a.shape[0]
    if wobble > 0:
        rs = np.random.RandomState(seed)
        dx = gaussian_filter(rs.randn(n, a.shape[1]), n / 16.0)
        dy = gaussian_filter(rs.randn(n, a.shape[1]), n / 16.0)
        dx *= wobble * ss / (np.abs(dx).max() + 1e-9)
        dy *= wobble * ss / (np.abs(dy).max() + 1e-9)
        yy, xx = np.mgrid[0:n, 0:a.shape[1]].astype(np.float32)
        a = np.stack([map_coordinates(a[..., i], [yy + dy, xx + dx], order=1, mode='constant') for i in range(4)], axis=-1)
    h, w = a.shape[0] // ss, a.shape[1] // ss
    a = a.reshape(h, ss, w, ss, 4).mean(axis=(1, 3))
    a[..., :3] /= np.maximum(a[..., 3:4], 1e-5)
    return Image.fromarray((np.clip(a, 0, 1) * 255 + 0.5).astype(np.uint8))
