-- 插入 LcGantt 甘特图自定义组件数据
-- 执行前请确认 order_num 不与现有组件冲突
DELETE FROM `sys_lc_component` WHERE `component_code` = 'LcGantt';

INSERT INTO `sys_lc_component`
(`component_name`, `component_code`, `category`, `icon`, `description`, `doc_content`, `status`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `backend_type`, `backend_script`, `vue_content`, `ddl_script`, `owner_app`, `is_market`)
VALUES
('甘特图组件', 'LcGantt', 'data', 'Timer',
'基于 dhtmlx-gantt 封装的低代码甘特图组件。以甘特图形式可视化展示任务/项目时间线，支持按时间段自动加载数据、任务搜索过滤、点击任务查看详情，及通过事件向其他组件传递当前任务数据。',

'# 📅 LcGantt 甘特图组件

## 1. 介绍
`LcGantt` 基于 dhtmlx-gantt 9.x 封装，以甘特图形式直观展示任务或项目的时间线排期。支持按月滚动时间窗、任务名称实时搜索，点击甘特条即可查看详情。同时通过 `task-click` 事件将点击的任务数据传递给页面中的其他组件，实现甘特图与列表、表单等组件的联动。

## 2. 核心属性 (Props)

| 属性名 | 类型 | 默认值 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| tableName | String | `""` | 否 | 物理主表名。与 `serviceCode` 二选一 |
| serviceCode | String | `""` | 否 | 自定义 SQL 数据服务接口编码。与 `tableName` 二选一 |
| formPath | String | `""` | 否 | 查看详情所跳转的表单页面路径。若不传，物理表模式下自动推断为 `/dynamic/{tableName}/form` |
| formOpenType | String | `"dialog"` | 否 | 表单打开方式：`dialog`（弹窗渲染）、`router`（路由跳转）、`_blank`（新窗口） |
| taskNameField | String | `"taskName"` | 否 | 数据行中作为任务名称显示的字段名 |
| startDateField | String | `"startDate"` | 否 | 数据行中作为任务开始日期的字段名 |
| endDateField | String | `"endDate"` | 否 | 数据行中作为任务结束日期的字段名 |
| progressField | String | `"progress"` | 否 | 数据行中作为任务完成进度的字段名。0–100 的百分比数值自动换算为 0–1 的进度比例 |
| showToolbar | Boolean | `true` | 否 | 是否显示顶部工具栏（月份导航、搜索框） |
| showSearch | Boolean | `true` | 否 | 是否显示任务名称搜索框 |
| defaultQueryParams | Object | `{}` | 否 | 默认附带的后台查询过滤条件 |

## 3. 事件 (Events)

| 事件名 | 触发时机 | payload |
| :--- | :--- | :--- |
| `task-click` | 点击甘特图中的任务条时 | `{ task: Object, allTasks: Array }` — `task` 为被点击的原始数据行，`allTasks` 为当前全部任务数据 |

> 通过监听 `task-click` 事件，可将甘特图的选中任务数据传递给同页面的列表组件、详情面板等其他组件。

## 4. 功能特性

### 4.1 数据加载
- 自动查询当前时间窗（前后各扩1–2个月）范围内的全部任务数据。
- 物理表模式调用 `GET /lowCode/data/{tableName}/list`，数据服务模式调用 `POST /api/lc/data-service/{serviceCode}`。
- 请求参数自动附带 `dateStart` / `dateEnd` 范围参数，后端可据此过滤。

### 4.2 甘特图渲染
- 任务 id → 数据行 id
- 任务 text → 数据行 `taskNameField` 字段值
- 开始/结束日期 → 数据行 `startDateField` / `endDateField` 字段值（自动解析 `Date`、`ISO 字符串`、`YYYY-MM-DD` 格式）
- 进度条 → 数据行 `progressField` 字段值（0–100 百分比自动换算）

### 4.3 交互功能
- **月份导航**：左右箭头滚动时间窗并重新加载数据；"回到今天"复位时间窗。
- **搜索过滤**：实时搜索任务名称，匹配项高亮显示，不匹配项隐藏。
- **点击任务**：弹出详情弹窗（或路由跳转/新窗口），同时触发 `task-click` 事件。
- **自适应行高**：根据任务数量动态调整容器高度。

### 4.4 甘特图显示列
| 列名 | 宽度 |
| :--- | :--- |
| 任务名称 | 200px |
| 开始日期 | 110px（居中） |
| 结束日期 | 110px（居中） |
| 进度 | 80px（居中，百分比显示） |

## 5. 使用示例

### 5.1 物理表模式
```html
<lc-gantt
  tableName="lc_project"
  formPath="/dynamic/lc_project/form"
  taskNameField="projectName"
  startDateField="planStartDate"
  endDateField="planEndDate"
  progressField="completionRate"
/>
```

### 5.2 数据服务模式
```html
<lc-gantt
  serviceCode="my_project_api"
  taskNameField="name"
  startDateField="start_time"
  endDateField="end_time"
  progressField="pct"
  :defaultQueryParams="{ deptId: ''100'' }"
/>
```

### 5.3 甘特图与列表联动
```html
<lc-gantt
  tableName="lc_task"
  task-name-field="title"
  start-date-field="gmt_start"
  end-date-field="gmt_end"
  @task-click="onTaskClick"
/>

<!-- 被甘特图驱动过滤的列表 -->
<lc-list
  table-name="lc_task"
  :default-query-params="listFilter"
/>
```

```js
const listFilter = ref({})

const onTaskClick = ({ task }) => {
  // 甘特图点击项目名称 → 列表搜索同名称的任务
  listFilter.value = { projectName: task.projectName }
}
```

## 6. 后端数据接口约定

### 6.1 物理表模式
- 查询接口：`GET /lowCode/data/{tableName}/list?pageNum=1&pageSize=1000&dateStart=2026-01-01&dateEnd=2026-03-31`
- 要求：数据行必须包含 `startDateField` 和 `endDateField` 指定的日期字段

### 6.2 数据服务模式
- 查询接口：`POST /api/lc/data-service/{serviceCode}`
- 请求体：`{ page: 1, perPage: 1000, dateStart: "2026-01-01", dateEnd: "2026-03-31", ...defaultQueryParams }`

### 6.3 日期格式
组件自动兼容以下格式：
- JavaScript Date 对象
- ISO 8601 字符串（`2026-07-01T00:00:00.000Z`）
- `YYYY-MM-DD` 格式字符串
- 时间戳数字

## 7. 技术栈
- **甘特图引擎**：dhtmlx-gantt 9.1.3
- 已在 `main.js` 中全局导入 CSS 和 JS，通过 `window.__HC_GANTT__` 访问实例

## 8. 组件文件路径
```
huidiandian-ui/src/components/lowCode/LcGantt.vue
```',

'0', 12, 'admin', NOW(), 'admin', NOW(), '甘特图时间线组件',
'NONE', NULL, NULL, NULL, 'main', '0');
