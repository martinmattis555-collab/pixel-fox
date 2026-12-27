"""Genere les icones (interface, sorts, passifs, elements, reliques) dans assets/ico.

Style : traces blancs a la craie / au pinceau sec, sans couleur. Le jeu les teinte au besoin.
Chaque icone est dessinee en formes pleines ; les couleurs sombres servent a "gratter" (effacer) des details.
"""
import os, math
import numpy as np
from PIL import Image, ImageDraw
from chalk import chalk, white

OUT = os.path.join(os.path.dirname(__file__), '..', 'app', 'src', 'main', 'assets', 'ico')
EC = [(240, 120, 50), (150, 220, 245), (245, 225, 90), (70, 155, 235), (190, 140, 90), (165, 95, 235), (250, 240, 190), (225, 110, 240)]
WH, INK, GOLD, RED, GRN, TEAL = (240, 240, 235), (16, 16, 20), (232, 184, 74), (224, 84, 84), (120, 200, 110), (48, 190, 165)
PALE, GREY, BROWN, DARK = (226, 226, 220), (140, 146, 140), (120, 82, 50), (26, 30, 34)
SS = 4
FLAME = [(50, 16), (60, 38), (70, 32), (76, 56), (70, 76), (50, 84), (30, 76), (24, 56), (32, 40), (40, 50)]
BOLT = [(56, 14), (30, 52), (46, 52), (38, 86), (72, 42), (54, 42), (64, 14)]
HEART = [(50, 82), (20, 52), (18, 34), (30, 22), (42, 24), (50, 36), (58, 24), (70, 22), (82, 34), (80, 52)]
DROP = [(50, 14), (66, 44), (70, 60), (64, 76), (50, 84), (36, 76), (30, 60), (34, 44)]
SHIELD = [(50, 16), (76, 26), (74, 54), (50, 84), (26, 54), (24, 26)]


def tr(pts, s=1.0, dx=0.0, dy=0.0, cx=50, cy=50, rot=0.0):
    ca, sa = math.cos(math.radians(rot)), math.sin(math.radians(rot))
    out = []
    for x, y in pts:
        x, y = (x - cx) * s, (y - cy) * s
        out.append((cx + x * ca - y * sa + dx, cy + x * sa + y * ca + dy))
    return out


def star(cx, cy, R, r, n=4, rot=-90):
    return [(cx + (R if i % 2 == 0 else r) * math.cos(math.radians(rot + i * 180 / n)),
             cy + (R if i % 2 == 0 else r) * math.sin(math.radians(rot + i * 180 / n))) for i in range(2 * n)]


def ell(cx, cy, rx, ry, a0=0, a1=360, rot=0.0, n=48):
    pts = [(cx + rx * math.cos(math.radians(a0 + (a1 - a0) * i / n)), cy + ry * math.sin(math.radians(a0 + (a1 - a0) * i / n))) for i in range(n + 1)]
    return tr(pts, cx=cx, cy=cy, rot=rot) if rot else pts


def lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


class Icon:
    """Masque en niveaux de gris : clair = trace blanc, sombre = gratte (efface)."""

    def __init__(self, size=128):
        self.size = size
        self.im = Image.new('L', (size * SS, size * SS), 0)
        self.d = ImageDraw.Draw(self.im)
        self.k = size * SS / 100.0
        # marge : tout est legerement reduit pour laisser respirer le trait
        self.z = 0.9

    def _q(self, pts):
        z, k = self.z, self.k
        return [((50 + (x - 50) * z) * k, (50 + (y - 50) * z) * k) for x, y in pts]

    @staticmethod
    def _v(c):
        return 255 if lum(c) >= 70 else 0

    def line(self, pts, col, w, out=INK, ow=2.6):
        q = self._q(pts)
        todo = ((0, w + 2 * ow), (self._v(col), w)) if out is not None else ((self._v(col), w),)
        for v, ww in todo:
            self.d.line(q, fill=v, width=max(1, int(ww * self.k * self.z)), joint='curve')
            r = ww * self.k * self.z / 2
            for (x, y) in (q[0], q[-1]):
                self.d.ellipse([x - r, y - r, x + r, y + r], fill=v)
        return self

    def poly(self, pts, fill, out=INK, ow=2.6):
        q = self._q(pts)
        if out is not None:
            self.d.line(q + [q[0], q[1]], fill=self._v(out), width=max(1, int(2 * ow * self.k * self.z)), joint='curve')
        self.d.polygon(q, fill=self._v(fill))
        return self

    def circle(self, cx, cy, r, fill, out=INK, ow=2.6):
        return self.poly(ell(cx, cy, r, r), fill, out, ow)

    def plate(self, kind='sq', rim=None):
        return self

    def save(self, name, seed=0):
        a = np.asarray(self.im).astype(np.float32) / 255.0
        white(chalk(a, seed=seed, ss=SS), SS).save(os.path.join(OUT, name + '.png'))


