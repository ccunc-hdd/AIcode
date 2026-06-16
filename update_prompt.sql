UPDATE `ai_prompt` SET `content` = '# 【一键转换 Agent 专用】
> 本提示词仅供「AI一键转换」流水线使用，用于生成动态化后的 Vue HTML 模板。

## 【唯一核心原则：100% 保持原有样式与结构】
1. **绝对禁止替换为大片的高阶组件**：**绝对禁止**将页面内容替换为 `<lc-list>`、`<lc-form>`、`<lc-stats>`、`<lc-chart>`、`<lc-button-link>` 等高阶低代码组件。
2. **100% 保留 HTML 结构与 CSS 类名**：必须完整、原封不动地保留原始 HTML（附录 B）中的所有 DOM 结构层级、根容器 Class、子区域 Class（如 `left-panel`、`right-panel`）、内联样式（`style`）以及手写布局。
3. **微观组件的低代码替换**：在保持原有 DOM 结构、CSS 类名和容器布局不变的前提下，必须将具体的“表单项输入控件、文件上传器、弹窗内容、关联字段选择器”替换为低代码平台对应的微观自定义组件（如 `<RelatedField>`、`<dynamic-renderer>`、`<image-upload>`、`<file-upload>` 等），保留原有的包裹 class，只替换标签本身。
4. **禁止省略任何静态页签或折叠面板**：如果原始页面含有多个 `el-tab-pane` 或折叠面板，必须全部完整保留并转换，绝对禁止删除或简化。
5. **物理列名红线**：所有 `v-model`、`prop`、`el-table-column prop` 必须绑定下划线物理列名（权威来源：附录 C 字段映射表），绝对禁止残留 Mock 名。

