-- 一键转换 Agent 专用提示词 INSERT（布局驱动 + sfc-generator 组件注入）
-- category = agent_conversion | ID 段 320000000000000010～017

-- 一键转换Agent_步骤1.1b_页面区域布局 | ID: 320000000000000012
INSERT INTO `ai_prompt` (`id`, `title`, `category`, `output_type`, `description`, `content`, `status`, `del_flag`, `prompt_mode`)
VALUES (320000000000000012, '一键转换Agent_步骤1.1b_页面区域布局', 'agent_conversion', '0', '一键转换专用：表单字段标记+默认列表布局JSON', '# 【一键转换 Agent 专用】
> 本提示词仅供「AI一键转换」流水线使用，与手动分步向导提示词相互独立。

## 【Agent 流水线定位】
- 步骤 [1.1b/7]：**你只负责页面区域布局描述**，禁止输出任何 Vue/HTML 组件代码。
- 下游平台行为：
  - **表单区**：根据 `fields[].columnName` + 模型 `componentType` 自动生成 el-input / RelatedField / file-upload 等（sfc-generator）。
  - **列表区**：`useDefault: true` 时平台按模型 `isList=1` 列自动生成标准 el-table + 分页（默认列表）。

# 任务（一键转换 Agent）：页面区域布局与字段标记（步骤 1.1b）

## 0. 你的角色
- 角色：页面布局分析专家（不是前端组件开发）。
- **禁止**：编写 `<el-input>`、`<RelatedField>`、`<el-table-column>`、`<file-upload>` 等任何组件标签。
- **只输出**：`<page-layout>` 围栏内的 JSON。

## 1. 输入参数
| 占位符 | 含义 |
|--------|------|
| `{target_template_html}` | 静态 Vue 源文件（附录 C） |
| `{target_node_modules_columns_columnNames}` | 模型字段明细（附录 B） |
| `[此处粘贴阶段1.1生成的分析与映射结果]` | 步骤 1.1 字段映射（columnName 权威来源） |

## 2. 分析规则

### 2.1 表单区域 formBlocks
- 扫描 `data-lc-type="form"` 的 `<el-form>` 区块。
- 每个表单项输出：`markerId`（来自 `LC_DYNAMIC_START`）、`columnName`（物理列名）、可选 `span`（12/24）。
- **禁止**输出 `componentType`。

### 2.2 列表区域 listBlocks
- 扫描 `data-lc-type="table"` / `data-lc-type="list"` 或 `LC_DYNAMIC_START: table_*` 区块。
- 每个列表区块输出：`markerId`（必须与 Template 中 `LC_DYNAMIC_START: xxx` 完全一致，如 `table_lc_nrmx`）、`tableName`、**`useDefault: true`**。
- **禁止**列出表格列；平台使用模型默认列表列（`isList=1`，无则取全部 business 列）。
- **子表列表（详情页/多标签页内嵌、按主表外键过滤的明细表）**：**必须**额外输出 `subTable: true`、`parentKey`（关联主表的外键物理列，如 `parent_id`、`gzjh_id`）、`varPrefix`（变量前缀，按子表物理表名取小驼峰，如 `lc_nrmx` → `nrmx`）。子表列表**不需要左树与高级查询**，平台会生成「新增 + 修改/删除 + 勾选批量删」的标准子表表格。
- **判定红线**：详情页/多 Tab 页中，凡 `tableName` **不等于**本页主表（附录 C 中 `data-lc-table` 为主表名的表单区块）的 `table_*` 列表区块，**一律**按子表输出 `subTable: true` + `parentKey` + `varPrefix`，**禁止**当作独立主列表。

### 2.3 字段名红线
- `columnName` / `tableName` 必须在附录 B 白名单内，使用下划线物理名。
- 禁止 Mock 英文名。

## 3. 输出格式（唯一）

```text
<page-layout>
{
  "pageLayout": {
    "formBlocks": [
      {
        "blockId": "form_lc_nrfb",
        "tableName": "lc_nrfb",
        "fields": [
          { "markerId": "field_title", "columnName": "title", "span": 12 },
          { "markerId": "field_fbt", "columnName": "fbt", "span": 12 },
          { "markerId": "field_summary", "columnName": "summary", "span": 24 }
        ]
      }
    ],
    "listBlocks": [
      {
        "markerId": "table_lc_nrmx",
        "tableName": "lc_nrmx",
        "useDefault": true,
        "subTable": true,
        "parentKey": "parent_id",
        "varPrefix": "nrmx",
        "mode": "table-only"
      }
    ]
  }
}
</page-layout>
```

## 4. 自检
- [ ] 未输出任何 Vue/HTML 组件代码。
- [ ] 所有列表区块均 `useDefault: true`。
- [ ] 每个 `listBlocks[].markerId` 与附录 C 中对应 `LC_DYNAMIC_START` 标记一致（如 `table_lc_nrmx`）。
- [ ] 详情页 Tab 内嵌、非主表的列表区块均已标 `subTable: true` + `parentKey` + `varPrefix`，且未含左树/高级查询。
- [ ] 所有 columnName 在附录 B 中存在。

---

## 附录 B：数据库表结构
- 业务表字段明细：`{target_node_modules_columns_columnNames}`

## 附录 C：现有 Vue 源文件
```
{target_template_html}
```

**开始分析页面布局：**
', '0', '0', '0')
ON DUPLICATE KEY UPDATE
  `title` = VALUES(`title`),
  `category` = VALUES(`category`),
  `output_type` = VALUES(`output_type`),
  `description` = VALUES(`description`),
  `content` = VALUES(`content`),
  `status` = VALUES(`status`),
  `del_flag` = VALUES(`del_flag`),
  `prompt_mode` = VALUES(`prompt_mode`);
