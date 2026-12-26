"""Mini moteur de rendu 3D par champs de distance signes (SDF).

Sert a pre-calculer les sprites du jeu (mages, monstres, decors, icones) :
on decrit chaque objet avec des formes simples, puis on le rend avec
eclairage, ombres, occlusion ambiante et lueurs.
"""
import numpy as np
from scipy.ndimage import gaussian_filter

F = np.float32


def V(*a):
    return np.array(a, dtype=F)


def _len(q):
    return np.sqrt(np.einsum('ij,ij->i', q, q))


def _norm(v):
    v = np.asarray(v, dtype=F)
    return v / np.linalg.norm(v)


def rot(ax=0.0, ay=0.0, az=0.0):
    """Matrice de rotation locale->monde (degres)."""
    ax, ay, az = np.radians([ax, ay, az])
    cx, sx, cy, sy, cz, sz = np.cos(ax), np.sin(ax), np.cos(ay), np.sin(ay), np.cos(az), np.sin(az)
    rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return (ry @ rx @ rz).astype(F)


# ---------------------------------------------------------------- primitives

def sphere(c, r):
    c = V(*c)
    return lambda p: _len(p - c) - r


def ellipsoid(c, rad, R=None):
    c = V(*c)
    rad = V(*rad)
    r2 = rad * rad

    def f(p):
        q = p - c
        if R is not None:
            q = q @ R
        k0 = _len(q / rad)
        k1 = _len(q / r2) + 1e-6
        return k0 * (k0 - 1.0) / k1
    return f


def capsule(a, b, r1, r2=None):
    """Capsule de a vers b ; rayon r1 en a, r2 en b."""
    a = V(*a)
    b = V(*b)
    ba = b - a
    bb = float(ba @ ba) + 1e-9
    if r2 is None:
        r2 = r1

    def f(p):
        pa = p - a
        h = np.clip((pa @ ba) / bb, 0, 1)
        q = pa - h[:, None] * ba
        return _len(q) - (r1 + (r2 - r1) * h)
    return f


def box(c, half, r=0.0, R=None):
    c = V(*c)
    half = V(*half)

    def f(p):
        q = p - c
        if R is not None:
            q = q @ R
        q = np.abs(q) - half + r
        return _len(np.maximum(q, 0)) + np.minimum(q.max(axis=1), 0) - r
    return f


def cyl(c, h, r, rr=0.0, R=None):
    """Cylindre d'axe Y local, demi-hauteur h, rayon r."""
    c = V(*c)

    def f(p):
        q = p - c
        if R is not None:
            q = q @ R
        dx = np.sqrt(q[:, 0] ** 2 + q[:, 2] ** 2) - r + rr
        dy = np.abs(q[:, 1]) - h + rr
        return np.sqrt(np.maximum(dx, 0) ** 2 + np.maximum(dy, 0) ** 2) + np.minimum(np.maximum(dx, dy), 0) - rr
    return f


def torus(c, R0, r, R=None):
    """Tore dans le plan XZ local."""
    c = V(*c)

    def f(p):
        q = p - c
        if R is not None:
            q = q @ R
        qx = np.sqrt(q[:, 0] ** 2 + q[:, 2] ** 2) - R0
        return np.sqrt(qx * qx + q[:, 1] ** 2) - r
    return f


def octa(c, s, sc=(1, 1, 1), R=None):
    """Octaedre (cristal) etire par sc."""
    c = V(*c)
    sc = V(*sc)
    m = float(sc.min())

    def f(p):
        q = p - c
        if R is not None:
            q = q @ R
        q = np.abs(q / sc)
        return (q.sum(axis=1) - s) * 0.57735 * m
    return f


