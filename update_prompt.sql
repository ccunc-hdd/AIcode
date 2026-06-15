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
- `form-path`：表单/详情页面链接（默认为空，由平台自动生成默认的 `/dynamic/[table-name]/form`）。**特别注意**：输入参数中如果存在 `{target_node_detail_templates}` 详情页模板提示，你必须从中**分析并选取一个最合适、与当前业务模型最为匹配的详情页路径**填入此属性中，非必要不留空。
- `show-tree`：如果在原始 HTML（附录 B）中包含左侧树形筛选，则设为 `show-tree`（或者 `:show-tree="true"`），否则设为 `:show-tree="false"`。
- **若 show-tree 为 true，必须提供以下四个树相关属性**：
  - `tree-table-name`：左侧树对应的物理表名，根据 1.1 映射关系，如 `sys_dept` 或 `lc_nrfb_nrfb_lanmu`
  - `tree-relation-field`：本表关联该树的外键物理列名，如 `dept_id` 或 `nrfb_lanmu`
  - `tree-title`：左侧树标题，如“内容栏目”
  - `:tree-props="{ label: ''name'', children: ''children'' }"`（部门树通常为 `{ label: ''label'', children: ''children'' }`）
- `:default-query-params="{ [外键列名]: form.id }"`：默认查询参数对象（仅在子表/明细列表组件中需要配置）。在表单/详情页内展示子表时，主表主键通常为 `form.id`，外键列名（如主表为 `lc_nrfb`，外键即为 `nrfb_id`）需要根据数据模型关系映射。配置该属性可以使子表列表仅过滤出关联了当前主表记录的明细数据。
- **展示风格样式判断 view-type [CRITICAL]**：
  - `view-type`：展示风格布局，可选值 `''table''`（标准表格布局，默认值）或 `''card''`（卡片网格布局）。
  - 你必须根据原始 HTML 结构（附录 B）来判断：如果原页面是通过循环生成卡片网格（例如使用 `v-for` 循环渲染带阴影的 `el-card`、卡片式的列表，而不是传统的 `<el-table>` 元素）展示数据，则你**必须**在 `<lc-list>` 上显式指定 `view-type="card"`。如果是常规的表格，则不用配置此属性（默认使用 `''table''` 布局）。
- **按钮控制与高级查询控制 [CRITICAL]**：
  - 如果一个页面上**只有列表功能**（即为典型的纯列表页面，无其他卡片、表单、图表等组件），那么这个列表需要显示所有功能按钮，你**绝对不要**设置 `:toolbar-buttons`、`:row-buttons` 属性以及 `:show-advanced` 属性（使其使用默认的全部按钮与全部搜索功能）。
  - 如果页面类型为 `master_detail`，或者页面上不只包含当前列表，还并存了其他功能的区域或组件（如统计卡片、图表、只读表单等），则该 `<lc-list>` 组件**必须且只能**只显示添加、修改、查看、查询功能，并且隐藏高级查询。此时你**必须**为该 `<lc-list>` 显式配置以下三个属性：
    - `:toolbar-buttons="[''add'']"`
    - `:row-buttons="[''edit'', ''view'']"`
    - `:show-advanced="false"`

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
- **表单内容页内的子表/明细列表处理规范 [CRITICAL]**：在独立表单页面中，如果表单下方或 Tab 页签内包含了关联主表的明细子表（例如：原始 HTML 中带有 `data-lc-type="table"` 并且外键标识为 `data-lc-parent-key="外键物理列名"` 的明细列表）：
  - 你**必须**将该子表区域整体合并并替换为一个 `<lc-list>` 组件。
  - 你**必须**为其配置关联主表的默认参数：`:default-query-params="{ [外键列名]: form.id }"`（例如，外键列为 `nrfb_id`，则配置 `:default-query-params="{ nrfb_id: form.id }"`，用以在页面加载和表单切换时，自动同步过滤并只展现当前主表记录对应的子表明细数据）。
  - 由于子表明细并非单一主列表，你**必须**对其进行工具栏和行级操作按钮裁剪，并隐藏高级查询：
    - `:toolbar-buttons="[''add'']"`
    - `:row-buttons="[''edit'', ''delete'']"`
    - `:show-advanced="false"`
  - **组件替换示例**：
    ```html
    <!-- LC_DYNAMIC_START: table_lc_nrmx -->
    <lc-list
      ref="detailListRef"
      table-name="lc_nrmx"
      :default-query-params="{ nrfb_id: form.id }"
      :toolbar-buttons="[''add'']"
      :row-buttons="[''edit'', ''delete'']"
      :show-advanced="false"
    />
    <!-- LC_DYNAMIC_END -->
    ```

