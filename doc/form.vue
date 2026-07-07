### LcRelateFormList（关联子表页签/手风琴组件）
- 编码：`LcRelateFormList`
- 分类：表单/详情
- 描述：将主记录及其关联的多个子模块以页签或手风琴折叠卡片方式自动组织展示。组件根据主表配置的 `input-relate` 字段自动发现所有关联子表、加载关联数据，并根据 `selectLimit` 配置自动适配为单条表单（selectLimit=1）或多条列表（selectLimit>1）。**内置布局导航与精美样式，无需前端手写复杂的左右分栏或垂直导航外壳**。

#### Props

| 属性名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| `table-name` | String | 是 | - | 主表物理表名，组件根据此表名自动发现所有 `input-relate` 字段 |
| `id` | String/Number | 否 | null | 主记录 ID（编辑/详情模式必传），传入后自动加载该记录下所有关联子表数据 |
| `main-id` | String/Number | 否 | null | 主记录 ID 别名，与 `id` 等效 |
| `model-value` | String | 否 | '' | 支持 v-model 双向绑定，用于新增模式 |
| `relate-fields` | String/Array | 否 | '' | 指定要展示的关联字段名列表（逗号分隔字符串或数组），为空则展示全部 |
| `display-mode` | String | 否 | tabs | 展示风格：`tabs`（页签风格，默认）、`collapse`（手风琴折叠面板风格） |
| `accordion` | Boolean | 否 | false | 手风琴模式：仅在 `display-mode="collapse"` 下生效，是否每次只允许展开一个面板 |
| `tab-position` | String | 否 | top | 页签位置：`top`（顶部，默认）、`left`（左侧垂直，自动带微细滚动条）、`right`（右侧垂直） |
| `always-show-tab` | Boolean | 否 | false | 强制显示页签头：即使只有一个关联子表，也渲染 Tabs 页签头，常用于维持一致的 UI 结构 |
| `view-type` | String | 否 | card | 列表展示风格：`card`（卡片风格，默认）、`table`（普通表格样式） |
| `custom-labels` | Object | 否 | {} | 自定义标签名称映射。格式如 `{ related_field: '别名' }` |
| `custom-class` | String | 否 | '' | 自定义 CSS 类名 |
| `custom-style` | String/Object | 否 | '' | 自定义内联样式 |

#### Events

| 事件名 | 参数 | 说明 |
|--------|------|------|
| `update:model-value` | value | v-model 值变更时触发 |
| `change` | value | 值变更时触发 |

#### Slots

| 插槽名 | 作用域参数 | 说明 |
|--------|-----------|------|
| `label` | `{ field, columnName, columnComment, relateIds, isActive, isOneToOne }` | 自定义每个 Tab 页签（或 Collapse 头部）的标签内容。可使用内置参数自由渲染数量角标或高亮效果 |
| `form` | `{ field }` | 自定义单条记录（selectLimit=1）模块的表单渲染内容。默认使用 `LcForm` 组件 |
| `list` | `{ field }` | 自定义多条记录（selectLimit>1）模块的列表渲染内容。默认使用 `LcList` 组件 |

#### 使用示例

**1. 基础用法（默认卡片风格列表 + 顶部页签）**：
```html
<lc-relate-form-list table-name="lc_jcxxtbjd" :id="activeId" />
```

**2. 手风琴折叠面板模式（带精美圆角卡片分割及选中高亮指示）**：
```html
<lc-relate-form-list table-name="lc_jcxxtbjd" :id="activeId" display-mode="collapse" :accordion="true" />
```

**3. 左侧垂直页签（自动带微细纵向滚动条，防止长菜单溢出截断）**：
```html
<lc-relate-form-list table-name="lc_jcxxtbjd" :id="activeId" tab-position="left" />
```

**4. 结合通用 `#label` 插槽实现极高自由度的标签自定义（如数量小红点、自定义图标等）**：
```html
<lc-relate-form-list table-name="lc_project" :id="activeId">
  <template #label="{ columnName, columnComment, relateIds, isActive }">
    <div :style="{ color: isActive ? '#3182ce' : '#64748b' }" style="display: flex; align-items: center;">
      <!-- 根据字段名定制不同小图标 -->
      <el-icon v-if="columnName === 'related_jhsx'"><Calendar /></el-icon>
      <el-icon v-else-if="columnName === 'related_user'"><User /></el-icon>
      <span style="margin-left: 6px;">{{ columnComment }}</span>
      <!-- 动态显示关联了多少条子数据 -->
      <span v-if="relateIds.length > 0" class="my-badge" style="margin-left: 4px; padding: 1px 5px; background: red; color: white; border-radius: 10px; font-size: 10px;">
        {{ relateIds.length }}
      </span>
    </div>
  </template>
</lc-relate-form-list>
```

#### 注意事项
1. **滚动支持**：垂直 Tab 模式下，左侧导航栏 `.el-tabs__nav-scroll` 已在内层增加了 `overflow-y: auto` 滚动且重写了超细的 Chrome 滚动条样式，无需外层处理溢出截断。
2. **不需要左右分栏外挂**：组件内置了 Tab 导航与手风琴卡片，不要在其外层再手写 `workbench-layout` 等左右分栏布局。
3. **网络性能与请求合并优化**：
   - 组件内置了**批量加载关联关系**机制。在组件初始化和主 ID 变更时，会通过单次接口请求（`/lowCode/data/{tableName}/{id}/relations/batch`）一次性拉取所有子表的关联 ID 列表，不再针对各字段进行串行/并发的多项关系数据网络拉取，请求开销大幅缩减。
   - 组件在初次发现关联字段时，会一次性将后端一并装配返回的所有子表简要字段定义（`subColumns`）和字段元数据配置（`fieldConfig`）同步注入全局 Pinia `metadataStore` 缓存。
   - 内部已在 `metadataStore` 全局统一使用 `getBusinessColumns`，在并发挂载时对同表的获取请求会被自动合并为单个并在本地持久缓存。
   - 在加载列详细配置时采用了**同步内存缓存读取**，剔除了 `for` 循环内部的 `await` Promise 创建与微任务挂起开销，确保表单在字段繁多时能够秒级纯同步渲染完毕。