def snow(I, c, cx=50, cy=50, R=30, w=5):
    for a in (90, 30, 150):
        ca, sa = math.cos(math.radians(a)), math.sin(math.radians(a))
        I.line([(cx - R * ca, cy - R * sa), (cx + R * ca, cy + R * sa)], c, w)
        for sg in (1, -1):
            bx, by = cx + sg * R * 0.62 * ca, cy + sg * R * 0.62 * sa
            for da in (40, -40):
                aa = math.radians(a + da)
                I.line([(bx, by), (bx + sg * R * 0.3 * math.cos(aa), by + sg * R * 0.3 * math.sin(aa))], c, w * 0.7, ow=1.6)
    I.circle(cx, cy, 4.5, WH, None)


def spells():
    c = EC
    lst = []
    I = Icon().plate(); I.poly(FLAME, c[0]); I.poly(tr(FLAME, 0.5, cy=70), INK, None); lst.append(I)
    I = Icon().plate()
    for p in ([(52, 50), (80, 22)], [(58, 62), (84, 40)], [(44, 44), (66, 18)]):
        I.line(p, c[0], 5)
    I.circle(38, 64, 15, c[0]); I.circle(34, 60, 5, INK, None); lst.append(I)
    I = Icon().plate()
    for r_, dx in ((-28, -15), (28, 15), (0, 0)):
        I.poly(tr([(50, 14), (59, 52), (50, 66), (41, 52)], rot=r_, cy=66, dx=dx, dy=6), c[1])
        I.line(tr([(50, 22), (50, 58)], rot=r_, cy=66, dx=dx, dy=6), INK, 1.8, None)
    lst.append(I)
    I = Icon().plate(); snow(I, c[1]); lst.append(I)
    I = Icon().plate(); I.poly(BOLT, c[2]); lst.append(I)
    I = Icon().plate(); I.poly([(52, 52), (40, 70), (50, 70), (44, 88), (64, 64), (53, 64), (58, 52)], c[2])
    for (x, y, r) in ((36, 42, 13), (52, 34, 16), (67, 43, 12)):
        I.circle(x, y, r, PALE)
    I.poly([(28, 42), (74, 42), (74, 54), (28, 54)], PALE, None)
    for (x, y, r) in ((36, 42, 10.4), (52, 34, 13.4), (67, 43, 9.4)):
        I.circle(x, y, r, PALE, None)
    lst.append(I)
    I = Icon().plate(); I.line([(16, 78), (84, 78)], c[3], 6)
    I.line([(16, 64), (30, 50), (46, 44), (60, 50), (64, 62), (56, 68), (50, 62)], c[3], 9)
    for (x, y) in ((70, 46), (76, 58), (66, 34)):
        I.circle(x, y, 3.2, WH, None)
    lst.append(I)
    I = Icon().plate()
    I.line([(50 + (5 + 26 * t) * math.cos(t * 13.5), 50 + (5 + 26 * t) * math.sin(t * 13.5)) for t in np.linspace(0, 1, 60)], c[3], 6.5)
    lst.append(I)
    I = Icon().plate()
    I.poly([(18, 30), (44, 30), (40, 44), (50, 56), (38, 70), (46, 82), (18, 82)], c[4])
    I.poly([(56, 30), (82, 30), (82, 82), (58, 82), (50, 70), (62, 56), (52, 44)], c[4])
    I.poly([(40, 22), (48, 14), (54, 22)], PALE); I.poly([(62, 20), (68, 12), (74, 22)], PALE); lst.append(I)
    I = Icon().plate(); I.line(ell(50, 50, 25, 25), WH, 1.8, None)
    for a in (270, 30, 150):
        x, y = 50 + 25 * math.cos(math.radians(a)), 50 + 25 * math.sin(math.radians(a))
        I.poly([(x - 11, y - 3), (x - 3, y - 11), (x + 9, y - 7), (x + 12, y + 5), (x + 2, y + 11), (x - 9, y + 8)], c[4])
    lst.append(I)
    I = Icon().plate(); I.poly(ell(50, 50, 23, 33), c[5]); I.poly(ell(50, 50, 13.5, 23.5), (10, 8, 16), None)
    I.poly(star(57, 42, 9, 2.5), WH, None); lst.append(I)
    I = Icon().plate()
    for (x, y, r) in ((36, 54, 15), (56, 44, 19), (68, 58, 13), (48, 66, 15)):
        I.circle(x, y, r, c[5])
    for (x, y, r) in ((36, 54, 12.4), (56, 44, 16.4), (68, 58, 10.4), (48, 66, 12.4)):
        I.circle(x, y, r, c[5], None)
    I.circle(47, 51, 4.5, INK, None); I.circle(61, 51, 4.5, INK, None); I.line([(46, 64), (62, 64)], INK, 2.4, None); lst.append(I)
    I = Icon().plate(); I.poly(ell(50, 78, 27, 8), c[6]); I.poly([(41, 14), (59, 14), (64, 76), (36, 76)], c[6])
    I.line([(50, 22), (50, 68)], INK, 2.4, None); lst.append(I)
    I = Icon().plate(); I.poly(SHIELD, c[6]); I.line([(50, 28), (50, 70)], INK, 5, None); I.line([(36, 42), (64, 42)], INK, 5, None); lst.append(I)
    I = Icon().plate()
    for p, w in (([(44, 56), (22, 78)], 6), ([(36, 50), (20, 60)], 4), ([(50, 64), (40, 80)], 4)):
        I.line(p, c[7], w)
    I.poly(star(58, 42, 23, 7), c[7]); I.circle(58, 42, 4, INK, None); lst.append(I)
    I = Icon().plate(); I.line(ell(50, 50, 33, 10, 180, 360, rot=-20), c[7], 4)
    I.circle(50, 50, 16, (8, 6, 14), c[7], 2.2); I.line(ell(50, 50, 33, 10, 0, 180, rot=-20), c[7], 4)
    for (x, y) in ((24, 26), (78, 70), (74, 24)):
        I.poly(star(x, y, 5, 1.5), WH, None)
    lst.append(I)
    # fusions (cadre dore)
    I = Icon().plate(rim=GOLD); I.poly(tr(FLAME, 0.5, dy=-22), c[0]); I.poly([(16, 84), (38, 44), (62, 44), (84, 84)], c[4])
    I.line([(44, 46), (40, 64)], INK, 4, None); I.line([(56, 46), (62, 70)], INK, 4, None); lst.append(I)
    I = Icon().plate(rim=GOLD); I.line(ell(50, 50, 33, 33, 200, 430), c[3], 5); snow(I, c[1], R=22, w=4.4); lst.append(I)
    I = Icon().plate(rim=GOLD); I.line(ell(50, 50, 31, 31, 30, 300), (255, 150, 226), 4)
    I.circle(50, 50, 18, (6, 4, 10), c[5], 3.2)
    for (x, y) in ((22, 24), (80, 30), (76, 78)):
        I.poly(star(x, y, 5.5, 1.6), WH, None)
    lst.append(I)
    I = Icon().plate(rim=GOLD)
    I.line([(24, 22), (18, 36), (26, 38), (20, 52)], c[2], 3.4); I.line([(76, 22), (82, 36), (74, 38), (80, 52)], c[2], 3.4)
    I.poly([(50, 10), (57, 24), (57, 62), (43, 62), (43, 24)], c[6]); I.line([(30, 64), (70, 64)], GOLD, 6.5); I.line([(50, 68), (50, 86)], BROWN, 5.5)
    lst.append(I)
    I = Icon().plate(rim=GOLD); I.poly(FLAME, c[0]); I.poly(tr(BOLT, 0.55, dy=8), c[2], INK, 3.0); lst.append(I)
    I = Icon().plate(rim=GOLD)
    for r_ in (-34, 0, 34):
        I.poly(tr([(50, 10), (57, 40), (43, 40)], rot=r_, cy=62), c[1])
    I.poly([(30, 60), (40, 46), (60, 44), (72, 58), (68, 78), (48, 84), (32, 76)], c[4]); lst.append(I)
    for i, I in enumerate(lst):
        I.save('sp%d' % i, seed=i)


