"""Split TTSMaker audio exports into 92 mono Vorbis voice clips per language.

Usage:
    py tools/split-ttsmaker.py              # Process all languages present in .work/ttsmaker
    py tools/split-ttsmaker.py zh en        # Process specific languages
    py tools/split-ttsmaker.py --dry-run    # Check split count & durations without overwriting assets

Input files (placed in .work/ttsmaker/):
    Single file per language:  zh.wav / zh.mp3 / zh.ogg / zh.m4a
    Or multi-part files:       zh_part1.wav, zh_part2.wav, ... (sorted numerically)
"""
from __future__ import annotations

import argparse
import array
import concurrent.futures
import csv
import json
import math
import os
import re
import shutil
import subprocess
import sys
import tempfile
import wave
from pathlib import Path

BASE = Path(__file__).resolve().parent
ROOT = BASE.parent
INPUT_DIR = ROOT / ".work" / "ttsmaker"
ASSETS = ROOT / "common" / "src" / "main" / "resources" / "assets" / "spotting"
AUDIO_EXTS = (".wav", ".mp3", ".flac", ".ogg", ".m4a", ".aac")
SAMPLE_RATE = 24000
FRAME_MS = 10
FRAME_SAMPLES = SAMPLE_RATE * FRAME_MS // 1000


def find_ffmpeg() -> str:
    env = os.environ.get("FFMPEG")
    if env and Path(env).exists():
        return env
    found = shutil.which("ffmpeg")
    if found:
        return found
    try:
        import imageio_ffmpeg  # type: ignore
        return imageio_ffmpeg.get_ffmpeg_exe()
    except Exception:
        pass
    raise FileNotFoundError(
        "FFmpeg not found. Install ffmpeg on PATH, set FFMPEG env var, or `py -m pip install imageio-ffmpeg`."
    )


def load_rows() -> list[dict[str, str]]:
    with (BASE / "voices.tsv").open(encoding="utf-8", newline="") as f:
        rows = list(csv.DictReader(f, delimiter="\t"))
    if len(rows) != 92:
        raise RuntimeError(f"Expected 92 rows in voices.tsv, got {len(rows)}")
    return rows


def discover_inputs(lang: str) -> list[Path]:
    if not INPUT_DIR.exists():
        return []
    # Prefer single combined file if present
    for ext in AUDIO_EXTS:
        single = INPUT_DIR / f"{lang}{ext}"
        if single.is_file():
            return [single]

    # Otherwise look for numbered parts: zh_part1.mp3, zh-1.wav, zh_1.mp3, etc.
    pattern = re.compile(rf"^{re.escape(lang)}(?:[_-]?part|[_-])(\d+)$", re.IGNORECASE)
    parts: list[tuple[int, Path]] = []
    for p in INPUT_DIR.iterdir():
        if p.is_file() and p.suffix.lower() in AUDIO_EXTS:
            m = pattern.match(p.stem)
            if m:
                parts.append((int(m.group(1)), p))
    parts.sort(key=lambda pair: pair[0])
    return [p for _, p in parts]


def decode_to_pcm(ffmpeg: str, path: Path) -> array.array:
    proc = subprocess.run(
        [
            ffmpeg, "-nostdin", "-v", "error", "-i", str(path),
            "-ac", "1", "-ar", str(SAMPLE_RATE), "-f", "s16le", "pipe:1",
        ],
        capture_output=True,
        check=True,
    )
    pcm = array.array("h")
    pcm.frombytes(proc.stdout)
    return pcm


def load_combined_pcm(ffmpeg: str, files: list[Path]) -> array.array:
    combined = array.array("h")
    # Insert 1.5s of digital silence between manually split parts so they never merge.
    gap = array.array("h", [0]) * int(SAMPLE_RATE * 1.5)
    for idx, f in enumerate(files):
        if idx > 0:
            combined.extend(gap)
        combined.extend(decode_to_pcm(ffmpeg, f))
    return combined


def frame_rms_db(pcm: array.array) -> list[float]:
    n_frames = len(pcm) // FRAME_SAMPLES
    dbs: list[float] = []
    for i in range(n_frames):
        start = i * FRAME_SAMPLES
        chunk = pcm[start : start + FRAME_SAMPLES]
        mean_sq = sum(v * v for v in chunk) / FRAME_SAMPLES
        rms = math.sqrt(mean_sq) / 32768.0
        dbs.append(20.0 * math.log10(max(rms, 1e-6)))
    return dbs


