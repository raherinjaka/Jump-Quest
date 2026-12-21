#!/usr/bin/env python3
"""Génère les deux bruitages de l'escargot (synthèse maison, sans échantillon extérieur).

Usage (optionnel, les WAV générés sont déjà dans le dépôt) :
    python3 tools/build_snail_sounds.py          # depuis la racine du dépôt, bibliothèque standard seule

Sorties dans src/main/resources/audio/sfx/ (WAV PCM 16 bits, mono, 44 100 Hz) :
    snail_hide.wav : petit claquement sec de la coquille qui se ferme
    snail_die.wav  : « plop » mou qui retombe quand il est vaincu
Pour un autre son, remplacer simplement ces deux fichiers (mêmes noms, WAV PCM 16 bits).
"""
import math
import random
import struct
import wave
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "src/main/resources/audio/sfx"
RATE = 44100
PEAK = 0.7  # fraction de la pleine échelle


def envelope(n, attack, decay_rate):
    """Attaque linéaire puis décroissance exponentielle, avec un fondu final contre les clics."""
    env = []
    attack_n = max(1, int(attack * RATE))
    fade_n = max(1, int(0.01 * RATE))
    for i in range(n):
        gain = min(1.0, i / attack_n) * math.exp(-decay_rate * i / RATE)
        gain *= min(1.0, (n - 1 - i) / fade_n)
        env.append(gain)
    return env


def sweep(n, f_start, f_end):
    """Sinusoïde dont la hauteur glisse de f_start à f_end (l'amplitude est gérée à part)."""
    out = []
    phase = 0.0
    for i in range(n):
        freq = f_start + (f_end - f_start) * i / max(1, n - 1)
        phase += 2.0 * math.pi * freq / RATE
        out.append(math.sin(phase))
    return out


def noise_burst(rng, n, alpha):
    """Bruit blanc passé dans un passe-bas à un pôle (alpha proche de 1 : presque blanc)."""
    out = []
    y = 0.0
    for _ in range(n):
        y += alpha * (rng.uniform(-1.0, 1.0) - y)
        out.append(y)
    return out


def write_wav(name, samples):
    peak = max(abs(s) for s in samples)
    if peak <= 0.0:
        raise SystemExit(f"{name} : signal vide")
    scale = PEAK * 32767.0 / peak
    data = b"".join(struct.pack("<h", int(round(s * scale))) for s in samples)
    path = OUT / name
    path.parent.mkdir(parents=True, exist_ok=True)
    with wave.open(str(path), "wb") as wav:
        wav.setnchannels(1)
        wav.setsampwidth(2)
        wav.setframerate(RATE)
        wav.writeframes(data)
    print(f"{path.relative_to(ROOT)} : {len(samples) / RATE:.2f} s")


def hide():
    rng = random.Random(3)
    n = int(0.16 * RATE)
    click = noise_burst(rng, n, 0.55)
    knock = sweep(n, 900.0, 420.0)
    env = envelope(n, 0.002, 28.0)
    return [(0.7 * c + 0.6 * k) * e for c, k, e in zip(click, knock, env)]


def death():
    rng = random.Random(5)
    n = int(0.32 * RATE)
    plop = sweep(n, 520.0, 130.0)
    squelch = noise_burst(rng, n, 0.12)
    env = envelope(n, 0.004, 11.0)
    return [(0.9 * p + 0.5 * s) * e for p, s, e in zip(plop, squelch, env)]


if __name__ == "__main__":
    write_wav("snail_hide.wav", hide())
    write_wav("snail_die.wav", death())