---

## 3. 主从联动页面（master_detail）写法规范

如果当前页面类型说明为：`主从联动页`、`工作台联动页` 或 `master_detail`，则该页面在一个页面内包含了列表和表单/详情展示的联动布局。请遵循以下替换规范：

### 3.1 页面结构要求：
1. **保留大框架与页签**：必须完整保留原始 HTML（附录 B）中的左右面板分栏布局（如 `left-panel`、`right-panel`）、页签（`el-tabs`/`el-tab-pane`）以及分类树形外壳结构。
2. **列表区（lc-list）替换**：将左侧或列表区域的 `el-table`、查询 `el-form`、分页及工具栏等，**整体合并并替换为一个 `<lc-list>` 组件**。
   - `ref="lcListRef"`（固定值）
   - `table-name`：主表的真实物理表名。
   - **【强制设定红线】**：必须且只能配置 `form-open-type="custom"`。绝对禁止留空或配置为 `dialog` / `router`，否则会引发多余的弹窗或跳转！
   - **【按钮及高级查询裁剪控制】**：由于该页面并存了右侧编辑区，属于非单一列表页面，你**必须**为 `<lc-list>` 显式配置：`:toolbar-buttons="[''add'']"`、`:row-buttons="[''edit'', ''view'']"`、`:show-advanced="false"`。
   - **联动事件订阅**：必须绑定联动事件：`@row-click="handleRowClick"`、`@view="handleView"`、`@edit="handleEdit"`、`@add="handleAdd"`，以及多选绑定 `@selection-change="handleSelectionChange"`。
3. **表单区（lc-form）替换**：将右侧或编辑区域的 `el-form` 极其内部的所有输入控件，**整体合并并替换为一个 `<lc-form>` 组件**。
   - `ref="lcFormRef"`（固定值）
   - `table-name`：主表的真实物理表名。
   - **命名统一红线**：绑定的联动属性名必须保持强对齐，必须绑定：`:id="activeId"`、`:mode="activeMode"`（严禁编造诸如 `currentRecordId`、`formMode` 等其它变量名），事件绑定 `@success="handleFormSuccess"`、@cancel="handleFormCancel"。

### 3.2 示例模板（master_detail 主从联动双栏工作台）：
```html
<template>
  <div class="content-workbench">
    <!-- 左侧区域 -->
    <div class="left-panel">
      <el-tabs v-model="activeLeftTab">
        <el-tab-pane label="数据列表" name="list">
          <div class="tab-content">
            <!-- LC_DYNAMIC_START: table_lc_nrfb -->
            <lc-list
              ref="lcListRef"
              table-name="lc_nrfb"
              form-open-type="custom"
              @row-click="handleRowClick"
              @view="handleView"
              @edit="handleEdit"
              @add="handleAdd"
              @selection-change="handleSelectionChange"
            />
            <!-- LC_DYNAMIC_END -->
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <!-- 右侧区域 -->
    <div class="right-panel">
      <el-tabs v-model="activeRightTab">
        <el-tab-pane label="详情编辑" name="edit">
          <div class="tab-content">
            <!-- LC_DYNAMIC_START: form_lc_nrfb -->
            <lc-form
              ref="lcFormRef"
              table-name="lc_nrfb"
              :id="activeId"
              :mode="activeMode"
              @success="handleFormSuccess"
              @cancel="handleFormCancel"
            />
            <!-- LC_DYNAMIC_END -->
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>
```

---

## 4. 高级自定义组件替换规范（统计卡片、图表、按钮链接）[CRITICAL]

若原始静态 HTML（附录 B）中存在统计数字、ECharts 图表、跳转/链接按钮等数据区块，你必须且只能使用低代码高阶自定义组件将其完全替换，绝对禁止手写原生 DOM 或自行写 ECharts 初始化脚本！

