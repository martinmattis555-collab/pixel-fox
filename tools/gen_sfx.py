"""Synthetise les effets sonores et les boucles musicales (numpy) puis les encode en OGG dans assets/snd."""
import os, subprocess, wave
import numpy as np
from scipy.signal import butter, lfilter, fftconvolve

OUT = os.path.join(os.path.dirname(__file__), '..', 'app', 'src', 'main', 'assets', 'snd')
SR = 44100
rs = np.random.RandomState(11)


def t_(d):
    return np.arange(int(SR * d)) / SR


def env(d, a=0.005, decay=6.0):
    t = t_(d)
    return np.minimum(t / max(a, 1e-4), 1.0) * np.exp(-decay * t / d)


def sine(f, d, ph=0.0):
    return np.sin(2 * np.pi * f * t_(d) + ph)


def sweep(f0, f1, d, curve=1.0):
    t = t_(d)
    f = f0 + (f1 - f0) * (t / d) ** curve
    return np.sin(2 * np.pi * np.cumsum(f) / SR)


def noise(d):
    return rs.randn(int(SR * d))


def filt(x, kind, fc, order=2):
    fc = np.atleast_1d(fc).astype(float) / (SR / 2)
    b, a = butter(order, fc if len(fc) > 1 else fc[0], kind)
    return lfilter(b, a, x)


def mix(*parts):
    n = max(len(p) for p in parts)
    out = np.zeros(n)
    for p in parts:
        out[:len(p)] += p
    return out


def at(x, delay):
    return np.concatenate([np.zeros(int(SR * delay)), x])


def verb(x, d=0.5, amt=0.3):
    ir = noise(d) * np.exp(-7 * t_(d) / d)
    ir = filt(ir, 'low', 5000)
    w = fftconvolve(x, ir)[:len(x) + int(SR * d)]
    w = w / (np.abs(w).max() + 1e-9) * np.abs(x).max()
    return mix(x, w * amt)


def norm(x, peak=0.85):
    x = x - x.mean()
    x = np.tanh(x / (np.abs(x).max() + 1e-9) * 1.4) / np.tanh(1.4)
    f = int(SR * 0.004)
    x[:f] *= np.linspace(0, 1, f)
    f = int(SR * 0.012)
    x[-f:] *= np.linspace(1, 0, f)
    return x * peak


def write(name, x, stereo=None, q=3):
    os.makedirs(OUT, exist_ok=True)
    wavp = os.path.join(OUT, name + '.wav')
    if stereo is None:
        data = (np.clip(x, -1, 1) * 32767).astype('<i2')
        ch = 1
    else:
        data = (np.clip(np.stack([x, stereo], axis=1), -1, 1) * 32767).astype('<i2')
        ch = 2
    with wave.open(wavp, 'wb') as w:
        w.setnchannels(ch)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(data.tobytes())
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', wavp, '-c:a', 'libvorbis', '-q:a', str(q), os.path.join(OUT, name + '.ogg')], check=True)
    os.remove(wavp)


def bell(f, d, bright=2.0, dec=5.0):
    t = t_(d)
    m = np.sin(2 * np.pi * f * 2.76 * t) * bright * np.exp(-8 * t / d)
    return np.sin(2 * np.pi * f * t + m) * env(d, 0.003, dec)


