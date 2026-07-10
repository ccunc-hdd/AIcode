-- ============================================================
-- 更新 lc-relate-form-list 组件使用说明文档
-- 新增 tabPosition prop 和 label 插槽
-- ============================================================

UPDATE sys_lc_component SET doc_content = '### LcRelateFormList（关联子表组织展示组件）
- 编码：`LcRelateFormList`
- 分类：表单/详情
- 描述：将主记录及其关联的多个子模块以 **页签（Tabs）** 或 **折叠面板（Collapse）** 自动组织展示。组件根据主表配置的 `input-relate` 字段自动发现所有关联子表、加载关联数据，并根据 `selectLimit` 配置自动适配为单条表单（selectLimit=1）或多条列表（selectLimit>1）。**内置模块导航，无需前端手写左右分栏布局或模块导航代码**。

#### Props

| 属性名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| `table-name` | String | 是 | - | 主表物理表名，组件根据此表名自动发现所有 `input-relate` 字段 |
| `id` | String/Number | 否 | null | 主记录 ID（编辑/详情模式必传），传入后自动加载该记录下所有关联子表数据 |
| `main-id` | String/Number | 否 | null | 主记录 ID 别名，与 `id` 等效 |
| `model-value` | String | 否 | '''' | 支持 v-model 双向绑定，用于新增模式 |
| `relate-fields` | String/Array | 否 | '''' | 指定要展示的关联字段名列表（逗号分隔字符串或数组），为空则展示全部 |
| `tab-position` | String | 否 | top | Tab 页签位置：`top`（顶部，默认）、`left`（左侧垂直）、`right`（右侧垂直） |
| `tab-type` | String | 否 | '''' | el-tabs 的 `type`：`''''` / `card` / `border-card` |
| `always-show-tab` | Boolean | 否 | false | 当只有一个关联子表时，是否仍然显示 Tabs 的页签头 |
| `display-mode` | String | 否 | tabs | 展示风格：`tabs`（页签）/ `collapse`（折叠面板） |
| `accordion` | Boolean | 否 | false | 手风琴模式：仅在 `display-mode="collapse"` 时生效，是否每次只展开一个面板 |
| `show-list-toolbar` | Boolean | 否 | true | 一对多列表是否显示工具栏（新增/批量等） |
| `show-list-operations` | Boolean | 否 | true | 一对多列表是否显示行操作列（编辑/删除等） |
| `list-toolbar-buttons` | Array | 否 | ['add','edit','copy','batchDelete'] | 一对多列表工具栏按钮配置 |
| `list-row-buttons` | Array | 否 | ['view','edit','delete'] | 一对多列表行按钮配置 |
| `view-type` | String | 否 | card | 一对多列表展示风格：`table` / `card` |
| `custom-labels` | Object | 否 | {} | 自定义标签映射，例如：`{ related_user: { label: ''''关联用户'''' } }` |

#### Events

| 事件名 | 参数 | 说明 |
|--------|------|------|
| `update:model-value` | value | v-model 值变更时触发 |
| `change` | value | 值变更时触发 |

#### 使用示例

**基础用法（顶部 Tab，默认）**：
```html
<lc-relate-form-list table-name="lc_jcxxtbjd" :id="activeId" />
```

**折叠面板（Collapse）展示**：
```html
<lc-relate-form-list table-name="lc_jcxxtbjd" :id="activeId" display-mode="collapse" />
```

**折叠面板手风琴模式（一次只展开一个）**：
```html
<lc-relate-form-list
  table-name="lc_jcxxtbjd"
  :id="activeId"
  display-mode="collapse"
  :accordion="true"
/>
```

**左侧 Tab 布局**：
```html
<lc-relate-form-list table-name="lc_jcxxtbjd" :id="activeId" tab-position="left" />
```

**指定只展示部分关联子表**：
```html
<lc-relate-form-list table-name="lc_project" :id="activeId" :relate-fields="''field_a,field_b''" />
```

**工作台页面完整用法（上方信息栏只读 + 下方关联子表）**：
```html
<template>
  <div class="workbench-root">
    <!-- 上方：主表信息栏（原生 ElementPlus 只读展示） -->
    <div class="header-bar">
      <el-descriptions :column="4" border>
        <el-descriptions-item label="名称">{{ info.title }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag>{{ info.status }}</el-tag>
        </el-descriptions-item>
      </el-descriptions>
    </div>
    <!-- 下方：关联子表页签（全宽，内置 Tab 导航，不写左右分栏壳！） -->
    <lc-relate-form-list table-name="lc_main_table" :id="activeId" />
  </div>
</template>

<script setup>
import { ref, computed } from ''''vue'''';
import { useRoute } from ''''vue-router'''';
import { getLcData } from ''''@/api/lc/dataService'''';
const props = defineProps({ id: { type: [String, Number], default: undefined } });
const route = useRoute();
const activeId = computed(() => props.id || route.query.id || route.params.id || null);
const info = ref(null);
// 加载主表只读数据
onMounted(async () => {
  const res = await getLcData(''''lc_main_table/'''' + activeId.value);
  if (res.code === 200) info.value = res.data;
});
</script>
```

#### 注意事项
1. **不需要左右分栏壳**：该组件已内置 Tab 页签导航，直接填充剩余高度即可。**绝对禁止**在其外层包裹 `workbench-layout`、`left-panel`、`right-panel` 等 div。
2. **`id` 和 `main-id`** 择一传入即可，效果相同。编辑/详情模式必须传值。
3. **组件自动发现子表**：根据主表的 `input-relate` 类型字段（`isDetail=1`）自动加载，无需手动指定各子表名。
4. **展示模式**：`display-mode="tabs"` 为页签模式；`display-mode="collapse"` 为折叠面板模式（可用 `accordion` 控制是否手风琴）。
5. **模块渲染规则**：单条记录模块（`selectLimit=1`）默认渲染 `LcForm`（mode="view"），多条记录模块渲染 `LcList`。
6. **`tab-position` 为 `left` 或 `right` 时**，Tab 页签为垂直布局，适合子表模块数量较多的场景。
', update_time = NOW()
WHERE component_code = 'LcRelateFormList';
