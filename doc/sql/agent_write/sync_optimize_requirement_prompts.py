#!/usr/bin/env python3
"""将「优化需求方案」提示词同步到 ai_prompt（148=PC，125=移动端）。"""

from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
WRITE_DIR = ROOT / "doc" / "agent" / "write"
OUT = ROOT / "sql" / "update_optimize_requirement_prompt.sql"

PROMPTS = {
    # PC：与 doc/form.vue 保持同文，form.vue 便于人工编辑
    "148": ("优化需求方案_PC", ROOT / "doc" / "form.vue"),
    "125": ("优化需求方案_移动端", WRITE_DIR / "prompt_optimize_requirement_mobile.text"),
}


def escape_sql(s: str) -> str:
    return s.replace("\\", "\\\\").replace("'", "''")


def main() -> None:
    lines = [
        "-- 优化需求方案提示词同步（对接一键编写 W1 分区/slot/label）",
        "-- 源：doc/form.vue（PC=148）、doc/agent/write/prompt_optimize_requirement_mobile.text（移动=125）",
        "-- 生成：python doc/sql/agent_write/sync_optimize_requirement_prompts.py",
        "",
    ]
    for pid, (title, path) in PROMPTS.items():
        content = Path(path).read_text(encoding="utf-8")
        # 同步一份可追溯的 PC 副本
        if pid == "148":
            (WRITE_DIR / "prompt_optimize_requirement_pc.text").write_text(content, encoding="utf-8")
        lines.append(f"-- ID: {pid} | {title}")
        lines.append("UPDATE `ai_prompt` SET")
        lines.append(f"  `content` = '{escape_sql(content)}',")
        lines.append(f"  `title` = '{title}',")
        lines.append("  `update_time` = NOW()")
        lines.append(f"WHERE `id` = {pid};")
        lines.append("")
    OUT.write_text("\n".join(lines), encoding="utf-8")
    print(f"Wrote {OUT}")


if __name__ == "__main__":
    main()
