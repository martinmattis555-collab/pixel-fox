"""Genere les icones des artefacts (assets/art/a0..a27.png) : dessins en couleur, encres a la main, sur fond transparent.

Chaque forme est peinte en aplat avec un contour noir ; l'ensemble recoit ensuite le grain de craie de chalk.py
(bords irreguliers, rayures) et de legeres hachures de couleur.
"""
import os, math
import numpy as np
from PIL import Image, ImageDraw
from chalk import chalk, fibres
from gen_icons import tr, star, ell, FLAME, BOLT, HEART, DROP, SHIELD

OUT = os.path.join(os.path.dirname(__file__), '..', 'app', 'src', 'main', 'assets', 'art')
SS = 4
INK = (6, 6, 8)
WH, GREY, STEEL, DARK = (236, 236, 228), (150, 156, 160), (112, 130, 150), (70, 76, 86)
RED, ORANGE, YELLOW, GOLD = (226, 62, 58), (240, 130, 44), (246, 220, 70), (226, 176, 60)
GREEN, LIME, TEAL, CYAN = (70, 180, 84), (150, 214, 90), (60, 200, 176), (120, 214, 240)
BLUE, NAVY, PURPLE, PINK = (70, 130, 236), (58, 78, 170), (160, 96, 232), (232, 110, 200)
BROWN, TAN, CREAM = (128, 84, 48), (198, 150, 96), (244, 232, 190)


class Art:
    def __init__(self, size=128):
        self.size = size
        self.im = Image.new('RGBA', (size * SS, size * SS), (0, 0, 0, 0))
        self.d = ImageDraw.Draw(self.im)
        self.k = size * SS / 100.0
        self.z = 0.88

    def _q(self, pts):
        z, k = self.z, self.k
        return [((50 + (x - 50) * z) * k, (50 + (y - 50) * z) * k) for x, y in pts]

    def line(self, pts, col, w, out=INK, ow=2.2):
        q = self._q(pts)
        todo = ((out, w + 2 * ow), (col, w)) if out is not None else ((col, w),)
        for c, ww in todo:
            self.d.line(q, fill=c + (255,), width=max(1, int(ww * self.k * self.z)), joint='curve')
            r = ww * self.k * self.z / 2
            for (x, y) in (q[0], q[-1]):
                self.d.ellipse([x - r, y - r, x + r, y + r], fill=c + (255,))
        return self

    def poly(self, pts, fill, out=INK, ow=2.2):
        q = self._q(pts)
        if out is not None:
            self.d.line(q + [q[0], q[1]], fill=out + (255,), width=max(1, int(2 * ow * self.k * self.z)), joint='curve')
        self.d.polygon(q, fill=fill + (255,))
        return self

    def circle(self, cx, cy, r, fill, out=INK, ow=2.2):
        return self.poly(ell(cx, cy, r, r), fill, out, ow)

    def save(self, name, seed=0):
        a = np.asarray(self.im).astype(np.float32) / 255.0
        rgb, al = a[..., :3], a[..., 3]
        # le contour noir exterieur ne sert qu'a separer les formes : sur les cartes noires il disparait
        dark = (rgb.max(axis=2) < 0.08)
        mask = chalk(al * (~dark), seed=seed, ss=SS, edge=0.05, rough=0.8)
        rs = np.random.RandomState(77 + seed)
        hatch = fibres(al.shape[0], al.shape[1], rs, SS * 5, SS * 0.5, 32.0)
        rgb = np.clip(rgb * (0.80 + 0.34 * hatch[..., None]), 0, 1)
        h = self.size
        rgb = rgb.reshape(h, SS, h, SS, 3).mean(axis=(1, 3))
        mask = mask.reshape(h, SS, h, SS).mean(axis=(1, 3))
        out = np.dstack([rgb, mask])
        Image.fromarray((out * 255 + 0.5).astype(np.uint8), 'RGBA').save(os.path.join(OUT, name + '.png'))


def rays(I, cx, cy, r0, r1, n, col, w, rot=0):
    for i in range(n):
        a = math.radians(rot + i * 360 / n)
        I.line([(cx + r0 * math.cos(a), cy + r0 * math.sin(a)), (cx + r1 * math.cos(a), cy + r1 * math.sin(a))], col, w, None)