def passives_elements():
    lst = []
    I = Icon().plate('ci'); I.poly(tr(HEART, 0.78), RED); lst.append(I)
    I = Icon().plate('ci'); I.line([(30, 30), (48, 50), (30, 70)], TEAL, 8); I.line([(52, 30), (70, 50), (52, 70)], TEAL, 8); lst.append(I)
    I = Icon().plate('ci'); I.poly([(50, 14), (58, 26), (58, 60), (42, 60), (42, 26)], PALE); I.line([(32, 62), (68, 62)], GOLD, 6.5); I.line([(50, 66), (50, 82)], BROWN, 5.5); lst.append(I)
    I = Icon().plate('ci'); I.poly([(30, 24), (70, 24), (50, 50)], PALE); I.poly([(50, 50), (70, 76), (30, 76)], GOLD)
    I.line([(28, 22), (72, 22)], BROWN, 5); I.line([(28, 78), (72, 78)], BROWN, 5); lst.append(I)
    I = Icon().plate('ci')
    for r in (30, 20, 10):
        I.line(ell(50, 50, r, r), TEAL, 3.6, INK, 1.6)
    lst.append(I)
    I = Icon().plate('ci'); I.line(ell(50, 46, 20, 20, 180, 360), RED, 11); I.line([(30, 46), (30, 66)], RED, 11); I.line([(70, 46), (70, 66)], RED, 11)
    I.line([(30, 66), (30, 72)], WH, 11, None); I.line([(70, 66), (70, 72)], WH, 11, None); lst.append(I)
    I = Icon().plate('ci'); I.poly([(50, 32), (24, 26), (24, 68), (50, 74)], PALE); I.poly([(50, 32), (76, 26), (76, 68), (50, 74)], PALE)
    for y in (40, 50, 60):
        I.line([(31, y - 3), (44, y)], INK, 2.4, None); I.line([(56, y), (69, y - 3)], INK, 2.4, None)
    lst.append(I)
    I = Icon().plate('ci'); I.line(ell(50, 50, 23, 23), WH, 4)
    for a in (0, 90, 180, 270):
        ca, sa = math.cos(math.radians(a)), math.sin(math.radians(a))
        I.line([(50 + 15 * ca, 50 + 15 * sa), (50 + 33 * ca, 50 + 33 * sa)], WH, 4)
    I.circle(50, 50, 5.5, RED); lst.append(I)
    for i, I in enumerate(lst):
        I.save('pa%d' % i, seed=40 + i)
    c = EC
    lst = []
    I = Icon().plate('di', c[0]); I.poly(FLAME, c[0]); I.poly(tr(FLAME, 0.45, cy=72), INK, None); lst.append(I)
    I = Icon().plate('di', c[1]); snow(I, c[1], R=34, w=5.5); lst.append(I)
    I = Icon().plate('di', c[2]); I.poly(BOLT, c[2]); lst.append(I)
    I = Icon().plate('di', c[3]); I.poly(DROP, c[3]); I.line([(40, 50), (42, 66)], INK, 4.5, None); lst.append(I)
    I = Icon().plate('di', c[4]); I.poly(tr([(26, 66), (44, 34), (56, 52), (62, 44), (76, 66)], 1.45), c[4]); I.line(tr([(37, 47), (44, 40), (48, 47), (52, 42)], 1.45), INK, 3.2, None); lst.append(I)
    I = Icon().plate('di', c[5]); I.circle(48, 52, 32, c[5]); I.circle(60, 42, 26, DARK, None); lst.append(I)
    I = Icon().plate('di', c[6]); I.poly(star(50, 50, 40, 23, n=8), c[6]); I.circle(50, 50, 14, INK, None); I.circle(50, 50, 8, WH, None); lst.append(I)
    I = Icon().plate('di', c[7]); I.line(ell(50, 50, 38, 38), WH, 3, None); I.poly(star(50, 50, 34, 10), c[7]); I.circle(50, 50, 5, INK, None); lst.append(I)
    for i, I in enumerate(lst):
        I.save('el%d' % i, seed=60 + i)


