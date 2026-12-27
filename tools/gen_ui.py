"""Genere les textures d'interface (panneaux dechires, coups de pinceau, taches) dans assets/ui. Blanches : teintees par le jeu."""
import os
import numpy as np
from scipy.ndimage import gaussian_filter
from draw2d import tnoise
from chalk import fibres, white

OUT = os.path.join(os.path.dirname(__file__), '..', 'app', 'src', 'main', 'assets', 'ui')
SS = 2


def noise(h, w, beta, seed):
    n = 1
    while n < max(h, w):
        n *= 2
    return tnoise(n, beta, seed)[:h, :w] - 0.5


def torn(w, h, seed, margin=30, tear=1.0, sides=(1, 1, 1, 1)):
    """Panneau dechire. sides = (haut, droite, bas, gauche) : 0 pour un bord droit qui deborde."""
    rs = np.random.RandomState(seed)
    W, H = w * SS, h * SS
    y, x = np.mgrid[0:H, 0:W].astype(np.float32)
    m = margin * SS
    big = 10000.0
    l = x - m if sides[3] else x + big
    r = (W - m) - x if sides[1] else big
    t = y - m if sides[0] else y + big
    b = (H - m) - y if sides[2] else big
    inside = np.minimum(np.minimum(l, r), np.minimum(t, b))
    cr = 14 * SS
    qx = np.maximum(m + cr - x, x - (W - m - cr)) if (sides[1] and sides[3]) else np.full_like(x, -1)
    qy = np.maximum(m + cr - y, y - (H - m - cr)) if (sides[0] and sides[2]) else np.full_like(x, -1)
    corner = (qx > 0) & (qy > 0)
    sd = -inside
    sd[corner] = np.hypot(qx[corner], qy[corner]) - cr
    n = noise(H, W, 2.0, seed) * 2 * 14 * SS * tear + noise(H, W, 1.55, seed + 1) * 2 * 16 * SS * tear + noise(H, W, 0.9, seed + 2) * 2 * 4.5 * SS
    t2 = noise(H, W, 1.5, seed + 3) + 0.5
    n += np.clip((t2 - 0.62) * 9, 0, 1) * 20 * SS * tear
    n -= np.clip((0.36 - t2) * 9, 0, 1) * 9 * SS * tear
    d = sd + n
    a = np.clip(0.5 - d / 1.5, 0, 1)
    fib = fibres(H, W, rs, SS * 10, SS * 0.7)
    zone = 7 * SS
    near = np.clip(1 + d / zone, 0, 1) ** 2
    a = a * (1 - np.clip((fib - 0.6) * 6, 0, 1) * near * 0.6)
    dust = gaussian_filter(rs.rand(H, W), SS * 0.7)
    dust = (dust - dust.mean()) / dust.std()
    a = np.maximum(a, gaussian_filter(((dust > 2.45) & (d > 0) & (d < 12 * SS)).astype(np.float32), SS * 0.5) * 2.4 * (a < 0.2))
    return np.clip(a, 0, 1)


def stroke(w, h, seed, thick=0.62):
    """Coup de pinceau horizontal : fibres, bouts effiloches."""
    rs = np.random.RandomState(seed)
    W, H = w * SS, h * SS
    y, x = np.mgrid[0:H, 0:W].astype(np.float32)
    row = gaussian_filter(rs.randn(H), SS * 1.4)
    row = row / (np.abs(row).max() + 1e-9)
    ends = 16 * SS + (row[:, None] * 0.5 + 0.5) * 34 * SS
    half = H * thick / 2 * (1 + noise(H, W, 2.4, seed)[H // 2][None, :] * 0.5)
    dy = np.abs(y - H / 2 + noise(H, W, 2.6, seed + 1)[H // 2][None, :] * 14 * SS) - half
    dxl = ends - x
    dxr = x - (W - ends)
    d = np.maximum(dy, np.maximum(dxl, dxr)) + noise(H, W, 0.5, seed + 2) * 2 * 2.5 * SS
    a = np.clip(0.5 - d / 1.5, 0, 1)
    fib = fibres(H, W, rs, SS * 26, SS * 0.6)
    edge = np.clip(1 + d / (12 * SS), 0, 1) ** 1.5
    tip = np.clip(1 - np.minimum(x - ends, (W - ends) - x) / (50 * SS), 0, 1)
    a = a * (1 - np.clip((fib - 0.5) * 6, 0, 1) * np.maximum(edge, tip) * 0.95)
    a = a * (1 - np.clip((fibres(H, W, rs, SS * 40, SS * 0.5) - 0.76) * 9, 0, 1) * 0.6)
    return np.clip(a, 0, 1)


def blot(n, seed):
    rs = np.random.RandomState(seed)
    N = n * SS
    y, x = np.mgrid[0:N, 0:N].astype(np.float32)
    ang = np.arctan2(y - N / 2, x - N / 2)
    rad = np.hypot(x - N / 2, y - N / 2)
    R = N * 0.36 * (1 + 0.06 * np.sin(3 * ang + seed) + 0.04 * np.sin(5 * ang + 2 * seed))
    d = rad - R + noise(N, N, 1.6, seed) * 2 * 7 * SS + noise(N, N, 0.4, seed + 1) * 2 * 2 * SS
    a = np.clip(0.5 - d / 1.5, 0, 1)
    fib = fibres(N, N, rs, SS * 9, SS * 0.6, 20)
    a = a * (1 - np.clip((fib - 0.55) * 6, 0, 1) * np.clip(1 + d / (9 * SS), 0, 1) ** 2 * 0.9)
    dust = gaussian_filter(rs.rand(N, N), SS * 0.6)
    dust = (dust - dust.mean()) / dust.std()
    a = np.maximum(a, gaussian_filter(((dust > 2.2) & (d > 0) & (d < 14 * SS)).astype(np.float32), SS * 0.5) * 2.4 * (a < 0.2))
    return np.clip(a, 0, 1)


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    for i in range(3):
        white(torn(512, 256, 10 + i * 7, margin=34), SS).save(os.path.join(OUT, 'panel%d.png' % i))
    for i in range(2):
        white(stroke(512, 128, 40 + i * 5), SS).save(os.path.join(OUT, 'stroke%d.png' % i))
    white(stroke(512, 32, 60, thick=0.34), SS).save(os.path.join(OUT, 'line.png'))
    for i in range(2):
        white(blot(160, 70 + i * 3), SS).save(os.path.join(OUT, 'blot%d.png' % i))
    white(torn(720, 160, 90, margin=44, tear=1.0, sides=(0, 0, 1, 0)), SS).save(os.path.join(OUT, 'header.png'))
    print('ui ok', sorted(os.listdir(OUT)))
