"""Modeles 3D (SDF) des mages et des monstres. Chaque fonction prend t (0..1, phase d'animation)."""
import numpy as np
from sdf import *

SKIN = (232, 186, 150)
BONE = (222, 212, 190)
PI2 = 2 * np.pi

# camera commune a tous les sprites de creatures
CAM = dict(el=30.0, az=48.0, ext=1.15, center=(0, 0.75, 0))


def darker(c, f=0.6):
    return tuple(v * f for v in c)


def eyes(S, hc, col, dx=0.15, dy=0.03, dz=0.07, r=0.03, emis=1.0):
    for sz in (1, -1):
        S.add(sphere((hc[0] + dx, hc[1] + dy, hc[2] + dz * sz), r), col, k=0, emis=emis)


def biped(S, t, body, limb=None, skin=None, hip=0.52, sh=0.98, head=(0.03, 1.2), head_r=0.17,
          torso=(0.19, 0.27, 0.17), arm=0.058, leg=0.07, stride=0.16, pose='swing', lean=0.0,
          k=0.05, spec=0.22, gloss=20.0, feet=None, hands=True):
    """Ajoute un corps a deux jambes ; renvoie les positions utiles (mains, tete)."""
    w = np.sin(PI2 * t)
    y0 = 0.02 * np.sin(2 * PI2 * t)
    limb = limb or body
    skin = skin or body
    feet = feet or darker(limb, 0.7)
    for sz in (1, -1):
        ph = w * sz
        lift = 0.07 * max(0.0, np.cos(PI2 * t) * sz)
        foot = (stride * ph, 0.06 + lift, 0.1 * sz)
        knee = (stride * ph * 0.5 + 0.05, hip * 0.52 + lift * 0.5, 0.105 * sz)
        S.add(capsule((0, hip + y0, 0.09 * sz), knee, leg, leg * 0.9), limb, k=k, spec=spec, gloss=gloss)
        S.add(capsule(knee, foot, leg * 0.9, leg * 0.8), limb, k=k, spec=spec, gloss=gloss)
        S.add(ellipsoid((foot[0] + 0.05, foot[1] - 0.015, foot[2]), (0.1, 0.048, 0.062)), feet, k=0.03, spec=spec)
    S.add(ellipsoid((lean * 0.35, (hip + sh) / 2 + y0 + 0.02, 0), torso, R=rot(az=-lean * 70)), body, k=k, spec=spec, gloss=gloss)
    hs = []
    for sz in (1, -1):
        ph = -w * sz
        shoulder = (lean * 0.6, sh + y0, (torso[2] + 0.045) * sz)
        if pose == 'fwd':
            hand = (lean * 0.6 + 0.44, sh - 0.03 + 0.04 * ph + y0, (torso[2] + 0.02) * sz)
            elbow = (lean * 0.6 + 0.22, sh - 0.1 + y0, (torso[2] + 0.07) * sz)
        elif pose == 'low':
            hand = (lean * 0.6 + 0.2 + 0.1 * ph, sh - 0.62 + y0, (torso[2] + 0.16) * sz)
            elbow = (lean * 0.6 + 0.02, sh - 0.3 + y0, (torso[2] + 0.17) * sz)
        else:
            hand = (lean * 0.6 + 0.06 + 0.17 * ph, sh - 0.4 + y0, (torso[2] + 0.1) * sz)
            elbow = (lean * 0.6 - 0.03 + 0.06 * ph, sh - 0.2 + y0, (torso[2] + 0.1) * sz)
        S.add(capsule(shoulder, elbow, arm, arm * 0.92), limb, k=k, spec=spec, gloss=gloss)
        S.add(capsule(elbow, hand, arm * 0.92, arm * 0.82), limb, k=k, spec=spec, gloss=gloss)
        if hands:
            S.add(sphere(hand, arm * 1.15), skin, k=0.02, spec=spec)
        hs.append(hand)
    hc = (head[0] + lean, head[1] + y0, 0.0)
    S.add(sphere(hc, head_r), skin, k=0.03, spec=spec, gloss=gloss)
    return dict(hands=hs, head=hc, y0=y0, w=w)


# ---------------------------------------------------------------- mage

def wizard(t=0.0, robe=(88, 58, 196), trim=(236, 186, 70), orb=(160, 120, 255), beard=(226, 226, 232)):
    S = Scene()
    w = np.sin(PI2 * t)
    y0 = 0.02 * np.sin(2 * PI2 * t)
    dark = darker(robe, 0.62)
    S.add(capsule((0.03 * w, 0.22, 0), (0, 0.98 + y0, 0), 0.38, 0.2), robe, k=0)
    S.add(ellipsoid((0.04 * w, 0.13, 0), (0.47, 0.13, 0.45)), dark, k=0.14)
    S.add(torus((0, 0.63 + y0, 0), 0.265, 0.04), trim, k=0.02, spec=0.7, gloss=40)
    S.add(ellipsoid((0, 1.0 + y0, 0), (0.25, 0.08, 0.25)), dark, k=0.04)
    S.add(sphere((0.04, 1.14 + y0, 0), 0.19), SKIN, k=0.02)
    S.add(ellipsoid((0.15, 0.98 + y0, 0), (0.125, 0.22, 0.14)), beard, k=0.05)
    S.add(sphere((0.235, 1.12 + y0, 0), 0.038), (240, 170, 140), k=0.02)
    for sz in (1, -1):
        S.add(sphere((0.205, 1.185 + y0, 0.08 * sz), 0.028), (25, 20, 30), k=0)
        S.add(capsule((0.2, 1.235 + y0, 0.04 * sz), (0.19, 1.25 + y0, 0.12 * sz), 0.018), beard, k=0.01)
    S.add(ellipsoid((-0.02, 1.31 + y0, 0), (0.42, 0.045, 0.42), R=rot(az=11)), dark, k=0.02)
    S.add(chain([(-0.02, 1.31 + y0, 0), (-0.05, 1.57 + y0, 0), (-0.16, 1.79 + y0, 0), (-0.32, 1.88 + y0, 0)], 0.2, 0.03), robe, k=0.05)
    S.add(torus((-0.02, 1.36 + y0, 0), 0.2, 0.032, R=rot(az=6)), trim, k=0.01, spec=0.7, gloss=50)
    # bras du fond : tient le baton
    S.add(capsule((0.0, 0.93 + y0, -0.2), (0.3, 0.84 + y0, -0.36), 0.088, 0.075), robe, k=0.05)
    S.add(sphere((0.34, 0.84 + y0, -0.385), 0.06), SKIN, k=0.02)
    # bras proche : balance
    hx = 0.14 + 0.13 * w
    S.add(capsule((0.0, 0.93 + y0, 0.2), (hx, 0.62 + y0, 0.31), 0.088, 0.075), robe, k=0.05)
    S.add(sphere((hx + 0.03, 0.6 + y0, 0.32), 0.056), SKIN, k=0.02)
    sx, sz0 = 0.36, -0.42
    S.add(capsule((sx + 0.03 * w, 0.02, sz0), (sx, 1.5 + y0, sz0), 0.03), (118, 80, 48), k=0)
    for a in (0, 120, 240):
        ca, sa = np.cos(np.radians(a)), np.sin(np.radians(a))
        S.add(chain([(sx, 1.48 + y0, sz0), (sx + 0.12 * ca, 1.58 + y0, sz0 + 0.12 * sa),
                     (sx + 0.09 * ca, 1.72 + y0, sz0 + 0.09 * sa)], 0.022, 0.012), trim, k=0.02, spec=0.7, gloss=40)
    S.add(sphere((sx, 1.64 + y0, sz0), 0.1), orb, k=0, emis=1.0)
    return S


# ---------------------------------------------------------------- monstres

def slime(t=0.0, g=(70, 170, 70)):
    S = Scene()
    q = 0.06 * np.sin(PI2 * t)
    S.add(disp(ellipsoid((0, 0.33 + q * 0.5, 0), (0.52 - q, 0.36 + q, 0.47 - q)), 0.015, 9), g, k=0, spec=0.9, gloss=60)
    S.add(ellipsoid((0, 0.06, 0), (0.6 - q, 0.07, 0.55 - q)), darker(g, 0.62), k=0.12, spec=0.8, gloss=50)
    S.add(sphere((-0.18, 0.66 + q, 0.12), 0.08), (130, 225, 115), k=0.08, spec=0.9, gloss=60)
    S.add(sphere((-0.02, 0.72 + q, -0.1), 0.06), (130, 225, 115), k=0.08, spec=0.9, gloss=60)
    for sz in (1, -1):
        S.add(sphere((0.36, 0.44 + q, 0.17 * sz), 0.1), (235, 255, 200), k=0.01, emis=0.6)
        S.add(sphere((0.44, 0.44 + q, 0.185 * sz), 0.048), (15, 30, 15), k=0)
    S.cut(ellipsoid((0.47, 0.24 + q * 0.5, 0), (0.12, 0.04, 0.17)), (30, 60, 30))
    return S


def bat(t=0.0):
    S = Scene()
    fl = np.sin(PI2 * t)
    y = 0.95 + 0.05 * np.cos(PI2 * t)
    c = (74, 52, 86)
    S.add(ellipsoid((0, y, 0), (0.2, 0.19, 0.17)), c, k=0)
    S.add(sphere((0.17, y + 0.1, 0), 0.15), c, k=0.05)
    for sz in (1, -1):
        S.add(capsule((0.16, y + 0.2, 0.08 * sz), (0.14, y + 0.4, 0.13 * sz), 0.05, 0.012), darker(c, 0.8), k=0.02)
        a = (0, y + 0.06, 0.12 * sz)
        b = (-0.04, y + 0.16 + 0.3 * fl, 0.5 * sz)
        d = (-0.1, y + 0.02 + 0.5 * fl, 0.92 * sz)
        S.add(capsule(a, b, 0.035, 0.025), darker(c, 0.7), k=0.03)
        S.add(capsule(b, d, 0.025, 0.012), darker(c, 0.7), k=0.03)
        mid = ((a[0] + d[0]) / 2 - 0.1, (a[1] + d[1]) / 2 - 0.05, (a[2] + d[2]) / 2)
        ang = np.degrees(np.arctan2(d[1] - a[1], abs(d[2] - a[2]))) * sz
        S.add(ellipsoid(mid, (0.2, 0.018, 0.42), R=rot(ax=ang)), (112, 64, 110), k=0.05)
    eyes(S, (0.17, y + 0.1, 0), (255, 60, 50), dx=0.125, dy=0.03, dz=0.06, r=0.032)
    for sz in (1, -1):
        S.add(capsule((0.28, y + 0.03, 0.03 * sz), (0.3, y - 0.04, 0.03 * sz), 0.013, 0.004), (240, 240, 230), k=0)
    return S


def skeleton(t=0.0):
    S = Scene()
    w = np.sin(PI2 * t)
    y0 = 0.02 * np.sin(2 * PI2 * t)
    S.add(capsule((0, 0.55 + y0, 0), (0.02, 0.98 + y0, 0), 0.04), BONE, k=0)
    S.add(ellipsoid((0, 0.53 + y0, 0), (0.1, 0.07, 0.15)), BONE, k=0.03)
    for i, yy in enumerate((0.72, 0.82, 0.92)):
        S.add(torus((0.03, yy + y0, 0), 0.15 - 0.01 * abs(i - 1), 0.026, R=rot(az=8)), BONE, k=0.01)
    j = biped(S, t, BONE, hip=0.52, sh=1.0, head=(0.04, 1.2), head_r=0.165, torso=(0.05, 0.2, 0.05),
              arm=0.036, leg=0.04, k=0.02, hands=False)
    hc = j['head']
    S.add(box((hc[0] + 0.05, hc[1] - 0.15, 0), (0.09, 0.045, 0.085), r=0.03), BONE, k=0.03)
    for sz in (1, -1):
        S.cut(sphere((hc[0] + 0.14, hc[1] + 0.02, 0.07 * sz), 0.052), (25, 10, 12))
        S.add(sphere((hc[0] + 0.115, hc[1] + 0.02, 0.07 * sz), 0.022), (255, 70, 40), k=0, emis=1.0)
    S.cut(box((hc[0] + 0.16, hc[1] - 0.12, 0), (0.03, 0.012, 0.07)), (30, 20, 20))
    h = j['hands'][0]
    S.add(box((h[0] + 0.2, h[1] + 0.22, h[2] + 0.02), (0.035, 0.3, 0.012), r=0.01, R=rot(az=-42)), (150, 152, 160), k=0, spec=0.8, gloss=50)
    S.add(box((h[0] + 0.02, h[1] + 0.03, h[2] + 0.02), (0.09, 0.02, 0.03), r=0.01, R=rot(az=-42)), (110, 80, 50), k=0)
    return S