def disp(fn, amp, freq, seed=0.0):
    """Ajoute un relief irregulier (roche, ecorce, flamme)."""
    def f(p):
        q = p * freq + seed
        n = np.sin(q[:, 0]) * np.sin(q[:, 1] * 1.3 + 1.7) * np.sin(q[:, 2] * 0.9 + 0.5)
        n += 0.5 * np.sin(q[:, 0] * 2.3 + q[:, 1] * 1.1) * np.sin(q[:, 2] * 2.1 + q[:, 1] * 1.7 + 2.0)
        return fn(p) + amp * n
    return f


def chain(pts, r1, r2=None):
    """Suite de capsules (queue, tentacule, corne) ; rayon de r1 a r2."""
    if r2 is None:
        r2 = r1
    n = len(pts) - 1
    fs = [capsule(pts[i], pts[i + 1], r1 + (r2 - r1) * i / n, r1 + (r2 - r1) * (i + 1) / n) for i in range(n)]

    def f(p):
        d = fs[0](p)
        for g in fs[1:]:
            d = np.minimum(d, g(p))
        return d
    return f


# ---------------------------------------------------------------- scene

class Scene:
    def __init__(self):
        self.items = []

    def add(self, fn, col, k=0.06, op='u', emis=0.0, spec=0.22, gloss=20.0):
        col = np.array(col, dtype=F)
        if col.max() > 1.0:
            col = col / 255.0
        self.items.append((fn, col, float(k), op, float(emis), float(spec), float(gloss)))
        return self

    def cut(self, fn, col=(20, 16, 22), k=0.02, emis=0.0):
        return self.add(fn, col, k=k, op='s', emis=emis, spec=0.05)

    def dist(self, p):
        d = None
        for fn, col, k, op, _, _, _ in self.items:
            di = fn(p)
            if d is None:
                d = di
            elif op == 'u':
                if k > 0:
                    h = np.clip(0.5 + 0.5 * (di - d) / k, 0, 1)
                    d = di * (1 - h) + d * h - k * h * (1 - h)
                else:
                    d = np.minimum(d, di)
            else:
                if k > 0:
                    h = np.clip(0.5 - 0.5 * (d + di) / k, 0, 1)
                    d = d * (1 - h) - di * h + k * h * (1 - h)
                else:
                    d = np.maximum(d, -di)
        return d

    def mat(self, p):
        d = None
        for fn, c, k, op, e, s, g in self.items:
            di = fn(p)
            if d is None:
                d = di
                col = np.tile(c, (p.shape[0], 1))
                emis = np.full(p.shape[0], e, F)
                spec = np.full(p.shape[0], s, F)
                gloss = np.full(p.shape[0], g, F)
                continue
            if op == 'u':
                kk = max(k, 1e-4)
                h = np.clip(0.5 + 0.5 * (di - d) / kk, 0, 1)
                d = di * (1 - h) + d * h - kk * h * (1 - h)
            else:
                kk = max(k, 1e-4)
                h1 = np.clip(0.5 - 0.5 * (d + di) / kk, 0, 1)
                d = d * (1 - h1) - di * h1 + kk * h1 * (1 - h1)
                h = 1 - h1
            col = c * (1 - h[:, None]) + col * h[:, None]
            emis = e * (1 - h) + emis * h
            spec = s * (1 - h) + spec * h
            gloss = g * (1 - h) + gloss * h
        return d, col, emis, spec, gloss


# ---------------------------------------------------------------- rendu

def camera(el, az):
    e, a = np.radians(el), np.radians(az)
    camdir = V(np.sin(a) * np.cos(e), np.sin(e), np.cos(a) * np.cos(e))
    fwd = -camdir
    right = _norm(np.cross(fwd, V(0, 1, 0)))
    up = np.cross(right, fwd).astype(F)
    return fwd, right, up, camdir


