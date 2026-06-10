#!/usr/bin/env python3
"""Generate update_prompts_layout_strategy.sql from step_*.sql INSERT files."""
import re
from pathlib import Path

STEP_DIR = Path(__file__).parent
OUT_FILE = STEP_DIR / "update_prompts_layout_strategy.sql"
STEP_FILES = sorted(STEP_DIR.glob("step_*.sql"))


def read_sql_string(text: str, start: int):
    if start >= len(text) or text[start] != "'":
        return None, start
    pos = start + 1
    chars = []
    while pos < len(text):
        if text[pos] == "'" and pos + 1 < len(text) and text[pos + 1] == "'":
            chars.append("''")
            pos += 2
            continue
        if text[pos] == "'":
            return "".join(chars), pos + 1
        chars.append(text[pos])
        pos += 1
    return None, start


def extract_insert_block(text: str):
    m = re.search(r"VALUES\s*\(\s*(\d+)\s*,", text, re.IGNORECASE)
    if not m:
        return None, None
    prompt_id = m.group(1)
    pos = m.end()
    # skip title, category, output_type, description (4 strings)
    for _ in range(4):
        while pos < len(text) and text[pos] in " \t\n\r,":
            pos += 1
        val, pos = read_sql_string(text, pos)
        if val is None:
            return prompt_id, None
    while pos < len(text) and text[pos] in " \t\n\r,":
        pos += 1
    content, _ = read_sql_string(text, pos)
    return prompt_id, content


def main():
    lines = [
        "-- Agent conversion prompts UPDATE statements (layout-driven strategy)",
        "-- Auto-generated from agent_conversion/step_*.sql, updates content only",
        "",
    ]
    ok = 0
    for step_file in STEP_FILES:
        text = step_file.read_text(encoding="utf-8")
        prompt_id, content = extract_insert_block(text)
        if not prompt_id or content is None:
            print(f"SKIP {step_file.name}: parse failed")
            continue
        ok += 1
        slug = step_file.stem
        lines.append(f"-- {slug} | ID: {prompt_id}")
        escaped = content.replace("\\", "\\\\").replace("'", "''")
        lines.append(f"UPDATE ai_prompt SET content = '{escaped}' WHERE id = {prompt_id};")
        lines.append("")
    OUT_FILE.write_text("\n".join(lines), encoding="utf-8")
    print(f"Wrote {OUT_FILE} ({ok}/{len(STEP_FILES)} files)")


if __name__ == "__main__":
    main()