def ghoul(t=0.0):
    S = Scene()
    sk = (118, 140, 106)
    j = biped(S, t, (86, 70, 60), limb=sk, skin=sk, pose='fwd', lean=0.12, head=(0.1, 1.16), head_r=0.18,
              torso=(0.2, 0.29, 0.18), arm=0.062, leg=0.075, stride=0.11)
    hc = j['head']
    S.add(ellipsoid((0.0, 0.56 + j['y0'], 0), (0.2, 0.14, 0.19)), (70, 56, 50), k=0.05)
    eyes(S, hc, (255, 230, 90), dx=0.15, dy=0.03, dz=0.075, r=0.034)
    S.cut(ellipsoid((hc[0] + 0.16, hc[1] - 0.085, 0), (0.06, 0.04, 0.085)), (50, 16, 16))
    S.add(sphere((-0.12, 0.98 + j['y0'], 0.0), 0.17), darker(sk, 0.85), k=0.1)
    for h in j['hands']:
        for dz in (-0.04, 0, 0.04):
            S.add(capsule(h, (h[0] + 0.1, h[1] - 0.03, h[2] + dz), 0.02, 0.008), (60, 60, 50), k=0.01)
    return S


def spectre(t=0.0):
    S = Scene()
    w = np.sin(PI2 * t)
    y = 0.08 * np.sin(PI2 * t)
    c = (170, 225, 235)
    S.add(chain([(0.03, 1.15 + y, 0), (-0.02, 0.8 + y, 0), (-0.14 + 0.05 * w, 0.45 + y, 0.03 * w),
                 (-0.32 - 0.06 * w, 0.2 + y, -0.04 * w)], 0.27, 0.035), c, k=0.08, emis=0.45, spec=0.1)
    S.add(sphere((0.02, 1.22 + y, 0), 0.25), (60, 100, 120), k=0.06, emis=0.15)
    S.cut(sphere((0.2, 1.2 + y, 0), 0.17), (8, 16, 24), k=0.04)
    eyes(S, (0.05, 1.2 + y, 0), (160, 255, 255), dx=0.1, dy=0.02, dz=0.07, r=0.035)
    for sz in (1, -1):
        e = (0.24, 0.92 + y + 0.04 * w * sz, 0.3 * sz)
        h = (0.48, 0.98 + y - 0.04 * w * sz, 0.24 * sz)
        S.add(capsule((0.02, 1.0 + y, 0.2 * sz), e, 0.07, 0.045), c, k=0.06, emis=0.45)
        S.add(capsule(e, h, 0.045, 0.03), c, k=0.04, emis=0.45)
        for dz in (-0.045, 0, 0.045):
            S.add(capsule(h, (h[0] + 0.11, h[1] - 0.04, h[2] + dz), 0.018, 0.006), (220, 250, 255), k=0.01, emis=0.5)
    return S


def imp(t=0.0):
    S = Scene()
    c = (176, 44, 38)
    w = np.sin(PI2 * t)
    j = biped(S, t, c, head=(0.05, 1.02), head_r=0.21, hip=0.4, sh=0.8, torso=(0.17, 0.22, 0.16),
              arm=0.05, leg=0.06, stride=0.12)
    hc = j['head']
    for sz in (1, -1):
        S.add(chain([(hc[0] - 0.02, hc[1] + 0.15, 0.1 * sz), (hc[0] - 0.02, hc[1] + 0.3, 0.17 * sz),
                     (hc[0] + 0.05, hc[1] + 0.4, 0.16 * sz)], 0.045, 0.008), (60, 40, 40), k=0.02, spec=0.5)
        S.add(capsule((hc[0] - 0.02, hc[1] + 0.02, 0.19 * sz), (hc[0] - 0.1, hc[1] + 0.1, 0.36 * sz), 0.05, 0.01), c, k=0.03)
        a = (-0.12, 0.82, 0.1 * sz)
        b = (-0.3, 1.12 + 0.1 * w, 0.42 * sz)
        S.add(capsule(a, b, 0.03, 0.015), (90, 24, 26), k=0.03)
        S.add(ellipsoid((-0.26, 0.92 + 0.05 * w, 0.32 * sz), (0.03, 0.2, 0.2), R=rot(ax=-25 * sz, ay=20 * sz)), (120, 30, 40), k=0.05)
    eyes(S, hc, (255, 230, 60), dx=0.17, dy=0.03, dz=0.085, r=0.04)
    S.cut(ellipsoid((hc[0] + 0.19, hc[1] - 0.09, 0), (0.05, 0.03, 0.1)), (40, 8, 8))
    S.add(chain([(-0.14, 0.42, 0), (-0.36, 0.34, 0.05 * w), (-0.5, 0.48, 0.1 * w), (-0.56, 0.66, 0.1 * w)], 0.035, 0.012), c, k=0.03)
    h = j['hands'][0]
    S.add(disp(sphere((h[0] + 0.05, h[1] + 0.1, h[2] + 0.04), 0.1), 0.02, 14, t * 6), (255, 150, 40), k=0, emis=1.0)
    return S


def spider(t=0.0):
    S = Scene()
    c = (46, 40, 54)
    w = np.sin(PI2 * t)
    S.add(disp(ellipsoid((-0.24, 0.42, 0), (0.36, 0.28, 0.32)), 0.012, 12), c, k=0, spec=0.6, gloss=40)
    S.add(ellipsoid((0.16, 0.36, 0), (0.22, 0.17, 0.2)), darker(c, 1.15), k=0.06, spec=0.6, gloss=40)
    S.add(ellipsoid((-0.26, 0.69, 0), (0.1, 0.03, 0.07)), (230, 40, 50), k=0.02, emis=0.8)
    for i, lx in enumerate((0.26, 0.12, -0.02, -0.16)):
        for sz in (1, -1):
            ph = w * (1 if (i + (sz > 0)) % 2 == 0 else -1) * 0.09
            sp = 0.28 + 0.12 * (1.5 - abs(i - 1.5))
            root = (lx * 0.6 + 0.08, 0.36, 0.15 * sz)
            knee = (lx * 1.3 + 0.1 + ph, 0.7, (0.3 + sp) * sz)
            foot = (lx * 2.1 + 0.12 + ph * 1.6, 0.02, (0.52 + sp) * sz)
            S.add(capsule(root, knee, 0.04, 0.03), c, k=0.03, spec=0.5)
            S.add(capsule(knee, foot, 0.03, 0.012), c, k=0.02, spec=0.5)
    for dy, dz in ((0.06, 0.05), (0.06, -0.05), (0.0, 0.11), (0.0, -0.11), (0.11, 0.0), (-0.02, 0.0)):
        S.add(sphere((0.34, 0.38 + dy, dz), 0.028), (255, 50, 40), k=0, emis=1.0)
    for sz in (1, -1):
        S.add(capsule((0.34, 0.28, 0.06 * sz), (0.42, 0.16, 0.04 * sz), 0.03, 0.008), (20, 16, 24), k=0.01, spec=0.7)
    return S


def fire_elem(t=0.0):
    S = Scene()
    w = np.sin(PI2 * t)
    sd = t * PI2
    S.add(disp(sphere((0, 0.42, 0), 0.34), 0.05, 7, sd), (255, 96, 24), k=0, emis=1.0)
    S.add(disp(sphere((0.02 * w, 0.82, 0), 0.27), 0.05, 8, sd + 2), (255, 140, 30), k=0.16, emis=1.0)
    S.add(disp(sphere((0.04, 1.16, 0), 0.2), 0.04, 9, sd + 4), (255, 190, 60), k=0.14, emis=1.0)
    S.add(chain([(0.02, 1.3, 0), (-0.05 * w, 1.52, 0.02), (-0.1 + 0.06 * w, 1.7, 0)], 0.11, 0.015), (255, 225, 120), k=0.1, emis=1.0)
    for sz in (1, -1):
        S.add(chain([(0.0, 0.92, 0.2 * sz), (0.16, 0.78 + 0.06 * w * sz, 0.4 * sz), (0.32, 0.9 - 0.06 * w * sz, 0.44 * sz)], 0.09, 0.03),
              (255, 120, 26), k=0.1, emis=1.0)
        S.add(sphere((0.19, 1.2, 0.08 * sz), 0.04), (60, 14, 4), k=0, emis=0.0)
    S.cut(ellipsoid((0.2, 1.08, 0), (0.05, 0.03, 0.07)), (70, 16, 4))
    for i, (x, z, s) in enumerate(((0.3, 0.2, 0.12), (-0.28, 0.24, 0.14), (-0.1, -0.34, 0.13), (0.26, -0.24, 0.11), (-0.36, -0.08, 0.1))):
        S.add(box((x, 0.07, z), (s, 0.07, s * 0.8), r=0.03, R=rot(ay=40 * i, az=12 * i)), (42, 30, 30), k=0.03, spec=0.3)
    return S


def ice_elem(t=0.0):
    S = Scene()
    y = 0.05 * np.sin(PI2 * t)
    c = (150, 212, 255)
    kw = dict(spec=1.0, gloss=70, emis=0.22)
    S.add(octa((0, 0.86 + y, 0), 0.52, (0.62, 1.5, 0.62)), c, k=0, **kw)
    for i, (x, z, s, ang) in enumerate(((0.3, 0.2, 0.3, 28), (-0.3, 0.16, 0.32, -30), (0.0, -0.34, 0.3, 14), (-0.2, -0.26, 0.24, -18), (0.24, -0.2, 0.22, 34))):
        S.add(octa((x, 0.42 + y * 0.6, z), s, (0.55, 1.35, 0.55), R=rot(az=-ang, ax=14 * (i - 2))), (150, 210, 255), k=0.02, **kw)
    for sz in (1, -1):
        S.add(octa((0.06, 1.05 + y, 0.42 * sz), 0.2, (0.5, 1.2, 0.5), R=rot(ax=38 * sz)), (190, 235, 255), k=0.02, **kw)
        S.add(box((0.23, 1.0 + y, 0.09 * sz), (0.03, 0.022, 0.05), R=rot(ay=-20 * sz, ax=20 * sz)), (240, 255, 255), k=0, emis=1.0)
    a = PI2 * t
    for i in range(3):
        aa = a + i * PI2 / 3
        S.add(octa((0.62 * np.cos(aa), 1.25 + 0.1 * np.sin(aa * 2), 0.62 * np.sin(aa)), 0.09, (0.5, 1.2, 0.5)), (210, 240, 255), k=0, **kw)
    return S