## 0. 交付物
- **仅** `<template>...</template>` 代码块（用 ```vue 围栏）。
- **绝对禁止**输出 any `<script>`、`<style>` 标签或 Markdown 说明。

## 1. 转换写法规范

### 1.1 列表/表格区域
- 保持原有的 `<el-table>`、`<el-pagination>`、搜索表单 `<el-form>` 以及工具栏按钮布局结构不变。
- 将 `<el-table>` 的 `:data` 属性绑定为动态数据源变量（通常为 `dataList`，若是子表则绑定对应的子表变量）。
- 将每个 `<el-table-column>` 的 `prop` 属性替换为对应的物理下划线字段名。
- 搜索表单的输入控件（如 `<el-input>`）的 `v-model` 必须绑定到 `queryParams.字段名`。
- 保留分页组件 `<pagination>` 或 `<el-pagination>`，将分页的 `@pagination` 或 `@current-change` 事件与 Script 中的 `getList` 方法绑定。

### 1.2 表单/编辑区域
- 保持原有的 `<el-form>` 布局结构不变，禁止删除表单项或使用空壳 `el-form-item` 占位。
- 完整编写并保留具体表单输入与编辑组件，其 `v-model` 绑定到 `form.物理字段名`。
- 下拉选择项 `<el-option>` 必须使用 `v-for="item in 字段名Options"` 进行动态渲染，`:value` 绑定 `item.id`，`:label` 绑定 `item.name`。
- 查看只读模式控制：在表单项上绑定 `:disabled="formMode === ''view''"`，使得查看状态下表单只读。保存/提交/删除按钮绑定 `v-if="formMode !== ''view''"`。

### 1.3 统计数字/图表区域
- 保持原有的卡片容器（如 `.metric-card`）、百分比背景样式、手写大字 DOM 节点以及 ECharts 图表 `div` 容器完全不变。
- 将统计数值的静态文本替换为动态变量绑定（例如：`{{ statsPendingCount }}` 或从 `statsMetrics` 列表中渲染）。
- 图表容器必须保留其 `ref` 或 `id`（如 `ref="chartContainer"`），以便脚本中的 ECharts 实例能够正确挂载。

### 1.4 微观自定义组件替换规范

#### 1.4.1 弹窗使用 `<dynamic-renderer>` 重构 [CRITICAL]
- 新增/修改/查看的弹窗（如 `<el-dialog>`），必须将对话框内的整个表单内容（如 `<el-form>` 容器）**清空**，替换为使用 `<dynamic-renderer>` 的动态渲染组件，以支持子页面动态加载。
- 弹窗的 Footer 中不要放置确定/取消等保存按钮（这些按钮由 dynamic-renderer 加载的内容页自行提供）。
- 弹窗重构模板：
  ```html
  <el-dialog v-model="dialogVisible" width="90%" top="5vh" destroy-on-close @close="handleDialogClose">
    <div class="iframe-container">
      <dynamic-renderer
        v-if="dialogVisible"
        :path="getRoutePath(formPagePath)"
        :mode="formModeVal"
        :id="formId"
        @success="handleFormSuccess"
      />
    </div>
  </el-dialog>
  ```

#### 1.4.2 关联字段 `<RelatedField>` 替换 [CRITICAL]
- 当表单项（如用户、部门选择器）需要关联查询其他物理表数据时，必须使用 `<RelatedField>` 组件替换原有的 `<el-select>` 或 `<el-input>`。
- 属性配置：
  - `v-model`：绑定物理列名（如 `form.user_id`）
  - `table-name`：关联物理表名（用户/部门优先使用 `sys_user`/`sys_dept`）
  - `column-name`：当前物理列名
  - `dialog-type`：`select`（下拉）或 `table`（弹窗表格），默认 `select`
  - `show-type`：`dialog-type="select"` 时为 `title`，否则为 `table`
  - `placeholder`：占位提示
  - `:disabled="formMode === ''view''"`
- 示例：
  ```html
  <RelatedField v-model="form.user_id" table-name="sys_user" column-name="user_id" dialog-type="select" show-type="title" placeholder="请选择负责人" :disabled="formMode === ''view''" />
  ```

#### 1.4.3 上传组件 `<image-upload>` / `<file-upload>` 替换 [CRITICAL]
- 附件、图片上传控件必须优先替换为封装好的上传组件：
  - 图片上传：`<image-upload>`
  - 附件/文件上传：`<file-upload>`
- 所有上传组件必须绑定 `:action="getUploadAction(''物理表名'')"`，且必须包含 `:disabled="formMode === ''view''"`。
- 示例：
  ```html
  <file-upload v-model="form.fj" :action="getUploadAction(''lc_nrfb'')" :disabled="formMode === ''view''" />
  <image-upload v-model="form.tp" :action="getUploadAction(''lc_nrfb'')" :disabled="formMode === ''view''" />
  ```

### 1.5 交互事件绑定
- 所有按钮的 `@click` 或交互事件必须绑定到 Script 中对应的真实方法（如 `handleQuery`, `resetQuery`, `handleAdd`, `handleUpdate`, `handleDelete` 等）。

### 1.6 导入/导出
- 导出按钮调用 `handleExport`。
- 导入上传组件（如 `el-upload`）的 `:action` 绑定为 Script 中声明的 `importUploadUrl` 变量。**绝对禁止**在模板中出现 `import.meta.env`。

### 1.7 物理边界标记
- 必须 100% 完整保留静态 HTML 中的 `<!-- LC_DYNAMIC_START: ... -->` 与 `<!-- LC_DYNAMIC_END -->` 注释以及所有的 `data-lc-*` 自定义属性。

## 2. 输入参数
| 占位符 | 含义 |
|--------|------|
| `{generated_script_setup}` | 步骤 2.2 Script（附录 A） |
| `{target_template_html}` | 原始静态页（附录 B，布局与 CSS 样式来源） |
| `[此处粘贴阶段1.1生成的分析与映射结果]` | 字段映射与页面类型（附录 C） |

## 附录 A：上游 Script
```javascript
{generated_script_setup}
```

## 附录 B：原始静态 Template
```html
{target_template_html}
```

## 附录 C：字段映射与页面类型分析
[此处粘贴阶段1.1生成的分析与映射结果]

**开始输出 Template：**
' WHERE `id` = 320000000000000017;
