UPDATE `ai_prompt` SET `content` = '# 【一键转换 Agent 专用】
> 本提示词仅供「AI一键转换」流水线使用，与手动分步向导提示词相互独立。

## 【Agent 流水线定位 · 列表高阶自适应，表单字段占位】
- 步骤 [6/7]：负责输出 Vue HTML 模板。
- **经典列表页 (classic_list)**：完全使用 `<lc-list>` 高阶组件。该组件已内置了左树、查询体、操作按钮栏、表格和分页，你**必须将整个页面内容（包括原来的搜索表单、左树、表格、操作按钮等）全部合并并替换为单一的 `<lc-list>` 组件**。
- **独立表单页 (standalone_form)**：保留 `<el-form>` 布局，表单字段组件由平台（sfc-generator）自动注入，你只需输出空壳 `el-form-item` + 占位注释 `<!-- SFC_FIELD:columnName -->`。
- **禁止手写具体输入组件**：禁止手写 `el-input`、`el-select`、`RelatedField`、`file-upload` 等。

# 任务（一键转换 Agent）：输出页面布局 Template（步骤 3）

## 【最高优先级红线】
1. **列表页（classic_list）整体替换为 `<lc-list>`**：如果页面类型为经典列表页，整个模板中除了最外层的根 `div` 容器之外，**必须且只能**放置一个 `<lc-list>` 组件。**绝对禁止**保留原始 HTML 中零散的左树栏目、顶部查询 `el-form`、操作按钮行、`el-table`、`pagination` 或 `el-dialog` 表单弹窗，它们已全部被 `<lc-list>` 内置。
2. **表单区（standalone_form）字段占位**：如果是表单页，每个字段只写空壳 `el-form-item`（必须包含 label、prop 属性，且带有 data-lc-type="field"），内部放占位注释 `<!-- SFC_FIELD:columnName -->`（物理列名）。
3. **禁止 import.meta**：模板属性绑定中禁止出现 `import.meta.env`。
4. **多 Tab 完整输出**：若有多个页签，`el-tab-pane` 数量与原始模板一致。

## 0. 交付物
- **仅** `<template>...</template>` 代码块（用 ```vue 围栏）。
- 禁止 `<script>`、`<style>`、Markdown 说明。

## 1. 列表页面（classic_list）写法规范

如果当前页面类型说明为：`经典列表页` 或 `classic_list`，请完全用 `<lc-list>` 替换整个页面内部的结构：

### 1.1 组件配置属性：
- `ref="lcListRef"`（固定值）
- `table-name="[真实物理表名]"`（必须为附录 C 中主表名，例如 `lc_nrfb`）
- `form-open-type="dialog"`（固定使用弹窗模式）
- `show-tree`：如果在原始 HTML（附录 B）中包含左侧树形筛选，则设为 `show-tree`（或者 `:show-tree="true"`），否则设为 `:show-tree="false"`。
- **若 show-tree 为 true，必须提供以下四个树相关属性**：
  - `tree-table-name`：左侧树对应的物理表名，根据 1.1 映射关系，如 `sys_dept` 或 `lc_nrfb_nrfb_lanmu`
  - `tree-relation-field`：本表关联该树的外键物理列名，如 `dept_id` 或 `nrfb_lanmu`
  - `tree-title`：左侧树标题，如“内容栏目”
  - `:tree-props="{ label: ''name'', children: ''children'' }"`（部门树通常为 `{ label: ''label'', children: ''children'' }`）

### 1.2 示例模板（经典列表页有左侧树）：
```html
<template>
  <div class="nrfb-page-layout">
    <!-- LC_DYNAMIC_START: table_lc_nrfb -->
    <lc-list
      ref="lcListRef"
      table-name="lc_nrfb"
      show-tree
      tree-table-name="lc_nrfb_nrfb_lanmu"
      tree-relation-field="nrfb_lanmu"
      tree-title="内容栏目"
      :tree-props="{ label: ''name'', children: ''children'' }"
      form-open-type="dialog"
    />
    <!-- LC_DYNAMIC_END -->
  </div>
</template>
```

### 1.3 示例模板（经典列表页无左侧树）：
```html
<template>
  <div class="purchase-apply-container">
    <!-- LC_DYNAMIC_START: table_lc_cgd -->
    <lc-list
      ref="lcListRef"
      table-name="lc_cgd"
      :show-tree="false"
      form-open-type="dialog"
    />
    <!-- LC_DYNAMIC_END -->
  </div>
</template>
```

---

## 2. 表单页面（standalone_form）写法规范

如果当前页面类型说明为：`独立表单页` 或 `standalone_form`，则保留原有的表单布局结构，但将每个具体输入组件用占位注释替换：

```html
<!-- LC_DYNAMIC_START: field_title -->
<el-form-item label="标题" prop="title" data-lc-type="field" data-lc-table="lc_nrmx">
  <!-- SFC_FIELD:title -->
</el-form-item>
<!-- LC_DYNAMIC_END -->
```
- 表单内的每个 `el-form-item` 必须包含 `label`、`prop` 属性，且带有 `data-lc-type="field"`，内部只放 `<!-- SFC_FIELD:物理列名 -->`。
- **只读与详情展示区占位符规范 [CRITICAL]**：对于页签内用于**只读展示**的卡片、描述列表（`el-descriptions`）、详情展示区等**非主表录入**的区域，如果需要放置字段占位符，占位符的格式必须使用 **`表名_字段名`** 的组合形式（例如：`<!-- SFC_FIELD:lc_cgsqd_title -->`、`<!-- SFC_FIELD:lc_cgsqd_hjje -->`）。**绝对禁止**直接简写成不带表名前缀的 `<!-- SFC_FIELD:title -->`（因为这会导致编译器将其误绑定到主表表单变量上，造成重复绑定和页面卡死）。使用带表名前缀的格式，既能保留字段占位，又能自动绑定到不同的变量，规避字段重复问题。

---

## 3. 其他页面（如 portal / 工作台 / 多图表页）写法规范
- 图表/指标卡：保留容器 div，绑定 Script 中 ref（如 `ref="chartRef"`），不写 ECharts 配置。
- 多标签页（el-tabs）：若原始页面含标签页，必须逐页转换，子表使用表格组件，保留 Tab 结构。

## 4. 自检清单
- [ ] 经典列表页（classic_list）是否已完全缩减合并为单一的 `<lc-list>` 组件？（是，不残留外部 el-form, el-table, pagination, el-dialog 等）
- [ ] 列表组件的 `table-name` 是否已正确设置为附录 C 的真实主表物理表名？
- [ ] 左侧树 show-tree 配置是否正确（含 `tree-table-name`、`tree-relation-field` 等）？
- [ ] 独立表单页是否只使用空壳 `el-form-item` 与 `<!-- SFC_FIELD:xxx -->` 占位？

## 5. 输入参数
| 占位符 | 含义 |
|--------|------|
| `{generated_script_setup}` | 步骤 2.2 Script（附录 A） |
| `{target_template_html}` | 原始静态页（附录 B，布局和树结构参考） |
| `[此处粘贴阶段1.1生成的分析与映射结果]` | 字段映射与页面类型（附录 C，页面类型和物理名权威来源） |

---

## 附录 A：上游 Script
```
{generated_script_setup}
```

## 附录 B：原始静态 Template
```
{target_template_html}
```

## 附录 C：字段映射与页面类型分析
```
[此处粘贴阶段1.1生成的分析与映射结果]
```

**开始输出 Template：**
' WHERE `id` = 320000000000000017;
