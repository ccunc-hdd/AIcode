# 一键编写 Agent 提示词

> 与「编写代码」(129/115) 相互独立。  
> **不依赖已有 Vue 源码**，从页面设计说明直接生成 `lc-*` 组件组合页面。

## 精简步骤（3 步）

| 步骤 | ID | 文件 | 职责 | 可跳过 |
|------|-----|------|------|--------|
| W1 | 020 | `prompt_write_w1_plan.text` | 页面编排：pageType + 组件树 + service-code 规划 | 否 |
| W2 | 021 | `prompt_write_w2_sql.text` | 仅为 `api_stats_*` / `api_chart_*` 编写 SQL | 是（无 stats/chart 时） |
| W3 | 022 | `prompt_write_w3_vue.text` | 生成完整 Vue SFC（布局壳 + lc-* 组件） | 否 |

### 相对旧 7 步转换流水线的删减

| 旧步骤 | 新方案 |
|--------|--------|
| 0 静态页预检/重生 | **删除** |
| 1.1 扫描静态 Vue 字段映射 | **替换为 W1**（仅读 pageDescription） |
| 1.1b page-layout JSON | **删除**（LcForm/LcList 自渲染，无需 SFC_FIELD 占位） |
| 1.2 列表 SQL | **删除**（LcList 内置接口） |
| 1.3 数据服务 JSON | **保留**（仅 stats/chart，接在 W2 后） |
| 2.1/2.2 Script 生成 | **删除**（合并进 W3，lc-* 自包含数据逻辑） |
| 3 Template 替换静态页 | **删除**（W3 直接产出终态 Template） |
| 7 合并校验编译 | **保留**（W3 产出后直接校验编译） |

## 布局模块（Java 动态拼接，不入库）

平台按 W1 的 `pageType` 读取并注入 `{write_layout_module}`：

| pageType | 文件 |
|----------|------|
| `classic_list` | `layout_module_classic_list.text` |
| `standalone_form` | `layout_module_standalone_form.text` |
| `master_detail` | `layout_module_master_detail.text` |
| `portal` | `layout_module_portal.text` |

## 入库

```bash
python3 doc/sql/agent_write/gen_insert_sql.py
mysql ... < doc/sql/agent_write/insert_prompts_agent_write.sql
```

## 组件选用速查

| 场景 | 组件 |
|------|------|
| 列表/子表 | `lc-list` |
| 表单 | `lc-form` |
| 指标卡 | `lc-stats` + `service-code` |
| 图表 | `lc-chart` + `service-code` |
| 纯跳转 | `lc-button-link` |
| 审批历史 | `lc-audit-record` |