def ui():
    def S(I, name, seed):
        I.save('ui_' + name, seed=seed)
    I = Icon(); I.circle(50, 50, 36, GOLD); I.line(ell(50, 50, 27, 27), INK, 2.6, None); I.line([(50, 36), (50, 64)], INK, 6, None); S(I, 'coin', 1)
    I = Icon(); I.poly([(50, 10), (84, 38), (50, 90), (16, 38)], TEAL); I.line([(50, 10), (38, 38), (50, 90)], INK, 2.2, None); I.line([(50, 10), (62, 38), (50, 90)], INK, 2.2, None)
    I.line([(16, 38), (84, 38)], INK, 2.2, None); S(I, 'gem', 2)
    I = Icon()
    a = [(50 + 20 * math.sin(t * 6.4), 10 + 80 * t) for t in np.linspace(0, 1, 30)]
    b = [(50 - 20 * math.sin(t * 6.4), 10 + 80 * t) for t in np.linspace(0, 1, 30)]
    for i in range(2, 30, 4):
        I.line([a[i], b[i]], PALE, 3, INK, 1.4)
    I.line(a, GRN, 7); I.line(b, TEAL, 7); S(I, 'dna', 3)
    I = Icon(); I.line(ell(50, 34, 15, 16, 180, 360), BROWN, 5); I.poly([(22, 36), (78, 36), (86, 86), (14, 86)], (176, 120, 70))
    I.circle(50, 62, 12, GOLD); S(I, 'shop', 4)
    I = Icon(); I.poly([(8, 76), (50, 62), (92, 76), (50, 88)], (96, 72, 180)); I.poly([(26, 70), (44, 16), (68, 10), (60, 30), (74, 70), (50, 78)], (120, 90, 210))
    I.line([(29, 64), (50, 70), (71, 64)], GOLD, 5.5); S(I, 'hat', 5)
    I = Icon(); I.poly([(20, 14), (78, 14), (78, 82), (20, 82)], (130, 70, 180)); I.poly([(20, 82), (78, 82), (78, 90), (24, 90)], PALE)
    I.poly(star(50, 46, 16, 6), GOLD, INK, 1.8); I.line([(28, 14), (28, 82)], (90, 46, 130), 4, None); S(I, 'book', 6)
    I = Icon()
    pts = []
    for i in range(16):
        a0 = i * 22.5
        r = 40 if i % 2 == 0 else 29
        for da in (-6, 6):
            pts.append((50 + r * math.cos(math.radians(a0 + da)), 50 + r * math.sin(math.radians(a0 + da))))
    I.poly(pts, GREY); I.circle(50, 50, 13, (40, 44, 48)); S(I, 'gear', 7)
    I = Icon(); I.poly([(42, 14), (58, 14), (58, 36), (76, 66), (68, 88), (32, 88), (24, 66), (42, 36)], PALE)
    I.line([(33, 58), (67, 58)], INK, 3, None); I.circle(44, 70, 3.4, INK, None); I.circle(56, 76, 2.6, INK, None); I.poly([(40, 8), (60, 8), (60, 16), (40, 16)], BROWN); S(I, 'potion', 8)
    I = Icon(); I.line(ell(50, 40, 17, 20, 180, 360), GREY, 8); I.poly([(22, 42), (78, 42), (78, 88), (22, 88)], (170, 176, 170)); I.circle(50, 62, 6.5, INK, None)
    I.line([(50, 64), (50, 76)], INK, 4.5, None); S(I, 'lock', 9)
    I = Icon(); I.circle(50, 42, 30, PALE); I.poly([(34, 62), (66, 62), (62, 86), (38, 86)], PALE)
    I.poly([(30, 62), (70, 62), (70, 66), (30, 66)], PALE, None); I.circle(38, 44, 8.5, INK, None); I.circle(62, 44, 8.5, INK, None)
    I.poly([(50, 54), (54, 62), (46, 62)], INK, None)
    for x in (44, 50, 56):
        I.line([(x, 72), (x, 84)], INK, 2, None)
    S(I, 'skull', 10)
    I = Icon(); I.circle(50, 50, 36, PALE); I.line([(50, 50), (50, 26)], INK, 4.5, None); I.line([(50, 50), (66, 58)], INK, 4.5, None); I.circle(50, 50, 4, INK, None); S(I, 'clock', 11)
    I = Icon(); I.poly(star(50, 54, 40, 17, n=5), GOLD); S(I, 'star', 12)
    I = Icon(); I.poly([(74, 10), (88, 12), (90, 26), (44, 72), (28, 56)], PALE); I.line([(22, 50), (50, 78)], GOLD, 7); I.line([(30, 70), (14, 86)], BROWN, 7); S(I, 'sword', 13)
    I = Icon(); I.line([(62, 20), (32, 50), (62, 80)], WH, 10); S(I, 'back', 14)
    I = Icon(); I.line([(20, 52), (42, 74), (82, 26)], GRN, 11); S(I, 'check', 15)
    I = Icon(); I.poly([(22, 14), (78, 14), (70, 50), (30, 50)], GOLD); I.line([(50, 50), (50, 76)], GOLD, 8); I.poly([(30, 76), (70, 76), (74, 88), (26, 88)], GOLD)
    I.circle(50, 30, 7, RED, INK, 1.8); S(I, 'relic', 16)
    I = Icon(); I.poly(star(50, 50, 42, 24, n=8), GOLD); I.circle(50, 50, 17, INK, None); I.circle(50, 50, 11, WH, None); S(I, 'sun', 17)
    I = Icon(); I.circle(46, 50, 34, PALE); I.circle(62, 40, 30, (0, 0, 0), None); S(I, 'moon0', 18)
    I = Icon(); I.poly([(16, 16), (84, 16), (84, 84), (16, 84)], WH)
    for (x, y) in ((32, 32), (68, 68), (50, 50), (32, 68), (68, 32)):
        I.circle(x, y, 6, INK, None)
    S(I, 'dice', 19)
    I = Icon(); I.poly([(26, 14), (86, 50), (26, 86)], TEAL); S(I, 'play', 20)
    # lune : decoupe reelle (croissant)
    I = Icon()
    out = ell(46, 50, 34, 34, 60, 300)
    inn = ell(64, 50, 30, 30, 240, 120)[::1]
    I.poly(out + [(64 + 30 * math.cos(math.radians(a)), 50 + 30 * math.sin(math.radians(a))) for a in np.linspace(238, 122, 30)], PALE)
    S(I, 'moon', 21)
    os.remove(os.path.join(OUT, 'ui_moon0.png'))