def golem(t=0.0, rock=(124, 118, 112), core=(255, 150, 50), moss=(86, 120, 60)):
    S = Scene()
    w = np.sin(PI2 * t)
    y0 = 0.02 * np.sin(2 * PI2 * t)
    kw = dict(spec=0.15, gloss=10)
    S.add(disp(box((0, 0.88 + y0, 0), (0.3, 0.3, 0.27), r=0.1), 0.02, 11), rock, k=0, **kw)
    S.add(disp(box((0.0, 0.5 + y0, 0), (0.2, 0.12, 0.2), r=0.07), 0.015, 12), darker(rock, 0.85), k=0.06, **kw)
    S.add(box((0.08, 1.3 + y0, 0), (0.14, 0.12, 0.14), r=0.05), rock, k=0.04, **kw)
    for sz in (1, -1):
        ph = w * sz
        S.add(disp(sphere((0, 1.1 + y0, 0.4 * sz), 0.2), 0.02, 10), rock, k=0.05, **kw)
        e = (0.05 - 0.08 * ph, 0.74 + y0, 0.5 * sz)
        h = (0.14 - 0.16 * ph, 0.34 + y0, 0.52 * sz)
        S.add(capsule((0, 1.05 + y0, 0.42 * sz), e, 0.13, 0.12), darker(rock, 0.9), k=0.05, **kw)
        S.add(disp(sphere(h, 0.2), 0.02, 13), rock, k=0.05, **kw)
        f = (0.12 * ph, 0.12, 0.17 * sz)
        S.add(capsule((0, 0.44 + y0, 0.15 * sz), f, 0.12, 0.13), darker(rock, 0.9), k=0.04, **kw)
        S.add(box((f[0] + 0.03, 0.07, f[2]), (0.15, 0.07, 0.12), r=0.04), rock, k=0.04, **kw)
        S.add(sphere((0.2, 1.32 + y0, 0.06 * sz), 0.032), core, k=0, emis=1.0)
    S.add(sphere((0.26, 0.92 + y0, 0), 0.085), core, k=0.02, emis=1.0)
    S.add(ellipsoid((-0.06, 1.3 + y0, 0.36), (0.16, 0.06, 0.14)), moss, k=0.06, spec=0.05)
    S.add(ellipsoid((-0.1, 1.2 + y0, -0.3), (0.14, 0.05, 0.14)), moss, k=0.06, spec=0.05)
    return S


def beholder(t=0.0):
    S = Scene()
    w = np.sin(PI2 * t)
    y = 0.98 + 0.06 * np.sin(PI2 * t)
    c = (126, 62, 116)
    S.add(disp(sphere((0, y, 0), 0.42), 0.02, 9), c, k=0, spec=0.5, gloss=30)
    S.add(sphere((0.2, y + 0.02, 0), 0.27), (240, 236, 220), k=0.02, spec=0.9, gloss=70)
    S.add(sphere((0.38, y + 0.02, 0), 0.13), (190, 255, 60), k=0.005, emis=0.9)
    S.add(ellipsoid((0.475, y + 0.02, 0), (0.05, 0.1, 0.03)), (10, 10, 10), k=0)
    S.add(torus((0.22, y + 0.02, 0), 0.26, 0.05, R=rot(az=90)), darker(c, 0.8), k=0.03)
    for i, a in enumerate((-50, -15, 20, 55)):
        ra = np.radians(a)
        b = (-0.12 + 0.2 * np.sin(ra), y - 0.32, 0.3 * np.cos(ra + 1.2) * (1 if i % 2 else -1))
        S.add(chain([b, (b[0] - 0.06 + 0.05 * w, y - 0.58, b[2] * 1.2), (b[0] - 0.12 - 0.07 * w, y - 0.8, b[2] * 1.1)], 0.06, 0.015), darker(c, 0.85), k=0.05, spec=0.5)
    for sz in (1, -1):
        tip = (-0.08 + 0.04 * w * sz, y + 0.62, 0.3 * sz)
        S.add(chain([(-0.05, y + 0.36, 0.16 * sz), (-0.1, y + 0.5, 0.26 * sz), tip], 0.045, 0.025), c, k=0.04)
        S.add(sphere(tip, 0.06), (240, 236, 220), k=0.01, spec=0.9, gloss=60)
        S.add(sphere((tip[0] + 0.045, tip[1], tip[2]), 0.03), (190, 255, 60), k=0, emis=0.9)
    return S


def sporeling(t=0.0):
    S = Scene()
    w = np.sin(PI2 * t)
    y0 = 0.03 * np.sin(2 * PI2 * t)
    stem = (214, 204, 176)
    cap = (150, 42, 96)
    S.add(ellipsoid((0, 0.92 + y0, 0), (0.58, 0.36, 0.56)), cap, k=0, spec=0.5, gloss=30)
    S.cut(box((0, 0.5 + y0, 0), (0.8, 0.26, 0.8)), (120, 90, 80), k=0.03)
    S.add(ellipsoid((0, 0.42 + y0, 0), (0.24, 0.4, 0.23)), stem, k=0.02)
    for i, (a, r, yy, s) in enumerate(((20, 0.3, 1.16, 0.075), (110, 0.36, 1.1, 0.06), (200, 0.26, 1.19, 0.07), (290, 0.38, 1.07, 0.065), (330, 0.1, 1.25, 0.06), (160, 0.48, 0.98, 0.05), (60, 0.47, 0.99, 0.05))):
        ra = np.radians(a)
        S.add(sphere((r * np.cos(ra), yy + y0, r * np.sin(ra)), s), (110, 255, 230), k=0.02, emis=0.9)
    for sz in (1, -1):
        S.add(sphere((0.2, 0.52 + y0, 0.085 * sz), 0.04), (20, 16, 20), k=0)
        S.add(ellipsoid((0.1 * w * sz, 0.05, 0.13 * sz), (0.12, 0.05, 0.08)), (70, 60, 60), k=0.03)
        S.add(capsule((0.05, 0.44 + y0, 0.22 * sz), (0.16 - 0.08 * w * sz, 0.3 + y0, 0.34 * sz), 0.05, 0.04), stem, k=0.03)
    S.cut(ellipsoid((0.23, 0.38 + y0, 0), (0.04, 0.03, 0.07)), (60, 30, 40))
    return S


def knight(t=0.0):
    S = Scene()
    st = (78, 84, 104)
    kw = dict(spec=0.9, gloss=45)
    j = biped(S, t, st, head=(0.04, 1.24), head_r=0.18, torso=(0.23, 0.3, 0.2), arm=0.07, leg=0.082,
              stride=0.14, sh=1.02, spec=0.9, gloss=45)
    hc = j['head']
    y0 = j['y0']
    S.add(box((hc[0] + 0.02, hc[1] + 0.0, 0), (0.17, 0.17, 0.165), r=0.08), st, k=0.03, **kw)
    S.cut(box((hc[0] + 0.19, hc[1] + 0.02, 0), (0.04, 0.022, 0.12)), (10, 6, 12))
    S.add(box((hc[0] + 0.13, hc[1] + 0.02, 0), (0.02, 0.015, 0.1)), (200, 60, 255), k=0, emis=1.0)
    S.add(chain([(hc[0] - 0.02, hc[1] + 0.17, 0), (hc[0] - 0.12, hc[1] + 0.34, 0), (hc[0] - 0.3, hc[1] + 0.34, 0)], 0.05, 0.015), (150, 30, 40), k=0.03)
    for sz in (1, -1):
        S.add(sphere((0.0, 1.06 + y0, 0.28 * sz), 0.13), darker(st, 1.15), k=0.03, **kw)
    S.add(box((-0.2, 0.72 + y0, 0), (0.03, 0.36, 0.24), r=0.03, R=rot(az=10)), (110, 26, 36), k=0.04, spec=0.1)
    h = j['hands'][0]
    S.add(box((h[0] + 0.26, h[1] + 0.3, h[2] + 0.03), (0.045, 0.42, 0.014), r=0.012, R=rot(az=-40)), (190, 195, 210), k=0, spec=1.0, gloss=70)
    S.add(box((h[0] + 0.02, h[1] + 0.03, h[2] + 0.03), (0.12, 0.025, 0.035), r=0.01, R=rot(az=-40)), (150, 120, 60), k=0, spec=0.8)
    h2 = j['hands'][1]
    S.add(cyl((h2[0] + 0.08, h2[1] + 0.1, h2[2] - 0.06), 0.03, 0.26, rr=0.02, R=rot(ax=90)), (64, 66, 84), k=0, **kw)
    S.add(sphere((h2[0] + 0.08, h2[1] + 0.1, h2[2] - 0.1), 0.07), (150, 120, 60), k=0.01, spec=0.9)
    return S


def wolf(t=0.0):
    S = Scene()
    w = np.sin(PI2 * t)
    y0 = 0.03 * np.sin(2 * PI2 * t)
    c = (64, 58, 82)
    S.add(ellipsoid((-0.05, 0.56 + y0, 0), (0.46, 0.22, 0.19)), c, k=0)
    S.add(ellipsoid((0.3, 0.64 + y0, 0), (0.2, 0.21, 0.19)), darker(c, 1.1), k=0.08)
    S.add(ellipsoid((0.56, 0.72 + y0, 0), (0.17, 0.15, 0.14)), c, k=0.06)
    S.add(capsule((0.64, 0.68 + y0, 0), (0.86, 0.62 + y0, 0), 0.09, 0.05), darker(c, 0.9), k=0.04)
    S.add(sphere((0.9, 0.63 + y0, 0), 0.035), (16, 12, 20), k=0.005)
    for sz in (1, -1):
        S.add(capsule((0.5, 0.82 + y0, 0.08 * sz), (0.46, 1.0 + y0, 0.12 * sz), 0.055, 0.01), c, k=0.02)
        S.add(sphere((0.67, 0.76 + y0, 0.075 * sz), 0.03), (255, 60, 220), k=0, emis=1.0)
        for lx, ph in ((0.3, w * sz), (-0.34, -w * sz)):
            knee = (lx + 0.08 * ph, 0.3, 0.14 * sz)
            foot = (lx + 0.2 * ph, 0.04, 0.14 * sz)
            S.add(capsule((lx, 0.52 + y0, 0.12 * sz), knee, 0.075, 0.05), c, k=0.04)
            S.add(capsule(knee, foot, 0.05, 0.04), darker(c, 0.85), k=0.03)
    S.add(chain([(-0.48, 0.6 + y0, 0), (-0.72, 0.56 + y0, 0.04 * w), (-0.9, 0.42 + y0, 0.08 * w)], 0.07, 0.03), c, k=0.05)
    for x, s in ((0.2, 0.14), (0.0, 0.17), (-0.2, 0.15), (-0.36, 0.11)):
        S.add(octa((x, 0.82 + y0, 0), s, (0.4, 1.2, 0.4), R=rot(az=14)), (190, 80, 255), k=0.01, emis=0.75, spec=0.9, gloss=60)
    S.cut(box((0.8, 0.585 + y0, 0), (0.09, 0.012, 0.1)), (40, 10, 20))
    return S


def cultist(t=0.0):
    S = Scene()
    w = np.sin(PI2 * t)
    y0 = 0.02 * np.sin(2 * PI2 * t)
    c = (50, 38, 66)
    S.add(capsule((0.03 * w, 0.2, 0), (0, 0.98 + y0, 0), 0.34, 0.2), c, k=0)
    S.add(ellipsoid((0.04 * w, 0.11, 0), (0.42, 0.11, 0.4)), darker(c, 0.7), k=0.12)
    S.add(torus((0, 0.6 + y0, 0), 0.25, 0.03), (170, 30, 40), k=0.02)
    S.add(sphere((0.0, 1.15 + y0, 0), 0.23), c, k=0.08)
    S.add(capsule((0, 1.3 + y0, 0), (-0.14, 1.44 + y0, 0), 0.12, 0.03), c, k=0.06)
    S.cut(sphere((0.18, 1.13 + y0, 0), 0.165), (6, 4, 10), k=0.03)
    eyes(S, (0.0, 1.14 + y0, 0), (255, 50, 50), dx=0.13, dy=0.0, dz=0.065, r=0.03)
    for sz in (1, -1):
        h = (0.34, 0.86 + y0 + 0.03 * w * sz, 0.16 * sz)
        S.add(capsule((0.0, 0.94 + y0, 0.2 * sz), h, 0.085, 0.07), c, k=0.05)
        S.add(sphere((h[0] + 0.04, h[1], h[2]), 0.05), (150, 150, 140), k=0.02)
    S.add(disp(sphere((0.46, 1.0 + y0 + 0.03 * w, 0), 0.1), 0.015, 14, t * 6), (190, 70, 255), k=0, emis=1.0)
    return S


