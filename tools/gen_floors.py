"""Genere les sols dessines des cinq royaumes (tuiles 1024 sans raccord) dans assets/floor."""
import os, math, sys
import numpy as np
from PIL import Image
from scipy.spatial import Voronoi
from draw2d import *

OUT = os.path.join(os.path.dirname(__file__), '..', 'app', 'src', 'main', 'assets', 'floor')
N = 1024


def jit(c, rs, a=6):
    d = (rs.rand() - 0.5) * 2 * a
    return tuple(int(max(0, min(255, v + d))) for v in c)


def cracks(T, rs, n, col, w=2.2, steps=(8, 22), step=16):
    for _ in range(n):
        p = walk(rs.rand() * N, rs.rand() * N, rs.rand() * 6.28, rs.randint(*steps), step, rs, 0.55)
        T.taper(p, col, w, 0.8)
        if rs.rand() < 0.7:
            k = rs.randint(1, len(p) - 1)
            T.taper(walk(p[k][0], p[k][1], rs.rand() * 6.28, rs.randint(3, 9), step * 0.8, rs, 0.6), col, w * 0.7, 0.6)


def hatch(T, x, y, ang, n, ln, gap, col, w=1.6):
    ca, sa = math.cos(ang), math.sin(ang)
    for i in range(n):
        ox, oy = x - sa * gap * i, y + ca * gap * i
        l2 = ln * (0.6 + 0.4 * ((i * 37) % 10) / 10)
        T.line([(ox, oy), (ox + ca * l2, oy + sa * l2)], col, w)


def rune(T, k, x, y, s, col, w, ang=0.0):
    ca, sa = math.cos(ang), math.sin(ang)
    for st in RUNES[k % len(RUNES)]:
        pts = []
        for (u, v) in st:
            px, py = (u - 0.5) * s, (v - 0.5) * s
            pts.append((x + px * ca - py * sa, y + px * sa + py * ca))
        T.line(pts, col, w)


def floor_runes(seed=1):
    """Royaume 0 : cour de dalles gravees de runes."""
    rs = np.random.RandomState(seed)
    T = Tile(N, 2, (66, 72, 68))
    ink = (44, 50, 48)
    light = (152, 158, 148)
    teal, teal2 = (48, 176, 154), (150, 232, 214)
    rows, bw, bh, gap = 4, 512, 256, 9
    slabs = []
    for r in range(rows):
        off = 256 if r % 2 else 0
        for c in range(2):
            x0, y0 = c * bw + off + gap, r * bh + gap
            x1, y1 = x0 + bw - 2 * gap, y0 + bh - 2 * gap
            col = jit(light, rs, 7)
            k = 26
            pts = [(x0 + k, y0), (x1 - k, y0), (x1, y0 + k), (x1, y1 - k), (x1 - k, y1), (x0 + k, y1), (x0, y1 - k), (x0, y0 + k)]
            T.poly(pts, fill=col, outline=ink, width=3.2)
            T.line([(x0 + 22, y1 - 16), (x1 - 22, y1 - 16)], jit((126, 132, 124), rs, 3), 2.0)
            T.line([(x1 - 16, y0 + 22), (x1 - 16, y1 - 22)], jit((126, 132, 124), rs, 3), 2.0)
            T.line([(x0 + 22, y0 + 15), (x1 - 60, y0 + 15)], (170, 176, 166), 1.6)
            slabs.append((x0, y0, x1, y1))
    for i in (0, 3, 5, 6):
        x0, y0, x1, y1 = slabs[i]
        cx, cy = (x0 + x1) / 2 + (rs.rand() - 0.5) * 120, (y0 + y1) / 2
        s = 138
        d = s * 0.78
        T.poly([(cx, cy - d), (cx + d, cy), (cx, cy + d), (cx - d, cy)], outline=ink, width=2.4)
        T.poly([(cx, cy - d + 12), (cx + d - 12, cy), (cx, cy + d - 12), (cx - d + 12, cy)], outline=(120, 126, 118), width=1.6)
        rune(T, i + seed, cx, cy, s * 0.78, ink, 17)
        rune(T, i + seed, cx, cy, s * 0.78, teal, 9)
        rune(T, i + seed, cx - 2, cy - 2, s * 0.78, teal2, 2.4)
        for a in (0.785, 2.356, 3.927, 5.498):
            T.circle(cx + math.cos(a) * d * 0.84, cy + math.sin(a) * d * 0.84, 5, fill=teal, outline=ink, width=1.6)
    for i in (1, 4):
        x0, y0, x1, y1 = slabs[i]
        for k in range(3):
            xx = x0 + 110 + k * 135
            rune(T, i * 3 + k + 2, xx, (y0 + y1) / 2, 62, (112, 118, 110), 5)
    cracks(T, rs, 13, ink, 2.4)
    for _ in range(7):
        x, y, r = rs.rand() * N, rs.rand() * N, 26 + rs.rand() * 44
        T.poly(blob_pts(x, y, r, rs, rough=0.4), fill=jit((100, 118, 94), rs, 5), outline=(78, 94, 76), width=1.6)
        for _ in range(4):
            a = rs.rand() * 6.28
            T.circle(x + math.cos(a) * r * 1.25, y + math.sin(a) * r * 1.25, 3 + rs.rand() * 5, fill=(100, 118, 94))
    for _ in range(3):
        x, y, r = rs.rand() * N, rs.rand() * N, 34 + rs.rand() * 30
        T.poly(blob_pts(x, y, r, rs, rough=0.3), fill=(40, 150, 132), outline=ink, width=2.6)
        T.poly(blob_pts(x - r * 0.15, y - r * 0.18, r * 0.5, rs, rough=0.3), fill=(58, 178, 158))
        T.line([(x - r * 0.4, y - r * 0.3), (x - r * 0.05, y - r * 0.5)], teal2, 2.2)
    for _ in range(26):
        hatch(T, rs.rand() * N, rs.rand() * N, 0.7 + (rs.rand() - 0.5) * 0.3, rs.randint(3, 6), 16, 6, (112, 118, 110), 1.5)
    for _ in range(60):
        T.circle(rs.rand() * N, rs.rand() * N, 1.5 + rs.rand() * 2.5, fill=jit((96, 102, 96), rs, 10))
    return T.finish(seed=seed)