def find_segments(
    dbs: list[float], target_count: int
) -> tuple[list[tuple[int, int]], float, int]:
    """Locate exactly `target_count` speech segments (in frame indices).

    First tries adaptive threshold + minimum silence duration search to find clean
    paragraph pauses. If exact count isn't hit directly, falls back to merging the
    shortest inter-island gaps until exactly `target_count` segments remain.
    """
    n = len(dbs)
    min_speech_frames = 18  # 0.18s minimum clip length

    def extract(thresh_db: float, min_gap_frames: int) -> list[tuple[int, int]]:
        active = [d > thresh_db for d in dbs]
        # Bridge gaps shorter than min_gap_frames
        segments: list[tuple[int, int]] = []
        i = 0
        while i < n:
            if not active[i]:
                i += 1
                continue
            start = i
            while i < n and active[i]:
                i += 1
            end = i
            if segments and start - segments[-1][1] < min_gap_frames:
                segments[-1] = (segments[-1][0], end)
            else:
                segments.append((start, end))
        return [s for s in segments if (s[1] - s[0]) >= min_speech_frames]

    # Search around typical TTSMaker paragraph pauses (0.45s .. 1.30s) and noise floors.
    for thresh in (-42.0, -38.0, -35.0, -45.0, -32.0):
        for gap in (65, 55, 75, 48, 85, 42, 95, 36, 110, 30):
            segs = extract(thresh, gap)
            if len(segs) == target_count:
                return segs, thresh, gap

    # Fallback: extract fine islands, then merge smallest gaps until count == target_count.
    best_segs: list[tuple[int, int]] = []
    best_thresh = -38.0
    for thresh in (-38.0, -42.0, -35.0, -45.0, -30.0):
        segs = extract(thresh, 18)
        if len(segs) >= target_count:
            best_segs = segs
            best_thresh = thresh
            break

    if len(best_segs) < target_count:
        raise RuntimeError(
            f"Only detected {len(best_segs)} speech segments (need {target_count}). "
            f"Please ensure paragraph pause is >= 800ms in TTSMaker and all 92 lines were included."
        )

    segs = list(best_segs)
    while len(segs) > target_count:
        # Merge the pair with the smallest silence gap between them.
        min_idx = min(range(len(segs) - 1), key=lambda k: segs[k + 1][0] - segs[k][1])
        segs[min_idx] = (segs[min_idx][0], segs[min_idx + 1][1])
        del segs[min_idx + 1]

    min_kept_gap = min(segs[k + 1][0] - segs[k][1] for k in range(len(segs) - 1))
    return segs, best_thresh, min_kept_gap


