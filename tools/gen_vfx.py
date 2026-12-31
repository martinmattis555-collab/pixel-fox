"""Genere les effets peints des sorts (explosions animees, projectiles, zones) dans assets/vfx.
Contrairement a assets/fx (silhouettes blanches teintees par le jeu), ces images portent deja leurs couleurs et leur volume."""
import os, math
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from scipy.ndimage import gaussian_filter, map_coordinates
from draw2d import tnoise

OUT = os.path.join(os.path.dirname(__file__), '..', 'app', 'src', 'main', 'assets', 'vfx')

# degrades par element, du bord froid au coeur blanc : feu, glace, foudre, eau, terre, ombre, lumiere, arcane
RAMP = [
    [(0, (74, 66, 68)), (0.2, (128, 36, 16)), (0.42, (235, 84, 16)), (0.66, (255, 176, 44)), (0.86, (255, 236, 150)), (1, (255, 255, 240))],
    [(0, (36, 84, 150)), (0.3, (84, 160, 228)), (0.6, (156, 222, 250)), (0.85, (224, 247, 255)), (1, (255, 255, 255))],
    [(0, (92, 70, 170)), (0.3, (236, 170, 40)), (0.6, (255, 226, 96)), (0.85, (255, 248, 200)), (1, (255, 255, 255))],
    [(0, (18, 52, 140)), (0.3, (36, 112, 214)), (0.6, (88, 176, 244)), (0.85, (190, 234, 255)), (1, (255, 255, 255))],
    [(0, (52, 38, 28)), (0.3, (112, 82, 54)), (0.6, (172, 134, 92)), (0.85, (222, 198, 158)), (1, (250, 240, 222))],
    [(0, (16, 6, 30)), (0.3, (66, 28, 116)), (0.6, (138, 78, 220)), (0.85, (204, 164, 255)), (1, (246, 236, 255))],
    [(0, (170, 108, 30)), (0.3, (240, 190, 80)), (0.6, (255, 232, 150)), (0.85, (255, 250, 218)), (1, (255, 255, 255))],
    [(0, (60, 16, 104)), (0.3, (160, 44, 206)), (0.6, (228, 108, 244)), (0.85, (250, 200, 255)), (1, (255, 255, 255))],
]


def grid(w, h):
    x = (np.arange(w) + 0.5) / w * 2 - 1
    y = (np.arange(h) + 0.5) / h * 2 - 1
    return np.meshgrid(x.astype(np.float32), y.astype(np.float32))


def ramp(t, stops):
    t = np.clip(t, 0, 1)
    pos = [p for p, _ in stops]
    return np.stack([np.interp(t, pos, [c[k] for _, c in stops]) for k in range(3)], axis=-1)


def smooth(e0, e1, x):
    t = np.clip((x - e0) / (e1 - e0), 0, 1)
    return t * t * (3 - 2 * t)


def noise(w, h, seed, beta=2.2):
    n = 1
    while n < max(w, h):
        n *= 2
    return tnoise(n, beta, seed)[:h, :w].astype(np.float32)


def angnoise(th, seed, freq, sharp=1.0):
    """Bruit periodique le long de l'angle (0..1), pour des pointes et des rayons."""
    rs = np.random.RandomState(seed)
    v = np.zeros_like(th)
    for k in range(1, 7):
        v += rs.rand() * np.sin(th * (freq * k) + rs.rand() * 6.283) / k ** 0.6
    v = (v - v.min()) / (v.max() - v.min() + 1e-9)
    return np.clip((v - 0.5) * sharp + 0.5, 0, 1)


def save(rgb, a, name):
    a = np.clip(a, 0, 1)
    im = np.zeros(a.shape + (4,), np.uint8)
    im[..., :3] = np.clip(rgb, 0, 255).astype(np.uint8)
    im[..., 3] = (a * 255 + 0.5).astype(np.uint8)
    im[im[..., 3] == 0] = 0
    Image.fromarray(im).save(os.path.join(OUT, name + '.png'), optimize=True)


def canvas(w, h, ss=4):
    im = Image.new('L', (w * ss, h * ss), 0)
    return im, ImageDraw.Draw(im), ss