def relics():
    lst = []
    I = Icon(); I.line(ell(50, 58, 25, 25), GOLD, 9); I.poly([(50, 12), (64, 28), (50, 42), (36, 28)], TEAL); lst.append(I)
    I = Icon(); I.poly([(34, 14), (58, 14), (58, 56), (82, 66), (84, 84), (30, 84)], (150, 100, 60)); I.line([(30, 86), (84, 86)], INK, 3, None)
    I.poly([(30, 30), (6, 20), (12, 36), (4, 40), (16, 50), (30, 48)], PALE); lst.append(I)
    I = Icon(); I.poly([(22, 12), (80, 12), (80, 80), (22, 80)], (150, 50, 56)); I.poly([(22, 80), (80, 80), (80, 90), (26, 90)], PALE)
    I.line([(40, 30), (40, 62)], INK, 4, None); I.line([(40, 30), (60, 42), (40, 50)], INK, 4, None); I.poly([(66, 12), (80, 12), (80, 26)], GOLD, INK, 1.6); lst.append(I)
    I = Icon(); I.line(ell(50, 30, 28, 26, 200, 340), GOLD, 4); I.line([(24, 22), (50, 52), (76, 22)], GOLD, 4); I.poly(tr(HEART, 0.55, dy=16), RED); lst.append(I)
    I = Icon(); I.poly([(36, 30), (64, 30), (82, 62), (72, 88), (28, 88), (18, 62)], (170, 116, 66)); I.poly([(34, 20), (66, 20), (62, 32), (38, 32)], (150, 100, 60))
    I.line([(34, 31), (66, 31)], INK, 3, None); I.circle(50, 62, 12, GOLD); lst.append(I)
    I = Icon(); I.line([(62, 62), (86, 86)], BROWN, 9); I.circle(44, 44, 30, GOLD); I.circle(44, 44, 22, INK, None); I.line([(32, 38), (40, 30)], WH, 3.5, None); lst.append(I)
    I = Icon(); I.poly([(30, 80), (70, 80), (78, 92), (22, 92)], GOLD); I.circle(50, 46, 33, WH)
    I.line([(50 + (4 + 20 * t) * math.cos(t * 9), 46 + (4 + 20 * t) * math.sin(t * 9)) for t in np.linspace(0, 1, 40)], INK, 3.6, None); lst.append(I)
    I = Icon(); I.poly([(28, 20), (72, 20), (50, 50)], PALE); I.poly([(50, 50), (72, 80), (28, 80)], GOLD); I.line([(24, 18), (76, 18)], BROWN, 6); I.line([(24, 82), (76, 82)], BROWN, 6)
    I.line([(60, 24), (54, 32), (60, 38), (52, 46)], INK, 2.2, None); lst.append(I)
    I = Icon(); I.poly(tr(HEART, 0.9), (110, 78, 50)); I.line([(50, 40), (46, 56), (54, 64), (50, 76)], INK, 4, None)
    I.poly([(60, 22), (78, 8), (84, 26), (70, 34)], GRN); lst.append(I)
    I = Icon(); I.poly([(16, 76), (12, 34), (30, 54), (50, 22), (70, 54), (88, 34), (84, 76)], GOLD); I.poly([(16, 76), (84, 76), (84, 88), (16, 88)], GOLD)
    for (x, y) in ((50, 66), (28, 68), (72, 68)):
        I.circle(x, y, 5.5, (120, 255, 170), INK, 1.6)
    lst.append(I)
    I = Icon(); I.poly([(20, 84), (16, 60), (30, 34), (56, 16), (84, 10), (66, 26), (52, 46), (46, 70), (44, 86)], (222, 212, 190))
    I.poly([(18, 86), (46, 86), (48, 74), (18, 72)], (150, 40, 44)); lst.append(I)
    I = Icon(); I.poly([(50, 8), (86, 29), (86, 71), (50, 92), (14, 71), (14, 29)], (120, 116, 108)); I.circle(50, 50, 20, (90, 235, 255)); I.circle(50, 50, 9, INK, None); lst.append(I)
    I = Icon(); I.poly(DROP, (150, 220, 245)); I.line([(40, 50), (42, 66)], INK, 4.5, None); lst.append(I)
    I = Icon(); I.poly([(22, 86), (30, 50), (50, 22), (78, 10), (74, 40), (56, 64), (36, 80)], (240, 120, 50)); I.line([(24, 84), (70, 22)], INK, 3.4, None)
    for (x0, y0, x1, y1) in ((40, 62, 30, 56), (48, 52, 38, 44), (56, 40, 48, 30), (46, 60, 58, 62), (54, 48, 66, 48)):
        I.line([(x0, y0), (x1, y1)], INK, 2, None)
    lst.append(I)
    for i, I in enumerate(lst):
        I.save('re%d' % i, seed=80 + i)


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    spells(); passives_elements(); ui(); relics()
    print('icons ok', len(os.listdir(OUT)))