def demon(t=0.0, c=(128, 34, 34)):
    S = Scene()
    w = np.sin(PI2 * t)
    j = biped(S, t, c, hip=0.56, sh=1.12, head=(0.1, 1.3), head_r=0.19, torso=(0.3, 0.34, 0.27), arm=0.095,
              leg=0.1, stride=0.15, pose='low', lean=0.08, feet=(40, 26, 26))
    hc = j['head']
    y0 = j['y0']
    S.add(ellipsoid((0.02, 0.6 + y0, 0), (0.22, 0.13, 0.2)), (52, 36, 36), k=0.04)
    for sz in (1, -1):
        S.add(sphere((0.08, 1.14 + y0, 0.33 * sz), 0.17), darker(c, 1.1), k=0.06)
        S.add(chain([(hc[0], hc[1] + 0.12, 0.12 * sz), (hc[0] - 0.08, hc[1] + 0.3, 0.26 * sz), (hc[0] + 0.06, hc[1] + 0.5, 0.3 * sz),
                     (hc[0] + 0.2, hc[1] + 0.52, 0.24 * sz)], 0.07, 0.012), (214, 200, 170), k=0.02, spec=0.6)
        S.add(sphere((hc[0] + 0.16, hc[1] + 0.03, 0.075 * sz), 0.035), (255, 220, 60), k=0, emis=1.0)
        S.add(ellipsoid((-0.34, 1.2 + y0 + 0.06 * w, 0.42 * sz), (0.04, 0.34, 0.3), R=rot(ax=-28 * sz, ay=24 * sz)), (84, 22, 30), k=0.05)
        S.add(capsule((-0.1, 1.1 + y0, 0.16 * sz), (-0.4, 1.58 + y0 + 0.08 * w, 0.5 * sz), 0.045, 0.02), (60, 18, 22), k=0.04)
    S.cut(ellipsoid((hc[0] + 0.17, hc[1] - 0.09, 0), (0.06, 0.035, 0.1)), (40, 8, 8))
    for sz in (1, -1):
        S.add(capsule((hc[0] + 0.17, hc[1] - 0.11, 0.06 * sz), (hc[0] + 0.19, hc[1] - 0.04, 0.06 * sz), 0.016, 0.004), (240, 235, 220), k=0)
    for x, yy, z in ((0.3, 0.98, 0.06), (0.31, 0.86, -0.05), (0.27, 0.76, 0.03)):
        S.add(sphere((x, yy + y0, z), 0.035), (255, 130, 30), k=0.01, emis=1.0)
    S.add(chain([(-0.18, 0.56, 0), (-0.46, 0.4, 0.06 * w), (-0.66, 0.5, 0.12 * w), (-0.78, 0.7, 0.12 * w)], 0.05, 0.015), c, k=0.03)
    return S


# ---------------------------------------------------------------- classes de mages

CLASSES = [
    dict(hat='pointu', robe=(70, 50, 150), orb=(170, 130, 255)),
    dict(hat='pyro', robe=(110, 40, 30), orb=(255, 140, 40)),
    dict(hat='cryo', robe=(40, 70, 120), orb=(130, 225, 255)),
    dict(hat='tempete', robe=(70, 70, 50), orb=(255, 240, 110)),
    dict(hat='ombre', robe=(60, 30, 80), orb=(225, 95, 255)),
    dict(hat='druide', robe=(40, 80, 50), orb=(135, 240, 110)),
    dict(hat='chrono', robe=(96, 78, 44), orb=(255, 214, 120)),
    dict(hat='alchimiste', robe=(52, 86, 78), orb=(150, 255, 170)),
    dict(hat='geo', robe=(96, 74, 58), orb=(232, 168, 96)),
    dict(hat='paladin', robe=(190, 184, 170), orb=(255, 244, 190)),
    dict(hat='oracle', robe=(120, 44, 70), orb=(255, 120, 170)),
    dict(hat='astro', robe=(34, 44, 96), orb=(150, 190, 255)),
]


def mage(t=0.0, hat='pointu', robe=(70, 50, 150), orb=(170, 130, 255)):
    S = Scene()
    w = np.sin(PI2 * t)
    y0 = 0.02 * np.sin(2 * PI2 * t)
    dark = darker(robe, 0.62)
    beard = (226, 226, 232)
    trim = (236, 196, 110)
    S.add(capsule((0.03 * w, 0.22, 0), (0, 0.98 + y0, 0), 0.38, 0.2), robe, k=0)
    S.add(ellipsoid((0.04 * w, 0.13, 0), (0.47, 0.13, 0.45)), dark, k=0.14)
    S.add(torus((0, 0.63 + y0, 0), 0.265, 0.04), trim, k=0.02)
    S.add(ellipsoid((0, 1.0 + y0, 0), (0.25, 0.08, 0.25)), dark, k=0.04)
    hooded = hat in ('ombre', 'cryo', 'paladin')
    if hat == 'ombre':
        S.add(sphere((0.0, 1.15 + y0, 0), 0.24), robe, k=0.08)
        S.add(capsule((0, 1.32 + y0, 0), (-0.16, 1.46 + y0, 0), 0.13, 0.03), robe, k=0.06)
        S.cut(sphere((0.19, 1.13 + y0, 0), 0.17), (6, 4, 10), k=0.03)
        eyes(S, (0.0, 1.14 + y0, 0), orb, dx=0.13, dy=0.0, dz=0.065, r=0.032)
        for i, a in enumerate((150, 200, 250)):
            ra = np.radians(a)
            S.add(capsule((0.3 * np.cos(ra), 0.5, 0.3 * np.sin(ra)), (0.5 * np.cos(ra) - 0.05 * w, 0.04, 0.5 * np.sin(ra)), 0.1, 0.02), dark, k=0.06)
    else:
        S.add(sphere((0.04, 1.14 + y0, 0), 0.19), SKIN, k=0.02)
        S.add(ellipsoid((0.15, 0.98 + y0, 0), (0.125, 0.22, 0.14)), beard, k=0.05)
        S.add(sphere((0.235, 1.12 + y0, 0), 0.038), (240, 190, 160), k=0.02)
        for sz in (1, -1):
            S.add(sphere((0.205, 1.185 + y0, 0.08 * sz), 0.028), (25, 20, 30), k=0)
    if hat == 'pointu':
        S.add(ellipsoid((-0.02, 1.31 + y0, 0), (0.42, 0.045, 0.42), R=rot(az=11)), dark, k=0.02)
        S.add(chain([(-0.02, 1.31 + y0, 0), (-0.05, 1.57 + y0, 0), (-0.16, 1.79 + y0, 0), (-0.32, 1.88 + y0, 0)], 0.2, 0.03), robe, k=0.05)
        S.add(torus((-0.02, 1.36 + y0, 0), 0.2, 0.032, R=rot(az=6)), trim, k=0.01)
    elif hat == 'pyro':
        S.add(torus((0.03, 1.3 + y0, 0), 0.17, 0.035, R=rot(az=8)), trim, k=0.01)
        for i, (a, hh) in enumerate(((0, 0.34), (72, 0.44), (144, 0.36), (216, 0.42), (288, 0.38))):
            ra = np.radians(a)
            bx, bz = 0.03 + 0.1 * np.cos(ra), 0.1 * np.sin(ra)
            S.add(chain([(bx, 1.3 + y0, bz), (bx - 0.03 + 0.04 * w, 1.3 + hh * 0.6 + y0, bz * 1.2), (bx - 0.1, 1.3 + hh + y0, bz * 0.6)], 0.085, 0.012),
                  (255, 150 + 12 * i, 40), k=0.05, emis=1.0)
    elif hat == 'cryo':
        S.add(sphere((0.0, 1.17 + y0, 0), 0.225), robe, k=0.06)
        S.cut(sphere((0.2, 1.14 + y0, 0), 0.15), SKIN, k=0.02)
        S.add(sphere((0.06, 1.14 + y0, 0), 0.165), SKIN, k=0.01)
        for sz in (1, -1):
            S.add(sphere((0.2, 1.175 + y0, 0.07 * sz), 0.026), (25, 20, 30), k=0)
        for i, (a, hh) in enumerate(((0, 0.3), (60, 0.22), (120, 0.2), (180, 0.24), (240, 0.2), (300, 0.22))):
            ra = np.radians(a)
            S.add(octa((0.19 * np.cos(ra), 1.4 + y0, 0.19 * np.sin(ra)), hh * 0.6, (0.3, 1.5, 0.3), R=rot(az=-18 * np.cos(ra), ax=18 * np.sin(ra))),
                  (170, 225, 255), k=0.01, emis=0.25)
    elif hat == 'tempete':
        S.add(ellipsoid((0.0, 1.36 + y0, 0), (0.56, 0.05, 0.56), R=rot(az=7)), dark, k=0.02)
        S.add(capsule((0.0, 1.36 + y0, 0), (0.0, 1.56 + y0, 0), 0.3, 0.02), robe, k=0.06)
        S.add(chain([(-0.16, 1.02 + y0, 0.1), (-0.42, 1.0 + y0 + 0.06 * w, 0.12), (-0.66, 1.1 + y0 - 0.06 * w, 0.1), (-0.86, 1.02 + y0 + 0.08 * w, 0.12)], 0.07, 0.03),
              (255, 240, 110), k=0.04, emis=0.7)
    elif hat == 'druide':
        S.add(ellipsoid((0.0, 1.3 + y0, 0), (0.22, 0.1, 0.22)), robe, k=0.05)
        for sz in (1, -1):
            b0 = (0.0, 1.32 + y0, 0.12 * sz)
            b1 = (-0.04, 1.58 + y0, 0.3 * sz)
            S.add(capsule(b0, b1, 0.04, 0.03), BONE, k=0.02)
            S.add(capsule(b1, (0.12, 1.78 + y0, 0.4 * sz), 0.03, 0.01), BONE, k=0.02)
            S.add(capsule(b1, (-0.2, 1.8 + y0, 0.34 * sz), 0.03, 0.01), BONE, k=0.02)
            S.add(capsule((-0.01, 1.46 + y0, 0.22 * sz), (0.14, 1.52 + y0, 0.3 * sz), 0.025, 0.008), BONE, k=0.02)
        for a in (30, 100, 170, 240, 310):
            ra = np.radians(a)
            S.add(ellipsoid((0.26 * np.cos(ra), 1.0 + y0, 0.26 * np.sin(ra)), (0.12, 0.035, 0.08), R=rot(ay=-a)), (60, 110, 60), k=0.03)
    elif hat == 'chrono':
        # haut-de-forme a bandeau dore et grand anneau d'horloge derriere la tete
        S.add(ellipsoid((0.0, 1.31 + y0, 0), (0.36, 0.04, 0.36), R=rot(az=6)), dark, k=0.02)
        S.add(capsule((0.0, 1.33 + y0, 0), (-0.03, 1.7 + y0, 0), 0.19, 0.2), robe, k=0.03)
        S.add(torus((0.0, 1.38 + y0, 0), 0.2, 0.03, R=rot(az=6)), trim, k=0.01)
        S.add(torus((-0.2, 1.2 + y0, 0), 0.5, 0.028, R=rot(az=90)), orb, k=0.0, emis=0.8)
        for a in (20, 140, 260):
            ra = np.radians(a + 90 * t)
            S.add(sphere((-0.2 + 0.0, 1.2 + y0 + 0.5 * np.sin(ra), 0.5 * np.cos(ra)), 0.05), trim, k=0.0, emis=0.6)
    elif hat == 'alchimiste':
        # bonnet rond, lunettes dorees et fiole lumineuse sur la tete
        S.add(ellipsoid((0.0, 1.3 + y0, 0), (0.24, 0.13, 0.24)), robe, k=0.04)
        for sz in (1, -1):
            S.add(torus((0.21, 1.19 + y0, 0.085 * sz), 0.055, 0.016, R=rot(az=90)), trim, k=0.0)
        S.add(capsule((0.0, 1.4 + y0, 0), (0.0, 1.52 + y0, 0), 0.05, 0.04), (200, 220, 215), k=0.02)
        S.add(sphere((0.0, 1.62 + y0 + 0.01 * w, 0), 0.14), orb, k=0.03, emis=0.9)
        S.add(sphere((0.1, 1.84 + y0 + 0.03 * w, 0.05), 0.04), orb, k=0, emis=0.9)
        S.add(sphere((-0.06, 1.95 + y0 - 0.03 * w, -0.04), 0.028), orb, k=0, emis=0.9)
    elif hat == 'geo':
        # couronne de pierres dressees
        S.add(torus((0.02, 1.3 + y0, 0), 0.18, 0.045, R=rot(az=6)), dark, k=0.02)
        for i, (a, hh) in enumerate(((0, 0.3), (60, 0.42), (120, 0.3), (180, 0.46), (240, 0.32), (300, 0.4))):
            ra = np.radians(a)
            S.add(octa((0.02 + 0.2 * np.cos(ra), 1.42 + y0, 0.2 * np.sin(ra)), hh * 0.55, (0.42, 1.5, 0.42), R=rot(az=-12 * np.cos(ra), ax=12 * np.sin(ra))),
                  (150 + 10 * (i % 2), 128, 110), k=0.01)
        S.add(octa((0.02, 1.62 + y0 + 0.02 * w, 0), 0.11, (0.6, 1.3, 0.6)), orb, k=0, emis=0.9)
    elif hat == 'paladin':
        # heaume clair a crete et aureole
        S.add(sphere((0.0, 1.2 + y0, 0), 0.225), robe, k=0.04)
        S.cut(sphere((0.24, 1.12 + y0, 0), 0.13), SKIN, k=0.02)
        S.add(sphere((0.07, 1.13 + y0, 0), 0.16), SKIN, k=0.01)
        for sz in (1, -1):
            S.add(sphere((0.21, 1.17 + y0, 0.07 * sz), 0.026), (25, 20, 30), k=0)
        S.add(chain([(0.14, 1.4 + y0, 0), (-0.04, 1.5 + y0, 0), (-0.22, 1.38 + y0, 0)], 0.05, 0.03), trim, k=0.02)
        S.add(torus((0.0, 1.72 + y0 + 0.01 * w, 0), 0.24, 0.03, R=rot(az=8)), orb, k=0, emis=1.0)
    elif hat == 'oracle':
        # large chapeau plat, voile et troisieme oeil
        S.add(ellipsoid((0.0, 1.34 + y0, 0), (0.6, 0.04, 0.6), R=rot(az=-6)), dark, k=0.02)
        S.add(ellipsoid((0.0, 1.38 + y0, 0), (0.2, 0.1, 0.2)), robe, k=0.04)
        for a in (120, 180, 240):
            ra = np.radians(a)
            S.add(capsule((0.5 * np.cos(ra), 1.32 + y0, 0.5 * np.sin(ra)), (0.5 * np.cos(ra) - 0.03 * w, 0.8 + y0, 0.5 * np.sin(ra)), 0.03, 0.012), robe, k=0.02)
        S.add(sphere((0.2, 1.27 + y0, 0), 0.04), orb, k=0, emis=1.0)
        for a in (0, 120, 240):
            ra = np.radians(a + 360 * t / 3)
            S.add(octa((0.32 * np.cos(ra), 1.62 + y0, 0.32 * np.sin(ra)), 0.07, (0.6, 1.3, 0.6)), orb, k=0, emis=0.9)
    elif hat == 'astro':
        # chapeau pointu droit, etoile au sommet et petites lunes en orbite
        S.add(ellipsoid((-0.02, 1.31 + y0, 0), (0.46, 0.045, 0.46), R=rot(az=8)), dark, k=0.02)
        S.add(chain([(-0.02, 1.31 + y0, 0), (-0.03, 1.6 + y0, 0), (-0.02, 1.9 + y0, 0)], 0.2, 0.02), robe, k=0.05)
        S.add(torus((-0.02, 1.36 + y0, 0), 0.2, 0.03, R=rot(az=6)), (220, 226, 255), k=0.01)
        S.add(octa((-0.02, 2.0 + y0 + 0.02 * w, 0), 0.12, (1, 1, 1)), orb, k=0, emis=1.0)
        for a in (0, 180):
            ra = np.radians(a + 360 * t / 2)
            S.add(sphere((-0.02 + 0.42 * np.cos(ra), 1.62 + y0, 0.42 * np.sin(ra)), 0.055), (240, 236, 200), k=0, emis=0.8)
    S.add(capsule((0.0, 0.93 + y0, -0.2), (0.3, 0.84 + y0, -0.36), 0.088, 0.075), robe, k=0.05)
    S.add(sphere((0.34, 0.84 + y0, -0.385), 0.06), SKIN, k=0.02)
    hx = 0.14 + 0.13 * w
    S.add(capsule((0.0, 0.93 + y0, 0.2), (hx, 0.62 + y0, 0.31), 0.088, 0.075), robe, k=0.05)
    S.add(sphere((hx + 0.03, 0.6 + y0, 0.32), 0.056), SKIN, k=0.02)
    sx, sz0 = 0.36, -0.42
    S.add(capsule((sx + 0.03 * w, 0.02, sz0), (sx, 1.5 + y0, sz0), 0.03), (50, 40, 36), k=0)
    for a in (0, 120, 240):
        ca, sa = np.cos(np.radians(a)), np.sin(np.radians(a))
        S.add(chain([(sx, 1.48 + y0, sz0), (sx + 0.12 * ca, 1.58 + y0, sz0 + 0.12 * sa),
                     (sx + 0.09 * ca, 1.72 + y0, sz0 + 0.09 * sa)], 0.022, 0.012), trim, k=0.02)
    S.add(sphere((sx, 1.64 + y0, sz0), 0.1), orb, k=0, emis=1.0)
    return S


