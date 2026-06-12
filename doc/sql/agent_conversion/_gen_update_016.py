# -*- coding: utf-8 -*-
import pathlib

ROOT = pathlib.Path(__file__).resolve().parents[2]
text = (ROOT / "agent" / "prompt_agent_2_2_script_advanced.text").read_text(encoding="utf-8")
escaped = text.replace("'", "''")
sql = (
    "-- ID: 320000000000000016 | Title: 一键转换Agent_步骤2.2_高级脚本补全\n"
    "-- 优化：CUSTOM 块禁止 import / watch(recordId)，与平台注入边界对齐\n"
    f"UPDATE `ai_prompt` SET `content` = '{escaped}', "
    "`description` = '一键转换专用：仅图表与统计数据服务 Script（CUSTOM 块边界强化）', "
    "`title` = '一键转换Agent_步骤2.2_高级脚本补全' WHERE `id` = 320000000000000016;\n"
)
out = pathlib.Path(__file__).parent / "update_prompt_320000000000000016.sql"
out.write_text(sql, encoding="utf-8")
print("written", out)

insert = (
    "-- 一键转换 Agent 专用提示词 INSERT（布局驱动 + sfc-generator 组件注入）\n"
    "-- category = agent_conversion | ID 段 320000000000000010～017\n\n"
    "-- 一键转换Agent_步骤2.2_高级脚本补全 | ID: 320000000000000016\n"
    "INSERT INTO `ai_prompt` (`id`, `title`, `category`, `output_type`, `description`, `content`, `status`, `del_flag`, `prompt_mode`)\n"
    f"VALUES (320000000000000016, '一键转换Agent_步骤2.2_高级脚本补全', 'agent_conversion', '0', "
    "'一键转换专用：仅图表与统计数据服务 Script（CUSTOM 块边界强化）', "
    f"'{escaped}', '0', '0', '0')\n"
    "ON DUPLICATE KEY UPDATE\n"
    "  `title` = VALUES(`title`),\n"
    "  `category` = VALUES(`category`),\n"
    "  `output_type` = VALUES(`output_type`),\n"
    "  `description` = VALUES(`description`),\n"
    "  `content` = VALUES(`content`),\n"
    "  `status` = VALUES(`status`),\n"
    "  `del_flag` = VALUES(`del_flag`),\n"
    "  `prompt_mode` = VALUES(`prompt_mode`);\n"
)
insert_path = pathlib.Path(__file__).parent / "step_2.2_advanced_script.sql"
insert_path.write_text(insert, encoding="utf-8")
print("written", insert_path)
