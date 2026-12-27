"""Makes every sound in the game from scratch, so nothing needs a license.

Run: python tools/make_sounds.py [output folder]
The same notes always come out, because the random numbers are seeded.
"""
import array
import math
import random
import sys
import wave
from pathlib import Path

RATE = 48000
SHORTEST = 0.8
C4, E4, G4, C5, D5, E5, G5, A5, C6, E6 = 261.6, 329.6, 392.0, 523.3, 587.3, 659.3, 784.0, 880.0, 1046.5, 1318.5
rng = random.Random(7)


def silence(seconds):
    return [0.0] * int(seconds * RATE)


def add(to, what, at=0.0, gain=1.0):
    start = int(at * RATE)
    if len(to) < start + len(what):
        to.extend([0.0] * (start + len(what) - len(to)))
    for i, v in enumerate(what):
        to[start + i] += v * gain
    return to


def wood(freq, ring=0.35):
    """A marimba bar: a warm note, and a short high knock from the mallet."""
    out = []
    for i in range(int(ring * 3 * RATE)):
        t = i / RATE
        attack = min(1.0, t / 0.003)
        v = math.sin(2 * math.pi * freq * t) * math.exp(-t * 3 / ring)
        v += 0.22 * math.sin(2 * math.pi * freq * 3.93 * t) * math.exp(-t * 28)
        v += 0.06 * math.sin(2 * math.pi * freq * 9.2 * t) * math.exp(-t * 70)
        out.append(v * attack)
    return out


def thud(freq=95.0, length=0.35):
    out, phase = [], 0.0
    for i in range(int(length * RATE)):
        t = i / RATE
        phase += 2 * math.pi * freq * (1 + 0.9 * math.exp(-t * 45)) / RATE
        out.append(math.sin(phase) * math.exp(-t * 14) * min(1.0, t / 0.002))
    return out


def noise(length, low, high, shape):
    """Noise between two pitches. [low], [high] and [shape] are functions of 0..1 through the sound."""
    out, a, b, a2 = [], 0.0, 0.0, 0.0
    n = int(length * RATE)
    for i in range(n):
        p = i / n
        x = rng.uniform(-1, 1)
        kh = 1 - math.exp(-2 * math.pi * high(p) / RATE)
        kl = 1 - math.exp(-2 * math.pi * low(p) / RATE)
        a += kh * (x - a)
        a2 += kh * (a - a2)
        b += kl * (a2 - b)
        out.append((a2 - b) * shape(p))
    return out


def notes(*played):
    out = []
    for at, freq, gain, ring in played:
        add(out, wood(freq, ring), at, gain)
    return out


def whoosh():
    swell = lambda p: math.sin(math.pi * min(1.0, p * 1.15) ** 0.7) ** 2 if p < 0.87 else 0.0
    out = noise(0.8, lambda p: 200 + 900 * p, lambda p: 700 + 3800 * p, swell)
    top = max(map(abs, out))
    return [v / top for v in out]


def rain():
    """Loops without a seam: the end fades into the sound from before the start."""
    length, fade = 4.0, 0.5
    out = noise(length + fade, lambda p: 400, lambda p: 3600, lambda p: 1.0)
    top = max(map(abs, out))
    out = [0.5 * v / top for v in out]
    for _ in range(70):
        at, freq = rng.uniform(0, length + fade - 0.05), rng.uniform(1400, 3000)
        drop = [math.sin(2 * math.pi * freq * (1 + 6 * i / RATE) * i / RATE) * math.exp(-i / RATE * 140) for i in range(int(0.04 * RATE))]
        add(out, drop, at, rng.uniform(0.05, 0.22))
    n, f = int(length * RATE), int(fade * RATE)
    for i in range(f):
        k = i / f
        out[i] = out[i] * math.sin(k * math.pi / 2) + out[n + i] * math.cos(k * math.pi / 2)
    return out[:n]


def storm():
    swell = lambda p: min(1.0, p / 0.12) * (1 - p) ** 1.6 * (0.75 + 0.25 * math.sin(p * 31))
    out = noise(2.6, lambda p: 35, lambda p: 260 - 120 * p, swell)
    top = max(map(abs, out))
    return add([v / top for v in out], notes((0.25, G4, 0.30, 0.6), (0.55, E4, 0.30, 0.8)))


def rustle():
    # A soft swish of leaves, there and back.
    swell = lambda p: math.sin(math.pi * p) * (0.55 + 0.45 * math.sin(p * 40) ** 2)
    out = noise(0.28, lambda p: 1500, lambda p: 6500, swell)
    top = max(map(abs, out))
    return [v / top for v in out]


