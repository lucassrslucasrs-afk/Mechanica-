"""Pecas para criar sons por calculo. Nada e gravado nem copiado: tudo sai de senos e ruido."""
import numpy as np

RATE = 44100
TAU = 2 * np.pi

def noise(seconds, seed, low, high, slope=0.0):
    """Ruido entre duas frequencias (Hz). O fim emenda no comeco, porque nasce de ondas inteiras. slope < 0 = mais grave."""
    n = int(round(seconds * RATE)); g = np.random.default_rng(seed)
    f = np.fft.rfftfreq(n, 1 / RATE); size = np.zeros(len(f)); band = (f >= low) & (f <= high)
    edge = np.minimum(1, np.minimum((f[band] - low) / max(low * .3, 5), (high - f[band]) / max(high * .3, 5)))
    size[band] = np.maximum(edge, .02) * (f[band] / low) ** slope
    out = np.fft.irfft(size * np.exp(1j * g.uniform(0, TAU, len(f))), n)
    return out / np.std(out)

def clock(seconds): return np.arange(int(round(seconds * RATE))) / RATE

def tone(seconds, hz, sizes, seed=0):
    """Harmonicos de uma nota que cabe um numero inteiro de vezes na duracao, para emendar."""
    t = clock(seconds); hz = round(hz * seconds) / seconds; g = np.random.default_rng(seed)
    return sum(a * np.sin(TAU * hz * (i + 1) * t + g.uniform(0, TAU)) for i, a in enumerate(sizes))

def wave(seconds, hz, depth, phase=0.0):
    """Volume que sobe e desce, entre 1 - depth e 1."""
    hz = round(hz * seconds) / seconds
    return 1 - depth * (.5 + .5 * np.sin(TAU * hz * clock(seconds) + phase))

def ring(seconds, modes, seed=0):
    """Batida: cada modo e (Hz, volume, segundos ate sumir)."""
    t = clock(seconds); g = np.random.default_rng(seed)
    return sum(a * np.sin(TAU * hz * t + g.uniform(0, .6)) * np.exp(-t / d) for hz, a, d in modes) * np.minimum(1, t / .0012)

def band(x, low, high):
    """So a parte do som entre duas frequencias; a emenda continua perfeita."""
    f = np.fft.rfftfreq(len(x), 1 / RATE); s = np.fft.rfft(x); s[(f < low) | (f > high)] = 0
    return np.fft.irfft(s, len(x))

def burst(seconds, seed, low, high, decay, attack=.002, slope=0.0):
    t = clock(seconds)
    return noise(seconds, seed, low, high, slope) * np.minimum(1, t / attack) * np.exp(-t / decay)

def scatter(seconds, pieces, times, sizes=None, wrap=True):
    """Repete batidas nos instantes dados; o que passa do fim volta ao comeco."""
    n = int(round(seconds * RATE)); out = np.zeros(n)
    for i, at in enumerate(times):
        p = pieces[i % len(pieces)] * (1 if sizes is None else sizes[i % len(sizes)]); k = int(at * RATE)
        if wrap: np.add.at(out, (k + np.arange(len(p))) % n, p)
        else: m = min(len(p), n - k); out[k:k + m] += p[:m]
    return out

def every(seconds, hz, seed=0, jitter=0.0):
    """Instantes regulares, com um pouco de folga; em numero inteiro por volta."""
    n = max(1, round(seconds * hz)); g = np.random.default_rng(seed)
    return ((np.arange(n) + g.uniform(-jitter, jitter, n)) / n % 1.0) * seconds

def sweep(seconds, start, end, sizes=(1,)):
    t = clock(seconds); phase = TAU * np.cumsum(start * (end / start) ** (t / seconds)) / RATE
    return sum(a * np.sin(phase * (i + 1)) for i, a in enumerate(sizes))

def fade(x, begin=.003, end=.03):
    n = len(x); a = max(1, int(begin * RATE)); b = max(1, int(end * RATE)); x = x.copy()
    x[:a] *= np.linspace(0, 1, a); x[n - b:] *= np.linspace(1, 0, b); return x

def soft(x, drive=1.0): return np.tanh(x * drive) / np.tanh(drive)

def level(x, rms, peak=.89):
    x = x - np.mean(x); x = x * rms / np.sqrt(np.mean(x ** 2)); top = np.max(np.abs(x))
    return peak * np.tanh(x / peak) if top > peak else x