def render(scene, size=128, ss=2, ext=1.15, center=(0, 0.75, 0), el=38.0, az=28.0,
           halo=0.6, bloom=1.0, steps=90, light=(-0.55, 0.9, 0.5), ambient=1.0):
    """Rend la scene en RGBA (uint8, size x size)."""
    n = size * ss
    fwd, right, up, camdir = camera(el, az)
    c = V(*center)
    u = ((np.arange(n, dtype=F) + 0.5) / n * 2 - 1) * ext
    U, W = np.meshgrid(u, -u)
    o = c + U.reshape(-1, 1) * right + W.reshape(-1, 1) * up - fwd * 4.0
    N = n * n
    t = np.full(N, 1.2, F)
    hit = np.zeros(N, bool)
    act = np.arange(N)
    for _ in range(steps):
        p = o[act] + fwd * t[act, None]
        d = scene.dist(p)
        t[act] += d * 0.85
        h = d < 0.003
        hit[act[h]] = True
        keep = (~h) & (t[act] < 7.5)
        act = act[keep]
        if act.size == 0:
            break
    idx = np.nonzero(hit)[0]
    rgb = np.zeros((N, 3), F)
    em = np.zeros((N, 3), F)
    alpha = np.zeros(N, F)
    if idx.size:
        p = o[idx] + fwd * t[idx, None]
        e = 0.004
        nrm = np.zeros_like(p)
        for kk in (V(1, -1, -1), V(-1, -1, 1), V(-1, 1, -1), V(1, 1, 1)):
            nrm += kk * scene.dist(p + kk * e)[:, None]
        nrm /= (_len(nrm)[:, None] + 1e-9)
        _, col, emis, spec, gloss = scene.mat(p)
        ao = np.zeros(idx.size, F)
        sc = 1.0
        for j in range(1, 6):
            hh = 0.04 * j
            ao += (hh - scene.dist(p + nrm * hh)) * sc
            sc *= 0.7
        ao = np.clip(1 - 2.6 * ao, 0.12, 1)
        L = _norm(light[0] * right + light[1] * V(0, 1, 0) + light[2] * camdir)
        sh = np.ones(idx.size, F)
        tt = np.full(idx.size, 0.04, F)
        for _ in range(20):
            dd = scene.dist(p + nrm * 0.012 + L * tt[:, None])
            sh = np.minimum(sh, 9.0 * dd / tt)
            tt += np.clip(dd, 0.025, 0.2)
        sh = np.clip(sh, 0, 1)
        alb = np.power(np.clip(col, 0, 1), 2.2)
        ndl = np.clip(nrm @ L, 0, 1)
        hemi = 0.5 + 0.5 * nrm[:, 1]
        sky = V(0.34, 0.40, 0.56) * ambient
        gnd = V(0.20, 0.16, 0.15) * ambient
        amb = gnd * (1 - hemi[:, None]) + sky * hemi[:, None]
        key = V(1.25, 1.12, 0.95)
        Lf = _norm(0.8 * right + 0.25 * V(0, 1, 0) - 0.3 * camdir)
        fill = V(0.16, 0.22, 0.38) * np.clip(nrm @ Lf, 0, 1)[:, None]
        lit = alb * (amb * ao[:, None] + key * (ndl * sh)[:, None] + fill * ao[:, None])
        ndv = np.clip(nrm @ camdir, 0, 1)
        rim = np.power(1 - ndv, 3.0) * (0.35 + 0.65 * hemi) * ao
        lit += rim[:, None] * V(0.45, 0.6, 0.95) * (0.25 + 0.75 * alb)
        hv = _norm(L + camdir)
        sp = spec * np.power(np.clip(nrm @ hv, 0, 1), gloss) * sh
        lit += sp[:, None] * V(1.0, 0.97, 0.9)
        glow = alb * (1.25 + 0.6 * ndv[:, None]) + 0.12
        lit = lit * (1 - emis[:, None]) + glow * emis[:, None]
        lit = np.power(np.clip(lit, 0, 1), 1 / 2.2)
        rgb[idx] = lit
        alpha[idx] = 1.0
        em[idx] = np.power(np.clip(col, 0, 1), 1.0) * emis[:, None]
    rgb = (rgb * alpha[:, None]).reshape(size, ss, size, ss, 3).mean(axis=(1, 3))
    em = em.reshape(size, ss, size, ss, 3).mean(axis=(1, 3))
    a = alpha.reshape(size, ss, size, ss).mean(axis=(1, 3))
    rgb = rgb / np.maximum(a[..., None], 1e-5)
    k = size / 128.0
    if halo > 0:
        ha = np.clip(gaussian_filter(a, 1.4 * k) * 1.9, 0, 1) * halo
        na = a + ha * (1 - a)
        dark = V(0.035, 0.03, 0.06)
        rgb = (rgb * a[..., None] + dark * (ha * (1 - a))[..., None]) / np.maximum(na[..., None], 1e-5)
        a = na
    if bloom > 0 and em.max() > 0.01:
        g = np.stack([gaussian_filter(em[..., i], 3.2 * k) for i in range(3)], axis=-1) * 2.2 * bloom
        g += np.stack([gaussian_filter(em[..., i], 9.0 * k) for i in range(3)], axis=-1) * 1.6 * bloom
        ga = np.clip(g.max(axis=-1), 0, 1)
        gc = g / np.maximum(g.max(axis=-1, keepdims=True), 1e-5)
        rgb = np.clip(rgb + g * a[..., None] * 0.6, 0, 1)
        na = a + ga * (1 - a) * 0.85
        rgb = (rgb * a[..., None] + gc * (ga * (1 - a) * 0.85)[..., None]) / np.maximum(na[..., None], 1e-5)
        a = na
    out = np.concatenate([np.clip(rgb, 0, 1), np.clip(a, 0, 1)[..., None]], axis=-1)
    return (out * 255 + 0.5).astype(np.uint8)


