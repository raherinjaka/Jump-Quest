#!/usr/bin/env python3
"""Génère les deux bruitages du sanglier (synthèse maison, sans échantillon extérieur).

Usage (optionnel, les WAV générés sont déjà dans le dépôt) :
    python3 tools/build_boar_sounds.py          # depuis la racine du dépôt, bibliothèque standard seule

Sorties dans src/main/resources/audio/sfx/ (WAV PCM 16 bits, mono, 44 100 Hz) :
    boar_snort.wav : souffle grave quand le sanglier repère le joueur, juste avant la charge
    boar_die.wav   : grognement qui retombe quand il est vaincu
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


def lowpass_noise(rng, n, cutoff_start, cutoff_end):
    """Bruit filtré par un passe-bas à un pôle dont la fréquence de coupure glisse."""
    out = []
    y = 0.0
    for i in range(n):
        cutoff = cutoff_start + (cutoff_end - cutoff_start) * i / max(1, n - 1)
        alpha = 1.0 - math.exp(-2.0 * math.pi * cutoff / RATE)
        y += alpha * (rng.uniform(-1.0, 1.0) - y)
        out.append(y)
    return out


def growl(n, f_start, f_end, tremolo_hz, tremolo_depth):
    """Son grave riche en harmoniques, hauteur glissante, modulé en amplitude."""
    out = []
    phase = 0.0
    for i in range(n):
        t = i / RATE
        freq = f_start + (f_end - f_start) * i / max(1, n - 1)
        phase += 2.0 * math.pi * freq / RATE
        tone = (math.sin(phase) + 0.5 * math.sin(2 * phase) + 0.3 * math.sin(3 * phase)
                + 0.15 * math.sin(4 * phase))
        tremolo = 1.0 - tremolo_depth * (0.5 + 0.5 * math.sin(2.0 * math.pi * tremolo_hz * t))
        out.append(tone * tremolo)
    return out


def envelope(n, attack, decay_rate):
    """Attaque linéaire puis décroissance exponentielle, avec un fondu final contre les clics."""
    env = []
    attack_n = max(1, int(attack * RATE))
    fade_n = max(1, int(0.02 * RATE))
    for i in range(n):
        gain = min(1.0, i / attack_n) * math.exp(-decay_rate * i / RATE)
        gain *= min(1.0, (n - 1 - i) / fade_n)
        env.append(gain)
    return env


def mix(*tracks):
    return [sum(values) for values in zip(*tracks)]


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


def snort():
    rng = random.Random(7)
    n = int(0.30 * RATE)
    breath = lowpass_noise(rng, n, 2200.0, 500.0)
    low = growl(n, 110.0, 80.0, 28.0, 0.6)
    env = envelope(n, 0.012, 9.0)
    return [(0.9 * b + 0.35 * g) * e for b, g, e in zip(breath, low, env)]


def death():
    rng = random.Random(11)
    n = int(0.55 * RATE)
    voice = growl(n, 210.0, 70.0, 22.0, 0.5)
    rasp = lowpass_noise(rng, n, 1800.0, 300.0)
    env = envelope(n, 0.01, 4.5)
    return [(0.8 * v + 0.35 * r) * e for v, r, e in zip(voice, rasp, env)]


if __name__ == "__main__":
    write_wav("boar_snort.wav", snort())
    write_wav("boar_die.wav", death())
