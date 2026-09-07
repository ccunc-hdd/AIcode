## 工作流（Warm-Flow 审批流）

> **与约束 14 的边界**：约束 14 针对「待办汇总 / 消息收件箱」类**只读入口页**，禁止在其上办理审批。本节针对**绑定业务模型的列表页 / 详情页**，模块已启用工作流时**必须**接入完整审批闭环。

### 何时启用

| 条件 | 动作 |
|---|---|
| 提示词 `module_comment` 含 **「是否已启用工作流：已启用」** | 必须接入 |
| 或 `sys_lc_model_table.is_workflow_enabled = '1'` | 必须接入 |
| 含 **「未启用」** 或未声明 | **禁止**生成审核记录/流程图/提审按钮 |

### 权威参考（编写前 Read）

- **详情 / 表单页**：`huidiandian-ui/src/utils/sfc-generator/builder/pc-form.js`  
  - 模板：`buildViewModeShell`（查看 Tabs）  
  - 脚本：`buildViewLayoutScriptBlock`（`showViewTabs`、`loadInstanceId`、`handleSubmitReview` 等）
- **列表页**：`huidiandian-ui/src/utils/sfc-generator/builder/pc-list.js`  
  - `audit_status` 列、查询筛选项、批量提审 / 审核跳转

> **注意**：第 2.1 节「流程/拓扑」指 VueFlow **业务画布**；本节指 Warm-Flow **审批流**，二者不可混用。

### 全局组件（禁止 import）

`LcAuditRecord`、`LcFlowChart` 已在 `main.js` 全局注册，模板中**直接使用标签名**，**禁止**：

```js
import LcAuditRecord from '@/components/...'  // ❌
<lc-form />                                   // ❌ 本 Skill 禁 lc-*
<el-timeline> 假审批记录                       // ❌
```

### 详情页最小结构（查看态 `mode=view` 且有 `id`）

1. **`showViewTabs`**：`isViewMode && currentId && isWorkflowEnabled`（有 `id` 无 `mode` 时 `currentMode` 默认 `view`，对齐 `pc-form.js`）
2. **Tabs**：基础信息 | 审核记录（`<LcAuditRecord :instance-id="instanceId" />`）| 流程图（`<LcFlowChart :instance-id="instanceId" />`，Tab 激活时再渲染）
3. **底部**：`audit_status` 为待提交时显示「提交审核」；未在审核中且有权时显示「修改」
4. **审批面板**：有待办 `taskId` 时显示意见框 + 通过 / 驳回
5. **`audit` 模式**：列表跳转 `?mode=audit&id=...&instanceId=...`；可复用审批面板，必要时在 Tabs 外保留审核记录区

**核心接口**（均 `request({ url, method, params|data })`）：

```js
// 加载实例
GET /api/lc/flow/instanceId  params: { tableName, recordId }
// 匹配当前用户待办（businessId = `${modelId}:${recordId}`）
GET /flow/execute/toDoPage   params: { pageNum: 1, pageSize: 999 }
// 提审 / 办理
POST /api/lc/flow/submit     data: { modelId, recordId }
POST /api/lc/flow/approve    data: { taskId, modelId, recordId, message }
POST /api/lc/flow/reject     data: { taskId, modelId, recordId, message }
```

**`audit_status` 语义**（列表列、按钮显隐共用）：

| 值 | 含义 | 常见 UI |
|---|---|---|
| `0` / 空 | 待提交 | 可编辑、可提审 |
| `1` | 审核中 | 只读；审核人可办理 |
| `2` | 已通过 | 只读；一般不可再改 |
| `3` | 已驳回 | 视权限可修改后重提 |

### 列表页要点（启用工作流时）

- 表格增加 **审核状态** 列（`el-tag` 映射上表）
- 查询区增加 **审核状态** 下拉（`queryParams.audit_status`）
- 工具栏：**批量提审**（勾选 `audit_status` 待提交）、**批量审核**（勾选审核中，跳转详情 `mode=audit`）
- 行操作：**提交审核** / **审核** 按 `audit_status` 与 `modelPerm.canEdit` 控制
- 跳转详情：`router.push(getRoutePath(routePath + '?id=' + row.id + '&mode=view'))`；审核：`mode=audit` 并带 `instanceId`（若有）

### 反模式

- ❌ 模块未启用工作流却生成 Tabs / 假 timeline  
- ❌ 用数据服务查流程表代替 `/api/lc/flow/*`  
- ❌ 待办汇总页调用 approve/reject（见约束 14）  
- ❌ 参考已有 Vue 抄工作流（须按 `pc-form.js` / `pc-list.js` 生成器逻辑手写）

---