def floor_forest(seed=2):
    """Royaume 1 : sous-bois, racines et feuilles."""
    rs = np.random.RandomState(seed)
    T = Tile(N, 2, (134, 146, 120))
    ink = (54, 60, 50)
    for _ in range(16):
        T.poly(blob_pts(rs.rand() * N, rs.rand() * N, 70 + rs.rand() * 120, rs, rough=0.5), fill=jit((122, 134, 110), rs, 6))
    for _ in range(10):
        T.poly(blob_pts(rs.rand() * N, rs.rand() * N, 50 + rs.rand() * 80, rs, rough=0.5), fill=jit((146, 158, 130), rs, 5))
    for _ in range(150):
        x, y, a, s = rs.rand() * N, rs.rand() * N, rs.rand() * 6.28, 9 + rs.rand() * 9
        ca, sa = math.cos(a), math.sin(a)
        pts = [(x + ca * s * u - sa * s * 0.42 * v, y + sa * s * u + ca * s * 0.42 * v)
               for u, v in ((-1, 0), (-0.4, 0.8), (0.4, 0.8), (1, 0), (0.4, -0.8), (-0.4, -0.8))]
        col = [(104, 118, 94), (164, 170, 134), (150, 134, 98), (114, 128, 102)][rs.randint(4)]
        T.poly(pts, fill=jit(col, rs, 6), outline=(84, 94, 78), width=1.2)
        if rs.rand() < 0.5:
            T.line([(x - ca * s, y - sa * s), (x + ca * s, y + sa * s)], (66, 76, 60), 1.1)
    for i in range(6):
        p = walk(rs.rand() * N, rs.rand() * N, rs.rand() * 6.28, 34, 30, rs, 0.4)
        T.taper(p, ink, 30, 7)
        T.taper([(x - 4, y - 4) for x, y in p[:20]], (92, 100, 82), 5, 1.5)
        for k in range(4, 30, 6):
            b = walk(p[k][0], p[k][1], rs.rand() * 6.28, 9, 20, rs, 0.5)
            T.taper(b, ink, 12, 2)
    for _ in range(5):
        cx, cy, R = rs.rand() * N, rs.rand() * N, 50 + rs.rand() * 30
        for k in range(9):
            a = k * 0.7 + rs.rand() * 0.2
            x, y, r = cx + math.cos(a) * R, cy + math.sin(a) * R, 6 + rs.rand() * 5
            T.circle(x, y, r, fill=(214, 208, 186), outline=ink, width=1.8)
            T.circle(x - r * 0.25, y - r * 0.25, r * 0.3, fill=(120, 230, 200))
    for _ in range(70):
        x, y = rs.rand() * N, rs.rand() * N
        for k in (-1, 0, 1):
            T.line([(x + k * 4, y), (x + k * 9, y - 12 - rs.rand() * 8)], (84, 100, 76), 1.6)
    cracks(T, rs, 5, (70, 80, 62), 1.8)
    return T.finish(seed=seed)


