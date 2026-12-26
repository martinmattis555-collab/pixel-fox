"""Outils : planche de sprites, planche de controle."""
import sys, time
import numpy as np
from PIL import Image
from concurrent.futures import ProcessPoolExecutor
from sdf import render


def frames(model, n=4, size=128, ss=2, **kw):
    return [render(model(i / n), size=size, ss=ss, **kw) for i in range(n)]


def strip(imgs):
    return Image.fromarray(np.concatenate(imgs, axis=1))


def contact(items, cell=128, cols=6, bg=(48, 60, 48, 255)):
    rows = (len(items) + cols - 1) // cols
    out = Image.new('RGBA', (cols * cell, rows * cell), bg)
    for i, im in enumerate(items):
        im = Image.fromarray(im) if not isinstance(im, Image.Image) else im
        im = im.resize((cell, cell), Image.LANCZOS)
        out.alpha_composite(im, ((i % cols) * cell, (i // cols) * cell))
    return out