# ---------------------------------------------------------------- rendu "encre" (a plat)

def render_ink(scene, size=96, ss=3, ext=1.15, center=(0, 0.8, 0), el=14.0, az=35.0, seed=0,
               ink=(15, 15, 19), wobble=0.9, glow=1.0, steps=90):
    """Rend la scene en silhouette dessinee : encre noire, tons pales a plat, accents lumineux."""
    from scipy.ndimage import maximum_filter, map_coordinates
    n = size * ss
    fwd, right, up, camdir = camera(el, az)
    c = V(*center)
    u = ((np.arange(n, dtype=F) + 0.5) / n * 2 - 1) * ext
    U, W = np.meshgrid(u, -u)
    o = c + U.reshape(-1, 1) * right + W.reshape(-1, 1) * up - fwd * 4.0
    N = n * n
    t = np.full(N, 1.2, F)
    hit = np.zeros(N, bool)
    act = np.arange(N)
    for _ in range(steps):
        p = o[act] + fwd * t[act, None]
        d = scene.dist(p)
        t[act] += d * 0.85
        h = d < 0.003
        hit[act[h]] = True
        keep = (~h) & (t[act] < 7.5)
        act = act[keep]
        if act.size == 0:
            break
    idx = np.nonzero(hit)[0]
    rgb = np.zeros((N, 3), F)
    em = np.zeros((N, 3), F)
    alpha = np.zeros(N, F)
    tone = np.zeros(N, np.int8)
    depth = np.full(N, 9.0, F)
    inkc = V(*ink) / 255.0
    if idx.size:
        p = o[idx] + fwd * t[idx, None]
        nrm = np.zeros_like(p)
        for kk in (V(1, -1, -1), V(-1, -1, 1), V(-1, 1, -1), V(1, 1, 1)):
            nrm += kk * scene.dist(p + kk * 0.004)[:, None]
        nrm /= (_len(nrm)[:, None] + 1e-9)
        _, col, emis, _, _ = scene.mat(p)
        col = np.clip(col, 0, 1)
        lum = col @ V(0.299, 0.587, 0.114)
        L = _norm(-0.5 * right + 0.8 * V(0, 1, 0) + 0.45 * camdir)
        lit = (nrm @ L) > 0.35
        is_em = emis >= 0.4
        is_pale = (~is_em) & (lum >= 0.70)
        is_ink = ~(is_em | is_pale)
        out = np.zeros_like(col)
        base = inkc + col * 0.07
        out[is_ink] = np.where(lit[is_ink, None], base[is_ink] * 2.3 + 0.012, base[is_ink])
        grey = lum[:, None] * np.ones(3, F)
        pale = (col * 0.55 + grey * 0.45) * 0.93
        out[is_pale] = np.where(lit[is_pale, None], pale[is_pale], pale[is_pale] * 0.7)
        out[is_em] = np.clip(col[is_em] * 1.08 + 0.06, 0, 1)
        rgb[idx] = out
        alpha[idx] = 1.0
        tone[idx] = np.where(is_em, 3, np.where(is_pale, 2, 1))
        depth[idx] = t[idx]
        em[idx] = col * is_em[:, None]
    rgb = rgb.reshape(n, n, 3)
    alpha = alpha.reshape(n, n)
    tone = tone.reshape(n, n)
    depth = depth.reshape(n, n)
    em = em.reshape(n, n, 3)
    # traits : ruptures de profondeur et changements de matiere
    dd = np.zeros((n, n), bool)
    mm = np.zeros((n, n), bool)
    for ax in (0, 1):
        a0 = np.abs(np.diff(depth, axis=ax)) > 0.06
        m0 = np.diff(tone, axis=ax) != 0
        pad = [(0, 0), (0, 0)]
        pad[ax] = (0, 1)
        dd |= np.pad(a0, pad)
        mm |= np.pad(m0, pad)
    w = ss + 1
    line = maximum_filter((dd | mm).astype(np.uint8), size=w).astype(bool)
    inside = alpha > 0
    on_ink = line & inside & (tone == 1)
    on_other = line & (tone != 1) & (inside | maximum_filter(inside.astype(np.uint8), size=w).astype(bool))
    rgb[on_ink] = inkc * 3.6 + 0.02
    rgb[on_other] = inkc
    alpha[on_other] = 1.0
    prem = np.concatenate([rgb * alpha[..., None], alpha[..., None], em], axis=-1)
    if wobble > 0:
        rs = np.random.RandomState(seed * 7919 + 13)
        yy, xx = np.mgrid[0:n, 0:n].astype(F)
        dx = gaussian_filter(rs.randn(n, n), n / 20.0)
        dy = gaussian_filter(rs.randn(n, n), n / 20.0)
        dx *= wobble * ss / (np.abs(dx).max() + 1e-9)
        dy *= wobble * ss / (np.abs(dy).max() + 1e-9)
        prem = np.stack([map_coordinates(prem[..., i], [yy + dy, xx + dx], order=1, mode='constant') for i in range(7)], axis=-1)
    prem = prem.reshape(size, ss, size, ss, 7).mean(axis=(1, 3))
    a = prem[..., 3]
    rgb = prem[..., :3] / np.maximum(a[..., None], 1e-5)
    emm = prem[..., 4:]
    k = size / 96.0
    if glow > 0 and emm.max() > 0.01:
        g = np.stack([gaussian_filter(emm[..., i], 2.2 * k) for i in range(3)], axis=-1) * 1.5 * glow
        g += np.stack([gaussian_filter(emm[..., i], 6.0 * k) for i in range(3)], axis=-1) * 1.5 * glow
        ga = np.clip(g.max(axis=-1), 0, 1) * 0.8
        gc = g / np.maximum(g.max(axis=-1, keepdims=True), 1e-5)
        na = a + ga * (1 - a)
        rgb = (rgb * a[..., None] + gc * (ga * (1 - a))[..., None]) / np.maximum(na[..., None], 1e-5)
        a = na
    out = np.concatenate([np.clip(rgb, 0, 1), np.clip(a, 0, 1)[..., None]], axis=-1)
    return (out * 255 + 0.5).astype(np.uint8)