### 4.1 统计数据卡片 -> 替换为 `<lc-stats>`
- **应用场景**：汇总指标、单值大字、网格排列的统计信息卡片。
- **核心属性配置**：
  - `service-code="[以 api_stats_ 开头的数据服务编码]"`：必须在附录 C 规划中找到对应的统计数据服务。
  - `layout`：布局风格，单值大字推荐 `layout="simple"`（通常需提供 `title="标题"` 属性）；网格多卡片推荐使用 `layout="grid"`（默认值，无需显式写出）。
  - `:cols="[数字]"`：网格布局下一行均分的卡片列数（一般为 3、4 或 6）。
  - `:labels-map="{ [字段名]: ''[中文含义]'', ... }"`：用于多列指标翻译映射。
  - `unit="[单位]"`：指标的物理单位，如“个”、“元”、“%”等。
  - `theme="glass"` 或 `theme="gradient"`：炫彩质感主题（首选 `glass` 磨砂玻璃风格）。
- **组件调用示例**：
  ```html
  <lc-stats
    service-code="api_stats_purchase_overview"
    theme="glass"
    :cols="3"
    unit="元"
    :labels-map="{ totalAmount: ''总采购额'', pendingAmount: ''待支付金额'', auditCount: ''审批单数'' }"
  />
  ```

### 4.2 统计与趋势图表 -> 替换为 `<lc-chart>`
- **应用场景**：折线图、柱状图、饼图/环形图。
- **核心属性配置**：
  - `service-code="[以 api_chart_ 开头的数据服务编码]"`：必须在附录 C 规划中找到对应的图表数据服务。
  - `chart-type`：图表类型，可选 `''line''` (折线图)、`''bar''` (柱状图)、`''pie''` (饼图)。
  - `chart-title="[图表标题]"`：图表左上角标题。
  - `height`：图表像素高度，默认 `''350px''`，如 `height="400px"`。
  - `:labels-map="{ [字段名]: ''[中文含义]'', ... }"`：控制图例（Legend）中文对照。
- **组件调用示例**：
  ```html
  <lc-chart
    service-code="api_chart_purchase_trend"
    chart-type="line"
    chart-title="近 30 天采购趋势"
    :labels-map="{ totalJe: ''采购总额'', totalNum: ''采购单量'' }"
  />
  ```

### 4.3 路由跳转与外链按钮 -> 替换为 `<lc-button-link>`
- **应用场景**：只执行页面路由跳转、打开外部网站链接的纯导航按钮（如原页面中点击触发 `router.push(''/dynamic/xxx/form'')` 或 `window.open(xxx)` 的按钮）。
- **核心属性配置**：
  - `name="[按钮名称]"`：显示的文本标签。
  - `link="[跳转链接]"`：如 `/dynamic/lc_cgd/form` 或 `https://google.com`。
  - `type` / `icon` / `plain` / `round`：与 Element Plus 原生 `el-button` 兼容。
  - `target`：打开方式，可选 `_self` (当前页跳转，默认) 或 `_blank` (新窗口)。
- **组件调用示例**：
  ```html
  <lc-button-link name="新增采购单" link="/dynamic/lc_cgd/form" type="primary" icon="Plus" />
  ```

### 4.4 审核记录/审批历史区域处理规范 [CRITICAL]
- **严禁使用 `<lc-list>`**：如果原始 HTML（附录 B）中包含“审核记录”、“审批记录”、“审批历史”、“流转历史”等页签或区域，你**绝对禁止**使用 `<lc-list>` 替换！因为 `<lc-list>` 会带入大量的增删改查工具栏及分页，与单纯的只读流转历史不符。
- **高阶组件替换**：你必须且只能使用专门的低代码审批记录组件 `<lc-audit-record>` 替换该区域。
- **属性配置**：
  - `:instance-id="form.instanceId || form.instance_id"`：必须绑定主表数据模型对象（通常为 `form`，或实际绑定的表单响应式对象）的流程实例 ID 字段。
- **组件调用示例**：
  ```html
  <lc-audit-record :instance-id="form.instanceId || form.instance_id" />
  ```

