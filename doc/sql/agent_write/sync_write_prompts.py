#!/usr/bin/env python3
"""从 doc/agent/write/*.text 生成 ai_prompt 表 UPDATE SQL。"""

from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
WRITE_DIR = ROOT / "doc" / "agent" / "write"
OUT = ROOT / "sql" / "update_write_prompt_requirement_driven_layout.sql"

PROMPTS = {
    "320000000000000020": ("一键编写_W1_页面编排", "prompt_write_w1_plan.text"),
    "320000000000000021": ("一键编写_W2_统计图表SQL", "prompt_write_w2_sql.text"),
    "320000000000000022": ("一键编写_W3_Vue组件原生", "prompt_write_w3_vue.text"),
}


def escape_sql(s: str) -> str:
    return s.replace("\\", "\\\\").replace("'", "''")


def main() -> None:
    lines = [
        "-- 一键编写 W1/W2/W3 提示词同步（按页需求驱动布局与样式）",
        "-- 源文件：doc/agent/write/prompt_write_w*.text",
        "-- 生成：python doc/sql/agent_write/sync_write_prompts.py",
        "",
    ]
    for pid, (title, filename) in PROMPTS.items():
        content = (WRITE_DIR / filename).read_text(encoding="utf-8")
        lines.append(f"-- ID: {pid} | {title}")
        lines.append("UPDATE `ai_prompt` SET")
        lines.append(f"  `content` = '{escape_sql(content)}',")
        lines.append("  `update_time` = NOW()")
        lines.append(f"WHERE `id` = {pid} AND `category` = 'agent_write';")
        lines.append("")
    OUT.write_text("\n".join(lines), encoding="utf-8")
    print(f"Wrote {OUT} ({len(lines)} lines)")


if __name__ == "__main__":
    main()