def write_wav(path: Path, samples: array.array) -> None:
    with wave.open(str(path), "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SAMPLE_RATE)
        wf.writeframes(samples.tobytes())


def encode_clip(ffmpeg: str, wav_path: Path, ogg_path: Path) -> None:
    ogg_path.parent.mkdir(parents=True, exist_ok=True)
    # Crisp, natural girl-voice polish (no tremolo / muffled radio cutoff):
    # - Trim silence gently while keeping natural breath/consonant tail
    # - Subtle rumble highpass + gentle dynamics + EBU R128 loudness normalization
    effects = (
        "silenceremove=start_periods=1:start_duration=0.01:start_threshold=-46dB:start_silence=0.03,"
        "areverse,silenceremove=start_periods=1:start_duration=0.01:start_threshold=-46dB:start_silence=0.06,"
        "areverse,highpass=f=80,"
        "acompressor=threshold=0.14:ratio=2.2:attack=5:release=90,"
        "loudnorm=I=-16:TP=-1.5:LRA=7"
    )
    subprocess.run(
        [
            ffmpeg, "-nostdin", "-v", "error", "-y", "-i", str(wav_path),
            "-af", effects, "-ar", str(SAMPLE_RATE), "-ac", "1",
            "-c:a", "libvorbis", "-q:a", "4", str(ogg_path),
        ],
        check=True,
    )


def regenerate_sounds_json(rows: list[dict[str, str]]) -> None:
    events = {}
    for lang in ("zh", "en", "ja"):
        for row in rows:
            key = f"voice/{lang}/{row['id']}"
            events[key] = {"sounds": [{"name": f"spotting:{key}", "attenuation_distance": 48}]}
    (ASSETS / "sounds.json").write_text(json.dumps(events, indent=2) + "\n", encoding="utf-8")


def process_language(ffmpeg: str, lang: str, rows: list[dict[str, str]], dry_run: bool) -> bool:
    files = discover_inputs(lang)
    if not files:
        print(f"[{lang}] No input files found in {INPUT_DIR}, skipping.")
        return False

    print(f"[{lang}] Reading {len(files)} file(s): {', '.join(f.name for f in files)}")
    pcm = load_combined_pcm(ffmpeg, files)
    dbs = frame_rms_db(pcm)
    segs, thresh, gap = find_segments(dbs, len(rows))

    # Pad each detected speech island slightly so initial/final consonants stay intact
    pad_start = 6   # 60ms
    pad_end = 10    # 100ms
    total_samples = len(pcm)

    durations: list[tuple[float, str, str]] = []
    slices: list[tuple[str, array.array]] = []
    for idx, ((f_start, f_end), row) in enumerate(zip(segs, rows)):
        s0 = max(0, (f_start - pad_start) * FRAME_SAMPLES)
        s1 = min(total_samples, (f_end + pad_end) * FRAME_SAMPLES)
        clip = pcm[s0:s1]
        dur = len(clip) / SAMPLE_RATE
        durations.append((dur, row["id"], row[lang]))
        slices.append((row["id"], clip))

    durs_only = [d for d, _, _ in durations]
    print(
        f"[{lang}] Split into {len(segs)} clips (threshold={thresh:.0f}dB, min_gap={gap*FRAME_MS}ms): "
        f"min={min(durs_only):.2f}s, max={max(durs_only):.2f}s, avg={sum(durs_only)/len(durs_only):.2f}s"
    )
    print(f"[{lang}] Shortest 3:")
    for dur, eid, text in sorted(durations)[:3]:
        print(f"    {dur:.2f}s  {eid:20s}  {text}")
    print(f"[{lang}] Longest 3:")
    for dur, eid, text in sorted(durations, reverse=True)[:3]:
        print(f"    {dur:.2f}s  {eid:20s}  {text}")

    # Warn if any clip looks suspiciously short or long
    outliers = [x for x in durations if x[0] < 0.35 or x[0] > 3.9]
    if outliers:
        print(f"[{lang}] WARNING: {len(outliers)} clip(s) outside 0.35s..3.9s:")
        for dur, eid, text in outliers:
            print(f"    ! {dur:.2f}s  {eid:20s}  {text}")

    if dry_run:
        return True

    # Build a quick audition preview (first, creeper, zombie, ender_dragon, monster)
    sample_ids = ("allay", "creeper", "zombie", "ender_dragon", "monster")
    by_id = dict(slices)
    preview_pcm = array.array("h")
    pause = array.array("h", [0]) * int(SAMPLE_RATE * 0.45)
    for sid in sample_ids:
        if sid in by_id:
            if preview_pcm:
                preview_pcm.extend(pause)
            preview_pcm.extend(by_id[sid])
    write_wav(INPUT_DIR / f"preview_{lang}.wav", preview_pcm)

    with tempfile.TemporaryDirectory(prefix=f"spotting-{lang}-") as tmp:
        tmp_dir = Path(tmp)
        tasks: list[tuple[Path, Path]] = []
        for eid, clip in slices:
            wav_path = tmp_dir / f"{eid}.wav"
            write_wav(wav_path, clip)
            ogg_path = ASSETS / "sounds" / "voice" / lang / f"{eid}.ogg"
            tasks.append((wav_path, ogg_path))

        with concurrent.futures.ThreadPoolExecutor(max_workers=6) as pool:
            futs = [pool.submit(encode_clip, ffmpeg, w, o) for w, o in tasks]
            for fut in futs:
                fut.result()

    print(f"[{lang}] Encoded {len(slices)} Ogg/Vorbis clips and saved preview_{lang}.wav.")
    return True


def main() -> None:
    parser = argparse.ArgumentParser(description="Split TTSMaker recordings into Spotting mod voices.")
    parser.add_argument("languages", nargs="*", default=["zh", "en", "ja"], choices=["zh", "en", "ja"])
    parser.add_argument("--dry-run", action="store_true", help="Inspect split timing without writing .ogg files.")
    args = parser.parse_args()

    ffmpeg = find_ffmpeg()
    rows = load_rows()
    processed = 0
    for lang in args.languages:
        if process_language(ffmpeg, lang, rows, args.dry_run):
            processed += 1

    if processed == 0:
        print(f"No input audio found in {INPUT_DIR}. Run `py tools/export-ttsmaker-scripts.py` for instructions.")
        sys.exit(1)

    if not args.dry_run:
        regenerate_sounds_json(rows)
        print("Updated common/src/main/resources/assets/spotting/sounds.json (276 events).")


if __name__ == "__main__":
    main()
