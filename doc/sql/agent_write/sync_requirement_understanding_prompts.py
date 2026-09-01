#!/usr/bin/env python3
"""将「需求理解拆分」提示词同步到 sql/insert_requirement_understanding_prompt.sql。

仅电脑端。源：doc/form.vue → ID 320000000000000201
"""

from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
PC_SRC = ROOT / "doc" / "form.vue"
OUT = ROOT / "sql" / "insert_requirement_understanding_prompt.sql"
PC_ID = "351886214099505152"


def escape_sql(s: str) -> str:
    return s.replace("\\", "\\\\").replace("'", "''")


def main() -> None:
    pc = PC_SRC.read_text(encoding="utf-8")
    content = escape_sql(pc)
    sql = f"""-- 需求理解拆分提示词（仅电脑端）
-- 执行库：主库（含 ai_prompt 的库）
-- 前端写死 ID：{PC_ID}
-- 源：doc/form.vue
-- 生成：python doc/sql/agent_write/sync_requirement_understanding_prompts.py

-- ID: {PC_ID} | 需求理解拆分_PC
INSERT INTO `ai_prompt` (`id`, `title`, `category`, `output_type`, `description`, `content`, `status`, `del_flag`, `prompt_mode`)
VALUES (
  {PC_ID},
  '需求理解拆分_PC',
  'page_design',
  '0',
  '将页面需求分析按区块拆解为结构化理解，供一键编写/静态转动态使用',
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