def munch():
    out = []
    for at in (0.0, 0.10):
        bite = noise(0.07, lambda p: 500, lambda p: 3200 - 1500 * p, lambda p: min(1.0, p / 0.05) * (1 - p) ** 2)
        top = max(map(abs, bite))
        add(out, [v / top for v in bite], at, 0.8)
    return add(out, wood(A5, 0.12), 0.02, 0.4)


# Name: (samples, loudest point from 0 to 1)
SOUNDS = {
    "pick": lambda: (notes((0, G5, 1, 0.10)), 0.35),
    "place": lambda: (add(add([], thud()), notes((0.0, C5, 0.55, 0.22), (0.07, G5, 0.35, 0.25))), 0.60),
    "move_in": lambda: (notes((0, E5, 0.8, 0.22), (0.11, G5, 0.9, 0.35)), 0.50),
    "hired": lambda: (notes((0, C5, 0.8, 0.12), (0.10, C5, 0.7, 0.12), (0.22, G5, 0.9, 0.32)), 0.50),
    "back": lambda: (notes((0, G4, 0.8, 0.16), (0.11, E4, 0.8, 0.24)), 0.40),
    "storm": lambda: (storm(), 0.60),
    "thrown": lambda: (add([v * 0.8 for v in whoosh()], notes((0.42, C5, 0.5, 0.25), (0.51, E5, 0.55, 0.25), (0.60, G5, 0.6, 0.3), (0.69, C6, 0.7, 0.45))), 0.60),
    "roof_up": lambda: (notes((0, C5, 0.6, 0.15), (0.07, E5, 0.65, 0.15), (0.14, G5, 0.7, 0.18), (0.21, C6, 0.8, 0.35)), 0.45),
    "roof_down": lambda: (add(thud(120, 0.25), notes((0, C4, 0.4, 0.12))), 0.45),
    "delivery": lambda: (notes((0, A5, 0.7, 0.3), (0.12, E6, 0.5, 0.45)), 0.25),
    "win": lambda: (notes((0, C5, 0.8, 0.25), (0.13, E5, 0.8, 0.25), (0.26, G5, 0.8, 0.25), (0.39, C6, 1.0, 0.5),
                          (0.75, A5, 0.7, 0.3), (0.90, C6, 0.8, 0.3), (1.05, C4, 0.7, 0.9), (1.05, G4, 0.6, 0.9),
                          (1.05, E5, 0.7, 0.9), (1.05, C6, 0.9, 0.9), (1.17, E6, 0.6, 0.9)), 0.55),
    "hungry": lambda: (notes((0, G4, 0.8, 0.22), (0.16, E4, 0.8, 0.22), (0.32, C4, 0.9, 0.5), (0.55, C4, 0.6, 0.4)), 0.50),
    "rustle": lambda: (rustle(), 0.30),
    "munch": lambda: (munch(), 0.35),
    "rain": lambda: (rain(), 0.22),
}


def main():
    folder = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(__file__).parent.parent / "app/src/main/assets/audio"
    folder.mkdir(parents=True, exist_ok=True)
    for name, make in SOUNDS.items():
        samples, peak = make()
        if name != "rain":
            # Never end on a click.
            tail = min(len(samples), int(0.03 * RATE))
            for i in range(tail):
                samples[-1 - i] *= i / tail
            # Very short files never got going in the emulator's player, so fill them up with silence.
            samples.extend(silence(max(0.0, SHORTEST - len(samples) / RATE)))
        scale = peak / max(map(abs, samples)) * 32767
        data = array.array("h", (int(v * scale) for v in samples))
        with wave.open(str(folder / f"{name}.wav"), "wb") as f:
            f.setnchannels(1)
            f.setsampwidth(2)
            f.setframerate(RATE)
            f.writeframes(data.tobytes())
        rms = math.sqrt(sum(v * v for v in data) / len(data)) / 32767
        crossings = sum(1 for i in range(1, len(data)) if (data[i - 1] < 0) != (data[i] < 0))
        print(f"{name:10} {len(data) / RATE:5.2f} s  peak {max(map(abs, data)) / 32767:.2f}  rms {rms:.3f}  "
              f"about {crossings / 2 / (len(data) / RATE):5.0f} Hz  first {data[0]}  last {data[-1]}  mean {sum(data) / len(data):.1f}")


main()