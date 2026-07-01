-- 插入 LcCalendar 日历自定义组件数据
-- 执行前请确认 order_num 不与现有组件冲突
DELETE FROM `sys_lc_component` WHERE `component_code` = 'LcCalendar';

INSERT INTO `sys_lc_component` 
(`component_name`, `component_code`, `category`, `icon`, `description`, `doc_content`, `status`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `backend_type`, `backend_script`, `vue_content`, `ddl_script`, `owner_app`, `is_market`) 
VALUES
('日历组件', 'LcCalendar', 'data', 'Calendar',
'基于 Element Plus Calendar 封装的低代码日历组件。支持按月自动加载每一天的业务数据，点击日期无数据时弹出新增表单，有数据时展示该日数据列表，一天可承载多条记录。',

'# 📅 LcCalendar 日历组件

## 1. 介绍
`LcCalendar` 是低代码平台中的日历视图组件，基于 Element Plus 的 `el-calendar` 封装。该组件以月视图呈现数据，每个日期格显示当日数据条数的角标。点击日期时，若无数据则直接弹出新增表单（自动携带该日期参数），若有数据则弹出该日的数据列表，支持逐条查看详情及快捷新增。

## 2. 核心属性 (Props)

| 属性名 | 类型 | 默认值 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| tableName | String | `''` | 否 | 物理主表名。传统物理表模式下使用，与 `serviceCode` 二选一 |
| serviceCode | String | `''` | 否 | 自定义 SQL 数据服务接口编码。自定义 SQL 模式下使用，与 `tableName` 二选一 |
| formPath | String | `''` | 否 | 表单操作关联的页面路径。例如 `/dynamic/lc_schedule/form`。若不传，物理表模式下自动推断为 `/dynamic/{tableName}/form` |
| formOpenType | String | `dialog` | 否 | 表单打开方式：`dialog` (默认弹窗渲染)、`router` (内部路由跳转)、`_blank` (新窗口打开) |
| dateFieldName | String | `recordDate` | 否 | 用于按日期分组的数据字段名。组件会根据该字段从返回数据中提取日期（取前10位 YYYY-MM-DD 格式）进行按日聚合 |
| defaultQueryParams | Object | `{}` | 否 | 默认附带的后台查询过滤条件参数对象。可用于限定特定业务范围（例如 `{ status: ''active'' }`） |

## 3. 事件 (Events)

| 事件名 | 触发时机 | payload |
| :--- | :--- | :--- |
| `date-click` | 点击日历中的任意日期时 | `{ date: String, records: Array, monthDataMap: Object }` — `date` 为点击的日期字符串（YYYY-MM-DD），`records` 为该日期的数据列表，`monthDataMap` 为当月全部数据按日分组映射 |

> 通过监听 `date-click` 事件，可将日历的选中日期及数据传递给同页面的列表组件、详情面板等其他组件，实现日历与列表的联动。

## 4. 功能特性

### 4.1 月度数据自动加载
- 组件挂载时自动加载当月（当前年/月）的完整数据。
- 通过左右箭头切换月份或使用 `el-calendar` 面板自带的月份切换按钮时，自动触发数据重新加载。
- 点击"回到今天"按钮快速跳转至当前月份并刷新数据。
- 数据请求时自动携带 `{dateFieldName}_start` 和 `{dateFieldName}_end` 范围参数（格式：YYYY-MM-DD），后端可按此参数过滤。

### 4.2 日期交互逻辑
- **有数据的日期**：日期格显示浅蓝色背景，数字下方展示蓝色圆形 badge 标注数据条数。点击后弹出数据列表弹窗，每条显示前3个列表字段的摘要信息。
- **无数据的日期**：日期格显示默认白色背景。点击后直接弹出新增表单弹窗，且自动携带该日期的 `dateFieldName` 参数，新记录可预填日期。

### 4.3 数据列表弹窗
- 每条记录左侧显示圆形序号标记，右侧展示前3个字段的字段名和值。
- 每条记录可点击进入查看详情（弹窗渲染对应表单页的 `view` 模式）。
- 列表底部提供"新增一条"按钮，方便在同一天下快速追加记录。

### 4.4 列元数据自适应
- 物理表模式下，自动通过 `listBusinessColumnSimple` 接口获取模型列配置（`isList === 1` 的字段作为展示列）。
- 数据服务模式下，若无预配置列，自动从返回数据的第一行推导列定义。
- 数据列表弹窗中的字段展示优先使用已加载的列元数据（`columnComment` 作为字段标签）。

## 5. 使用示例

### 5.1 物理表模式（推荐）
```html
<lc-calendar
  tableName="lc_schedule"
  formPath="/dynamic/lc_schedule/form"
  dateFieldName="scheduleDate"
/>
```

### 5.2 数据服务模式
```html
<lc-calendar
  serviceCode="my_calendar_api"
  formPath="/dynamic/lc_event/form"
  dateFieldName="eventDate"
  :defaultQueryParams="{ deptId: '100' }"
/>
```

### 5.3 路由跳转模式
```html
<lc-calendar
  tableName="lc_task"
  formPath="/dynamic/lc_task/form"
  formOpenType="router"
  dateFieldName="dueDate"
/>
```

## 6. 后端数据接口约定

### 6.1 物理表模式
- 元数据加载：`GET /lowCode/model/column/simple?tableName={tableName}`
- 月度数据查询：`GET /lowCode/data/{tableName}/list?pageNum=1&pageSize=1000&{dateFieldName}_start=YYYY-MM-DD&{dateFieldName}_end=YYYY-MM-DD`

### 6.2 数据服务模式
- 月度数据查询：`POST /api/lc/data-service/{serviceCode}`，请求体包含 `page`、`perPage`、`{dateFieldName}_start`、`{dateFieldName}_end` 及传入的 `defaultQueryParams`

### 6.3 返回值要求
- 返回的数据行中必须包含 `dateFieldName` 所指定的日期字段，组件取该字段值的前10位（YYYY-MM-DD 格式）进行按日分组。
- 建议后端在对应表中建立日期字段索引以优化范围查询性能。

## 7. 注意事项
- `tableName` 和 `serviceCode` 至少填写一个，否则组件无法加载数据。
- 切换月份时会重新请求当月全部数据（分页大小为 1000），若单月数据量极大，建议通过 `defaultQueryParams` 缩小范围或与服务端约定合理的分页上限。
- 表单页需支持 `mode` 和 `id` 两个 Query 参数：`mode=add` 用于新增、`mode=view&id=xxx` 用于查看详情。

## 8. 组件文件路径
```
huidiandian-ui/src/components/lowCode/LcCalendar.vue
```',

'0', 11, 'admin', NOW(), 'admin', NOW(), '日历数据展示组件',
'NONE', NULL, NULL, NULL, 'main', '0');