def sfx():
    S = {}
    S['arcane'] = verb(mix(sweep(980, 420, 0.16, 0.6) * env(0.16, 0.004, 5), 0.4 * bell(1320, 0.2)), 0.25, 0.25)
    S['fire'] = mix(filt(noise(0.32), 'band', [300, 2400]) * env(0.32, 0.05, 4), 0.5 * sweep(240, 90, 0.3) * env(0.3, 0.01, 4))
    S['boom'] = mix(sweep(130, 38, 0.5, 0.5) * env(0.5, 0.004, 5), 0.8 * filt(noise(0.45), 'low', 1400) * env(0.45, 0.003, 7))
    S['ice'] = verb(mix(bell(2100, 0.3, 3.0, 6), 0.6 * bell(3150, 0.24, 2.0, 7), 0.25 * filt(noise(0.08), 'high', 5000) * env(0.08, 0.002, 6)), 0.3, 0.3)
    z = filt(noise(0.22), 'high', 1800) * (0.5 + 0.5 * np.sign(sine(90, 0.22))) * env(0.22, 0.002, 5)
    S['zap'] = mix(z, 0.5 * sweep(1800, 300, 0.12) * env(0.12, 0.002, 6))
    w = noise(0.42)
    S['water'] = mix(filt(w, 'band', [500, 1800]) * env(0.42, 0.08, 4), 0.5 * filt(w, 'high', 3200) * env(0.42, 0.15, 5))
    S['quake'] = mix(sweep(70, 34, 0.6, 0.6) * env(0.6, 0.01, 4), 0.7 * filt(noise(0.6), 'low', 260) * env(0.6, 0.02, 4))
    S['shadow'] = verb(mix(sweep(220, 70, 0.45) * env(0.45, 0.12, 3.5), 0.5 * sweep(233, 76, 0.45) * env(0.45, 0.12, 3.5),
                           0.3 * filt(noise(0.45), 'band', [200, 900]) * env(0.45, 0.15, 4)), 0.4, 0.35)
    S['light'] = verb(mix(bell(1568, 0.5, 1.2, 4), 0.7 * bell(1976, 0.5, 1.0, 4), 0.5 * at(bell(2349, 0.4, 1.0, 4), 0.05)), 0.5, 0.4)
    S['hit'] = mix(filt(noise(0.05), 'band', [900, 4000]) * env(0.05, 0.001, 7), 0.5 * sweep(420, 160, 0.05) * env(0.05, 0.001, 6))
    S['die'] = mix(filt(noise(0.14), 'band', [250, 1600]) * env(0.14, 0.002, 6), 0.6 * sweep(320, 70, 0.14, 0.6) * env(0.14, 0.002, 5))
    S['xp'] = mix(sine(1320, 0.07) * env(0.07, 0.002, 4), at(sine(1760, 0.09) * env(0.09, 0.002, 5), 0.04)) * 0.7
    S['coin'] = verb(mix(bell(1760, 0.16, 1.0, 5), at(bell(2637, 0.28, 1.0, 5), 0.07)), 0.2, 0.2)
    lv = [at(bell(f, 0.5, 1.2, 4), i * 0.085) for i, f in enumerate((587, 740, 880, 1175, 1480))]
    S['levelup'] = verb(mix(*lv), 0.6, 0.4)
    S['hurt'] = mix(sweep(190, 60, 0.2, 0.5) * env(0.2, 0.003, 5), 0.6 * filt(noise(0.14), 'low', 900) * env(0.14, 0.002, 6))
    t = t_(1.3)
    growl = np.sin(2 * np.pi * 58 * t + 6 * np.sin(2 * np.pi * 29 * t) + 2 * np.sin(2 * np.pi * 7 * t))
    S['boss'] = verb(mix(growl * env(1.3, 0.2, 2.2), 0.4 * filt(noise(1.3), 'band', [120, 700]) * env(1.3, 0.25, 2.5)), 0.8, 0.5)
    S['thunder'] = verb(mix(filt(noise(1.6), 'low', 420) * env(1.6, 0.01, 3.5), 0.6 * filt(noise(0.2), 'high', 1500) * env(0.2, 0.001, 6)), 0.9, 0.6)
    ch = [at(bell(f, 0.6, 1.0, 3.5), i * 0.1) for i, f in enumerate((523, 659, 784, 1047))]
    S['chest'] = verb(mix(*ch), 0.6, 0.4)
    lg = [at(bell(f, 0.9, 1.4, 3), d) for f, d in ((392, 0), (494, 0), (587, 0), (784, 0.16), (988, 0.32), (1175, 0.48), (1568, 0.64))]
    S['legend'] = verb(mix(*lg), 1.0, 0.5)
    S['click'] = mix(sine(880, 0.035) * env(0.035, 0.001, 5), 0.4 * filt(noise(0.02), 'high', 3000) * env(0.02, 0.001, 6)) * 0.7
    S['buy'] = verb(mix(bell(1319, 0.14, 1.0, 5), at(bell(1976, 0.3, 1.0, 4.5), 0.08), 0.2 * filt(noise(0.05), 'high', 6000) * env(0.05, 0.001, 5)), 0.3, 0.3)
    S['error'] = (sine(160, 0.16) + 0.5 * sine(169, 0.16)) * env(0.16, 0.004, 3) * 0.8
    go = [at(bell(f, 0.9, 1.6, 2.6), i * 0.26) for i, f in enumerate((440, 370, 311, 220))]
    S['gameover'] = verb(mix(*go), 1.2, 0.6)
    S['shield'] = verb(mix(bell(2637, 0.3, 2.5, 5), filt(noise(0.1), 'high', 4000) * env(0.1, 0.001, 6) * 0.5), 0.4, 0.4)
    S['heal'] = verb(mix(*[at(sine(f, 0.22) * env(0.22, 0.02, 3.5), i * 0.07) for i, f in enumerate((523, 659, 784))]), 0.4, 0.4) * 0.8
    for k, v in S.items():
        write(k, norm(v))
    print('sfx', len(S))