# ---------------------------------------------------------------- boss

BOSS_CAM = dict(ext=1.6, center=(0, 1.08, 0))


def treant(t=0.0):
    S = Scene()
    w = np.sin(PI2 * t)
    bark = (72, 54, 40)
    leaf = (44, 62, 42)
    glow = (170, 255, 90)
    S.add(disp(capsule((0, 0.15, 0), (0.03 * w, 1.3, 0), 0.44, 0.32), 0.035, 8), bark, k=0)
    for a in (20, 80, 150, 210, 280, 330):
        ra = np.radians(a)
        ca, sa = np.cos(ra), np.sin(ra)
        S.add(chain([(0.25 * ca, 0.34, 0.25 * sa), (0.52 * ca, 0.14, 0.52 * sa), (0.78 * ca, 0.03, 0.78 * sa)], 0.13, 0.04), bark, k=0.08)
    for sz in (1, -1):
        ph = w * sz
        sh = (0.05, 1.12, 0.3 * sz)
        el = (0.3 + 0.1 * ph, 1.3 + 0.08 * ph, 0.66 * sz)
        hand = (0.66 + 0.12 * ph, 0.98 - 0.1 * ph, 0.76 * sz)
        S.add(capsule(sh, el, 0.15, 0.1), bark, k=0.08)
        S.add(capsule(el, hand, 0.1, 0.075), bark, k=0.06)
        for d in ((0.2, 0.1, 0.07), (0.22, -0.05, 0.0), (0.17, -0.16, -0.08)):
            S.add(capsule(hand, (hand[0] + d[0], hand[1] + d[1], hand[2] + d[2] * sz), 0.04, 0.008), bark, k=0.02)
        S.add(chain([(0, 1.5, 0.2 * sz), (0.08, 1.98, 0.46 * sz), (0.3, 2.2, 0.56 * sz)], 0.06, 0.015), bark, k=0.05)
        S.add(capsule((0.08, 1.98, 0.46 * sz), (-0.14, 2.24, 0.62 * sz), 0.035, 0.01), bark, k=0.03)
    for x, y, z, r in ((-0.1, 1.78, 0.0, 0.38), (0.22, 1.7, 0.26, 0.27), (0.15, 1.72, -0.29, 0.28), (-0.34, 1.62, 0.27, 0.25),
                       (-0.32, 1.64, -0.26, 0.25), (0.0, 2.06, 0.0, 0.25)):
        S.add(disp(sphere((x + 0.03 * w, y, z), r), 0.045, 9), leaf, k=0.08)
    eyes(S, (0.2, 1.02, 0), glow, dx=0.17, dy=0.06, dz=0.14, r=0.065)
    S.cut(ellipsoid((0.4, 0.78, 0), (0.12, 0.1, 0.17)), (20, 40, 14))
    S.add(ellipsoid((0.31, 0.78, 0), (0.05, 0.07, 0.13)), glow, k=0, emis=1.0)
    for x, y, z in ((0.3, 0.42, 0.3), (-0.2, 0.7, 0.38), (0.34, 1.2, -0.2), (0.1, 0.5, -0.42)):
        S.add(sphere((x, y, z), 0.065), (205, 95, 255), k=0.02, emis=0.9)
    return S


def lich(t=0.0):
    S = Scene()
    w = np.sin(PI2 * t)
    y = 0.14 + 0.06 * np.sin(PI2 * t)
    robe = (48, 38, 74)
    glow = (120, 255, 170)
    gold = (238, 200, 110)
    S.add(disp(capsule((0.03 * w, 0.26 + y, 0), (0, 1.24 + y, 0), 0.46, 0.25), 0.03, 10, t * 3), robe, k=0)
    for a in (30, 100, 160, 220, 300):
        ra = np.radians(a)
        S.add(capsule((0.36 * np.cos(ra), 0.3 + y, 0.36 * np.sin(ra)), (0.5 * np.cos(ra) - 0.06 * w, -0.06 + y, 0.5 * np.sin(ra)), 0.12, 0.02), darker(robe, 0.8), k=0.08)
    S.add(ellipsoid((-0.16, 1.52 + y, 0), (0.1, 0.3, 0.34)), darker(robe, 0.8), k=0.05)
    for sz in (1, -1):
        S.add(ellipsoid((0, 1.32 + y, 0.36 * sz), (0.22, 0.13, 0.18)), BONE, k=0.02)
        S.add(capsule((0.02, 1.36 + y, 0.5 * sz), (0.0, 1.56 + y, 0.6 * sz), 0.05, 0.01), BONE, k=0.02)
    for i, yy in enumerate((0.98, 1.08, 1.18)):
        S.add(torus((0.2, yy + y, 0), 0.12, 0.022, R=rot(az=75)), BONE, k=0.01)
    hc = (0.06, 1.6 + y, 0)
    S.add(sphere(hc, 0.2), BONE, k=0.02)
    S.add(box((hc[0] + 0.06, hc[1] - 0.18, 0), (0.1, 0.05, 0.1), r=0.03), BONE, k=0.03)
    for sz in (1, -1):
        S.cut(sphere((hc[0] + 0.17, hc[1] + 0.02, 0.085 * sz), 0.062), (10, 20, 14))
        S.add(sphere((hc[0] + 0.14, hc[1] + 0.02, 0.085 * sz), 0.03), glow, k=0, emis=1.0)
    S.add(torus((hc[0] - 0.01, hc[1] + 0.15, 0), 0.165, 0.03, R=rot(az=8)), gold, k=0.01)
    for a in (0, 60, 120, 180, 240, 300):
        ra = np.radians(a)
        bx, bz = hc[0] - 0.01 + 0.165 * np.cos(ra), 0.165 * np.sin(ra)
        S.add(capsule((bx, hc[1] + 0.16, bz), (bx * 1.1, hc[1] + 0.36, bz * 1.15), 0.035, 0.006), gold, k=0.01)
    h1 = (0.46, 1.3 + y + 0.04 * w, 0.34)
    S.add(capsule((0.02, 1.3 + y, 0.36), (0.28, 1.12 + y, 0.42), 0.09, 0.07), robe, k=0.05)
    S.add(capsule((0.28, 1.12 + y, 0.42), h1, 0.05, 0.035), BONE, k=0.02)
    S.add(disp(sphere((h1[0] + 0.06, h1[1] + 0.2, h1[2]), 0.14), 0.02, 12, t * 6), glow, k=0, emis=1.0)
    h2 = (0.4, 1.02 + y, -0.46)
    S.add(capsule((0.02, 1.3 + y, -0.36), h2, 0.09, 0.06), robe, k=0.05)
    S.add(capsule((0.44, 0.08, -0.5), (0.44, 2.02 + y, -0.5), 0.035), (40, 34, 40), k=0)
    S.add(torus((0.44, 2.12 + y, -0.5), 0.15, 0.03, R=rot(ax=90, ay=40)), BONE, k=0.01)
    S.add(sphere((0.44, 2.12 + y, -0.5), 0.085), glow, k=0, emis=1.0)
    for i in range(4):
        S.add(sphere((-0.3 - 0.12 * i, 0.12 + y + 0.05 * np.sin(PI2 * t + i), 0.1 * np.cos(i * 2.0)), 0.05 - 0.008 * i), glow, k=0, emis=1.0)
    return S


