#!/usr/bin/env python3
"""从 doc/agent/write/*.text 生成 ai_prompt 入库 SQL。"""
from __future__ import annotations

import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
WRITE_DIR = Path(__file__).resolve().parents[3] / "doc" / "agent" / "write"
OUT_SQL = Path(__file__).resolve().parent / "insert_prompts_agent_write.sql"

PROMPTS = [
    ("320000000000000020", "一键编写_W1_页面编排", "agent_write", "prompt_write_w1_plan.text"),
    ("320000000000000021", "一键编写_W2_统计图表SQL", "agent_write", "prompt_write_w2_sql.text"),
    ("320000000000000022", "一键编写_W3_Vue组件原生", "agent_write", "prompt_write_w3_vue.text"),
]


def sql_escape(s: str) -> str:
    return s.replace("\\", "\\\\").replace("'", "''")


def main() -> None:
    lines = [
        "-- 一键编写 Agent 提示词（category=agent_write）",
        "-- 生成命令: python3 doc/sql/agent_write/gen_insert_sql.py",
        "",
    ]
    for pid, title, category, filename in PROMPTS:
        content = (WRITE_DIR / filename).read_text(encoding="utf-8").strip()
        wrapped = f"```text\n{content}\n```"
        esc = sql_escape(wrapped)
        lines.append(f"-- ID: {pid} | {title}")
        lines.append(
            "INSERT INTO `ai_prompt` (`id`, `title`, `category`, `output_type`, `description`, `content`, `status`, `del_flag`, `prompt_mode`)"
        )
        lines.append(
            f"VALUES ({pid}, '{sql_escape(title)}', '{category}', '0', "
            f"'一键编写流水线专用', '{esc}', '0', '0', '0')"
        )
        lines.append("ON DUPLICATE KEY UPDATE")
        lines.append(f"  `title` = '{sql_escape(title)}',")
        lines.append(f"  `category` = '{category}',")
        lines.append(f"  `description` = '一键编写流水线专用',")
        lines.append(f"  `content` = '{esc}';")
        lines.append("")

    OUT_SQL.write_text("\n".join(lines), encoding="utf-8")
    print(f"Wrote {OUT_SQL} ({len(PROMPTS)} prompts)")


if __name__ == "__main__":
    main()