def arr(im, ss=4):
    a = np.asarray(im).astype(np.float32) / 255
    h, w = a.shape[0] // ss, a.shape[1] // ss
    return a.reshape(h, ss, w, ss).mean(axis=(1, 3))


# ---------------------------------------------------------------------------------------------- explosions animees
# billow : bords en volutes, spike : pointes radiales, ring : creuse le centre avec le temps, cool : refroidissement
BOOM = [
    dict(billow=0.75, spike=0.0, freq=5, ring=0.0, cool=0.95, erode=1.15, tex=0.5, heat=1.3, thin=0.7),  # feu : boule puis fumee
    dict(billow=0.15, spike=0.6, freq=9, ring=0.5, cool=0.55, erode=0.5, tex=0.25, heat=1.15),    # glace : eclats en etoile
    dict(billow=0.2, spike=0.75, freq=11, ring=0.35, cool=0.6, erode=0.7, tex=0.3, heat=1.25),    # foudre : arcs
    dict(billow=0.45, spike=0.3, freq=7, ring=0.85, cool=0.5, erode=0.75, tex=0.4, heat=1.0),     # eau : couronne
    dict(billow=0.85, spike=0.0, freq=5, ring=0.3, cool=0.8, erode=0.9, tex=0.55, heat=0.9),      # terre : poussiere
    dict(billow=0.8, spike=0.2, freq=6, ring=0.6, cool=0.75, erode=0.9, tex=0.5, heat=1.0),       # ombre : volutes
    dict(billow=0.1, spike=0.8, freq=8, ring=0.45, cool=0.45, erode=0.4, tex=0.15, heat=1.3),     # lumiere : rayons
    dict(billow=0.35, spike=0.45, freq=6, ring=0.7, cool=0.6, erode=0.6, tex=0.35, heat=1.15),    # arcane : anneau
]
FRAMES = 6


def boom(e, n=128):
    p = BOOM[e]
    x, y = grid(n, n)
    r = np.hypot(x, y)
    th = np.arctan2(y, x)
    n1 = noise(n, n, 100 + e * 7, 2.6)
    n2 = noise(n, n, 101 + e * 7, 1.9)
    sp = angnoise(th, 300 + e, p['freq'], 2.2)
    for k in range(FRAMES):
        a = k / (FRAMES - 1.0)
        R = (0.3 + 0.62 * (1 - (1 - a) ** 2.2)) / (1 + p['billow'] * 0.42)      # les volutes restent dans le cadre
        edge = R * (1 - p['spike'] * 0.55 + p['spike'] * 0.55 * sp) * (1 + p['billow'] * (n1 - 0.5))
        d = np.clip(1 - r / np.maximum(edge, 1e-3), 0, 1)
        body = d ** 0.65
        if p['ring'] > 0:
            rr = r / np.maximum(edge, 1e-3)
            ringb = np.exp(-((rr - 0.72) / 0.22) ** 2)
            body = body * (1 - p['ring'] * a) + ringb * p['ring'] * a
        heat = np.clip(body * (p['heat'] - a * p['cool']) + (n2 - 0.5) * p['tex'], 0, 1)
        al = smooth(0.0, 0.3, body - a * p['erode'] * n2 * 0.95)
        al *= np.clip((1.12 - a) * 3.0, 0, 1) * np.clip((0.98 - r) * 12, 0, 1)
        al *= 1 - p.get('thin', 0.25) * a ** 1.5                  # la fumee s'eclaircit en vieillissant
        rgb = ramp(heat, RAMP[e])
        if e == 2:
            # arcs electriques blancs, differents a chaque image
            im, dr, ss = canvas(n, n)
            rs = np.random.RandomState(40 + k)
            for j in range(7):
                an = j * 0.9 + rs.rand() * 0.5 + k * 0.37
                px, py = n / 2, n / 2
                L = R * n / 2 * (0.75 + 0.35 * rs.rand())
                pts = [(px * ss, py * ss)]
                for q in range(1, 7):
                    u = q / 6.0
                    off = (rs.rand() - 0.5) * 16 * (1 if q < 6 else 0.3)
                    pts.append(((px + math.cos(an) * L * u - math.sin(an) * off) * ss, (py + math.sin(an) * L * u + math.cos(an) * off) * ss))
                dr.line(pts, fill=255, width=int(2.2 * ss))
            core = arr(im)
            glow = np.clip(gaussian_filter(core, 2.5) * 2.2, 0, 1)
            fade = np.clip((1.05 - a) * 1.6, 0, 1)
            rgb = rgb * (1 - glow[..., None] * fade) + np.array([255, 244, 170]) * glow[..., None] * fade
            rgb = rgb * (1 - core[..., None] * fade) + 255 * core[..., None] * fade
            al = np.maximum(al, np.maximum(glow * 0.85, core) * fade)
        save(rgb, al, 'boom%d_%d' % (e, k))


