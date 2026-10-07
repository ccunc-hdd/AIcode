## 九、前端静态转动态改造要点

### 9.1 列表页静态转动态（不使用 lc-list，保留静态代码）

**核心原则**：列表页改造**不引入、不替换为 `lc-list` 组件**，页面下载后的静态代码（`<template>` 表格/列表骨架、`<style scoped>` 样式、既有交互逻辑）**全部保留不动**，只执行**静态转动态**操作：将页面 `<script>` 中的硬编码数据、Mock 数组、静态表格数据源替换为调用自定义数据服务接口动态获取。

**改造步骤**：
1. **定位静态数据源**：在 `<script>` 中找出写死的表格数据数组、Mock 数据、静态常量（如 `const list = [...]`、`tableData` 直接赋值的硬编码数组）；
2. **设计数据服务接口**：按第五、七章流程设计查询类接口（如 `{表}_list`），SQL 遵循第八章规范；
3. **替换数据来源**：将静态数组替换为接口调用，页面 `<template>` 中的表格/列表渲染代码**保持不变**，仅将数据绑定变量的赋值来源改为接口返回：

```javascript
const tableData = ref([]);

async function loadList() {
  const res = await request({
    url: '/api/lc/data-service/{表}_list',
    method: 'post',
    data: queryParams.value
  });
  if (res.code === 200) {
    tableData.value = Array.isArray(res.data) ? res.data : (res.data?.rows || []);
  }
}
```

4. **查询/分页/筛选**：保留页面原有查询表单与分页交互代码，仅将提交/加载逻辑改为调用上述接口（原静态过滤条件映射为接口 `req_params_json` 声明参数）；
5. **字典下拉等静态选项**：按 9.2 动态化加载；
6. **保存/删除/关联等写操作**：按 9.5 通用 CRUD 或数据处理类接口替换（页面已有对应逻辑则保持原样）。

**不动的内容（红线）**：
- 不替换 `<template>` 中的表格/列表组件（`el-table`、`el-card` 等原样保留）；
- 不改写页面既有样式（`<style scoped>` 原样保留）；
- 不重构页面 DOM 结构、不改动与数据源替换无关的交互逻辑；
- 不引入新的组件依赖（不额外安装/注册 `lc-list`）。

**⚠️ 绝对禁止引入 `lc-*` 低代码组件**：静态转动态改造的页面使用原生 Vue 3 + Element Plus 组件（`el-table`、`el-card`、`el-form`、`el-dialog` 等）。**禁止在改造中新增任何 `lc-*` 前缀组件**（`lc-list`、`lc-form`、`lc-stats`、`lc-chart` 等）；若页面源码中已存在 `lc-*` 组件（来自在线平台下载），保持其 `service-code` 绑定不变，不在本次改造中新增。页面原有功能需求一律通过「数据服务接口 + 原生组件」实现。

**可视化操作（拖拽 / 连线 / 拓扑）**：需要图编辑时用**原生 AntV X6**（`import { Graph, Selection, Snapline, History, Keyboard, Clipboard, Transform, Dnd, MiniMap } from '@antv/x6'`），**同样不得改用 `lc-x6-designer` 等 `lc-*` 组件**。画布数据的读写、`graph.dispose()` 生命周期与「图数据写回所属模块表单记录（禁止另建表）」的完整口径见 `SKILL.md` 的「可视化操作页面（AntV X6）」一节。

### 9.2 字典选项动态化（value=节点ID）

```javascript
async function loadCategoryOptions(categoryType, target) {
  const res = await request({ url: '/system/categoryTree/tree', method: 'get', params: { categoryType } });
  if (res.code === 200 && res.data) {
    const data = Array.isArray(res.data) ? res.data : [res.data];
    const root = data.find(item => !item.parentId || item.parentId === 0);
    target.value = (root && Array.isArray(root.children) ? root.children : data) || [];
  }
}
```

### 9.3 详情/工作台页

- 课程 ID 从路由读取：`route.query.id || route.params.id || ''`
- 主信息加载后 `Object.assign(basicForm, row)` 回显
- **关联字段回显必须无条件重置**（⚠️ 关键坑）：有值赋值，无值 `boundXxx.value = null`，否则清除绑定后界面不刷新

```javascript
if (row.examRoomId) { boundExamRoom.value = {...}; } else { boundExamRoom.value = null; }
```

### 9.4 布尔字段显示（⚠️ 关键坑）

MySQL 无布尔类型，`t.字段 = '1'` 返回整型 `0`/`1`，JSON 序列化为 `"0"`/`"1"` 字符串。模板判断必须用兼容函数：

```javascript
function isTrue(val) { return val === true || val === 1 || val === '1'; }
```

### 9.4.1 富文本查看态（⚠️ CRITICAL — HTML 必须解析）

静态页或改造后详情/查看区若展示富文本（`component_type=editor`、需求/注释含「富文本」、编辑态已有 `<Editor>`、或值为带 `<p>`/`<br>` 的 HTML）：

**必须**改为 `v-html`，**禁止**继续用文本插值：

```vue
<!-- 正确 -->
<div v-if="isReadOnly" v-html="form.content" class="editor-content-view"></div>
<Editor v-else v-model="form.content" :min-height="500" />

<!-- 错误：会原样显示 <p>、<br> 等标签 -->
<span>{{ form.content }}</span>
```

- `<Editor>` 为平台全局组件，**禁止** `import '@/components/*'`。
- 增量改造时：若预置 `vue_source` 查看态仍是 `{{ }}`，**必须在本次改造中改掉**（属于数据展示正确性，非「样式重写」）。

### 9.4.2 上传 action（⚠️ CRITICAL — 禁止双重前缀）

`image-upload` / `file-upload` / `audio-upload` / `video-upload` 内部会执行 `VITE_APP_BASE_API + props.action`。