def floor_corrupt(seed=3):
    """Royaume 2 : terre fendue, veines magenta."""
    rs = np.random.RandomState(seed)
    T = Tile(N, 2, (124, 108, 126))
    ink = (34, 24, 40)
    mag, mag2 = (214, 60, 172), (255, 150, 226)
    for _ in range(18):
        T.poly(blob_pts(rs.rand() * N, rs.rand() * N, 70 + rs.rand() * 130, rs, rough=0.5), fill=jit((108, 94, 112), rs, 6))
    for _ in range(9):
        T.poly(blob_pts(rs.rand() * N, rs.rand() * N, 40 + rs.rand() * 70, rs, rough=0.5), fill=jit((138, 122, 138), rs, 5))
    pts = rs.rand(26, 2) * N
    allp = np.concatenate([pts + np.array([dx, dy]) for dx in (-N, 0, N) for dy in (-N, 0, N)])
    vor = Voronoi(allp)
    for (a, b) in vor.ridge_vertices:
        if a < 0 or b < 0:
            continue
        p0, p1 = vor.vertices[a], vor.vertices[b]
        if not (-50 < p0[0] < N + 50 and -50 < p0[1] < N + 50):
            continue
        if rs.rand() < 0.7:
            mid = (p0 + p1) / 2 + (rs.rand(2) - 0.5) * 24
            T.taper([tuple(p0), tuple(mid), tuple(p1)], (84, 70, 90), 2.2, 1.4)
    for i in range(8):
        p = walk(rs.rand() * N, rs.rand() * N, rs.rand() * 6.28, 22, 30, rs, 0.75)
        T.taper(p, ink, 22, 6)
        T.taper(p[:-3], mag, 9, 2)
        T.taper(p[:-6], mag2, 2.6, 1)
        for k in range(3, 20, 5):
            b = walk(p[k][0], p[k][1], rs.rand() * 6.28, 7, 20, rs, 0.7)
            T.taper(b, ink, 8, 1.5)
            T.taper(b[:4], mag, 3, 1)
        for k in range(2, 20, 4):
            a = rs.rand() * 6.28
            T.circle(p[k][0] + math.cos(a) * 30, p[k][1] + math.sin(a) * 30, 3 + rs.rand() * 5, fill=mag, outline=ink, width=1.8)
    for _ in range(40):
        x, y, a, s = rs.rand() * N, rs.rand() * N, rs.rand() * 6.28, 8 + rs.rand() * 10
        T.poly([(x + math.cos(a) * s, y + math.sin(a) * s), (x + math.cos(a + 2.5) * s * 0.4, y + math.sin(a + 2.5) * s * 0.4),
                (x + math.cos(a - 2.5) * s * 0.4, y + math.sin(a - 2.5) * s * 0.4)], fill=ink)
    for _ in range(9):
        x, y, a, s = rs.rand() * N, rs.rand() * N, rs.rand() * 6.28, 16 + rs.rand() * 16
        T.line([(x, y), (x + math.cos(a) * s, y + math.sin(a) * s)], ink, 9)
        T.line([(x, y), (x + math.cos(a) * s, y + math.sin(a) * s)], (210, 200, 186), 5.5)
    for _ in range(90):
        T.circle(rs.rand() * N, rs.rand() * N, 1.5 + rs.rand() * 2.5, fill=jit((92, 78, 98), rs, 10))
    return T.finish(seed=seed)