# ---------------------------------------------------------------------------------------------- projectiles
def teardrop(w, h, stops, seed, head=0.58, name='bolt', flick=0.5, hot=1.25):
    """Projectile qui file vers la droite : tete ronde et brulante, queue qui s'effile vers la gauche."""
    x, y = grid(w, h)
    asp = w / float(h)
    n = noise(w, h, seed, 2.0)
    hx = head
    rh = np.hypot((x - hx) * asp, y) / 0.78
    headv = np.clip(1 - rh, 0, 1)
    t = np.clip((hx - x) / (hx + 1), 0, 1)                    # 0 a la tete, 1 au bout de la queue
    wid = 0.7 * (1 - t) ** 1.25 + 0.02
    tail = np.clip(1 - np.abs(y + (n - 0.5) * flick * t) / wid, 0, 1) * (1 - t) ** 0.8 * (x < hx)
    v = np.maximum(headv ** 0.8, tail * 0.9)
    heat = np.clip(v * hot + (n - 0.5) * 0.35 * (0.3 + t), 0, 1)
    al = smooth(0.02, 0.38, v - t * n * 0.45)
    save(ramp(heat, stops), al, name)


def ice_lance(w=192, h=64):
    """Pic de glace a facettes, pointe vers la droite."""
    ss = 4
    im = Image.new('RGBA', (w * ss, h * ss), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    tip, tail, mid = (w - 4, h / 2), (6, h / 2), (w * 0.34, h / 2)
    top, bot = (w * 0.3, h * 0.14), (w * 0.3, h * 0.86)
    S = lambda pts: [(px * ss, py * ss) for px, py in pts]
    d.polygon(S([tail, top, tip, bot]), fill=(48, 110, 190, 255))
    d.polygon(S([tail, top, mid]), fill=(120, 196, 240, 255))
    d.polygon(S([top, tip, mid]), fill=(214, 244, 255, 255))
    d.polygon(S([tail, mid, bot]), fill=(70, 140, 214, 255))
    d.polygon(S([mid, tip, bot]), fill=(132, 204, 246, 255))
    d.line(S([tail, mid, tip]), fill=(255, 255, 255, 255), width=int(1.6 * ss))
    d.line(S([top, mid, bot]), fill=(240, 252, 255, 230), width=int(1.0 * ss))
    d.line(S([tail, top, tip, bot, tail]), fill=(26, 70, 150, 255), width=int(1.4 * ss))
    a = np.asarray(im).astype(np.float32)
    a = a.reshape(h, ss, w, ss, 4).mean(axis=(1, 3))
    al = a[..., 3] / 255
    rgb = a[..., :3] / np.maximum(al[..., None], 1e-4)
    glow = np.clip(gaussian_filter(al, 4) * 1.3, 0, 1) * 0.55
    rgb = np.where(al[..., None] > 0.02, rgb, np.array([150, 220, 255]))
    save(rgb, np.maximum(al, glow), 'lance')


def crystal(name, cols, seed, w=128, h=128):
    """Gerbe de pointes a facettes qui sortent du sol (glace ou pierre)."""
    ss = 4
    rs = np.random.RandomState(seed)
    im = Image.new('RGBA', (w * ss, h * ss), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    dark, mid, light, edge, hi = cols
    spikes = [(-0.62, 0.5, 0.16), (0.6, 0.56, 0.17), (-0.3, 0.76, 0.2), (0.3, 0.82, 0.2), (0.0, 1.0, 0.24)]
    for (lean, length, wd) in spikes:
        bx, by = w / 2 + lean * w * 0.2, h - 8
        ang = -math.pi / 2 + lean * 0.75 + (rs.rand() - 0.5) * 0.08
        L = length * (h - 22)
        tx, ty = bx + math.cos(ang) * L, by + math.sin(ang) * L
        nx, ny = -math.sin(ang), math.cos(ang)
        hw = wd * w * 0.5
        kx, ky = bx + math.cos(ang) * L * 0.3, by + math.sin(ang) * L * 0.3        # epaule du cristal
        l1, r1 = (bx + nx * hw * 0.7, by + ny * hw * 0.7), (bx - nx * hw * 0.7, by - ny * hw * 0.7)
        l2, r2 = (kx + nx * hw, ky + ny * hw), (kx - nx * hw, ky - ny * hw)
        S = lambda pts: [(px * ss, py * ss) for px, py in pts]
        d.polygon(S([l1, l2, (tx, ty), (kx, ky), (bx, by)]), fill=dark + (255,))
        d.polygon(S([r1, r2, (tx, ty), (kx, ky), (bx, by)]), fill=light + (255,))
        d.polygon(S([l2, (tx, ty), (kx, ky)]), fill=mid + (255,))
        d.line(S([(bx, by), (kx, ky), (tx, ty)]), fill=hi + (255,), width=int(1.3 * ss))
        d.line(S([l1, l2, (tx, ty), r2, r1]), fill=edge + (255,), width=int(1.3 * ss))
    a = np.asarray(im).astype(np.float32).reshape(h, ss, w, ss, 4).mean(axis=(1, 3))
    al = a[..., 3] / 255
    rgb = a[..., :3] / np.maximum(al[..., None], 1e-4)
    save(rgb, al, name)


def meteor(n=128):
    """Roche en fusion : relief eclaire, plaques sombres, fissures incandescentes."""
    x, y = grid(n, n)
    r = np.hypot(x, y)
    th = np.arctan2(y, x)
    edge = 0.78 * (0.88 + 0.2 * angnoise(th, 5, 3, 1.0))
    inside = smooth(0.0, 0.05, edge - r)
    hgt = np.sqrt(np.clip(1 - (r / np.maximum(edge, 1e-3)) ** 2, 0, 1)) + (noise(n, n, 11, 3.2) - 0.5) * 0.35
    gy, gx = np.gradient(gaussian_filter(hgt, 1.2))
    lit = np.clip(0.5 - gx * 16 - gy * 20, 0, 1)
    rock = ramp(lit, [(0, (20, 14, 16)), (0.45, (70, 52, 48)), (0.8, (138, 110, 94)), (1, (200, 176, 152))])
    d1, d2 = cells(n, 12, 14)
    glow = smooth(0.07, 0.0, d2 - d1) * inside
    rim = smooth(0.6, 1.0, r / np.maximum(edge, 1e-3)) * np.clip(0.45 + x * 0.7 + y * 0.5, 0, 1)
    hot = np.clip(glow + rim * 0.9, 0, 1)
    rgb = rock * (1 - hot[..., None]) + ramp(0.4 + hot * 0.55, RAMP[0]) * hot[..., None]
    save(rgb, inside, 'meteor')


def bolt(k, w=96, h=384):
    """Eclair qui tombe du ciel, avec ses branches et son halo."""
    rs = np.random.RandomState(60 + k)
    im, d, ss = canvas(w, h)
    im2, d2, _ = canvas(w, h)

    def fork(x0, y0, x1, y1, wd, depth):
        pts = [(x0, y0), (x1, y1)]
        for _ in range(5):
            q = [pts[0]]
            for i in range(len(pts) - 1):
                (ax, ay), (bx, by) = pts[i], pts[i + 1]
                L = math.hypot(bx - ax, by - ay)
                mx, my = (ax + bx) / 2 + (rs.rand() - 0.5) * L * 0.36, (ay + by) / 2 + (rs.rand() - 0.5) * L * 0.1
                q += [(mx, my), (bx, by)]
            pts = q
        d.line([(px * ss, py * ss) for px, py in pts], fill=255, width=max(1, int(wd * ss)), joint='curve')
        d2.line([(px * ss, py * ss) for px, py in pts], fill=255, width=max(1, int(wd * 0.45 * ss)), joint='curve')
        if depth > 0:
            for _ in range(2 + depth):
                i = rs.randint(len(pts) // 5, len(pts) - 4)
                bx, by = pts[i]
                ang = math.pi / 2 + (rs.rand() - 0.5) * 2.0
                L = (h - by) * (0.2 + 0.3 * rs.rand())
                ex = min(w - 6, max(6, bx + math.cos(ang) * L))
                fork(bx, by, ex, min(h - 4, by + abs(math.sin(ang)) * L), wd * 0.5, depth - 1)

    fork(w / 2 + (rs.rand() - 0.5) * 30, 2, w / 2, h - 6, 4.2, 2)
    core, hotc = arr(im), arr(im2)
    g1 = np.clip(gaussian_filter(core, 6) * 2.6, 0, 1)
    g2 = np.clip(gaussian_filter(core, 2) * 1.6, 0, 1)
    rgb = np.zeros((h, w, 3), np.float32) + np.array([120, 110, 255])
    rgb = rgb * (1 - g2[..., None]) + np.array([255, 236, 140]) * g2[..., None]
    rgb = rgb * (1 - core[..., None]) + np.array([255, 252, 220]) * core[..., None]
    rgb = rgb * (1 - hotc[..., None]) + 255 * hotc[..., None]
    x, y = grid(w, h)
    edge = smooth(1.0, 0.55, np.abs(x)) * smooth(-1.0, -0.82, y)                 # aucun bord visible autour de l'image
    save(rgb, np.maximum(np.maximum(g1 * 0.42, g2 * 0.9), core) * edge, 'bolt%d' % k)


def wave(n=256):
    """Lame d'eau en croissant, ecume sur la crete, qui avance vers la droite."""
    x, y = grid(n, n)
    cx = -0.25
    r = np.hypot(x - cx, y)
    th = np.arctan2(y, x - cx)
    ns = noise(n, n, 21, 2.0)
    span = np.clip(1 - (np.abs(th) / 1.02) ** 2.4, 0, 1)
    outer = 1.12 + (ns - 0.5) * 0.06
    thick = 0.66 * span + 0.01
    u = (outer - r) / thick                                   # 0 a la crete, 1 au creux
    body = smooth(0.0, 0.07, u) * smooth(1.0, 0.55, u) * smooth(0.0, 0.2, span)
    foam = smooth(0.36, 0.0, u + (ns - 0.5) * 0.5) * body
    lines = (0.5 + 0.5 * np.sin(th * 46 + ns * 7)) ** 3 * 0.35
    heat = np.clip(0.18 + 0.5 * (1 - u) + lines + (ns - 0.5) * 0.25, 0, 1) * (1 - foam) + foam
    save(ramp(heat, RAMP[3]), np.clip(body * (0.72 + 0.4 * foam), 0, 1), 'wave')


def spiral(name, stops, seed, n=256, arms=3, twist=2.6, core=0.0, rim=0.0, hole=0.0, alpha=0.9, streak=0.0):
    """Tourbillon vu de dessus : bras en spirale, creux au centre, ecume ou lueur sur les cretes."""
    x, y = grid(n, n)
    r = np.hypot(x, y) + 1e-4
    th = np.arctan2(y, x)
    ns = noise(n, n, seed, 2.0)
    arm = 0.5 + 0.5 * np.sin(arms * th + twist * np.log(r) * 2.2 + (ns - 0.5) * 2.0)
    arm = arm ** 1.6
    fall = smooth(1.0, 0.45, r)
    v = arm * fall * smooth(hole, hole + 0.18, r)
    if streak > 0:
        v = v * (1 - streak) + streak * fall * (0.5 + 0.5 * np.sin(th * 23 + ns * 9 + np.log(r) * 14)) ** 2 * smooth(hole, hole + 0.1, r)
    heat = np.clip(0.18 + v * 0.85, 0, 1)
    al = np.clip(fall * (0.42 + 0.68 * v), 0, 1) * alpha
    rgb = ramp(heat, stops)
    if rim > 0:
        ring = np.exp(-((r - rim) / 0.035) ** 2)
        rgb = rgb * (1 - ring[..., None]) + 255 * ring[..., None]
        al = np.maximum(al, ring)
    if core > 0:
        dk = smooth(core, core * 0.82, r)
        rgb = rgb * (1 - dk[..., None]) + np.array([6, 2, 10]) * dk[..., None]
        al = np.maximum(al, dk)
    save(rgb, al, name)


def pillar(w=128, h=512):
    """Colonne de lumiere : coeur blanc, halo dore, stries qui montent, pied eclatant."""
    x, y = grid(w, h)
    n = gaussian_filter(np.random.RandomState(31).rand(h, w).astype(np.float32), (26, 1.4))
    n = (n - n.min()) / (n.max() - n.min())
    corev = np.exp(-(x / 0.2) ** 2)
    halo = np.exp(-(x / 0.6) ** 2)
    v = np.clip(corev * 0.9 + halo * (0.35 + 0.5 * n), 0, 1)
    top = smooth(-1.0, -0.45, y)
    foot = np.exp(-((y - 0.96) / 0.1) ** 2) * np.exp(-(x / 0.85) ** 2)
    v = np.clip(v * top + foot * 0.6, 0, 1)
    save(ramp(0.15 + v * 0.85, RAMP[6]), np.clip(v * 1.15, 0, 1) * smooth(1.0, 0.86, np.abs(x)), 'pillar')


def halo(n=192):
    x, y = grid(n, n)
    r = np.hypot(x, y)
    th = np.arctan2(y, x)
    ring = np.exp(-((r - 0.74) / 0.035) ** 2)
    soft = np.exp(-((r - 0.74) / 0.14) ** 2) * 0.45
    flare = np.exp(-((r - 0.74) / 0.1) ** 2) * (0.5 + 0.5 * np.cos(th * 4)) ** 8
    v = np.clip(ring + soft + flare * 0.8, 0, 1)
    save(ramp(0.25 + v * 0.75, RAMP[6]), v, 'halo')


def rays(n=256):
    x, y = grid(n, n)
    r = np.hypot(x, y)
    th = np.arctan2(y, x)
    a = angnoise(th, 77, 7, 3.2) * 0.7 + angnoise(th, 78, 19, 2.4) * 0.3
    v = np.clip(a * smooth(1.0, 0.1, r) + np.exp(-(r / 0.22) ** 2), 0, 1)
    save(ramp(0.3 + v * 0.7, RAMP[6]), v * smooth(1.0, 0.7, r), 'rays')


def dome(n=192):
    """Bulle du bouclier : bord lumineux, alveoles discretes, reflet en haut a gauche."""
    x, y = grid(n, n)
    r = np.hypot(x, y) / 0.9
    inside = smooth(1.0, 0.97, r)
    z = np.sqrt(np.clip(1 - r * r, 0, 1))
    fres = (1 - z) ** 2.2
    u, v = x / (0.35 + 0.65 * z) * 5.0, y / (0.35 + 0.65 * z) * 5.0
    hexv = np.minimum(np.minimum(np.abs(np.sin(u * 2.1)), np.abs(np.sin(u * 1.05 + v * 1.82))), np.abs(np.sin(u * 1.05 - v * 1.82)))
    cell = smooth(0.16, 0.0, hexv) * 0.55 * z
    spec = np.exp(-(((x + 0.36) / 0.3) ** 2 + ((y + 0.42) / 0.16) ** 2)) * 0.8
    val = np.clip(fres * 0.95 + cell + spec, 0, 1)
    save(ramp(0.3 + val * 0.7, RAMP[6]), np.clip(0.1 + val * 0.92, 0, 1) * inside, 'dome')


def orb(n=96):
    x, y = grid(n, n)
    r = np.hypot(x, y)
    th = np.arctan2(y, x)
    sw = 0.5 + 0.5 * np.sin(5 * th + r * 14)
    v = np.clip(np.exp(-(r / 0.32) ** 2) + smooth(0.85, 0.25, r) * (0.42 + 0.22 * sw), 0, 1)
    save(ramp(0.1 + v * 0.9, RAMP[7]), np.clip(v * 1.3, 0, 1) * smooth(0.95, 0.6, r), 'orb')


def shock(n=256):
    x, y = grid(n, n)
    r = np.hypot(x, y)
    ns = noise(n, n, 51, 2.2)
    v = np.exp(-((r - 0.84 - (ns - 0.5) * 0.03) / 0.03) ** 2) + np.exp(-((r - 0.8) / 0.1) ** 2) * 0.35 * smooth(0.86, 0.6, r)
    save(np.zeros((n, n, 3)) + 255, np.clip(v, 0, 1), 'shock')


def cells(n, seed, count):
    """Distances aux deux germes les plus proches (motif de plaques)."""
    rs = np.random.RandomState(seed)
    px, py = rs.rand(count) * 2 - 1, rs.rand(count) * 2 - 1
    x, y = grid(n, n)
    d = np.sqrt((x[..., None] - px) ** 2 + (y[..., None] - py) ** 2)
    d.sort(axis=-1)
    return d[..., 0], d[..., 1]


def blobmask(n, seed, rad=0.82, rough=0.22):
    x, y = grid(n, n)
    r = np.hypot(x, y)
    th = np.arctan2(y, x)
    edge = rad * (1 - rough + rough * angnoise(th, seed, 3, 1.0)) + (noise(n, n, seed + 1, 2.2) - 0.5) * 0.12
    return edge - r


def lava(n=192):
    """Flaque de lave : plaques de croute sombre, joints incandescents, bord qui rougeoie."""
    m = blobmask(n, 90)
    d1, d2 = cells(n, 91, 26)
    seam = smooth(0.09, 0.0, d2 - d1)
    ns = noise(n, n, 92, 2.0)
    heat = np.clip(seam * 0.95 + smooth(0.12, 0.0, m) * 0.7 + (ns - 0.5) * 0.35 + 0.18, 0, 1)
    save(ramp(heat, RAMP[0]), smooth(0.0, 0.06, m) * 0.96, 'lava')


def frostpatch(n=192):
    m = blobmask(n, 95, 0.84, 0.3)
    d1, d2 = cells(n, 96, 34)
    seam = smooth(0.035, 0.0, d2 - d1)
    ns = noise(n, n, 97, 1.6)
    spark = smooth(0.8, 0.9, ns)
    v = np.clip(0.35 + seam * 0.5 + spark * 0.6 + smooth(0.14, 0.0, m) * 0.4, 0, 1)
    save(ramp(v, RAMP[1]), smooth(0.0, 0.08, m) * (0.5 + 0.4 * np.clip(seam + spark, 0, 1)), 'frostpatch')


def sparkweb(k, n=192):
    """Sol electrise : arcs qui courent entre le centre et le bord."""
    rs = np.random.RandomState(110 + k)
    im, d, ss = canvas(n, n)
    c = n / 2
    for j in range(9):
        an = j * 0.7 + rs.rand() * 0.4
        L = c * (0.6 + 0.3 * rs.rand())
        pts = [(c * ss, c * ss)]
        for q in range(1, 8):
            u = q / 7.0
            off = (rs.rand() - 0.5) * 22
            pts.append(((c + math.cos(an) * L * u - math.sin(an) * off) * ss, (c + math.sin(an) * L * u + math.cos(an) * off) * ss))
        d.line(pts, fill=255, width=int(1.7 * ss))
    for j in range(5):
        a0 = rs.rand() * 360
        rr = c * (0.35 + 0.5 * rs.rand())
        d.arc([(c - rr) * ss, (c - rr) * ss, (c + rr) * ss, (c + rr) * ss], a0, a0 + 40 + rs.rand() * 50, fill=255, width=int(1.4 * ss))
    core = arr(im)
    g = np.clip(gaussian_filter(core, 3) * 2.2, 0, 1)
    x, y = grid(n, n)
    base = smooth(0.9, 0.3, np.hypot(x, y)) * 0.22
    rgb = np.zeros((n, n, 3)) + np.array([110, 120, 255])
    rgb = rgb * (1 - g[..., None]) + np.array([255, 236, 140]) * g[..., None]
    rgb = rgb * (1 - core[..., None]) + 255 * core[..., None]
    save(rgb, np.maximum(np.maximum(g * 0.8, core), base), 'sparkweb%d' % k)


def cloud(name, stops, seed, n=192, alpha=0.75, lo=0.1, hi=0.85):
    """Nuage en volutes (fumee, brume toxique)."""
    x, y = grid(n, n)
    r = np.hypot(x, y)
    n1, n2 = noise(n, n, seed, 2.5), noise(n, n, seed + 1, 1.8)
    d = np.clip(1 - r / (0.92 * (0.7 + 0.6 * n1)), 0, 1)
    v = d ** 0.7
    al = smooth(0.0, 0.4, v - n2 * 0.25) * alpha * np.clip((0.98 - r) * 10, 0, 1)
    save(ramp(lo + (hi - lo) * np.clip(v * 0.8 + (n2 - 0.5) * 0.5, 0, 1), stops), al, name)


def ember(n=32):
    x, y = grid(n, n)
    r = np.hypot(x, y)
    v = np.clip(np.exp(-(r / 0.28) ** 2) * 1.2 + np.exp(-(r / 0.6) ** 2) * 0.5, 0, 1)
    save(ramp(0.3 + v * 0.7, RAMP[0]), v * smooth(1.0, 0.7, r), 'ember')


def sheet():
    """Planche de controle (hors du jeu) : toutes les images sur fond de dalle grise."""
    names = sorted(f for f in os.listdir(OUT) if f.endswith('.png'))
    cell, cols = 136, 12
    rows = (len(names) + cols - 1) // cols
    im = Image.new('RGB', (cols * cell, rows * cell), (150, 156, 150))
    for i, f in enumerate(names):
        s = Image.open(os.path.join(OUT, f)).convert('RGBA')
        s.thumbnail((cell - 8, cell - 8))
        im.paste(s, ((i % cols) * cell + (cell - s.width) // 2, (i // cols) * cell + (cell - s.height) // 2), s)
    return im


def main():
    os.makedirs(OUT, exist_ok=True)
    for e in range(8):
        boom(e)
    teardrop(192, 96, RAMP[0], 3, name='fireball', flick=0.7, hot=1.3)
    teardrop(128, 48, RAMP[7], 4, name='missile', flick=0.25, hot=1.35, head=0.66)
    teardrop(128, 48, RAMP[5], 5, name='shadowbolt', flick=0.4, hot=1.05, head=0.64)
    teardrop(128, 48, RAMP[6], 6, name='lightbolt', flick=0.2, hot=1.35, head=0.66)
    ice_lance()
    crystal('crystal', ((52, 116, 196), (126, 200, 244), (220, 246, 255), (26, 70, 150), (255, 255, 255)), 1)
    crystal('rockspike', ((58, 44, 36), (118, 92, 68), (188, 160, 124), (30, 22, 20), (226, 206, 172)), 2)
    meteor()
    for k in range(3):
        bolt(k)
    wave()
    spiral('whirl', RAMP[3], 41, arms=3, twist=2.4, hole=0.06, alpha=1.0)
    spiral('vortex', RAMP[5], 42, n=192, arms=4, twist=2.0, core=0.34, rim=0.37, alpha=0.95)
    spiral('void', RAMP[7], 43, arms=2, twist=3.0, core=0.27, rim=0.3, alpha=0.95, streak=0.55)
    pillar()
    halo()
    rays()
    dome()
    orb()
    shock()
    lava()
    frostpatch()
    for k in range(2):
        sparkweb(k)
        cloud('smoke%d' % k, [(0, (24, 22, 26)), (0.5, (70, 66, 70)), (1, (130, 126, 128))], 120 + k * 3, n=128, alpha=0.7)
        cloud('miasma%d' % k, [(0, (22, 8, 40)), (0.4, (78, 34, 130)), (0.75, (120, 92, 190)), (1, (150, 210, 130))], 130 + k * 3, alpha=0.62)
    ember()


if __name__ == '__main__':
    main()
    sheet().save('/tmp/vfx_sheet.png')
    print(len(os.listdir(OUT)), 'images,', sum(os.path.getsize(os.path.join(OUT, f)) for f in os.listdir(OUT)) // 1024, 'Ko')