17. **禁止参考已有页面结构编写新页面（CRITICAL — 唯一需求来源原则）**：
    * **[核心禁令]** 编写新页面或改造已有页面时，**绝对禁止读取、参考、模仿或复制项目中任何已有 Vue 页面**（包括但不限于：工作门户、列表页模板、仪表板、表单页等任何 `.vue` 文件）的 DOM 结构、布局方案、组件排列方式或 CSS 样式。
    * **[唯一合法需求来源]** 页面布局和功能的**唯一权威来源是用户提示词中的功能需求说明**（本 Skill **不读** `pageList.md`）。AI 必须严格按提示词中的功能点、布局与交互说明从零设计。
    * **[正确做法]** 在编写页面代码时，AI 应该：
      - 逐条阅读用户提示词中的功能需求说明
      - 根据需求描述中的关键词（如"列表"、"表单"、"统计卡片"、"图表"等）独立设计 `<template>` 结构
      - 使用 Element Plus 标准组件和项目自定义组件（除 `lc-*` 外）组装 UI
      - 自行设计 CSS 样式，不照搬任何已有页面的样式方案
    * **[违规识别]** 以下行为均属违规，必须严格避免：
      - 在编写代码前读取其他 `.vue` 文件"作为参考"
      - 复制已有页面的 `<template>` 结构只修改字段名
      - 照搬已有页面的布局骨架（如侧边栏+主内容区比例、卡片排列方式等）
      - 参考已有工作门户的统计卡片样式来设计新页面

18. **远程联邦编译 import 约束（CRITICAL — 动态页发布必遵守）**：
    * **背景**：`sys_lc_page_source.vue_source` 经 `lowcode-build-service` 远程编译为联邦模块（`remoteEntry.js` + `page.js`）后加载。**构建容器内不存在宿主 `@/api/*`、`@/store/*` 等路径**；未在白名单中的 `@/` import 会被编译器注释掉，运行时出现 `xxx is not defined`（如 `getInfo is not defined`）。
    * **[ALLOWED — 仅允许以下 import 写法]**：
      - `import { ref, computed, onMounted, ... } from 'vue'`
      - `import { useRouter, useRoute } from 'vue-router'`
      - `import * as echarts from 'echarts'`（或 `import echarts from 'echarts'`）
      - `import { ElMessage, ElMessageBox, ... } from 'element-plus'`
      - `import { User, Plus, ... } from '@element-plus/icons-vue'`
      - `import request from '@/utils/request'`（编译期映射为 `window.__HC_REQUEST__`）
    * **[FORBIDDEN — 绝对禁止]**：
      - `import ... from '@/api/*'`（含 `@/api/login`、`@/api/lowCode/*`、`@/api/system/*` 等）
      - `import ... from '@/store/*'`、`import ... from '@/stores/*'`
      - `import ... from '@/components/*'`（应使用全局组件 `window.FileUpload` 等，或 Element Plus 原生组件）
    * **[REQUIRED — 接口调用统一经 request]**：凡宿主 API 封装（原 `@/api/xxx.js`），一律改为：
      ```js
      const res = await request({ url: '/实际路径', method: 'get' | 'post', data, params })
      ```
      `request` 返回体已是 `{ code, msg, user, data, ... }`（与 axios 拦截器一致），**禁止**再 `.data.data` 除非接口本身嵌套。
    * **[REQUIRED — 获取当前登录用户]**（门户/按企业过滤等场景）：
      ```js
      // ✅ 推荐：直接调 getInfo（禁止 import @/api/login）
      const infoRes = await request({ url: '/getInfo', method: 'get' })
      const user = infoRes?.user || {}
      const userId = user.id
      const enterpriseId = user.unitId || user.deptId
      ```
      ```js
      // ✅ 备选：无需 import，使用宿主全局 store（仅读取，不写 store 逻辑）
      const userStore = window.useUserStore?.()
      if (userStore && !userStore.id) await userStore.getInfo()
      const userId = userStore?.id
      ```
      ```js
      // ❌ 禁止 — 远程编译后会注释 import，运行时报 getInfo is not defined
      import { getInfo } from '@/api/login'
      const infoRes = await getInfo()
      ```
    * **[REQUIRED — 模型按钮权限]**：见约束 16，使用 `request({ url: '/lowCode/modelRole/currentUserInfo/' + modelId, method: 'get' })`。
    * **[REQUIRED — 数据服务]**：`request({ url: '/api/lc/data-service/' + code, method: 'post', data: params })`。
    * **[SELF-CHECK]** 落盘 `vue_source` 前全文检索：`from '@/api/`、`from '@/store/` 出现次数必须为 **0**。

---
