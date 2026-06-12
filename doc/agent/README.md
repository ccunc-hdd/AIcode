# 一键转换 Agent 专用提示词（布局驱动方案）

**原则**：AI 只生成区域布局；表单标字段、列表用默认列表；组件由 sfc-generator 注入。

| 步骤 | ID | 文件 | AI 职责 |
|------|-----|------|---------|
| 0d | 010 | prompt_agent_0d_api_dynamic.text | API 优先生成（含布局标记） |
| 1.1 | 011 | prompt_agent_1_1_analysis.text | 字段映射分析 |
| 1.1b | 012 | prompt_agent_1_1b_page_layout.text | **只输出 page-layout JSON** |
| 1.2 | 013 | prompt_agent_1_2_sql.text | SQL 设计 |
| 1.3 | 014 | prompt_agent_1_3_json.text | 数据服务 JSON |
| 2.1 | 015 | prompt_agent_2_1_script_base.text | **已废弃**（平台 sfc-generator 注入） |
| 2.2 | 016 | prompt_agent_2_2_script_advanced.text | **仅 CUSTOM 块**：图表/统计 Script |
| 3 | 017 | prompt_agent_3_vue_layout.text | **只写布局 Template，不写组件** |

执行：`mysql ... < doc/sql/insert_prompts_agent_conversion.sql`

增量更新步骤 2.2：`mysql ... < doc/sql/agent_conversion/update_prompt_320000000000000016.sql`
（改 `doc/agent/prompt_agent_2_2_script_advanced.text` 后可运行 `doc/sql/agent_conversion/_gen_update_016.py` 重新生成 SQL）
