-- ============================================================
-- 更新 lc-relate-form-list 组件使用说明文档
-- 新增 tabPosition prop 和 label 插槽
-- ============================================================

UPDATE sys_lc_component SET doc_content = '### LcRelateFormList（关联子表页签组件）
- 编码：`LcRelateFormList`
- 分类：表单/详情
- 描述：将主记录及其关联的多个子模块以 Tab 页签方式自动组织展示。组件根据主表配置的 `input-relate` 字段自动发现所有关联子表、加载关联数据，并根据 `selectLimit` 配置自动适配为单条表单（selectLimit=1）或多条列表（selectLimit>1）。**内置 Tab 页签导航，无需前端手写任何左右分栏布局或模块导航代码**。

#### Props

| 属性名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| `table-name` | String | 是 | - | 主表物理表名，组件根据此表名自动发现所有 `input-relate` 字段 |
| `id` | String/Number | 否 | null | 主记录 ID（编辑/详情模式必传），传入后自动加载该记录下所有关联子表数据 |
| `main-id` | String/Number | 否 | null | 主记录 ID 别名，与 `id` 等效 |
| `model-value` | String | 否 | '''' | 支持 v-model 双向绑定，用于新增模式 |
| `relate-fields` | String/Array | 否 | '''' | 指定要展示的关联字段名列表（逗号分隔字符串或数组），为空则展示全部 |
| `tab-position` | String | 否 | top | Tab 页签位置：`top`（顶部，默认）、`left`（左侧垂直）、`right`（右侧垂直） |
| `custom-class` | String | 否 | '''' | 自定义 CSS 类名 |
| `custom-style` | String/Object | 否 | '''' | 自定义内联样式 |

#### Events

| 事件名 | 参数 | 说明 |
|--------|------|------|
| `update:model-value` | value | v-model 值变更时触发 |
| `change` | value | 值变更时触发 |

#### Slots

| 插槽名 | 作用域参数 | 说明 |
|--------|-----------|------|
| `label` | `{ field, columnName, columnComment }` | 自定义每个 Tab 页签的标签内容。默认展示 `columnComment` 或 `columnName` |
| `form` | `{ field }` | 自定义单条记录（selectLimit=1）模块的表单渲染内容。默认使用 `LcForm` 组件 |
| `list` | `{ field }` | 自定义多条记录（selectLimit>1）模块的列表渲染内容。默认使用 `LcList` 组件 |

#### 使用示例

**基础用法（顶部 Tab，默认）**：
```html
<lc-relate-form-list table-name="lc_jcxxtbjd" :id="activeId" />
```

**左侧 Tab 布局**：
```html
<lc-relate-form-list table-name="lc_jcxxtbjd" :id="activeId" tab-position="left" />
```

**自定义 Tab 标签**：
```html
<lc-relate-form-list table-name="lc_project" :id="activeId">
  <template #label="{ field, columnName, columnComment }">
    <el-badge :value="field.columnName">
      <span>{{ columnComment || columnName }}</span>
    </el-badge>
  </template>
</lc-relate-form-list>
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
4. **Tab 选择器模式**：单条记录模块（`selectLimit=1`）默认渲染 `LcForm`（mode="view"），多条记录模块渲染 `LcList`。
5. **`tab-position` 为 `left` 或 `right` 时**，Tab 页签为垂直布局，适合子表模块数量较多的场景。
', update_time = NOW()
WHERE component_code = 'LcRelateFormList';
