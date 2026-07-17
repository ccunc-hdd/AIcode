-- 一键编写：分区表映射确认 + SQL 字段映射确认（同步 doc/agent/write 提示词增量）
-- W1 id=320000000000000020，W2 id=320000000000000021

-- W1：在自检「所有 tableName」条目后追加分区表映射确认
UPDATE `ai_prompt`
SET `content` = REPLACE(
  `content`,
  '- [ ] **⚠️ CRITICAL - 所有 tableName（包括 mapping_json.tableName、components[].tableName、subTables[].tableName、nativeBlocks[].description 中提到的表名）均已在附录 B 的 `{child_nodes_modules_tableNames}` 清单中逐一核对确认，没有任何捏造或猜测的表名。**',
  CONCAT(
    '- [ ] **⚠️ CRITICAL - 所有 tableName（包括 mapping_json.tableName、components[].tableName、subTables[].tableName、nativeBlocks[].description 中提到的表名）均已在附录 B 的 `{child_nodes_modules_tableNames}` 清单中逐一核对确认，没有任何捏造或猜测的表名。**',
    CHAR(10),
    '- [ ] **⚠️ CRITICAL — 分区表映射确认**：需绑表的分区均已输出 `tableResolved` / `requiredFields` / `candidates` / `warnReason`，且已汇总进 `zoneTableMappings[]`；无匹配表时 `tableResolved=false` 且未用无关表顶替。'
  )
),
`update_time` = NOW()
WHERE `id` = 320000000000000020
  AND `category` = 'agent_write'
  AND `content` NOT LIKE '%分区表映射确认%';

-- W1：mapping_json 示例增加 zoneTableMappings 提示（若库中仍是旧示例，追加说明段）
UPDATE `ai_prompt`
SET `content` = CONCAT(
  `content`,
  CHAR(10), CHAR(10),
  '### 6.2.1 分区表结构映射确认字段（CRITICAL）', CHAR(10),
  '需绑表分区必须输出 tableName/tableResolved/requiredFields/candidates/warnReason，并汇总到 zoneTableMappings[]。', CHAR(10),
  '附录 B 无匹配表时：tableName=""、tableResolved=false，写清 warnReason，禁止用主表或无关表凑数。'
),
`update_time` = NOW()
WHERE `id` = 320000000000000020
  AND `category` = 'agent_write'
  AND `content` NOT LIKE '%6.2.1 分区表结构映射确认字段%';

-- W2：输出格式增加 field_mappings
UPDATE `ai_prompt`
SET `content` = REPLACE(
  `content`,
  '- **绝对禁止输出任何 Markdown 分析、解释及废话，直接输出且仅输出包含 SQL 的 `<sql_block>...</sql_block>` 围栏块！** 必须保证输出的高效与紧凑，避免因为多余的文字导致输出 token 超限而在生成末尾 SQL 时被截断。',
  CONCAT(
    '- **`<sql_block>` 之后必须紧跟 `<field_mappings>` JSON 数组**（供用户确认 SQL 字段映射）：每项含 serviceCode、alias、physicalColumn、expr、mapped、warnReason。',
    CHAR(10),
    '- **绝对禁止输出任何 Markdown 分析、解释及废话**；只输出 `<sql_block>...</sql_block>` 与 `<field_mappings>...</field_mappings>`。'
  )
),
`update_time` = NOW()
WHERE `id` = 320000000000000021
  AND `category` = 'agent_write'
  AND `content` NOT LIKE '%field_mappings%';

-- W2：自检增加字段映射确认
UPDATE `ai_prompt`
SET `content` = REPLACE(
  `content`,
  '- [ ] **CRITICAL — 指标语义**：`api_stats_*`/`api_chart_*` 的聚合维度与别名，与 W1 `layoutNotes` 及附录 C 设计说明中的统计口径一致。',
  CONCAT(
    '- [ ] **CRITICAL — 指标语义**：`api_stats_*`/`api_chart_*` 的聚合维度与别名，与 W1 `layoutNotes` 及附录 C 设计说明中的统计口径一致。',
    CHAR(10),
    '- [ ] **⚠️ CRITICAL — 字段映射确认**：已输出 `<field_mappings>`，覆盖全部 SQL 别名；物理列不在白名单时 `mapped=false` 且写明 `warnReason`（供前端标红提示）。'
  )
),
`update_time` = NOW()
WHERE `id` = 320000000000000021
  AND `category` = 'agent_write'
  AND `content` NOT LIKE '%字段映射确认%';
