#!/usr/bin/env python3
"""将「AI页面功能开发使用帮助」同步到 sql/insert_agent_write_usage_help.sql。

源：doc/agent_write_usage_help.md → ID 351886214099505153
"""

from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
SRC = ROOT / "doc" / "agent_write_usage_help.md"
OUT = ROOT / "sql" / "insert_agent_write_usage_help.sql"
HELP_ID = "351886214099505153"


def escape_sql(s: str) -> str:
    return s.replace("\\", "\\\\").replace("'", "''")


def main() -> None:
    content = escape_sql(SRC.read_text(encoding="utf-8"))
    sql = f"""-- AI页面功能开发使用帮助（前端弹窗展示，非 AI 提示词）
-- 执行库：主库（含 ai_prompt 的库）
-- 前端写死 ID：{HELP_ID}
-- 源：doc/agent_write_usage_help.md
-- 生成：python doc/sql/agent_write/sync_agent_write_usage_help.py

-- ID: {HELP_ID} | AI页面功能开发_使用帮助
INSERT INTO `ai_prompt` (`id`, `title`, `category`, `output_type`, `description`, `content`, `status`, `del_flag`, `prompt_mode`)
VALUES (
  {HELP_ID},
  'AI页面功能开发_使用帮助',
  'page_design',
  '0',
  '页面模板设计工作台 CLI Agent 任务面板「使用帮助」弹窗内容',
  '{content}',
  '0',
  '0',
  '0'
)
ON DUPLICATE KEY UPDATE
  `title` = VALUES(`title`),
  `category` = VALUES(`category`),
  `description` = VALUES(`description`),
  `content` = VALUES(`content`),
  `status` = '0',
  `del_flag` = '0';
"""
    OUT.write_text(sql, encoding="utf-8")
    print(f"Wrote {OUT}")


if __name__ == "__main__":
    main()