def floor_sand(seed=4):
    """Royaume 3 : sable et dalles dorees a demi enfouies."""
    rs = np.random.RandomState(seed)
    T = Tile(N, 2, (188, 170, 130))
    ink = (70, 56, 44)
    gold = (226, 176, 70)
    for _ in range(14):
        T.poly(blob_pts(rs.rand() * N, rs.rand() * N, 80 + rs.rand() * 130, rs, rough=0.5), fill=jit((176, 158, 120), rs, 5))
    for _ in range(8):
        T.poly(blob_pts(rs.rand() * N, rs.rand() * N, 50 + rs.rand() * 80, rs, rough=0.5), fill=jit((198, 182, 142), rs, 4))
    for _ in range(46):
        x, y, a = rs.rand() * N, rs.rand() * N, 0.25 + (rs.rand() - 0.5) * 0.3
        p = [(x + math.cos(a) * t * 14, y + math.sin(a) * t * 14 + math.sin(t * 0.9) * 5) for t in range(rs.randint(5, 12))]
        T.line(p, (160, 142, 106), 1.8)
    for (cx, cy, w, h, a) in ((250, 240, 300, 210, 0.2), (760, 640, 320, 230, -0.28), (300, 800, 230, 170, 0.5), (800, 150, 200, 150, -0.1)):
        ca, sa = math.cos(a), math.sin(a)

        def P(u, v):
            return (cx + u * ca - v * sa, cy + u * sa + v * ca)
        k = 22
        pts = [P(-w / 2 + k, -h / 2), P(w / 2 - k, -h / 2), P(w / 2, -h / 2 + k), P(w / 2, h / 2 - k), P(w / 2 - k, h / 2), P(-w / 2 + k, h / 2),
               P(-w / 2, h / 2 - k), P(-w / 2, -h / 2 + k)]
        T.poly(pts, fill=jit((208, 194, 158), rs, 4), outline=ink, width=3.0)
        T.poly([P(-w / 2 + 18, -h / 2 + 18), P(w / 2 - 18, -h / 2 + 18), P(w / 2 - 18, h / 2 - 18), P(-w / 2 + 18, h / 2 - 18)], outline=(170, 152, 116), width=1.8)
        m = min(w, h) * 0.3
        sp = [P(0, 0), P(m * 0.3, 0), P(m * 0.3, -m * 0.3), P(-m * 0.3, -m * 0.3), P(-m * 0.3, m * 0.6), P(m * 0.6, m * 0.6), P(m * 0.6, -m * 0.6), P(-m * 0.6, -m * 0.6)]
        T.line(sp, ink, 11)
        T.line(sp, gold, 6)
        for u in (-w / 2 + 40, w / 2 - 40):
            T.poly([P(u - 9, -9), P(u + 9, -9), P(u + 9, 9), P(u - 9, 9)], fill=gold, outline=ink, width=1.8)
        for _ in range(2):
            a2 = rs.rand() * 6.28
            T.poly(blob_pts(cx + math.cos(a2) * w * 0.5, cy + math.sin(a2) * h * 0.5, 60 + rs.rand() * 30, rs, rough=0.4), fill=(188, 170, 130))
    cracks(T, rs, 7, (120, 100, 76), 1.8)
    for _ in range(30):
        x, y, a, s = rs.rand() * N, rs.rand() * N, rs.rand() * 6.28, 6 + rs.rand() * 9
        T.poly([(x + math.cos(a + k * 2.1) * s * (0.6 + 0.4 * (k % 2)), y + math.sin(a + k * 2.1) * s) for k in range(3)], fill=(214, 200, 168), outline=ink, width=1.3)
    for _ in range(110):
        T.circle(rs.rand() * N, rs.rand() * N, 1.2 + rs.rand() * 2.2, fill=jit((158, 140, 104), rs, 8))
    return T.finish(seed=seed)


