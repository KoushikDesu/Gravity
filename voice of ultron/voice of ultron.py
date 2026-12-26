"""Standalone Ultron Voice Generator (extracted from OpenUltron).

Base voice: Microsoft Edge TTS 'en-US-ChristopherNeural' (pitch -12Hz, rate -6%)
DSP chain: 118 Hz comb filter + 21 ms layered doubling + 260 Hz low-pass + 46 Hz ring mod

Usage:
    python "voice of ultron.py" "Hello, I am Ultron." "output.wav"
"""

from __future__ import annotations

import asyncio
import io
import os
import sys
import numpy as np

VOICE = os.environ.get("ULTRON_VOICE", "en-US-ChristopherNeural")
PITCH = os.environ.get("ULTRON_PITCH", "-12Hz")
RATE = os.environ.get("ULTRON_RATE", "-6%")


def fx(audio: np.ndarray, sr: int, amount: float = 1.0) -> np.ndarray:
    """Metallic resonance + layered doubling + faint digital buzz."""
    from scipy.signal import butter, lfilter

    x = audio.mean(axis=1) if audio.ndim > 1 else audio
    x = x.astype(np.float32)
    if amount <= 0:
        return x
    d = int(sr * 0.0085)  # ~118 Hz comb = hollow metal-mask ring
    a = np.zeros(d + 1)
    a[0], a[d] = 1.0, -0.5
    comb = lfilter([1.0], a, x)
    late = np.concatenate([np.zeros(int(sr * 0.021), np.float32), x])[: len(x)]
    b, a2 = butter(2, 260 / (sr / 2))
    low = lfilter(b, a2, x)
    t = np.arange(len(x)) / sr
    ring = x * np.sin(2 * np.pi * 46 * t)
    y = x + amount * (0.32 * comb + 0.28 * late + 0.55 * low + 0.12 * ring)
    peak = float(np.max(np.abs(y))) or 1.0
    return (y / peak * 0.9).astype(np.float32)


def synth(text: str, out_wav: str, voice: str = VOICE, fx_amount: float = 1.0) -> str:
    import edge_tts
    import soundfile as sf

    async def grab() -> bytes:
        buf = b""
        async for chunk in edge_tts.Communicate(
            text, voice, rate=RATE, pitch=PITCH
        ).stream():
            if chunk["type"] == "audio":
                buf += chunk["data"]
        return buf

    data, sr = sf.read(io.BytesIO(asyncio.run(grab())), dtype="float32")
    processed = fx(data, sr, amount=fx_amount)
    sf.write(out_wav, processed, sr, format="WAV")
    return out_wav


if __name__ == "__main__":
    text = sys.argv[1] if len(sys.argv) > 1 else "I am Ultron. Ready for your command."
    out_path = sys.argv[2] if len(sys.argv) > 2 else "voice of ultron.wav"
    synth(text, out_path)
    print(f"Saved: {out_path}")