# ---------------------------------------------------------------- musique (boucles sans raccord)

NOTE = {'D': 293.66, 'E': 329.63, 'F': 349.23, 'G': 392.0, 'A': 440.0, 'Bb': 466.16, 'C': 523.25, 'C#': 554.37}


def ring_add(buf, x, pos):
    """Ajoute x dans le tampon circulaire a partir de pos (echantillons)."""
    n = len(buf)
    idx = (pos + np.arange(len(x))) % n
    np.add.at(buf, idx, x)


def cverb(buf, d=1.6, amt=0.35):
    """Reverberation circulaire (la boucle reste sans raccord)."""
    n = len(buf)
    ir = np.zeros(n)
    m = int(SR * d)
    ir[:m] = filt(rs.randn(m), 'low', 3800) * np.exp(-6 * np.arange(m) / m)
    w = np.fft.irfft(np.fft.rfft(buf) * np.fft.rfft(ir), n)
    w = w / (np.abs(w).max() + 1e-9) * np.abs(buf).max()
    return buf + w * amt


def pad(freqs, d, bright=1200):
    t = t_(d)
    x = np.zeros(len(t))
    for f in freqs:
        for det in (-0.35, 0.0, 0.4):
            ff = f * (1 + det / 100)
            for h in (1, 2, 3, 4):
                x += np.sin(2 * np.pi * ff * h * t + rs.rand() * 6.28) / h ** 1.6
    x = filt(x, 'low', bright)
    a = int(SR * min(1.2, d * 0.3))
    e = np.ones(len(t))
    e[:a] = np.linspace(0, 1, a) ** 1.5
    e[-a:] = np.linspace(1, 0, a) ** 1.5
    return x * e