def floor_ice(seed=5):
    """Royaume 4 : plaques de glace, eau sombre, congeres."""
    rs = np.random.RandomState(seed)
    T = Tile(N, 2, (66, 92, 116))
    ink = (46, 62, 80)
    pts = rs.rand(15, 2) * N
    allp = np.concatenate([pts + np.array([dx, dy]) for dx in (-N, 0, N) for dy in (-N, 0, N)])
    vor = Voronoi(allp)
    cells = []
    for i in range(len(pts)):
        reg = vor.regions[vor.point_region[4 * len(pts) + i]]
        if -1 in reg or not reg:
            continue
        poly = vor.vertices[reg]
        c = poly.mean(axis=0)
        ang = np.arctan2(poly[:, 1] - c[1], poly[:, 0] - c[0])
        poly = poly[np.argsort(ang)]
        shr = c + (poly - c) * 0.93
        col = jit((198, 218, 230), rs, 6)
        T.poly([tuple(p) for p in shr], fill=col, outline=ink, width=3.0)
        inner = c + (poly - c) * 0.82
        T.line([tuple(p) for p in inner[: max(2, len(inner) // 2)]], (224, 238, 246), 2.0)
        cells.append((c, shr))
        for _ in range(3):
            a = rs.rand() * 6.28
            r0 = 20 + rs.rand() * 60
            hatch(T, c[0] + math.cos(a) * r0, c[1] + math.sin(a) * r0, -0.8, rs.randint(3, 6), 22, 7, (226, 240, 248), 1.8)
        if rs.rand() < 0.75:
            T.taper(walk(c[0], c[1], rs.rand() * 6.28, rs.randint(5, 11), 16, rs, 0.6), ink, 2.2, 0.8)
        for _ in range(rs.randint(2, 5)):
            a = rs.rand() * 6.28
            r0 = rs.rand() * 80
            T.circle(c[0] + math.cos(a) * r0, c[1] + math.sin(a) * r0, 2.5 + rs.rand() * 4, outline=(150, 180, 200), width=1.4)
    for (c, shr) in cells:
        if rs.rand() < 0.6:
            x, y, r = c[0] + (rs.rand() - 0.5) * 60, c[1] + (rs.rand() - 0.5) * 60, 36 + rs.rand() * 40
            T.poly(blob_pts(x + 5, y + 6, r, rs, rough=0.35), fill=(170, 196, 214))
            rs2 = np.random.RandomState(int(x * 7 + y))
            T.poly(blob_pts(x, y, r, rs2, rough=0.35), fill=(244, 248, 251), outline=(150, 178, 198), width=1.6)
    for _ in range(40):
        T.circle(rs.rand() * N, rs.rand() * N, 1.5 + rs.rand() * 2.5, fill=(236, 244, 250))
    return T.finish(seed=seed, grain=0.035)


def floor_abyss(seed=6):
    """Royaume 5 : fond marin, dalles englouties, rides de sable, algues, etoiles de mer, bulles."""
    rs = np.random.RandomState(seed)
    T = Tile(N, 2, (72, 132, 146))
    ink = (18, 46, 60)
    for _ in range(11):                                        # dalles d'une cite engloutie
        x, y, r = rs.rand() * N, rs.rand() * N, 64 + rs.rand() * 70
        sd = int(x * 7 + y)
        T.poly(blob_pts(x + 6, y + 7, r, np.random.RandomState(sd), rough=0.16), fill=(46, 98, 114))
        T.poly(blob_pts(x, y, r, np.random.RandomState(sd), rough=0.16), fill=jit((122, 176, 180), rs, 6), outline=ink, width=3.0)
        T.taper(walk(x, y, rs.rand() * 6.28, rs.randint(5, 10), 15, rs, 0.6), ink, 2.2, 0.8)
        if rs.rand() < 0.6:
            rune(T, rs.randint(0, 8), x + (rs.rand() - 0.5) * 30, y + (rs.rand() - 0.5) * 30, 26 + rs.rand() * 14, (40, 150, 160), 3.0, rs.rand() * 6.28)
    for _ in range(54):                                        # rides de sable
        hatch(T, rs.rand() * N, rs.rand() * N, 0.2 + rs.rand() * 0.25, rs.randint(3, 6), 44 + rs.rand() * 44, 11, (100, 158, 168), 2.0)
    for _ in range(26):                                        # touffes d'algues
        x, y = rs.rand() * N, rs.rand() * N
        for k in range(4):
            T.taper(walk(x + rs.randn() * 9, y + rs.randn() * 6, -1.57 + rs.randn() * 0.5, rs.randint(4, 8), 11, rs, 0.5), jit((36, 124, 96), rs, 10), 3.2, 0.8)
    for _ in range(14):                                        # etoiles de mer
        x, y, a0, L = rs.rand() * N, rs.rand() * N, rs.rand() * 6.28, 14 + rs.rand() * 8
        col = jit((236, 132, 92), rs, 10)
        for k in range(5):
            a = a0 + k * 1.2566
            T.taper([(x, y), (x + math.cos(a) * L, y + math.sin(a) * L)], col, 6.0, 1.2)
        T.circle(x, y, 4, fill=(250, 190, 150))
    for _ in range(26):                                        # coquillages
        x, y = rs.rand() * N, rs.rand() * N
        T.circle(x, y, 5 + rs.rand() * 4, fill=(228, 216, 204), outline=ink, width=1.6)
    for _ in range(70):                                        # bulles
        T.circle(rs.rand() * N, rs.rand() * N, 2 + rs.rand() * 5, outline=(190, 234, 240), width=1.5)
    return T.finish(seed=seed, grain=0.035)


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    todo = (floor_runes, floor_forest, floor_corrupt, floor_sand, floor_ice, floor_abyss)
    only = int(sys.argv[1]) if len(sys.argv) > 1 else -1
    for i, f in enumerate(todo):
        if only >= 0 and i != only:
            continue
        im = f()
        im.save(os.path.join(OUT, 'f%d.jpg' % i), quality=88)
        print('floor', i, im.size)
