"""Genere les sprites d'effets (traits, eclats, taches d'encre, cercles...) dans assets/fx. Blancs : teintes par le jeu."""
import os, math
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from draw2d import *

OUT = os.path.join(os.path.dirname(__file__), '..', 'app', 'src', 'main', 'assets', 'fx')
W = (255, 255, 255, 255)
K = (16, 16, 20, 255)


def save(im, name):
    im.save(os.path.join(OUT, name + '.png'))


def radial(n, fn):
    y, x = np.mgrid[0:n, 0:n].astype(np.float32)
    r = np.hypot(x - n / 2 + 0.5, y - n / 2 + 0.5) / (n / 2)
    return fn(np.clip(r, 0, 1))


def white_alpha(a):
    out = np.zeros(a.shape + (4,), np.uint8)
    out[..., :3] = 255
    out[..., 3] = (np.clip(a, 0, 1) * 255 + 0.5).astype(np.uint8)
    return Image.fromarray(out)


def P(d, pts, s, fill=W):
    d.polygon([(x * s, y * s) for x, y in pts], fill=fill)


def L(d, pts, s, w, fill=W):
    q = [(x * s, y * s) for x, y in pts]
    d.line(q, fill=fill, width=max(1, int(w * s)), joint='curve')
    r = w * s / 2
    for (x, y) in (q[0], q[-1]):
        d.ellipse([x - r, y - r, x + r, y + r], fill=fill)


def taper(d, pts, s, w0, w1, fill=W):
    n = len(pts) - 1
    for i in range(n):
        L(d, [pts[i], pts[i + 1]], s, w0 + (w1 - w0) * i / max(1, n - 1), fill)