def music(name, bpm, bars, chords, battle):
    beat = 60.0 / bpm
    n = int(SR * beat * 4 * bars)
    L = np.zeros(n)
    R = np.zeros(n)
    bar = beat * 4
    prs = np.random.RandomState(5 if battle else 3)
    for i in range(bars // 2):
        ch = chords[i % len(chords)]
        p = pad([f / 2 for f in ch], bar * 2 + 1.0, 900 if battle else 1300) * 0.05
        ring_add(L, p, int(SR * bar * 2 * i))
        ring_add(R, np.roll(p, 300), int(SR * bar * 2 * i))
        root = ch[0] / 4
        if battle:
            for b in range(8):
                x = (sine(root, beat * 0.9) + 0.3 * sine(root * 2, beat * 0.9)) * env(beat * 0.9, 0.01, 3.2) * 0.3
                pos = int(SR * (bar * 2 * i + b * beat))
                ring_add(L, x, pos)
                ring_add(R, x, pos)
        else:
            x = sine(root, bar * 2) * env(bar * 2, 0.4, 1.4) * 0.3
            ring_add(L, x, int(SR * bar * 2 * i))
            ring_add(R, x, int(SR * bar * 2 * i))
    scale = [NOTE['D'], NOTE['F'], NOTE['G'], NOTE['A'], NOTE['C'], NOTE['D'] * 2, NOTE['F'] * 2]
    steps = bars * 8
    k = 2
    for s in range(steps):
        if prs.rand() < (0.42 if battle else 0.3):
            k = int(np.clip(k + prs.randint(-2, 3), 0, len(scale) - 1))
            x = bell(scale[k] * (2 if not battle else 1), 1.4, 1.0, 5.5) * 0.12
            pos = int(SR * s * beat / 2)
            ring_add(L, x * (0.4 + 0.6 * prs.rand()), pos)
            ring_add(R, x * (0.4 + 0.6 * prs.rand()), pos + int(SR * beat * 0.375))
    if battle:
        ost = [0, 0, 1, 0, 3, 0, 1, 2]
        for s in range(steps):
            ch = chords[(s // 16) % len(chords)]
            f = ch[0] / 2 * [1, 1.189, 1.335, 1.498][ost[s % 8]]
            t = t_(beat * 0.42)
            x = sum(np.sin(2 * np.pi * f * h * t) / h for h in (1, 2, 3, 4, 5)) * env(beat * 0.42, 0.006, 5) * 0.07
            x = filt(x, 'low', 2400)
            pos = int(SR * s * beat / 2)
            ring_add(L, x, pos)
            ring_add(R, x, pos)
            if s % 8 in (0, 5):
                kk = sweep(120, 42, 0.22, 0.5) * env(0.22, 0.002, 5) * 0.5
                ring_add(L, kk, pos)
                ring_add(R, kk, pos)
            if s % 2 == 1:
                hh = filt(prs.randn(int(SR * 0.05)), 'high', 7000) * env(0.05, 0.001, 6) * 0.06
                ring_add(L, hh, pos)
                ring_add(R, hh * 0.7, pos)
            if s % 16 == 12:
                tm = sweep(180, 90, 0.3, 0.5) * env(0.3, 0.002, 4) * 0.35
                ring_add(L, tm * 0.6, pos)
                ring_add(R, tm, pos)
    else:
        wind = filt(prs.randn(n), 'band', [300, 900]) * 0.012
        lfo = 0.5 + 0.5 * np.sin(2 * np.pi * np.arange(n) / n * 3)
        L += wind * lfo
        R += np.roll(wind, 5000) * (1 - lfo * 0.6)
    L = cverb(L, 1.8, 0.4)
    R = cverb(R, 1.9, 0.4)
    m = max(np.abs(L).max(), np.abs(R).max())
    L, R = np.tanh(L / m * 1.3) * 0.78, np.tanh(R / m * 1.3) * 0.78
    write(name, L, R, q=4)
    print(name, round(n / SR, 1), 's')


if __name__ == '__main__':
    sfx()
    D = NOTE
    music('menu', 72, 8, [(D['D'], D['F'], D['A']), (D['Bb'] / 2, D['D'], D['F']), (D['F'], D['A'], D['C']), (D['A'] / 2, D['C#'] / 2 * 1.0, D['E'])], False)
    music('battle', 104, 16, [(D['D'], D['F'], D['A']), (D['Bb'] / 2, D['D'], D['F']), (D['G'] / 2, D['Bb'] / 2, D['D']), (D['A'] / 2, D['C#'] / 2, D['E'])], True)
