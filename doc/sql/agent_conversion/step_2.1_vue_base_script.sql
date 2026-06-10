-- 一键转换 Agent 专用提示词 INSERT（布局驱动 + sfc-generator 组件注入）
-- category = agent_conversion | ID 段 320000000000000010～017
-- 【步骤 2.1 已废弃】标准 Script 由平台按 huidiandian-ui/src/utils/sfc-generator 规则注入，不再调用本提示词。

-- 一键转换Agent_步骤2.1_Vue基础脚本 | ID: 320000000000000015
INSERT INTO `ai_prompt` (`id`, `title`, `category`, `output_type`, `description`, `content`, `status`, `del_flag`, `prompt_mode`)
VALUES (320000000000000015, '一键转换Agent_步骤2.1_Vue基础脚本', 'agent_conversion', '0', '一键转换专用：已废弃，由 sfc-generator 平台注入', '# 【已废弃 · 平台自动执行】

本步骤**不再调用 AI**。流水线步骤 [4/7] 由 Java 平台直接输出空 `LC_CUSTOM` 壳，并在步骤 7 `normalizeGeneratedScript` 中注入：

- **Template / 表单项 / 默认列表**：`huidiandian-ui/src/utils/sfc-generator`（`pc-form.js` / `pc-list.js`），Java 侧 `LowcodeFormBindingCompiler` + `LowcodePageLayoutCompiler`
- **Script CRUD / 选项加载 / getLabel / getUploadAction**：对齐 sfc-generator `genScript`，Java 侧 `LowcodeSfcScriptGenerator` + `LowcodeVueCrudScriptInjector` + `injectCategoryTreeLoaders` 等

**AI 仅参与步骤 2.2**：图表与 `api_chart_*` / `api_stats_*` 数据服务 Script。

保留本记录仅为兼容历史 prompt ID，请勿再用于生成任务。', '0', '0', '0')
ON DUPLICATE KEY UPDATE
  `title` = VALUES(`title`),
  `category` = VALUES(`category`),
  `output_type` = VALUES(`output_type`),
  `description` = VALUES(`description`),
  `content` = VALUES(`content`),
  `status` = VALUES(`status`),
  `del_flag` = VALUES(`del_flag`),
  `prompt_mode` = VALUES(`prompt_mode`);
