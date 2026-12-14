"""Export ready-to-paste TTSMaker text scripts from tools/voices.tsv.

Produces both single-file scripts (for voices with >= 2000 char limit) and
chunked part files (for voices with ~500 char limit) under tools/ttsmaker/.
"""
from __future__ import annotations

import csv
from pathlib import Path

BASE = Path(__file__).resolve().parent
OUT = BASE / "ttsmaker"
DROP_DIR = BASE.parent / ".work" / "ttsmaker"

# Conservative per-part character limits for split scripts (including newlines).
SPLIT_LIMITS = {
    "zh": 450,
    "en": 480,
    "ja": 480,
}


def load_rows() -> list[dict[str, str]]:
    with (BASE / "voices.tsv").open(encoding="utf-8", newline="") as f:
        rows = list(csv.DictReader(f, delimiter="\t"))
    if len(rows) != 92:
        raise RuntimeError(f"Expected 92 rows in voices.tsv, got {len(rows)}")
    return rows


def chunk_lines(lines: list[str], max_chars: int) -> list[list[str]]:
    chunks: list[list[str]] = []
    current: list[str] = []
    size = 0
    for line in lines:
        add = len(line) + (1 if current else 0)
        if current and size + add > max_chars:
            chunks.append(current)
            current = [line]
            size = len(line)
        else:
            current.append(line)
            size += add
    if current:
        chunks.append(current)
    return chunks


def main() -> None:
    rows = load_rows()
    OUT.mkdir(parents=True, exist_ok=True)
    DROP_DIR.mkdir(parents=True, exist_ok=True)

    summary_lines = [
        "TTSMaker 少女音配音导出说明（共 92 条 × 3 语种 = 276 条）",
        "==========================================================",
        "",
        "操作步骤：",
        "1. 打开 https://ttsmaker.cn/ 并登录。",
        "2. 分别选择 中文 / 英语 / 日语，挑选你喜欢的【少女音】配音员。",
        "3. 点击「高级设置」：",
        "   - 段落停顿时间（Paragraph Pause）：设为 1000ms（1 秒，推荐 1000ms~1500ms）",
        "   - 音频格式：推荐 WAV（无损，切分最干净），MP3 也可以",
        "   - 语速：建议 1.0 ~ 1.08（略微利落更有战地索敌感）",
        "4. 粘贴对应的文本文件进行转换并下载：",
        "   - 如果所选配音员单次字数上限足够，直接粘贴整份文件（zh.txt / en.txt / ja.txt）；",
        "   - 如果配音员单次上限较小（如 500 字），按顺序转换分卷文件（例如 zh_part1.txt、zh_part2.txt）。",
        f"5. 将下载好的音频放入目录：{DROP_DIR}",
        "   命名方式（支持 .wav / .mp3 / .ogg / .m4a）：",
        "   - 整份转换：zh.wav（或 zh.mp3）、en.wav、ja.wav",
        "   - 分卷转换：zh_part1.wav、zh_part2.wav ...（英文/日文同理）",
        "6. 放好后告诉我，或手动运行：py tools/split-ttsmaker.py",
        "",
        "各语种字数统计：",
    ]

    for lang in ("zh", "en", "ja"):
        lines = [row[lang].strip() for row in rows]
        full_text = "\n".join(lines) + "\n"
        full_path = OUT / f"{lang}.txt"
        full_path.write_text(full_text, encoding="utf-8")

        parts = chunk_lines(lines, SPLIT_LIMITS[lang])
        for old in OUT.glob(f"{lang}_part*.txt"):
            old.unlink()
        for idx, part in enumerate(parts, 1):
            part_path = OUT / f"{lang}_part{idx}.txt"
            part_path.write_text("\n".join(part) + "\n", encoding="utf-8")

        summary_lines.append(
            f"- {lang}: 整份 {lang}.txt 共 {len(full_text.strip())} 字符（92 行）；"
            f"另生成 {len(parts)} 份短分卷（{lang}_part1..{len(parts)}.txt，每卷 <= {SPLIT_LIMITS[lang]} 字）"
        )

    (OUT / "README.txt").write_text("\n".join(summary_lines) + "\n", encoding="utf-8")
    print("\n".join(summary_lines))


if __name__ == "__main__":
    main()
