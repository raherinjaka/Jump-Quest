#!/usr/bin/env python3
"""Convertit le pack de sons de boutons (art/buttons_and_clicks, FLAC) en WAV pour le jeu.

Usage (optionnel, les WAV générés sont déjà dans le dépôt) :
    python3 tools/build_button_sounds.py     # depuis la racine du dépôt ; demande ffmpeg (lecture du FLAC)

Sorties dans src/main/resources/audio/sfx/ (WAV PCM 16 bits, mono, 44 100 Hz, comme les autres) :
    clic de souris  : click, click_play, click_back, click_options, click_restart, name_error
    frappe clavier  : key_1 à key_5 (champ du nom à l'accueil), COURTS et coupés en fondu pour que
                      plusieurs touches rapides ne s'empilent pas

Chaque son est : décodé -> mono 44,1 kHz -> débarrassé du silence de début -> coupé à une durée
maximale avec un fondu de sortie -> normalisé à la même crête (PEAK). Le niveau « discret » du clavier
n'est PAS dans les fichiers : c'est le gain de SoundEffect (KEYBOARD dans SoundEffect.java).
Pour changer de son : modifier la table SOUNDS (fichier source du pack), relancer le script.
"""
import array
import subprocess
import wave
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "art/buttons_and_clicks"
OUT = ROOT / "src/main/resources/audio/sfx"
RATE = 44100
PEAK = 0.5            # crête visée : -6 dB de la pleine échelle (comme les autres sons du jeu)
LEAD_IN = 0.003       # on garde 3 ms avant le premier son audible
THRESHOLD = 0.02      # en dessous (environ -34 dB), c'est du silence de début

# nom de sortie : (fichier du pack, durée max en secondes, durée du fondu final en secondes)
CLICK_MAX, CLICK_FADE = 0.30, 0.05
KEY_MAX, KEY_FADE = 0.17, 0.06
SOUNDS = {
    "click":         ("Clic03.mp3.flac", CLICK_MAX, CLICK_FADE),   # défaut : bascules, FR / EN
    "click_play":    ("Clic04.mp3.flac", CLICK_MAX, CLICK_FADE),   # Jouer, Reprendre
    "click_back":    ("Clic07.mp3.flac", CLICK_MAX, CLICK_FADE),   # Retour, Menu, Quitter
    "click_options": ("Clic08.mp3.flac", CLICK_MAX, CLICK_FADE),   # Options
    "click_restart": ("Clic06.mp3.flac", CLICK_MAX, CLICK_FADE),   # Recommencer, Rejouer
    "name_error":    ("Clic05.mp3.flac", CLICK_MAX, CLICK_FADE),   # nom refusé
    "key_1":         ("button01.mp3.flac", KEY_MAX, KEY_FADE),
    "key_2":         ("button02.mp3.flac", KEY_MAX, KEY_FADE),
    "key_3":         ("button04.mp3.flac", KEY_MAX, KEY_FADE),
    "key_4":         ("button05.mp3.flac", KEY_MAX, KEY_FADE),
    "key_5":         ("button06.mp3.flac", KEY_MAX, KEY_FADE),
}


def decode(path):
    """Décode un fichier (FLAC, MP3...) en échantillons entiers mono 44,1 kHz via ffmpeg."""
    raw = subprocess.run(
        ["ffmpeg", "-v", "error", "-i", str(path), "-ac", "1", "-ar", str(RATE), "-f", "s16le", "-"],
        capture_output=True, check=True).stdout
    samples = array.array("h")
    samples.frombytes(raw)
    return [s / 32768.0 for s in samples]


def process(samples, max_len, fade_len):
    start = next((i for i, s in enumerate(samples) if abs(s) >= THRESHOLD), 0)
    start = max(0, start - int(LEAD_IN * RATE))
    samples = samples[start:start + int(max_len * RATE)]
    fade_n = min(len(samples), int(fade_len * RATE))
    for i in range(fade_n):  # fondu de sortie linéaire contre le « clic » d'une coupure franche
        samples[len(samples) - fade_n + i] *= 1.0 - (i + 1) / fade_n
    peak = max(abs(s) for s in samples)
    if peak <= 0:
        raise ValueError("son vide")
    return [s * PEAK / peak for s in samples]


def write_wav(path, samples):
    data = array.array("h", [max(-32768, min(32767, round(s * 32767))) for s in samples])
    with wave.open(str(path), "wb") as wav:
        wav.setnchannels(1)
        wav.setsampwidth(2)
        wav.setframerate(RATE)
        wav.writeframes(data.tobytes())


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for name, (source, max_len, fade_len) in SOUNDS.items():
        samples = process(decode(SRC / source), max_len, fade_len)
        write_wav(OUT / f"{name}.wav", samples)
        print(f"{name:14s} <- {source:18s} {len(samples) / RATE * 1000:5.0f} ms")


if __name__ == "__main__":
    main()
