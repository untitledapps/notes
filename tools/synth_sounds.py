"""
Synthesizes the app's UI sounds (original, so no licensing questions) as
16-bit mono WAV, written to app/src/main/res/raw.

    python tools/synth_sounds.py app/src/main/res/raw
"""
import math
import random
import struct
import sys
import wave

RATE = 22050  # plenty for short UI sounds, half the size of 44.1 kHz
OUT = sys.argv[1]


def write(name, samples, gain):
    peak = max(1e-9, max(abs(s) for s in samples))
    data = b"".join(struct.pack("<h", int(max(-1, min(1, s / peak * gain)) * 32767)) for s in samples)
    with wave.open(f"{OUT}/{name}.wav", "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(data)


def env(t, attack, decay):
    """Fast attack, exponential decay."""
    a = min(1.0, t / attack) if attack > 0 else 1.0
    return a * math.exp(-t / decay)


def bell(freq, t, decay):
    # Soft bell: fundamental + gentle inharmonic partials.
    return env(t, 0.004, decay) * (
        math.sin(2 * math.pi * freq * t)
        + 0.25 * math.sin(2 * math.pi * freq * 2.01 * t) * math.exp(-t / (decay * 0.5))
        + 0.08 * math.sin(2 * math.pi * freq * 3.02 * t) * math.exp(-t / (decay * 0.3))
    )


def task_done():
    # Two quick rising notes (E6 -> B6), like a soft "ding-ding".
    n = int(RATE * 0.42)
    out = []
    for i in range(n):
        t = i / RATE
        s = bell(1318.5, t, 0.09)
        if t > 0.075:
            s += 0.9 * bell(1975.5, t - 0.075, 0.14)
        out.append(s)
    write("task_done", out, 0.45)


def item_check():
    # Short soft "pop": a fast downward pitch sweep.
    n = int(RATE * 0.09)
    out, phase = [], 0.0
    for i in range(n):
        t = i / RATE
        f = 820 - 380 * (t / 0.09)
        phase += 2 * math.pi * f / RATE
        out.append(env(t, 0.002, 0.022) * math.sin(phase))
    write("item_check", out, 0.5)


def shred():
    # Paper through a shredder: band-limited noise chopped by the cutter (~32 Hz),
    # fading in and out over the 1.75 s the sheet takes to go through.
    random.seed(7)
    dur = 1.8
    n = int(RATE * dur)
    out = []
    lp = bp = 0.0
    for i in range(n):
        t = i / RATE
        x = random.uniform(-1, 1)
        lp += 0.18 * (x - lp)          # low-pass
        bp += 0.6 * ((x - lp) - bp)    # keep the papery mid band
        chop = 0.55 + 0.45 * abs(math.sin(math.pi * 32 * t))
        rumble = 0.25 * math.sin(2 * math.pi * 95 * t)
        shape = min(1.0, t / 0.12) * min(1.0, (dur - t) / 0.35)
        out.append(shape * (bp * chop + rumble * 0.4 * chop))
    write("shred", out, 0.32)


def reminder():
    # Gentle three-note arpeggio (C6, E6, G6) with a long soft tail.
    notes = [(0.0, 1046.5), (0.12, 1318.5), (0.24, 1568.0)]
    n = int(RATE * 1.3)
    out = []
    for i in range(n):
        t = i / RATE
        s = 0.0
        for start, f in notes:
            if t >= start:
                s += bell(f, t - start, 0.32)
        out.append(s)
    write("reminder", out, 0.38)


def task_undone():
    # The reverse of task_done: two falling notes (B6 -> E6), a little softer.
    n = int(RATE * 0.40)
    out = []
    for i in range(n):
        t = i / RATE
        s = 0.9 * bell(1975.5, t, 0.08)
        if t > 0.07:
            s += bell(1318.5, t - 0.07, 0.12)
        out.append(s)
    write("task_undone", out, 0.38)


def item_uncheck():
    # The reverse of item_check: a short pop rising instead of falling.
    n = int(RATE * 0.09)
    out, phase = [], 0.0
    for i in range(n):
        t = i / RATE
        f = 440 + 380 * (t / 0.09)
        phase += 2 * math.pi * f / RATE
        out.append(env(t, 0.002, 0.022) * math.sin(phase))
    write("item_uncheck", out, 0.42)


def tick():
    # Slider step: a tiny, soft click (12 ms).
    n = int(RATE * 0.012)
    out = [env(i / RATE, 0.0005, 0.0025) * math.sin(2 * math.pi * 2100 * i / RATE) for i in range(n)]
    write("tick", out, 0.35)


def denied():
    # "Nope": two short, low, muted bumps (the second one lower), for a refused action.
    n = int(RATE * 0.26)
    out = []
    for i in range(n):
        t = i / RATE
        s = env(t, 0.003, 0.035) * math.sin(2 * math.pi * 330 * t)
        if t > 0.11:
            u = t - 0.11
            s += 0.85 * env(u, 0.003, 0.045) * math.sin(2 * math.pi * 247 * u)
        out.append(s)
    write("denied", out, 0.4)


def checkout():
    # "Ka-ching": a short register click (filtered noise), then a bright two-note bell
    # (B6 + E7 together, the second a touch late) ringing out.
    n = int(RATE * 0.9)
    rnd = random.Random(7)
    out, lp = [], 0.0
    for i in range(n):
        t = i / RATE
        lp += 0.35 * (rnd.uniform(-1, 1) - lp)
        s = 0.5 * lp * env(t, 0.001, 0.012)
        if t > 0.06:
            u = t - 0.06
            s += 0.8 * bell(1975.5, u, 0.22)
        if t > 0.085:
            u = t - 0.085
            s += 0.65 * bell(2637.0, u, 0.3)
        out.append(s)
    write("checkout", out, 0.42)


def chime():
    # One soft bell note (C6), played at different speeds for the notes of the hidden screen.
    n = int(RATE * 0.8)
    out = [bell(1046.5, i / RATE, 0.28) for i in range(n)]
    write("chime", out, 0.4)


def star():
    # A soft round ping (A5); the hidden screen plays it faster or slower for a pentatonic tune.
    n = int(RATE * 0.45)
    out = []
    for i in range(n):
        t = i / RATE
        e = env(t, 0.01, 0.12)
        out.append(e * (math.sin(2 * math.pi * 880 * t) + 0.12 * math.sin(2 * math.pi * 1760 * t)))
    write("star", out, 0.35)


def star_chord():
    # A small major chord (A3), rolled: a part of the logo is complete.
    n = int(RATE * 1.6)
    out = [0.0] * n
    for k, f in enumerate((220.0, 277.18, 329.63)):
        start = int(RATE * 0.06 * k)
        for i in range(n - start):
            out[start + i] += bell(f, i / RATE, 0.45) * 0.8
    write("star_chord", out, 0.4)


def sparkle():
    # Little high notes scattered at random, like the stars flying apart.
    rnd = random.Random(7)
    pent = (0, 2, 4, 7, 9)
    n = int(RATE * 1.05)
    out = [0.0] * n
    for _ in range(9):
        f = 1046.5 * 2 ** ((rnd.choice(pent) + 12 * rnd.randrange(2)) / 12)
        start = int(RATE * rnd.uniform(0, 0.45))
        for i in range(min(int(RATE * 0.5), n - start)):
            t = i / RATE
            out[start + i] += env(t, 0.006, 0.12) * math.sin(2 * math.pi * f * t)
    write("sparkle", out, 0.38)


task_done()
task_undone()
item_check()
item_uncheck()
tick()
shred()
reminder()
print("ok")
denied()
checkout()
chime()
star()
star_chord()
sparkle()