def demon_lord(t=0.0):
    S = demon(t, c=(110, 26, 30))
    w = np.sin(PI2 * t)
    y0 = 0.02 * np.sin(2 * PI2 * t)
    for sz in (1, -1):
        a = (-0.12, 1.2 + y0, 0.2 * sz)
        b = (-0.5, 1.95 + y0 + 0.1 * w, 0.8 * sz)
        d = (-0.42, 1.5 + y0 + 0.2 * w, 1.42 * sz)
        S.add(capsule(a, b, 0.06, 0.035), (50, 14, 18), k=0.04)
        S.add(capsule(b, d, 0.035, 0.012), (50, 14, 18), k=0.03)
        S.add(ellipsoid((-0.42, 1.38 + y0 + 0.1 * w, 0.78 * sz), (0.04, 0.5, 0.56), R=rot(ax=-34 * sz, ay=14 * sz)), (92, 22, 34), k=0.06)
        S.add(capsule(b, (-0.5, 1.1 + y0 + 0.14 * w, 1.0 * sz), 0.025, 0.008), (50, 14, 18), k=0.03)
    hx, hy, hz = 0.44, 0.62 + y0, 0.5
    S.add(box((hx + 0.36, hy + 0.5, hz), (0.07, 0.62, 0.02), r=0.015, R=rot(az=-36)), (255, 150, 40), k=0, emis=1.0)
    S.add(box((hx + 0.05, hy + 0.07, hz), (0.17, 0.03, 0.04), r=0.01, R=rot(az=-36)), (214, 200, 170), k=0)
    for a in (-40, 0, 40):
        ra = np.radians(a)
        S.add(capsule((0.1, 1.5 + y0, 0.1 * np.sin(ra)), (0.02 - 0.06 * np.cos(ra), 1.74 + y0, 0.2 * np.sin(ra)), 0.04, 0.006), (214, 200, 170), k=0.02)
    return S


def colossus(t=0.0):
    S = golem(t, rock=(96, 92, 84), core=(90, 235, 255), moss=(228, 200, 120))
    w = np.sin(PI2 * t)
    y0 = 0.02 * np.sin(2 * PI2 * t)
    gold = (236, 204, 120)
    cy = (90, 235, 255)
    S.add(box((0.08, 1.5 + y0, 0), (0.17, 0.05, 0.17), r=0.02), gold, k=0.02)
    S.add(sphere((0.23, 1.32 + y0, 0), 0.075), cy, k=0, emis=1.0)
    for sz in (1, -1):
        S.add(box((0.0, 1.44 + y0 + 0.05 * w * sz, 0.62 * sz), (0.12, 0.1, 0.1), r=0.03, R=rot(ay=30 * sz, az=14)), (96, 92, 84), k=0)
        S.add(torus((0.05, 0.74 + y0, 0.5 * sz), 0.17, 0.022), cy, k=0, emis=1.0)
        S.add(box((0.3, 1.06 + y0, 0.14 * sz), (0.02, 0.1, 0.03)), gold, k=0.01)
    S.add(torus((0, 0.34 + y0, 0), 0.6, 0.02), cy, k=0, emis=0.9)
    for a in (0, 90, 180, 270):
        ra = np.radians(a) + PI2 * t / 4
        S.add(octa((0.6 * np.cos(ra), 0.34 + y0, 0.6 * np.sin(ra)), 0.09, (0.6, 1.3, 0.6)), gold, k=0)
    return S


def titan(t=0.0):
    S = Scene()
    w = np.sin(PI2 * t)
    y0 = 0.02 * np.sin(2 * PI2 * t)
    ice = (170, 222, 255)
    ice2 = (205, 238, 255)
    core = (90, 170, 255)
    kw = dict(emis=0.2)
    S.add(octa((0, 1.02 + y0, 0), 0.62, (0.8, 1.05, 0.7)), ice, k=0, **kw)
    S.add(octa((0, 0.5 + y0, 0), 0.34, (0.9, 0.8, 0.8)), ice2, k=0.02, **kw)
    S.add(sphere((0.26, 1.04 + y0, 0), 0.11), core, k=0.01, emis=1.0)
    S.add(octa((0.08, 1.58 + y0, 0), 0.24, (0.8, 1.0, 0.8)), ice2, k=0.01, **kw)
    for sz in (1, -1):
        S.add(box((0.25, 1.6 + y0, 0.08 * sz), (0.03, 0.025, 0.045), R=rot(ay=-20 * sz)), (240, 255, 255), k=0, emis=1.0)
        ph = w * sz
        S.add(octa((0.0, 1.32 + y0, 0.5 * sz), 0.32, (0.7, 0.9, 0.7), R=rot(ax=30 * sz)), ice, k=0.01, **kw)
        S.add(octa((0.1 - 0.1 * ph, 0.92 + y0, 0.72 * sz), 0.3, (0.5, 1.2, 0.5), R=rot(az=20 * ph)), ice2, k=0.01, **kw)
        S.add(octa((0.22 - 0.2 * ph, 0.48 + y0, 0.76 * sz), 0.3, (0.7, 0.9, 0.7)), ice, k=0.01, **kw)
        S.add(octa((0.14 * ph, 0.2, 0.24 * sz), 0.3, (0.6, 1.0, 0.6)), ice, k=0.01, **kw)
        S.add(octa((0.0, 1.66 + y0, 0.44 * sz), 0.22, (0.35, 1.5, 0.35), R=rot(ax=22 * sz)), ice2, k=0.01, **kw)
    for a, hh in ((0, 0.3), (72, 0.24), (144, 0.2), (216, 0.2), (288, 0.24)):
        ra = np.radians(a)
        S.add(octa((0.08 + 0.15 * np.cos(ra), 1.84 + y0, 0.15 * np.sin(ra)), hh * 0.62, (0.3, 1.6, 0.3), R=rot(az=-16 * np.cos(ra), ax=16 * np.sin(ra))), ice2, k=0.01, **kw)
    for i in range(4):
        aa = PI2 * t / 2 + i * PI2 / 4
        S.add(octa((0.95 * np.cos(aa), 1.4 + 0.2 * np.sin(aa * 2), 0.95 * np.sin(aa)), 0.1, (0.5, 1.3, 0.5)), ice2, k=0, **kw)
    return S


# ---------------------------------------------------------------- decors

def d_pillar(t=0.0):
    S = Scene()
    st = (92, 96, 92)
    S.add(disp(box((0, 0.95, 0), (0.24, 0.95, 0.24), r=0.04), 0.012, 9), st, k=0)
    S.add(box((0, 0.08, 0), (0.36, 0.08, 0.36), r=0.03), darker(st, 0.85), k=0.02)
    S.add(box((0, 1.92, 0), (0.3, 0.06, 0.3), r=0.03, R=rot(az=6)), darker(st, 0.85), k=0.02)
    for yy, hh in ((1.5, 0.12), (1.1, 0.16), (0.66, 0.1)):
        S.add(box((0.245, yy, 0.0), (0.012, hh, 0.035)), (60, 230, 200), k=0, emis=1.0)
        S.add(box((0.245, yy + hh * 0.5, 0.09), (0.012, 0.03, 0.07)), (60, 230, 200), k=0, emis=1.0)
        S.add(box((0.0, yy, 0.245), (0.035, hh, 0.012)), (60, 230, 200), k=0, emis=1.0)
    return S


def d_column(t=0.0):
    S = Scene()
    st = (210, 208, 196)
    S.add(cyl((0, 0.5, 0), 0.5, 0.26, rr=0.03), st, k=0)
    S.cut(box((0.1, 1.05, 0.05), (0.5, 0.2, 0.5), R=rot(az=24, ax=10)), (150, 148, 140), k=0.03)
    S.add(cyl((0, 0.07, 0), 0.07, 0.36, rr=0.03), darker(st, 0.9), k=0.02)
    S.add(cyl((0.62, 0.14, 0.24), 0.2, 0.14, rr=0.03, R=rot(az=82, ay=30)), st, k=0)
    S.add(box((-0.5, 0.08, 0.3), (0.12, 0.08, 0.1), r=0.03, R=rot(ay=30)), darker(st, 0.9), k=0)
    S.add(box((0.3, 0.06, -0.44), (0.1, 0.06, 0.08), r=0.03, R=rot(ay=-20)), darker(st, 0.9), k=0)
    return S


def d_deadtree(t=0.0):
    S = Scene()
    bark = (50, 44, 40)
    S.add(disp(chain([(0, 0, 0), (0.06, 0.6, 0.02), (-0.04, 1.15, 0), (0.05, 1.6, 0.03)], 0.2, 0.09), 0.02, 9), bark, k=0)
    for a in (30, 150, 270):
        ra = np.radians(a)
        S.add(capsule((0.12 * np.cos(ra), 0.14, 0.12 * np.sin(ra)), (0.46 * np.cos(ra), 0.02, 0.46 * np.sin(ra)), 0.09, 0.03), bark, k=0.06)
    for (b0, b1, b2) in (((0.0, 1.1, 0), (0.46, 1.5, 0.2), (0.74, 1.96, 0.3)), ((0.0, 1.3, 0), (-0.42, 1.74, -0.1), (-0.72, 1.86, -0.3)),
                         ((0.04, 1.6, 0), (0.1, 2.0, -0.2), (0.34, 2.3, -0.3)), ((0.0, 0.9, 0), (-0.36, 1.2, 0.3), (-0.6, 1.5, 0.5))):
        S.add(chain([b0, b1, b2], 0.07, 0.012), bark, k=0.04)
        S.add(capsule(b1, (b1[0] * 1.5, b1[1] + 0.34, b1[2] * 1.6 + 0.1), 0.03, 0.006), bark, k=0.02)
    return S


def d_bigshroom(t=0.0):
    S = Scene()
    S.add(ellipsoid((0, 1.2, 0), (0.78, 0.42, 0.78)), (66, 40, 80), k=0)
    S.cut(box((0, 0.74, 0), (1.0, 0.3, 1.0)), (150, 140, 150), k=0.03)
    S.add(chain([(0.04, 0, 0), (-0.04, 0.6, 0), (0.0, 1.08, 0)], 0.2, 0.13), (206, 200, 190), k=0.02)
    for a, r, yy, s in ((20, 0.4, 1.47, 0.1), (110, 0.5, 1.38, 0.08), (200, 0.36, 1.5, 0.09), (290, 0.52, 1.36, 0.085), (330, 0.14, 1.6, 0.08), (160, 0.68, 1.22, 0.06)):
        ra = np.radians(a)
        S.add(sphere((r * np.cos(ra), yy, r * np.sin(ra)), s), (90, 250, 220), k=0.02, emis=0.9)
    S.add(ellipsoid((0.5, 0.3, 0.3), (0.3, 0.16, 0.3)), (66, 40, 80), k=0)
    S.add(capsule((0.5, 0, 0.3), (0.5, 0.26, 0.3), 0.07, 0.05), (206, 200, 190), k=0.02)
    return S


def d_thorns(t=0.0):
    S = Scene()
    c = (44, 30, 50)
    for (p0, p1, p2, p3) in (((0, 0, 0), (0.1, 0.7, 0), (-0.1, 1.4, 0.1), (0.2, 2.1, 0.0)),
                              ((0.2, 0, 0.1), (0.6, 0.5, 0.2), (0.8, 1.1, 0.1), (0.6, 1.6, 0.3)),
                              ((-0.2, 0, -0.1), (-0.6, 0.4, -0.2), (-0.74, 1.0, 0.0), (-0.5, 1.4, -0.2))):
        S.add(chain([p0, p1, p2, p3], 0.16, 0.012), c, k=0.06)
        for q in (p1, p2):
            S.add(capsule(q, (q[0] + 0.24, q[1] + 0.14, q[2] + 0.1), 0.05, 0.006), c, k=0.03)
            S.add(capsule(q, (q[0] - 0.2, q[1] + 0.18, q[2] - 0.12), 0.05, 0.006), c, k=0.03)
    for x, y, z in ((0.06, 0.9, 0.12), (0.7, 0.8, 0.22), (-0.66, 0.7, -0.02), (0.05, 1.7, 0.1)):
        S.add(sphere((x, y, z), 0.06), (240, 70, 200), k=0.02, emis=0.9)
    return S