def main():
    os.makedirs(OUT, exist_ok=True)
    rs = np.random.RandomState(7)
    save(white_alpha(radial(128, lambda r: (1 - r) ** 2.2)), 'glow')
    save(white_alpha(radial(48, lambda r: np.clip((0.9 - r) * 12, 0, 1))), 'dot')
    # trait effile
    im, d, s = sprite(160)
    pts = [(4, 80)] + [(4 + 152 * t, 80 - 15 * math.sin(math.pi * t) ** 0.8) for t in np.linspace(0.02, 0.98, 24)] + [(156, 80)] + \
          [(4 + 152 * t, 80 + 15 * math.sin(math.pi * t) ** 0.8) for t in np.linspace(0.98, 0.02, 24)]
    P(d, pts, s)
    save(down(im).crop((0, 60, 160, 100)), 'streak')
    # etincelle a 4 branches
    im, d, s = sprite(96)
    pts = []
    for i in range(8):
        a = i * math.pi / 4
        r = 46 if i % 2 == 0 else 7
        if i % 4 == 2:
            r = 30
        pts.append((48 + r * math.cos(a), 48 + r * math.sin(a)))
    P(d, pts, s)
    save(down(im), 'star')
    # taches d'encre
    for k in range(3):
        im, d, s = sprite(128)
        P(d, blob_pts(64, 64, 30, rs, rough=0.5), s)
        for i in range(rs.randint(7, 11)):
            a = rs.rand() * 6.28
            r1 = 34 + rs.rand() * 24
            wdt = 0.16 + rs.rand() * 0.2
            P(d, [(64 + 20 * math.cos(a - wdt), 64 + 20 * math.sin(a - wdt)), (64 + r1 * math.cos(a), 64 + r1 * math.sin(a)),
                  (64 + 20 * math.cos(a + wdt), 64 + 20 * math.sin(a + wdt))], s)
            if rs.rand() < 0.7:
                rr = 2 + rs.rand() * 4
                cx, cy = 64 + (r1 + 6) * math.cos(a), 64 + (r1 + 6) * math.sin(a)
                d.ellipse([(cx - rr) * s, (cy - rr) * s, (cx + rr) * s, (cy + rr) * s], fill=W)
        save(down(im, wobble=1.2, seed=k), 'splat%d' % k)
    # eclat
    im, d, s = sprite(96)
    P(d, [(4, 50), (40, 38), (92, 46), (44, 58)], s)
    save(down(im).crop((0, 32, 96, 64)), 'shard')
    # cercles traces a la main
    for k in range(2):
        im, d, s = sprite(256)
        pts = []
        ph = rs.rand() * 6.28
        for i in range(101):
            a = ph + 2 * math.pi * i / 96
            r = 112 + 4 * math.sin(3 * a + k) + 2.5 * math.sin(7 * a)
            pts.append((128 + r * math.cos(a), 128 + r * math.sin(a)))
        for i in range(len(pts) - 1):
            w = 5 + 3.5 * math.sin(i * 0.11 + k * 2) + (2 if i % 17 < 9 else 0)
            L(d, [pts[i], pts[i + 1]], s, max(2, w))
        save(down(im, wobble=1.0, seed=10 + k), 'ring%d' % k)
    # nuage a plat
    im, d, s = sprite(128)
    for (x, y, r) in ((44, 72, 28), (70, 60, 34), (92, 76, 24), (60, 84, 26), (82, 88, 22), (34, 86, 16)):
        d.ellipse([(x - r) * s, (y - r) * s, (x + r) * s, (y + r) * s], fill=W)
    save(down(im, wobble=1.0, seed=3), 'puff')
    # goutte
    im, d, s = sprite(48)
    P(d, [(24, 4), (34, 24), (36, 32), (32, 41), (24, 44), (16, 41), (12, 32), (14, 24)], s)
    save(down(im), 'drop')
    # fragment
    im, d, s = sprite(48)
    P(d, [(10, 14), (30, 6), (42, 22), (34, 40), (12, 36)], s)
    save(down(im), 'chip')
    # flammes
    for k, pts in enumerate(([(48, 6), (60, 36), (74, 30), (80, 70), (70, 104), (48, 122), (26, 104), (16, 72), (24, 44), (36, 56)],
                             [(42, 8), (52, 40), (68, 20), (82, 64), (74, 100), (50, 122), (24, 108), (14, 78), (22, 52), (32, 66)])):
        im, d, s = sprite(128)
        P(d, pts, s)
        save(down(im, wobble=1.5, seed=20 + k).crop((0, 0, 96, 128)), 'flame%d' % k)
    # runes
    for k, strokes in enumerate(RUNES):
        im, d, s = sprite(64)
        for st in strokes:
            L(d, [(8 + u * 48, 8 + v * 48) for u, v in st], s, 6)
        save(down(im, wobble=0.6, seed=30 + k), 'rune%d' % k)
    # tourbillon
    im, d, s = sprite(256)
    for arm in range(3):
        pts = []
        for i in range(60):
            t = i / 59
            a = arm * 2.094 + t * 5.4
            r = 12 + 104 * t
            pts.append((128 + r * math.cos(a), 128 + r * math.sin(a)))
        taper(d, pts, s, 3, 13)
    save(down(im, wobble=1.0, seed=40), 'swirl')
    # fissures (encre)
    im, d, s = sprite(256)
    for i in range(9):
        a = i * 0.7 + rs.rand() * 0.3
        p = walk(128, 128, a, 9, 12 + rs.rand() * 3, rs, 0.45)
        taper(d, p, s, 6, 1.2, K)
        if rs.rand() < 0.8:
            taper(d, walk(p[4][0], p[4][1], a + 0.8, 5, 9, rs, 0.5), s, 3, 1, K)
    save(down(im), 'crack')
    # tache (brulure, flaque)
    im, d, s = sprite(256)
    P(d, blob_pts(128, 128, 92, rs, rough=0.35), s)
    for i in range(7):
        a = rs.rand() * 6.28
        rr = 6 + rs.rand() * 12
        cx, cy = 128 + 110 * math.cos(a), 128 + 110 * math.sin(a)
        d.ellipse([(cx - rr) * s, (cy - rr) * s, (cx + rr) * s, (cy + rr) * s], fill=W)
    save(down(im, wobble=1.5, seed=50), 'blot')
    # givre
    im, d, s = sprite(256)
    P(d, blob_pts(128, 128, 50, rs, rough=0.3), s)
    for i in range(22):
        a = i * 6.28 / 22 + rs.rand() * 0.1
        r1 = 70 + rs.rand() * 50
        P(d, [(128 + 44 * math.cos(a - 0.14), 128 + 44 * math.sin(a - 0.14)), (128 + r1 * math.cos(a), 128 + r1 * math.sin(a)),
              (128 + 44 * math.cos(a + 0.14), 128 + 44 * math.sin(a + 0.14))], s)
    save(down(im), 'frost')
    # cercle magique
    im, d, s = sprite(512, 2)
    for (r, w) in ((238, 7), (214, 3), (150, 4)):
        pts = [(256 + r * math.cos(2 * math.pi * i / 120), 256 + r * math.sin(2 * math.pi * i / 120)) for i in range(121)]
        L(d, pts, s, w)
    for k in range(7):
        a0, a1 = k * 2 * math.pi / 7 - 1.571, ((k + 3) % 7) * 2 * math.pi / 7 - 1.571
        L(d, [(256 + 150 * math.cos(a0), 256 + 150 * math.sin(a0)), (256 + 150 * math.cos(a1), 256 + 150 * math.sin(a1))], s, 3)
    for k in range(12):
        a = k * 2 * math.pi / 12
        cx, cy = 256 + 183 * math.cos(a), 256 + 183 * math.sin(a)
        for st in RUNES[k % 8]:
            pts = []
            for (u, v) in st:
                px, py = (u - 0.5) * 34, (v - 0.5) * 34
                pts.append((cx + px * math.cos(a + 1.571) - py * math.sin(a + 1.571), cy + px * math.sin(a + 1.571) + py * math.cos(a + 1.571)))
            L(d, pts, s, 3.5)
    save(down(im, 2, wobble=1.2, seed=60), 'circle')
    # faisceau
    y, x = np.mgrid[0:256, 0:64].astype(np.float32)
    a = np.clip(1 - np.abs(x - 31.5) / 26, 0, 1) ** 0.8 * np.clip(y / 110, 0, 1) ** 1.2
    save(white_alpha(a), 'beam')
    # fleche
    im, d, s = sprite(64)
    P(d, [(10, 12), (56, 32), (10, 52), (22, 32)], s)
    save(down(im), 'arrow')
    # ombre
    y, x = np.mgrid[0:48, 0:96].astype(np.float32)
    r = np.hypot((x - 47.5) / 46, (y - 23.5) / 22)
    o = np.zeros((48, 96, 4), np.uint8)
    o[..., 3] = (np.clip((1 - r) * 5, 0, 1) * 96).astype(np.uint8)
    save(Image.fromarray(o), 'shadow')
    # vignette
    v = radial(256, lambda r: np.clip((r - 0.45) / 0.55, 0, 1) ** 1.8)
    o = np.zeros((256, 256, 4), np.uint8)
    o[..., 3] = (v * 215).astype(np.uint8)
    save(Image.fromarray(o), 'vignette')
    # croissant (vague)
    im, d, s = sprite(256)
    out_pts = [(128 + 118 * math.cos(a), 150 + 118 * math.sin(a)) for a in np.linspace(math.pi * 1.12, math.pi * 1.88, 40)]
    in_pts = [(128 + 112 * math.cos(a), 176 + 104 * math.sin(a)) for a in np.linspace(math.pi * 1.88, math.pi * 1.12, 40)]
    P(d, out_pts + in_pts, s)
    save(down(im, wobble=1.0, seed=70).crop((0, 16, 256, 144)), 'slash')
    # feuille
    im, d, s = sprite(32)
    P(d, [(3, 16), (12, 8), (22, 8), (29, 16), (22, 24), (12, 24)], s)
    save(down(im), 'leaf')
    # objets a ramasser (colores)
    im, d, s = sprite(48)
    P(d, [(24, 3), (41, 24), (24, 45), (7, 24)], s, K)
    P(d, [(24, 9), (36, 24), (24, 39), (12, 24)], s, W)
    P(d, [(24, 9), (30, 24), (24, 39), (12, 24)], s, (214, 214, 214, 255))
    save(down(im), 'xp')
    im, d, s = sprite(48)
    d.ellipse([4 * s, 4 * s, 44 * s, 44 * s], fill=K)
    d.ellipse([8 * s, 8 * s, 40 * s, 40 * s], fill=(236, 190, 76, 255))
    d.ellipse([13 * s, 13 * s, 35 * s, 35 * s], fill=(250, 214, 110, 255))
    L(d, [(24, 16), (24, 32)], s, 4, (160, 110, 30, 255))
    save(down(im), 'coin')
    im, d, s = sprite(48)
    hp = [(24, 42), (6, 24), (6, 14), (13, 7), (20, 8), (24, 14), (28, 8), (35, 7), (42, 14), (42, 24)]
    P(d, hp, s, K)
    P(d, [(24 + (x - 24) * 0.78, 25 + (y - 25) * 0.76) for x, y in hp], s, (226, 78, 84, 255))
    save(down(im), 'heart')
    im, d, s = sprite(48)
    P(d, [(24, 3), (42, 18), (24, 45), (6, 18)], s, K)
    P(d, [(24, 8), (37, 19), (24, 39), (11, 19)], s, (56, 200, 176, 255))
    P(d, [(24, 8), (30, 19), (24, 39), (11, 19)], s, (120, 232, 212, 255))
    save(down(im), 'gem')
    im, d, s = sprite(48)
    d.arc([8 * s, 6 * s, 40 * s, 38 * s], 180, 360, fill=K, width=14 * s)
    d.rectangle([8 * s, 22 * s, 22 * s, 42 * s], fill=K)
    d.rectangle([26 * s, 22 * s, 40 * s, 42 * s], fill=K)
    d.arc([11 * s, 9 * s, 37 * s, 35 * s], 180, 360, fill=(224, 84, 84, 255), width=8 * s)
    d.rectangle([11 * s, 22 * s, 19 * s, 34 * s], fill=(224, 84, 84, 255))
    d.rectangle([29 * s, 22 * s, 37 * s, 34 * s], fill=(224, 84, 84, 255))
    d.rectangle([11 * s, 34 * s, 19 * s, 40 * s], fill=(236, 236, 230, 255))
    d.rectangle([29 * s, 34 * s, 37 * s, 40 * s], fill=(236, 236, 230, 255))
    save(down(im), 'magnet')
    im, d, s = sprite(96)
    P(d, [(10, 40), (86, 40), (86, 82), (10, 82)], s, K)
    P(d, [(14, 44), (82, 44), (82, 78), (14, 78)], s, (120, 82, 50, 255))
    P(d, [(8, 40), (16, 18), (80, 18), (88, 40)], s, K)
    P(d, [(14, 38), (20, 23), (76, 23), (82, 38)], s, (150, 104, 62, 255))
    for x in (26, 66):
        P(d, [(x, 22), (x + 6, 22), (x + 6, 78), (x, 78)], s, (232, 184, 74, 255))
    P(d, [(40, 34), (56, 34), (56, 52), (48, 58), (40, 52)], s, K)
    P(d, [(43, 37), (53, 37), (53, 50), (48, 54), (43, 50)], s, (250, 214, 110, 255))
    save(down(im, wobble=0.8, seed=80), 'chest')
    print('fx ok', len(os.listdir(OUT)))


if __name__ == '__main__':
    main()
