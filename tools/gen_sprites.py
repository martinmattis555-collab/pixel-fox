"""Genere toutes les planches de sprites (mages, monstres, boss, decors) dans app/src/main/assets/spr."""
import os, sys, time
import numpy as np
from PIL import Image
from concurrent.futures import ProcessPoolExecutor
from sdf import render_ink
import models as M

OUT = os.path.join(os.path.dirname(__file__), '..', 'app', 'src', 'main', 'assets', 'spr')


def job(j):
    kind, i = j
    if kind == 'e':
        fr = [render_ink(M.ENEMIES[i](f / 4), size=96, ss=3, seed=i * 10 + f) for f in range(4)]
        name = 'e%d.png' % i
    elif kind == 'b':
        fr = [render_ink(M.BOSSES[i](f / 4), size=256, ss=2, seed=100 + i * 10 + f, **M.BOSS_CAM) for f in range(4)]
        name = 'b%d.png' % i
    elif kind == 'm':
        fr = [render_ink(M.mage(f / 4, **M.CLASSES[i]), size=128, ss=3, seed=200 + i * 10 + f) for f in range(4)]
        name = 'm%d.png' % i
    elif kind == 'p':
        fr = [render_ink(M.mage(0.12, **M.CLASSES[i]), size=512, ss=2, seed=300 + i, wobble=0.7)]
        name = 'p%d.png' % i
    else:
        r, k = divmod(i, 2)
        cam = M.BOSS_CAM if M.DECOR_BIG[r][k] else {}
        fr = [render_ink(M.DECOR[r][k](0), size=192, ss=2, seed=400 + i, **cam)]
        name = 'd%d_%d.png' % (r, k)
    Image.fromarray(np.concatenate(fr, axis=1)).save(os.path.join(OUT, name), optimize=False)
    return name


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    jobs = [('e', i) for i in range(len(M.ENEMIES))] + [('b', i) for i in range(len(M.BOSSES))] + [('m', i) for i in range(12)] + [('p', i) for i in range(12)] + [('d', i) for i in range(2 * len(M.DECOR))]
    if len(sys.argv) > 1:
        # seulement certaines planches : python3 gen_sprites.py e16 e17 b5 d10
        jobs = [(a[0], int(a[1:])) for a in sys.argv[1:]]
    t0 = time.time()
    with ProcessPoolExecutor(2) as ex:
        for n in ex.map(job, jobs):
            pass
    print('sprites ok', len(jobs), round(time.time() - t0, 1), 's')