def d_bones(t=0.0):
    S = Scene()
    S.add(sphere((0.1, 0.24, 0.1), 0.24), BONE, k=0)
    S.add(box((0.24, 0.1, 0.1), (0.12, 0.07, 0.12), r=0.03), BONE, k=0.03)
    for sz in (1, -1):
        S.cut(sphere((0.3, 0.27, 0.1 + 0.1 * sz), 0.075), (20, 14, 20))
    for i in range(4):
        S.add(torus((-0.5 + 0.02 * i, 0.2, -0.1 - 0.13 * i + 0.3), 0.24 - 0.02 * i, 0.03, R=rot(ax=90, ay=20)), BONE, k=0)
    S.add(capsule((-0.74, 0.05, 0.5), (-0.1, 0.05, 0.62), 0.045), BONE, k=0)
    S.add(sphere((-0.76, 0.06, 0.5), 0.07), BONE, k=0.02)
    S.add(sphere((-0.08, 0.06, 0.62), 0.07), BONE, k=0.02)
    return S


def d_obelisk(t=0.0):
    S = Scene()
    st = (212, 196, 150)
    S.add(box((0, 0.1, 0), (0.4, 0.1, 0.4), r=0.03), darker(st, 0.9), k=0)
    S.add(capsule((0, 0.2, 0), (0, 1.9, 0), 0.25, 0.13), st, k=0.02)
    S.add(octa((0, 2.02, 0), 0.2, (0.7, 1.2, 0.7)), (250, 200, 80), k=0.01, emis=0.9)
    for yy in (0.6, 0.95, 1.3, 1.6):
        S.add(box((0.21 - 0.02 * yy, yy, 0.0), (0.02, 0.07, 0.05)), (250, 200, 80), k=0, emis=1.0)
    return S


def d_urn(t=0.0):
    S = Scene()
    c = (206, 180, 140)
    S.add(ellipsoid((0, 0.36, 0), (0.32, 0.36, 0.32)), c, k=0)
    S.add(cyl((0, 0.76, 0), 0.08, 0.15, rr=0.02), c, k=0.05)
    S.add(torus((0, 0.84, 0), 0.17, 0.035), darker(c, 0.9), k=0.01)
    S.add(torus((0, 0.4, 0), 0.325, 0.02), (60, 50, 50), k=0)
    S.add(ellipsoid((0.56, 0.2, 0.2), (0.2, 0.2, 0.2)), c, k=0)
    S.cut(box((0.56, 0.42, 0.2), (0.3, 0.14, 0.3), R=rot(az=20)), (120, 100, 80))
    return S


def d_icespike(t=0.0):
    S = Scene()
    for i, (x, z, s, a1, a2) in enumerate(((0, 0, 1.0, 4, 0), (0.36, 0.14, 0.62, -24, 10), (-0.36, 0.1, 0.7, 26, -8), (0.1, -0.34, 0.5, -8, -24), (-0.16, 0.36, 0.42, 12, 26))):
        S.add(octa((x, 0.75 * s, z), 0.5 * s, (0.42, 1.55, 0.42), R=rot(az=a1, ax=a2)), (176 + 8 * i, 226, 255), k=0.01, emis=0.2)
    return S


def d_pine(t=0.0):
    S = Scene()
    S.add(capsule((0, 0, 0), (0, 0.5, 0), 0.1, 0.08), (50, 40, 36), k=0)
    for i, (y, r) in enumerate(((0.4, 0.62), (0.85, 0.5), (1.25, 0.38), (1.6, 0.26))):
        S.add(capsule((0, y, 0), (0, y + 0.55, 0), r, 0.02), (40, 64, 66), k=0.02)
        S.add(capsule((0, y + 0.2, 0), (0, y + 0.58, 0), r * 0.74, 0.03), (232, 242, 250), k=0.01)
    return S


# ---------------------------------------------------------------- Abysses englouties : monstres, boss, decors
def jelly(t=0.0):
    """Meduse : cloche bombee qui bat, taches lumineuses, tentacules qui ondulent."""
    S = Scene()
    w = np.sin(PI2 * t)
    y = 1.0 + 0.07 * w
    q = 0.05 * w
    c, glow = (150, 118, 236), (120, 244, 255)
    S.add(ellipsoid((0, y, 0), (0.4 + q, 0.3 - q * 0.6, 0.38 + q)), c, k=0, spec=0.9, gloss=60)
    S.add(ellipsoid((0, y - 0.16, 0), (0.36 + q, 0.1, 0.34 + q)), darker(c, 0.7), k=0.05)
    for a in (20, 100, 180, 260, 330):
        ra = np.radians(a)
        S.add(sphere((0.3 * np.cos(ra), y + 0.16, 0.28 * np.sin(ra)), 0.06), glow, k=0.02, emis=0.9)
    S.add(sphere((0, y + 0.3, 0), 0.07), glow, k=0.02, emis=0.9)
    for i, a in enumerate((0, 60, 120, 180, 240, 300)):
        ra = np.radians(a)
        ca, sa = np.cos(ra), np.sin(ra)
        ph = w * (1 if i % 2 else -1)
        S.add(chain([(0.26 * ca, y - 0.2, 0.26 * sa), (0.3 * ca + 0.07 * ph, y - 0.52, 0.3 * sa), (0.22 * ca - 0.07 * ph, y - 0.84, 0.22 * sa)], 0.045, 0.012),
              darker(c, 0.85), k=0.03)
    for sz in (1, -1):
        S.add(sphere((0.35, y + 0.0, 0.12 * sz), 0.05), (245, 250, 255), k=0.01, emis=0.7)
        S.add(sphere((0.39, y + 0.0, 0.125 * sz), 0.024), (20, 14, 40), k=0)
    return S


def crab(t=0.0):
    """Crabe cuirasse : carapace large, grosses pinces, yeux au bout de tiges."""
    S = Scene()
    w = np.sin(PI2 * t)
    c = (198, 74, 54)
    S.add(disp(ellipsoid((0, 0.38, 0), (0.33, 0.2, 0.46)), 0.014, 10), c, k=0, spec=0.6, gloss=40)
    S.add(ellipsoid((0.02, 0.28, 0), (0.29, 0.12, 0.4)), (234, 198, 164), k=0.03)
    for i, lx in enumerate((0.12, -0.04, -0.2)):
        for sz in (1, -1):
            ph = w * (1 if (i + (sz > 0)) % 2 == 0 else -1) * 0.08
            S.add(capsule((lx, 0.32, 0.36 * sz), (lx + ph * 0.5, 0.46, 0.66 * sz), 0.05, 0.04), darker(c, 0.85), k=0.03, spec=0.5)
            S.add(capsule((lx + ph * 0.5, 0.46, 0.66 * sz), (lx + ph, 0.02, 0.8 * sz), 0.04, 0.012), darker(c, 0.75), k=0.02, spec=0.5)
    for sz in (1, -1):
        lift = 0.05 * w * sz
        S.add(capsule((0.2, 0.36, 0.34 * sz), (0.42, 0.46 + lift, 0.5 * sz), 0.07, 0.06), c, k=0.04, spec=0.5)
        S.add(ellipsoid((0.58, 0.5 + lift, 0.5 * sz), (0.18, 0.12, 0.11)), darker(c, 1.1), k=0.04, spec=0.6)
        S.add(capsule((0.6, 0.42 + lift, 0.5 * sz), (0.78, 0.4 + lift, 0.5 * sz), 0.05, 0.012), darker(c, 0.8), k=0.01)
        S.add(capsule((0.64, 0.56 + lift, 0.5 * sz), (0.8, 0.5 + lift, 0.5 * sz), 0.05, 0.012), darker(c, 1.1), k=0.01)
        S.add(capsule((0.26, 0.5, 0.1 * sz), (0.31, 0.68, 0.12 * sz), 0.025, 0.02), darker(c, 0.8), k=0.01)
        S.add(sphere((0.32, 0.71, 0.12 * sz), 0.05), (245, 245, 235), k=0, emis=0.5)
        S.add(sphere((0.36, 0.71, 0.125 * sz), 0.024), (16, 12, 12), k=0)
    S.cut(ellipsoid((0.33, 0.3, 0), (0.05, 0.03, 0.12)), (70, 20, 16))
    return S


def piranha(t=0.0):
    """Piranha d'encre : petit poisson a machoire dentue, qui nage au-dessus du sol."""
    S = Scene()
    w = np.sin(PI2 * t)
    y = 0.8 + 0.04 * np.cos(PI2 * t)
    c = (58, 98, 124)
    S.add(ellipsoid((0, y, 0), (0.34, 0.21, 0.13)), c, k=0, spec=0.8, gloss=50)
    S.add(ellipsoid((0.03, y - 0.09, 0), (0.28, 0.12, 0.115)), (214, 92, 70), k=0.05, spec=0.7)
    S.add(ellipsoid((-0.44, y, 0.07 * w), (0.13, 0.21, 0.03), R=rot(ay=22 * w)), darker(c, 0.8), k=0.04)
    S.add(ellipsoid((-0.04, y + 0.23, 0), (0.17, 0.09, 0.02)), darker(c, 0.8), k=0.03)
    S.cut(ellipsoid((0.3, y - 0.05, 0), (0.11, 0.05, 0.15)), (60, 14, 20))
    for sz in (1, -1):
        S.add(sphere((0.2, y + 0.07, 0.105 * sz), 0.05), (255, 224, 70), k=0, emis=0.8)
        S.add(sphere((0.235, y + 0.07, 0.115 * sz), 0.024), (12, 12, 12), k=0)
        S.add(ellipsoid((0.02, y - 0.04, 0.15 * sz), (0.09, 0.02, 0.07), R=rot(ax=30 * sz)), darker(c, 0.8), k=0.02)
        for dx in (0.24, 0.31):
            S.add(capsule((dx, y - 0.0, 0.05 * sz), (dx + 0.01, y - 0.07, 0.05 * sz), 0.014, 0.004), (245, 245, 235), k=0)
            S.add(capsule((dx + 0.02, y - 0.1, 0.05 * sz), (dx + 0.03, y - 0.04, 0.05 * sz), 0.014, 0.004), (245, 245, 235), k=0)
    return S


def eel(t=0.0):
    """Murene : long corps qui serpente au sol, tete dressee, gueule ouverte."""
    S = Scene()
    w = np.sin(PI2 * t)
    c = (74, 116, 84)
    pts = [(-0.74, 0.09, 0.14 * w), (-0.46, 0.12, -0.16 * w), (-0.16, 0.2, 0.12 * w), (0.1, 0.46, 0.0), (0.24, 0.78, 0.0)]
    S.add(chain(pts, 0.07, 0.15), c, k=0.05, spec=0.7, gloss=40)
    S.add(ellipsoid((0.38, 0.84, 0), (0.21, 0.12, 0.13)), c, k=0.06, spec=0.7)
    S.add(ellipsoid((0.36, 0.75, 0), (0.18, 0.06, 0.11)), (206, 196, 130), k=0.04)
    S.cut(ellipsoid((0.5, 0.79, 0), (0.1, 0.035, 0.14)), (70, 16, 22))
    for sz in (1, -1):
        S.add(sphere((0.42, 0.9, 0.09 * sz), 0.04), (255, 226, 80), k=0, emis=0.9)
        S.add(sphere((0.45, 0.9, 0.1 * sz), 0.018), (12, 12, 12), k=0)
        for dx in (0.46, 0.53):
            S.add(capsule((dx, 0.83, 0.05 * sz), (dx + 0.01, 0.77, 0.05 * sz), 0.013, 0.004), (245, 245, 235), k=0)
    for (x, yy, z) in ((-0.5, 0.2, -0.1 * w), (-0.2, 0.31, 0.08 * w), (0.06, 0.6, 0.0), (0.2, 0.9, 0.0)):
        S.add(ellipsoid((x, yy + 0.05, z), (0.12, 0.07, 0.015)), darker(c, 0.7), k=0.03)
    for (x, yy, z) in ((-0.6, 0.12, 0.08), (-0.3, 0.2, -0.08), (0.0, 0.36, 0.1), (0.2, 0.66, -0.1)):
        S.add(sphere((x, yy, z), 0.04), (210, 255, 120), k=0.02, emis=0.85)
    return S


