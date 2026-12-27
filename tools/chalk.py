"""Texture "craie / pinceau sec" : transforme une forme nette en trace irregulier, raye et mouchete."""
import numpy as np
from scipy.ndimage import gaussian_filter, map_coordinates, distance_transform_edt, rotate


def fibres(h, w, rs, sx, sy, angle=0.0):
    """Bruit etire en fibres (0..1), eventuellement incline."""
    n = max(h, w) * 2
    f = gaussian_filter(rs.randn(n, n), (sy, sx))
    if angle:
        f = rotate(f, angle, reshape=False, order=1, mode='wrap')
    y0, x0 = (n - h) // 2, (n - w) // 2
    f = f[y0:y0 + h, x0:x0 + w]
    f = (f - f.mean()) / (f.std() + 1e-9)
    return np.clip(0.5 + f * 0.28, 0, 1)


def chalk(a, seed=0, ss=4, edge=0.07, angle=32.0, rough=1.0):
    """a : masque (0..1) sur-echantillonne. Renvoie le masque texture, toujours sur-echantillonne."""
    rs = np.random.RandomState(1000 + seed)
    h, w = a.shape
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    dx = gaussian_filter(rs.randn(h, w), ss * 1.6)
    dy = gaussian_filter(rs.randn(h, w), ss * 1.6)
    dx *= rough * ss * 1.5 / (np.abs(dx).max() + 1e-9)
    dy *= rough * ss * 1.5 / (np.abs(dy).max() + 1e-9)
    fine = gaussian_filter(rs.randn(h, w), ss * 0.5)
    fine *= rough * ss * 0.9 / (np.abs(fine).max() + 1e-9)
    a = map_coordinates(a, [yy + dy + fine, xx + dx + fine], order=1, mode='constant')
    inside = a > 0.5
    dist = distance_transform_edt(inside)
    zone = max(2.0, edge * min(h, w))
    near = np.clip(1 - dist / zone, 0, 1) ** 1.5
    fib = fibres(h, w, rs, ss * 4.5, ss * 0.55, angle)
    gaps = np.clip((fib - 0.52) * 7, 0, 1)
    a = a * (1 - gaps * near * 0.95)
    scr = fibres(h, w, rs, ss * 9, ss * 0.45, angle)
    a = a * (1 - np.clip((scr - 0.76) * 9, 0, 1) * 0.6)
    grain = gaussian_filter(rs.rand(h, w), ss * 0.45)
    grain = (grain - grain.mean()) / (grain.std() + 1e-9)
    a = a * (1 - np.clip((grain - 1.5) * 2.2, 0, 1) * 0.7)
    out = distance_transform_edt(~inside)
    dust = gaussian_filter(rs.rand(h, w), ss * 0.5)
    dust = (dust - dust.mean()) / (dust.std() + 1e-9)
    fleck = (dust > 2.6) & (out > 0) & (out < zone * 1.1)
    a = np.maximum(a, gaussian_filter(fleck.astype(np.float32), ss * 0.35) * 2.2 * (a < 0.2))
    return np.clip(a, 0, 1)


def white(a, ss):
    """Masque sur-echantillonne -> image RGBA blanche a la taille finale."""
    from PIL import Image
    h, w = a.shape[0] // ss, a.shape[1] // ss
    a = a[:h * ss, :w * ss].reshape(h, ss, w, ss).mean(axis=(1, 3))
    out = np.zeros((h, w, 4), np.uint8)
    out[..., :3] = 255
    out[..., 3] = (np.clip(a, 0, 1) * 255 + 0.5).astype(np.uint8)
    return Image.fromarray(out)