### 4.5 其他结构保留规范
- **多标签页 (el-tabs)**：若原始页面含有标签页，必须逐页转换，子表使用表格组件，保留原有的 Tab 结构与 CSS 类。

### 4.6 子表/明细列表（主子表关联）处理规范 [CRITICAL]
- **识别特征**：若原始 HTML（附录 B）中存在某数据展现区（如 el-table）标记有 `data-lc-type="table"` 且附带 `data-lc-parent-key="外键物理列名"`，或者在静态页面中是一个位于表单下方/Tab 页签内展示的、与主表记录相关联的子表/明细列表（如“关联内容明细”等）。
- **组件替换**：整体合并并替换为一个 `<lc-list>` 组件。
- **关联过滤配置**：你**必须**为该 `<lc-list>` 传入 `:default-query-params` 属性以限制其只查询属于当前主表记录的明细数据。配置公式为：`:default-query-params="{ [外键列名]: form.id }"`（主表数据一般绑定在 `form` 对象中，外键列名对应原始 HTML 中 `data-lc-parent-key` 指定的值，如 `nrfb_id`）。
- **按钮及高级查询裁剪控制**：由于子表处于表单页或详情页中，并非经典单一列表页面，你**必须**对其进行按钮裁剪及高级搜索隐藏：
  - `:toolbar-buttons="[''add'']"`（仅保留工具栏“添加”）
  - `:row-buttons="[''edit'', ''delete'']"`（明细行仅保留修改和删除）
  - `:show-advanced="false"`（隐藏高级查询）
- **组件调用示例**：
  ```html
  <lc-list
    ref="nrmxListRef"
    table-name="lc_nrmx"
    :default-query-params="{ nrfb_id: form.id }"
    :toolbar-buttons="[''add'']"
    :row-buttons="[''edit'', ''delete'']"
    :show-advanced="false"
  />
  ```

## 5. 自检清单
- [ ] 经典列表页（classic_list）是否已完全缩减合并为单一的 `<lc-list>` 组件？（是，不残留外部 el-form, el-table, pagination, el-dialog 等）
- [ ] 列表组件的 `table-name` 是否已正确设置为附录 C 的真实主表物理表名？
- [ ] 左侧树 show-tree 配置是否正确（含 `tree-table-name`、`tree-relation-field` 等）？
- [ ] 独立表单页是否只使用空壳 `el-form-item` 与 `<!-- SFC_FIELD:xxx -->` 占位？
- [ ] 主从联动页（master_detail）是否正确将列表块和表单块各自替换为了 `<lc-list>` 和 `<lc-form>`，并绑定了联动事件？
- [ ] 如果该列表处于非经典单一列表页面（如主从联动或混合图表页中），是否已在 `<lc-list>` 上显式传了 `:toolbar-buttons="[''add'']"`、`:row-buttons="[''edit'', ''view'']"`、`:show-advanced="false"`？
- [ ] 原页面中所有的统计大字/汇总指标，是否已经 100% 用 `<lc-stats>` 替换？
- [ ] 原页面中所有的 ECharts 图表，是否已经 100% 用 `<lc-chart>` 替换？
- [ ] 原页面中的纯跳转、新建跳转等按钮，是否已用 `<lc-button-link>` 替换？
- [ ] 页面上如果存在审核记录/审批历史/流转历史区域，是否已使用 `<el-timeline>` 或者是无边框表格绑定 `auditLogList`，并且**绝对没有**使用 `<lc-list>`？
- [ ] 页面上若存在关联主表记录的子表/明细列表组件，是否已正确配置了 `:default-query-params` 参数以过滤主表关联数据，并同步限制了按钮与高级查询？

## 6. 输入参数
| 占位符 | 含义 |
|--------|------|
| `{generated_script_setup}` | 步骤 2.2 Script（附录 A） |
| `{target_template_html}` | 原始静态页（附录 B，布局和树结构参考） |
| `[此处粘贴阶段1.1生成的分析与映射结果]` | 字段映射与页面类型（附录 C，页面类型和物理名权威来源） |
| `{target_node_detail_templates}` | 详情页路由清单（可能为空） | 附录 D |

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

## 附录 D：详情页路由清单
`{target_node_detail_templates}`

**开始输出 Template：**
' WHERE `id` = 320000000000000017;