def build():
    L = []
    # 0 Pierre a aiguiser
    I = Art(); I.poly(tr([(14, 44), (78, 44), (86, 56), (22, 56)], rot=-18), GREY); I.poly(tr([(22, 56), (86, 56), (82, 66), (18, 66)], rot=-18), DARK)
    I.poly(star(72, 26, 13, 4), YELLOW); L.append(I)
    # 1 Plume legere
    I = Art(); I.poly([(74, 12), (84, 30), (70, 56), (44, 76), (34, 70), (46, 40)], TEAL)
    I.line([(78, 18), (24, 88)], WH, 2.4, None)
    for t in (0.25, 0.45, 0.65):
        x, y = 78 - 54 * t, 18 + 70 * t
        I.line([(x, y), (x + 14, y - 2)], INK, 1.4, None); I.line([(x, y), (x - 4, y - 14)], INK, 1.4, None)
    L.append(I)
    # 2 Fer a cheval
    I = Art(); I.line(ell(50, 46, 26, 28, 150, 390), GOLD, 11)
    for a in (170, 215, 270, 325, 370):
        I.circle(50 + 26 * math.cos(math.radians(a)), 46 + 28 * math.sin(math.radians(a)), 2.4, INK, None)
    L.append(I)
    # 3 Metronome
    I = Art(); I.poly([(40, 14), (60, 14), (76, 86), (24, 86)], BROWN); I.poly([(44, 24), (56, 24), (64, 64), (36, 64)], CREAM)
    I.line([(50, 78), (66, 22)], STEEL, 2.6); I.circle(61, 40, 5, GOLD); L.append(I)
    # 4 Ecaille de tortue
    I = Art(); I.poly(ell(50, 52, 34, 28), GREEN)
    I.poly([(50, 34), (66, 44), (62, 62), (38, 62), (34, 44)], LIME)
    for p in ([(50, 34), (50, 24)], [(66, 44), (82, 40)], [(62, 62), (72, 74)], [(38, 62), (28, 74)], [(34, 44), (18, 40)]):
        I.line(p, INK, 2, None)
    L.append(I)
    # 5 Champignon
    I = Art(); I.poly([(42, 50), (58, 50), (62, 84), (38, 84)], CREAM); I.poly(ell(50, 50, 34, 30, 180, 360) + [(84, 52), (16, 52)], RED)
    for (x, y, r) in ((36, 38, 5.5), (56, 30, 6.5), (70, 44, 4.5), (48, 46, 3.2)):
        I.circle(x, y, r, WH, None)
    L.append(I)
    # 6 Boussole
    I = Art(); I.circle(50, 52, 34, GOLD); I.circle(50, 52, 27, CREAM); I.poly([(50, 28), (57, 52), (43, 52)], RED); I.poly([(50, 76), (57, 52), (43, 52)], NAVY)
    I.circle(50, 52, 3.5, GOLD); I.circle(50, 14, 5, GOLD); L.append(I)
    # 7 Longue-vue
    I = Art(); I.poly(tr([(10, 40), (40, 42), (40, 58), (10, 60)], rot=-28), BROWN); I.poly(tr([(40, 44), (66, 46), (66, 54), (40, 56)], rot=-28), GOLD)
    I.poly(tr([(66, 47), (88, 48), (88, 52), (66, 53)], rot=-28), BROWN); I.circle(20, 66, 4, CYAN, None); L.append(I)
    # 8 Baton d'encens
    I = Art(); I.line([(30, 88), (56, 48)], BROWN, 3.4); I.circle(56, 48, 4, ORANGE)
    I.line([(56 + 9 * math.sin(t * 5.2) * t, 44 - 34 * t) for t in np.linspace(0, 1, 30)], PURPLE, 4.5)
    I.line([(64 + 6 * math.sin(t * 6 + 1) * t, 40 - 22 * t) for t in np.linspace(0, 1, 24)], PINK, 2.6); L.append(I)
    # 9 Marque-page
    I = Art(); I.poly([(26, 20), (70, 20), (70, 82), (26, 82)], NAVY); I.poly([(32, 26), (64, 26), (64, 76), (32, 76)], CREAM)
    I.poly([(54, 14), (66, 14), (66, 54), (60, 46), (54, 54)], RED)
    for y in (38, 48, 58, 68):
        I.line([(38, y), (50, y)], INK, 1.6, None)
    L.append(I)
    # 10 Braise
    I = Art(); I.poly([(22, 66), (36, 46), (62, 44), (80, 62), (70, 82), (34, 84)], DARK)
    I.line([(34, 66), (46, 58), (56, 70), (68, 62)], ORANGE, 4.5, None); I.poly(tr(FLAME, 0.52, dy=-22), ORANGE); I.poly(tr(FLAME, 0.26, dy=-14), YELLOW, None); L.append(I)
    # 11 Stalactite
    I = Art()
    for (x, w, h, c) in ((30, 9, 44, CYAN), (50, 12, 66, WH), (70, 9, 50, CYAN)):
        I.poly([(x - w, 16), (x + w, 16), (x, 16 + h)], c)
    I.poly([(14, 10), (86, 10), (82, 22), (18, 22)], BLUE); L.append(I)
    # 12 Bobine
    I = Art(); I.poly([(34, 24), (66, 24), (66, 76), (34, 76)], ORANGE)
    for y in (32, 42, 52, 62, 70):
        I.line([(34, y), (66, y - 4)], BROWN, 2.4, None)
    I.poly([(26, 16), (74, 16), (74, 26), (26, 26)], GREY); I.poly([(26, 74), (74, 74), (74, 84), (26, 84)], GREY)
    I.poly(tr(BOLT, 0.42, dx=28, dy=-24), YELLOW); L.append(I)
    # 13 Coquillage
    I = Art(); I.poly([(50, 84), (16, 46), (24, 26), (40, 18), (60, 18), (76, 26), (84, 46)], BLUE)
    for x in (26, 38, 50, 62, 74):
        I.line([(50, 80), (x, 24 + abs(x - 50) * 0.3)], CYAN, 2.6, None)
    I.poly([(42, 80), (58, 80), (62, 90), (38, 90)], CREAM); L.append(I)
    # 14 Geode
    I = Art(); I.poly([(18, 56), (30, 30), (56, 20), (80, 36), (84, 64), (62, 84), (32, 80)], BROWN)
    I.poly([(30, 56), (38, 38), (56, 32), (70, 42), (72, 62), (58, 72), (38, 70)], INK, None)
    for (x, y, s, r) in ((44, 54, 0.3, -20), (56, 50, 0.36, 10), (52, 62, 0.26, 40)):
        I.poly(tr([(50, 10), (64, 50), (50, 90), (36, 50)], s, dx=x - 50, dy=y - 50, rot=r), LIME, None)
    L.append(I)
    # 15 Oeil d'obsidienne
    I = Art(); I.poly(ell(50, 50, 36, 22, 180, 360) + ell(50, 50, 36, 22, 0, 180), PURPLE); I.circle(50, 50, 15, INK, None); I.circle(50, 50, 10, PINK, None); I.circle(50, 50, 4.5, INK, None)
    rays(I, 50, 50, 30, 42, 7, PURPLE, 2.4, rot=205 - 360); L.append(I)
    # 16 Medaillon solaire
    I = Art(); rays(I, 50, 52, 26, 40, 12, YELLOW, 4.4); I.circle(50, 52, 23, GOLD); I.circle(50, 52, 16, CREAM)
    I.poly(star(50, 52, 11, 4.5), ORANGE, None); I.line([(50, 12), (50, 20)], BROWN, 3, None); L.append(I)
    # 17 Astrolabe arcanique
    I = Art(); I.line(ell(50, 50, 32, 32), PINK, 4.5); I.line(ell(50, 50, 32, 12, rot=35), PURPLE, 3.4); I.line(ell(50, 50, 32, 12, rot=-35), PURPLE, 3.4)
    I.poly(star(50, 50, 13, 5), WH); L.append(I)
    # 18 De pipe
    I = Art(); I.poly(tr([(24, 24), (76, 24), (76, 76), (24, 76)], rot=12), WH)
    for (x, y) in ((36, 36), (64, 36), (50, 50), (36, 64), (64, 64)):
        X, Y = tr([(x, y)], rot=12)[0]; I.circle(X, Y, 4.6, RED if (x, y) == (50, 50) else INK, None)
    L.append(I)
    # 19 Pomme d'or
    I = Art(); I.poly(ell(42, 56, 22, 26) , GOLD); I.poly(ell(58, 56, 22, 26), GOLD, None); I.line([(50, 32), (54, 16)], BROWN, 3.4)
    I.poly([(56, 22), (72, 12), (76, 24), (62, 30)], GREEN); I.poly(ell(38, 46, 5, 9, rot=25), CREAM, None); L.append(I)
    # 20 Lame jumelle
    I = Art()
    for r_ in (-28, 28):
        I.poly(tr([(50, 6), (57, 22), (55, 60), (45, 60), (43, 22)], rot=r_, cy=60), WH)
        I.poly(tr([(36, 60), (64, 60), (64, 66), (36, 66)], rot=r_, cy=60), GOLD)
        I.poly(tr([(46, 66), (54, 66), (54, 86), (46, 86)], rot=r_, cy=60), BROWN)
    L.append(I)
    # 21 Hache du bourreau
    I = Art(); I.line([(60, 12), (34, 90)], BROWN, 5); I.poly([(58, 16), (84, 14), (92, 40), (74, 56), (50, 44)], STEEL)
    I.poly([(84, 14), (92, 40), (74, 56), (80, 34)], WH, None); I.poly([(56, 20), (36, 20), (32, 34), (50, 40)], DARK); L.append(I)
    # 22 Coeur de troll
    I = Art(); I.poly(HEART, GREEN); I.poly(tr(HEART, 0.5, dx=-6, dy=-6), LIME, None)
    I.line([(52, 34), (58, 46), (50, 56), (56, 70)], INK, 2.2, None)
    for (x, y) in ((24, 30), (78, 28), (84, 60)):
        I.circle(x, y, 3.4, LIME, None)
    L.append(I)
    # 23 Pendule
    I = Art(); I.poly([(22, 12), (78, 12), (78, 20), (22, 20)], BROWN); I.line([(50, 20), (30, 68)], GREY, 2.2); I.circle(30, 70, 11, GOLD)
    I.line(ell(50, 20, 62, 62, 60, 96), CYAN, 2.6, None); I.line(ell(50, 20, 72, 72, 64, 92), BLUE, 2.2, None); I.circle(72, 60, 6, GOLD, None, ) ; L.append(I)
    # 24 Croc de vampire
    I = Art(); I.poly([(22, 20), (78, 20), (74, 36), (26, 36)], PINK)
    I.poly([(30, 34), (44, 34), (38, 78)], WH); I.poly([(56, 34), (70, 34), (62, 78)], WH)
    I.poly(tr(DROP, 0.26, dx=-12, dy=38), RED); I.poly(tr(DROP, 0.2, dx=13, dy=40), RED); L.append(I)
    # 25 Couronne du neant
    I = Art(); I.poly([(16, 74), (12, 34), (30, 52), (40, 22), (50, 50), (60, 22), (70, 52), (88, 34), (84, 74)], PURPLE)
    I.poly([(16, 74), (84, 74), (82, 84), (18, 84)], GOLD)
    for (x, y, c) in ((40, 26, PINK), (60, 26, PINK), (14, 36, CYAN), (86, 36, CYAN), (50, 66, GOLD)):
        I.circle(x, y, 4.6, c)
    L.append(I)
    # 26 Plume de phenix
    I = Art(); I.poly([(70, 10), (84, 34), (72, 60), (46, 80), (30, 74), (38, 44)], RED)
    I.poly([(68, 22), (76, 36), (66, 54), (48, 68), (42, 62), (48, 42)], ORANGE, None); I.poly([(64, 34), (68, 42), (60, 52), (52, 58), (52, 46)], YELLOW, None)
    I.line([(60, 44), (20, 92)], GOLD, 2.6, None)
    for (x, y) in ((22, 40), (30, 24), (88, 62)):
        I.poly(star(x, y, 6, 2), YELLOW, None)
    L.append(I)
    # 27 Comete
    I = Art()
    for i, c in enumerate((NAVY, BLUE, CYAN)):
        I.poly([(64, 34), (10 + i * 10, 78 + i * 4), (20 + i * 12, 90 - i * 2)], c, None)
    I.poly(star(68, 30, 24, 9, 5), YELLOW); I.poly(star(68, 30, 11, 4, 5), WH, None); L.append(I)
    return L


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    for i, I in enumerate(build()):
        I.save('a%d' % i, seed=300 + i)
    print(len(build()), 'artefacts')
