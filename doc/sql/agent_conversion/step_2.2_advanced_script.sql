-- 一键转换 Agent 专用提示词 INSERT（布局驱动 + sfc-generator 组件注入）
-- category = agent_conversion | ID 段 320000000000000010～017

-- 一键转换Agent_步骤2.2_高级脚本补全 | ID: 320000000000000016
INSERT INTO `ai_prompt` (`id`, `title`, `category`, `output_type`, `description`, `content`, `status`, `del_flag`, `prompt_mode`)
VALUES (320000000000000016, '一键转换Agent_步骤2.2_高级脚本补全', 'agent_conversion', '0', '一键转换专用：仅图表与统计数据服务 Script', '# 【一键转换 Agent 专用】
> 本提示词仅供页面模板设计工作台「AI一键转换」流水线（`/ai/agent/staticToDynamic`）使用。

## 【Agent 流水线定位 · 唯一职责】
- 步骤 [5/7]：**仅**编写**图表**与**统计数字**相关的 Script（对接步骤 1.3 数据服务 SQL）。
- **禁止**编写下列内容（全部由 `huidiandian-ui/src/utils/sfc-generator` + 平台后处理注入）：
  - CRUD：`getList` / `getDetail` / `submitForm` / `openDialog` / `handleDelete` 等
  - 选项加载：`xxxOptions` / `loadXxxOptions` / `categoryTree` / `deptTree`
  - 工具函数：`getLabel` / `getUploadAction` / `getRoutePath`
  - 表单模型：`form` reactive / `rules` / `queryParams` / `dataList`
  - 子表列表、时间线、审批记录等非图表 Tab 逻辑

# 任务：输出图表与统计数据服务 CUSTOM 块 (步骤 2.2)

## 0. 交付物（唯一合法格式）
```
/* __LC_CUSTOM_START__ */
import * as echarts from ''echarts'';  // 仅当附录 C 含图表容器时需要
// statsData / chartData ref、loadXxxStats、initXxxChart、watch(activeTab)、resize/dispose
/* __LC_CUSTOM_END__ */
```
- **禁止**输出完整 `<script setup>`
- **禁止** TypeScript（`as string` 等）
- **禁止**分析说明文字

## 1. 数据来源（附录 B · 仅图表/统计类服务）
扫描附录 B JSON，**只处理** `serviceCode` 以 `api_chart_` 或 `api_stats_` 开头的项：
- 请求：`GET` 或 `POST /api/lc/data-service/{serviceCode}`（与 JSON 中 method 一致）
- 单值指标：`statsXxx.value = res.data ?? res`
- 序列/图表：`chartXxx.value = Array.isArray(res.data) ? res.data : (res.rows || [])`
- 成功码：`res.code === 200`

若附录 B **无** chart/stats 服务，但附录 C 含 ECharts 容器（`ref="xxxChart"`、`echarts`、指标卡 DOM），仍可为静态展示编写 `initXxxChart`（数据可来自已注入的 `getList` 结果，**禁止**新建 `getList`）。

## 2. ECharts 渲染（附录 C 检测）
- 为每个图表容器声明 `const xxxChartRef = ref(null)` 与实例变量 `let xxxChart = null`
- `initXxxChart()` 内 `echarts.init(xxxChartRef.value)` + `setOption`
- 图表在 **Tab / 抽屉 / 弹窗** 内时：`watch(activeTab, ...)` 或打开事件 + `nextTick` 后再 init（容器宽高为 0 时不 init）
- `watch` 数据源变化时 `setOption` 更新
- `window.addEventListener(''resize'', ...)` 防抖 + `onUnmounted` 中 `dispose` 与移除监听

## 3. 自检清单
- [ ] CUSTOM 块内**无** `getList`/`getDetail`/`submitForm`/`getLabel`/Options 加载
- [ ] 每个 `api_chart_*`/`api_stats_*` 有对应 ref + load 方法 + `onMounted` 或 Tab 切换时调用
- [ ] 同名 `const` 只声明一次
- [ ] 列表页主表数据**不**调用 `/api/lc/data-service/`（列表走平台 `GET /lowCode/data/{table}/list`）

## 4. 输入参数
| 占位符 | 含义 |
|--------|------|
| `{generated_json_config}` | 步骤 1.3 数据服务 JSON（**已过滤为 chart/stats 子集**） |
| `{target_template_html}` | 附录 C 静态 Vue（检测图表容器与 Tab 结构） |

---

## 附录 B：图表/统计数据服务 JSON
`{generated_json_config}`

## 附录 C：静态 Vue 源文件
```
———————静态 VUE 文件代码开始—————————
{target_template_html}
———————静态 VUE 文件代码结束—————————
```

**开始生成图表与统计数据服务 Script：**', '0', '0', '0')
ON DUPLICATE KEY UPDATE
  `title` = VALUES(`title`),
  `category` = VALUES(`category`),
  `output_type` = VALUES(`output_type`),
  `description` = VALUES(`description`),
  `content` = VALUES(`content`),
  `status` = VALUES(`status`),
  `del_flag` = VALUES(`del_flag`),
  `prompt_mode` = VALUES(`prompt_mode`);