def urchin(t=0.0):
    """Oursin : boule herissee de piquants, qui sautille."""
    S = Scene()
    w = np.sin(PI2 * t)
    y = 0.44 + 0.06 * abs(w)
    S.add(sphere((0, y, 0), 0.25), (54, 38, 74), k=0, spec=0.6, gloss=30)
    n = 26
    for i in range(n):
        z = 1 - 1.75 * (i + 0.5) / n
        rr = np.sqrt(max(0.0, 1 - z * z))
        a = i * 2.39996
        d = (rr * np.cos(a), z, rr * np.sin(a))
        L = 0.5 + 0.05 * w * (1 if i % 2 else -1)
        S.add(capsule((d[0] * 0.2, y + d[1] * 0.2, d[2] * 0.2), (d[0] * L, y + d[1] * L, d[2] * L), 0.038, 0.006), (124, 84, 168), k=0.02, spec=0.5)
    for sz in (1, -1):
        S.add(sphere((0.22, y + 0.05, 0.09 * sz), 0.045), (255, 150, 50), k=0, emis=1.0)
    return S


def triton(t=0.0):
    """Triton noye : colosse a peau d'algue, nageoires sur la tete et les bras, yeux blafards."""
    S = Scene()
    w = np.sin(PI2 * t)
    c = (54, 122, 112)
    j = biped(S, t, c, hip=0.56, sh=1.12, head=(0.1, 1.3), head_r=0.2, torso=(0.3, 0.34, 0.28), arm=0.1,
              leg=0.1, stride=0.15, pose='low', lean=0.08, feet=(30, 60, 58))
    hc = j['head']
    y0 = j['y0']
    S.add(ellipsoid((0.16, 0.86 + y0, 0), (0.2, 0.26, 0.2)), (176, 206, 170), k=0.05)
    S.add(ellipsoid((hc[0] - 0.06, hc[1] + 0.2, 0), (0.2, 0.16, 0.025)), (60, 230, 200), k=0.04, emis=0.6)
    for sz in (1, -1):
        S.add(sphere((0.08, 1.14 + y0, 0.34 * sz), 0.17), darker(c, 1.12), k=0.06)
        S.add(ellipsoid((hc[0] - 0.02, hc[1] + 0.02, 0.24 * sz), (0.11, 0.13, 0.02), R=rot(ay=26 * sz)), (36, 170, 150), k=0.03)
        S.add(sphere((hc[0] + 0.17, hc[1] + 0.03, 0.08 * sz), 0.05), (190, 255, 240), k=0, emis=1.0)
        S.add(ellipsoid((-0.06, 0.92 + y0, 0.44 * sz), (0.1, 0.16, 0.02), R=rot(ax=18 * sz)), (60, 230, 200), k=0.03, emis=0.6)
        S.add(sphere((0.12 - 0.03 * sz, 1.26 + y0, 0.3 * sz), 0.05), (206, 200, 180), k=0.02)
    S.cut(ellipsoid((hc[0] + 0.18, hc[1] - 0.09, 0), (0.06, 0.035, 0.11)), (16, 40, 40))
    for sz in (1, -1):
        S.add(capsule((hc[0] + 0.18, hc[1] - 0.11, 0.06 * sz), (hc[0] + 0.2, hc[1] - 0.04, 0.06 * sz), 0.016, 0.004), (240, 240, 226), k=0)
    S.add(chain([(-0.18, 0.56, 0), (-0.44, 0.36, 0.08 * w), (-0.7, 0.3, 0.14 * w)], 0.08, 0.02), c, k=0.04)
    S.add(ellipsoid((-0.8, 0.3, 0.16 * w), (0.1, 0.14, 0.02)), (36, 170, 150), k=0.03)
    return S


def angler(t=0.0):
    """Poisson-lanterne : corps rond et sombre, gueule pleine d'aiguilles, leurre lumineux au bout d'une tige."""
    S = Scene()
    w = np.sin(PI2 * t)
    y = 0.86 + 0.05 * np.sin(PI2 * t)
    c = (60, 52, 80)
    S.add(disp(ellipsoid((0, y, 0), (0.38, 0.32, 0.3)), 0.016, 10), c, k=0, spec=0.6, gloss=40)
    S.add(ellipsoid((-0.46, y, 0.06 * w), (0.12, 0.23, 0.03), R=rot(ay=20 * w)), darker(c, 0.8), k=0.05)
    S.cut(ellipsoid((0.3, y - 0.07, 0), (0.2, 0.1, 0.27)), (40, 10, 26))
    for sz in (1, -1):
        S.add(ellipsoid((-0.04, y - 0.06, 0.31 * sz), (0.12, 0.03, 0.11), R=rot(ax=24 * sz)), darker(c, 0.8), k=0.03)
        S.add(sphere((0.2, y + 0.15, 0.17 * sz), 0.055), (240, 246, 250), k=0.01, emis=0.7)
        S.add(sphere((0.24, y + 0.15, 0.185 * sz), 0.026), (10, 10, 14), k=0)
        for dx, dz in ((0.36, 0.06), (0.3, 0.16), (0.2, 0.22)):
            S.add(capsule((dx, y + 0.02, dz * sz), (dx + 0.02, y - 0.1, dz * sz), 0.016, 0.003), (240, 240, 226), k=0)
            S.add(capsule((dx + 0.02, y - 0.16, dz * sz), (dx + 0.03, y - 0.05, dz * sz), 0.016, 0.003), (240, 240, 226), k=0)
    tip = (0.6, y + 0.5 + 0.05 * w, 0)
    S.add(chain([(0.1, y + 0.3, 0), (0.3, y + 0.64, 0), tip], 0.032, 0.014), darker(c, 1.2), k=0.03)
    S.add(sphere(tip, 0.1), (140, 255, 214), k=0.01, emis=1.0)
    return S


def kraken(t=0.0):
    """Kraken des abysses : tete bulbeuse, grands yeux jaunes, huit tentacules, deux bras dresses."""
    S = Scene()
    w = np.sin(PI2 * t)
    c, glow = (126, 54, 100), (120, 255, 230)
    S.add(disp(ellipsoid((-0.1, 1.52, 0), (0.52, 0.74, 0.5), R=rot(az=-12)), 0.03, 8), c, k=0, spec=0.7, gloss=40)
    S.add(disp(sphere((0.04, 0.76, 0), 0.5), 0.02, 9), darker(c, 0.92), k=0.12, spec=0.6)
    S.add(ellipsoid((0.3, 0.66, 0), (0.24, 0.3, 0.3)), (224, 174, 196), k=0.06)
    for sz in (1, -1):
        S.add(sphere((0.4, 1.04, 0.27 * sz), 0.12), (255, 226, 80), k=0.02, emis=0.9)
        S.add(ellipsoid((0.5, 1.04, 0.29 * sz), (0.03, 0.09, 0.03)), (14, 10, 14), k=0)
        ph = w * sz
        arm = [(0.2, 0.84, 0.4 * sz), (0.62, 1.32, 0.78 * sz), (0.92, 1.8 + 0.14 * ph, 0.72 * sz), (1.1, 1.6 + 0.1 * ph, 0.54 * sz)]
        S.add(chain(arm, 0.14, 0.06), c, k=0.06, spec=0.6)
        S.add(ellipsoid(arm[-1], (0.14, 0.09, 0.1)), darker(c, 1.15), k=0.05)
        for u in (0.35, 0.55, 0.75):
            S.add(sphere((0.2 + 0.72 * u + 0.05, 0.84 + 0.96 * u - 0.1, (0.4 + 0.32 * u) * sz), 0.04), (236, 190, 210), k=0.01)
    for i, a in enumerate((25, 70, 115, 160, 200, 245, 290, 335)):
        ra = np.radians(a)
        ca, sa = np.cos(ra), np.sin(ra)
        ph = w * (1 if i % 2 else -1)
        S.add(chain([(0.3 * ca, 0.5, 0.3 * sa), (0.72 * ca, 0.18, 0.72 * sa), (1.04 * ca, 0.3 + 0.16 * ph, 1.04 * sa), (1.16 * ca, 0.72 + 0.22 * ph, 1.16 * sa)], 0.16, 0.04),
              c, k=0.08, spec=0.6)
    S.cut(ellipsoid((0.5, 0.7, 0), (0.08, 0.07, 0.12)), (40, 12, 30))
    for x, yy, z in ((0.2, 1.9, 0.3), (-0.3, 2.0, -0.2), (0.3, 1.5, -0.36), (-0.1, 2.2, 0.1), (0.36, 1.66, 0.12)):
        S.add(sphere((x, yy, z), 0.07), glow, k=0.02, emis=0.9)
    return S


def d_coral(t=0.0):
    """Grand corail a branches, pointes lumineuses, algues au pied."""
    S = Scene()
    c, tip = (228, 98, 112), (255, 206, 186)
    S.add(chain([(0, 0.0, 0), (0.02, 0.5, 0), (-0.04, 0.96, 0.04)], 0.15, 0.09), c, k=0)
    for (a, b, d) in (((0.02, 0.5, 0), (0.42, 0.9, 0.1), (0.5, 1.4, 0.16)), ((0.0, 0.6, 0), (-0.36, 1.0, -0.2), (-0.5, 1.5, -0.16)),
                      ((-0.04, 0.96, 0.04), (0.14, 1.4, -0.14), (0.1, 1.9, -0.1)), ((-0.04, 0.96, 0.04), (-0.16, 1.44, 0.3), (-0.06, 1.8, 0.44)),
                      ((0.02, 0.4, 0), (0.2, 0.62, -0.4), (0.3, 1.04, -0.5))):
        S.add(chain([a, b, d], 0.09, 0.05), c, k=0.06)
        S.add(sphere(d, 0.075), tip, k=0.03, emis=0.5)
    for (x, z, hgt, ph) in ((0.5, 0.36, 0.7, 0.1), (-0.5, 0.3, 0.56, -0.1), (0.36, -0.2, 0.5, 0.08)):
        S.add(chain([(x, 0, z), (x + ph, hgt * 0.5, z), (x - ph, hgt, z)], 0.04, 0.015), (52, 150, 112), k=0.02)
    S.add(disp(ellipsoid((0.0, 0.06, 0.0), (0.46, 0.1, 0.4)), 0.02, 8), (70, 92, 104), k=0.05)
    return S


def d_clam(t=0.0):
    """Benitier geant entrouvert sur sa perle lumineuse."""
    S = Scene()
    c = (178, 152, 196)
    S.add(disp(ellipsoid((0, 0.14, 0), (0.44, 0.14, 0.38)), 0.02, 12), c, k=0)
    S.add(disp(ellipsoid((-0.14, 0.46, 0), (0.44, 0.11, 0.38), R=rot(az=-40)), 0.02, 12), darker(c, 1.08), k=0)
    S.add(ellipsoid((0.0, 0.2, 0), (0.34, 0.06, 0.3)), (244, 220, 230), k=0.02)
    S.add(sphere((0.06, 0.32, 0), 0.13), (226, 255, 250), k=0.01, emis=0.8, spec=0.9, gloss=70)
    S.add(disp(ellipsoid((-0.5, 0.07, 0.3), (0.14, 0.08, 0.12)), 0.02, 9), (70, 92, 104), k=0)
    S.add(chain([(0.5, 0, -0.3), (0.56, 0.3, -0.3), (0.46, 0.56, -0.3)], 0.035, 0.012), (52, 150, 112), k=0.02)
    return S


ENEMIES = [slime, bat, skeleton, ghoul, spectre, imp, spider, fire_elem, ice_elem, golem, beholder, sporeling, knight, wolf, cultist, demon,
           jelly, crab, piranha, eel, urchin, triton, angler]
BOSSES = [treant, lich, demon_lord, colossus, titan, kraken]
DECOR = [[d_pillar, d_column], [d_deadtree, d_bigshroom], [d_thorns, d_bones], [d_obelisk, d_urn], [d_icespike, d_pine], [d_coral, d_clam]]

# decors : True = grand (cadrage large), False = petit
DECOR_BIG = [[True, False], [True, True], [True, False], [True, False], [True, True], [True, False]]