```javascript
// 正确
const getUploadAction = (tName) => `/lowCode/file/upload/${tName}`

// 错误：双重前缀 → /dev-api/dev-api/lowCode/file/upload/... 上传失败
// const getUploadAction = (tName) => `${window.__HC_BASE_API__ || ''}/lowCode/file/upload/${tName}`
```

若预置 `vue_source` 已错误拼接 `__HC_BASE_API__` / `VITE_APP_BASE_API`，改造时**必须改掉**。仅裸 `<el-upload>` 才加 `__HC_BASE_API__`。

### 9.5 通用 CRUD（写操作）
| 操作 | 调用 |
| :--- | :--- |
| 保存/新增 | `POST /lowCode/data/{表}` |
| 编辑 | `PUT /lowCode/data/{表}/{id}` |
| 删除 | `DELETE /lowCode/data/{表}/{ids}` |
| 批量删除 | `POST /lowCode/data/{表}/batchDelete` |
| 关联绑定/解绑 | `POST /lowCode/data/relations/bind` / `unbind` |

> **相关字段与中间表**：`POST/PUT /lowCode/data/{表}` 保存时，页面中 `input-relate` / `relate-user` / `relate-list` 等**相关字段**的值不会写主表，而是由后端写入关联中间表 `sys_lc_data_relation`（`main_table`/`main_id`/`field_name`/`relate_table`/`relate_id`，结构见 2.1.1）；主表对应物理字段恒为 NULL。故回显关联字段须从中间表查询，提交关联字段值也须经通用 CRUD 或 `relations/bind` / `unbind`（或自定义数据处理接口直接操作中间表）。

### 9.6 保存成功后刷新列表

新增/编辑/删除等操作成功（接口返回 200）后，重新调用页面原有列表加载函数刷新数据：

```javascript
await loadList();   // 页面原有列表加载函数
// 或通过表格组件 ref 调用刷新（如 el-table 场景）
if (tableRef.value && tableRef.value.refresh) { tableRef.value.refresh(); }
```

### 9.7 待办事项与消息提醒（⚠️ 只读约束）

当页面需求涉及"待办事项"或"消息提醒"时，数据从系统消息表 **`sys_message`** 查询并以列表展示（自定义数据服务接口实现）。**仅限于数据查询与列表展示**，点击消息后跳转至对应业务表单页面。**绝对禁止**实现：
- 消息的已读/未读状态标记或变更；
- 消息的处理、办理、审批等业务操作；
- 消息的删除、归档、撤回等数据变更；
- 任何与消息处理相关的状态流转逻辑。

本质是一个**只读的消息数据汇总入口**，具体业务处理在目标页面中完成。

### 9.8 查询范围与业务规则三大模板（照抄，勿自创）

需求「查询范围」「业务规则」对应的固定实现套路。字段名以元数据白名单为准，此处 `user_id` / `kc_id` 仅为占位。

**模板一：个人 / 单主体列表（治「查了全表」）**

```sql
SELECT t.id, t.title, t.content, t.create_time
FROM lc_xxbj t
WHERE t.del_flag = '0'
  AND t.user_id = :userId
  AND t.kc_id = :kcId
ORDER BY t.create_time DESC
```

```json
[{"name":"userId","type":"Long","required":true,"description":"当前登录用户ID"},
 {"name":"kcId","type":"Long","required":true,"description":"当前课程ID（路由参数）"}]
```

前端：`userId` 取 `/getInfo` 的 `res.user.userId`，`kcId` 取 `route.query.id`；**两者缺一不得发起请求**（否则退化为全表）。只限定主体不限定人时（如「本课程的讨论」）去掉 `user_id` 条件即可，但**不得两个都去掉**。

**模板二：先写后查（治「没有就写入」被漏做）**

顺序固定：写入类数据服务 → 成功后再调列表接口。写入 SQL 用 `INSERT ... SELECT ... WHERE NOT EXISTS` 保证幂等，可重复进入页面不产生重复行：

```sql
INSERT INTO lc_zjfp (id, kc_id, zj_id, user_id, jd, del_flag, create_time)
SELECT UUID_SHORT(), z.kc_id, z.id, :userId, 0, '0', NOW()
FROM lc_kczj z
WHERE z.kc_id = :kcId
  AND z.del_flag = '0'
  AND NOT EXISTS (
    SELECT 1 FROM lc_zjfp f
    WHERE f.zj_id = z.id AND f.user_id = :userId AND f.del_flag = '0'
  )
```

```javascript
async function enterStudy() {
  await request({ url: '/api/lc/data-service/zjfp_init', method: 'post', data: { userId, kcId } });
  await loadChapterList();   // 再查「当前用户 + 当前课程」，模板一写法
}
```

**模板三：定时更新 + 封顶（治「进度更新没做」）**

```sql
UPDATE lc_zjfp
SET jd = LEAST(100, IFNULL(jd, 0) + :step), update_time = NOW()
WHERE id = :id AND user_id = :userId AND del_flag = '0'
```

```javascript
let timer = null;
function startProgressTimer() {
  if (progress.value >= 100) { return; }        // 已满不再启动
  timer = setInterval(async () => {
    const step = 0.5 / Number(chapterDuration.value || 1);
    await request({ url: '/api/lc/data-service/zjfp_progress_update', method: 'post',
      data: { id: fpId.value, userId, step } });
    progress.value = Math.min(100, progress.value + step);
    if (progress.value >= 100) { clearInterval(timer); timer = null; }
  }, 30000);
}
onUnmounted(() => { if (timer) { clearInterval(timer); } });
```

要点：间隔、公式、上限、停止条件四项缺一不可；封顶用 SQL 的 `LEAST` 兜底，避免并发写超 100。

---
