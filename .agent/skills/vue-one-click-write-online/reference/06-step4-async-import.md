### 第四步：原生 Vue 代码实现与 API / SQL 数据服务整合（🚨 门禁 G2/G3）

> **[G2 GATE]** 编写 Vue 代码前，必须已通过 G1+G0（需求来自提示词），且元数据白名单已在提示词指定目标库查询完成（或已注入）。
> **[G3 GATE]** 编写 SQL 前，必须已通过 G3：**字段审计通过**（所有表名/物理列名已在白名单中确认），禁止臆造列。

#### 3.1 异步数据加载规范

#### 3.1.0 远程联邦编译 import 与白名单（CRITICAL — 先于一切编码）

> 动态页 `vue_source` 会经 `lowcode-build-service` 编译为联邦模块。**编写任何 `<script setup>` 前必须先遵守约束 18。**  
> 口诀：**只 import `vue` / `vue-router` / `echarts` / `element-plus` / `@element-plus/icons-vue` / `@/utils/request`；其余宿主能力一律 `request({ url })` 或 `window.xxx`。**

**常用映射（禁止再写 @/api 封装 import）**：

| 场景 | ✅ 正确写法 | ❌ 禁止写法 |
|------|------------|------------|
| HTTP 请求 | `import request from '@/utils/request'` | `import { xxx } from '@/api/...'` |
| 当前用户 | `await request({ url: '/getInfo', method: 'get' })` | `import { getInfo } from '@/api/login'` |
| 模型权限 | `request({ url: '/lowCode/modelRole/currentUserInfo/' + modelId, method: 'get' })` | `import { getCurrentUserPermission } from '@/api/lowCode/modelRole'` |
| 分类树 | `request({ url: '/system/categoryTree/tree', method: 'get', params: { categoryType } })` | `@/api/system/categoryTree` |
| 模型列表/详情/CRUD | `request({ url: '/lowCode/data/' + tableName + '/list', method: 'get', params })` | 自写查该表的数据服务 |
| 部门树 / 用户列表 | `'/system/dept/tree/list'`、`'/system/user/list'` | 自写查 `sys_dept`/`sys_user` 的数据服务 |
| 待办 / 消息（只读） | `'/flow/execute/toDoPage'`、`'/system/message/inbox'` | 自写 `api_native_todo` / 查 `sys_message` |
| 数据服务 | `request({ url: '/api/lc/data-service/' + code, method: 'post', data })` | `@/api/lc/dataService`；清单已覆盖时仍新建服务 |
| Pinia | `window.useUserStore?.()` / `window.__HC_STORES__?.user` | `import useUserStore from '@/store/...'` |

**落盘前自检命令（必须通过）**：

```bash
# vue_source 中不得出现以下模式（命中任一则 [STOP] 修复后再落盘）
grep -E "from '@/api/|from '@/store/|from '@/stores/" <vue文件>
```

#### 3.1.1 异步加载与 loading（原 3.1 细则）

* 统一导入 API 请求工具 `import request from '@/utils/request';`（**唯一允许的 `@/` 工具路径**）。
* 页面数据加载**必须在 `onMounted` 中发起**，顺序为：先加载字典/下拉依赖数据（如 `/system/categoryTree/tree`），后加载主列表/主表单数据。
* **[CRITICAL — 下拉框动态绑定]**：对于分类/字典类型字段（如 `status`、`category_id`），必须在 `onMounted` 中请求 `/system/categoryTree/tree` 获取选项数组并赋给 `ref([])`，在 `<el-select>` 中通过 `v-for` 渲染。**严禁在 template 中硬编码静态 `<el-option>` 选项**。
* 所有异步请求必须包裹 `loading` 状态，使用 `ref(false)` 控制 `v-loading` 或 `ElLoading`，请求结束（含异常）时统一关闭。
* 错误处理统一使用 `ElMessage.error(err.message || '操作失败')` 弹出提示，**禁止** `console.error` 替代用户提示。
