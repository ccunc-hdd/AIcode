# 页面绑定路由路径规范说明

本文约定低代码动态页的 **绑定路由路径（`routePath`）** 如何生成、注册、访问与在页面内跳转引用，供发布、菜单、预览、AI 优化与业务页跳转统一遵循。

---

## 1. 概念

| 术语 | 含义 |
|------|------|
| **绑定路由路径 `routePath`** | 页面发布时写入 `sys_lc_page_registry.route_path` 的规范路径，是页面在系统中的唯一访问标识之一 |
| **注册表 `page_registry`** | 用 `route_path` 反查远程产物、当前版本；前端动态路由守卫按此加载页面 |
| **访问 URL** | 浏览器实际地址，可能在 `routePath` 外再套终端/子应用前缀（见 §5） |
| **子系统节点 `nodeId`** | 分类树中的子系统节点（`sys_category_tree`），模型通过 `categoryId`、页面通过 `pageCategory` 挂靠其上 |
| **节点下页面** | 该子系统作用域内全部动态页：① 节点下各模型的页面；② 仅挂 `pageCategory`、不属具体模型的独立页（含工作门户） |
| **详情页路由列表** | AI/提示词中「页面名(`/dynamic/...`)」白名单（占位 `{target_node_detail_templates}`），跳转须优先从此选取 |
| **节点页面目录** | 同子系统已有动态页名称清单（占位 `{target_node_modules_templates}`），**仅名称、不含路由**；路由以详情列表或按 §3 规则自算 |

发布对话框中的「绑定路由路径」字段由系统按规则自动生成，前端展示为只读。

---

## 2. 节点下的页面路由

「当前子系统」由 `nodeId`（或页面的有效分类 ID）确定：有 `modelId` 时取模型的 `categoryId`，否则取页面的 `pageCategory`。节点下页面分两类归属，**路由 `subCat` 段随归属不同**。

### 2.1 页面归属与 `pageCategory` / `modelId`

| 归属 | 绑定字段 | 典型场景 | 路由 `subCat` |
|------|----------|----------|---------------|
| **模型页** | `modelId` = 模型 ID；通常同时有 `pageCategory` = 模型所属节点 | 列表/详情/管理页挂在某业务表下 | **模型物理表名** `modelTableName`（如 `lc_jcxxtbjd`） |
| **节点独立页** | `pageCategory` = `nodeId`，且 `modelId` 为空（或不属于本节点下已有模型） | 工作门户、跨模块看板、节点级入口页 | **节点 ID 字符串** `String(pageCategory)` |
| **工作门户页** | 节点 `nodeValue=work_portal` 时，该分类下**全部**动态页进入详情路由白名单（不限「数据详情」功能类型） | 门户跳转各业务页 | 仍按上两行各自规则算 `subCat` |

创建页面时（AI 子系统建页）：

- `type=sys` 且能匹配到「模块」级归属 → 绑 `modelId` + 模型的 `categoryId`
- 匹配不到或非模块级 → 只绑 `pageCategory = nodeId`
- `type=module` → `modelId = nodeId`（此处 nodeId 实为模型 ID），`pageCategory = model.categoryId`

### 2.2 节点作用域内如何枚举页面与路由

**A. 按模型展开（节点 → 模型 → 页面）**

```text
models = 查询 categoryId = nodeId 的模型表（按 orderNum）
对每个 model:
  pages = pageType=dynamic 且 modelId = model.id
  每页路由 = /dynamic/{model.tableName}/{pageCode}
           （mobile → /mobile/dynamic/...）
```

**B. 节点直挂独立页**

```text
nodePages = pageType=dynamic 且 pageCategory = nodeId
独立页 = 过滤掉 modelId 已在本节点模型集合中的页（避免与 A 重复）
每页路由 = /dynamic/{pageCategoryId}/{pageCode}
         （无 modelTableName 时；后端兜底同此）
```

**C. 提示词注入差异**

| 占位符 | 范围 | 是否含路由 |
|--------|------|------------|
| `{target_node_modules_templates}` | A 的页面名按模块分组 + B 的「其他独立页面」名称 | **否**（仅名称） |
| `{target_node_detail_templates}` | 非门户：各模型下 **数据详情** 功能类型页 + 节点直挂且未落入已枚举模型的详情页；门户：该 `pageCategory` 下全部动态页 | **是**：`页面名(/dynamic/{subCat}/{pageCode})` |

详情列表中 `subCat` 算法（与发布一致）：

```text
subCat = modelTableName
      || String(pageCategory)
      || String(nodeId)   // 提示词侧最后兜底；发布后端无表名/分类时用 common
```

### 2.3 节点下路由正例

假设子系统节点 `nodeId=9844`，下挂模型表 `lc_jcxxtbjd`：

| 页面 | 绑定 | `routePath` |
|------|------|-------------|
| 信息报送列表 `xxbsjd_9844_0` | modelId→`lc_jcxxtbjd` | `/dynamic/lc_jcxxtbjd/xxbsjd_9844_0` |
| 信息报送详情 `xxbsjdxqy_9844_1` | 同上，功能类型=数据详情 | `/dynamic/lc_jcxxtbjd/xxbsjdxqy_9844_1` |
| 节点工作台 `gzt_xxxx` | 仅 `pageCategory=9844`，无 modelId | `/dynamic/9844/gzt_xxxx` |
| 上表详情·移动端 | 同上模型，`terminalType=mobile` | `/mobile/dynamic/lc_jcxxtbjd/xxbsjdxqy_9844_1` |

提示词详情白名单行示例：

```text
信息报送详情(/dynamic/lc_jcxxtbjd/xxbsjdxqy_9844_1)
节点工作台(/dynamic/9844/gzt_xxxx)
```

### 2.4 节点相关约束

1. **跳转只用本节点白名单**：优化/解包改跳转时，路径必须来自当前 `nodeId` 渲染出的 `{target_node_detail_templates}`（或插入面板按模块查出的同源路由），禁止抄其他子系统的 `pageCode` 或表名段。  
2. **勿把节点 ID 当表名**：模型页必须用物理表名作 `subCat`；仅独立页才允许 `subCat=pageCategory`（数字 ID）。  
3. **目录名 ≠ 可跳转路由**：`{target_node_modules_templates}` 只有中文名，写 `router.push` / `linkPath` / `formPath` 前须换成 §2.2 算出的完整路径或详情列表中的括号内路径。  
4. **同一 pageCode 跨节点**：`pageCode` 应全局可区分（建页时带时间戳后缀）；冲突校验以整条 `route_path` 为准，不是仅 `pageCode`。  
5. **插入面板**：按所选 **模块** `listPageSource({ modelId })` 组装路由，`subCat = modelTableName || tableName || pageCategory || 'default'`，与发布弹窗同源；节点独立页若不在模块下，不会出现在该面板的模块路由组里，须用详情白名单或按 `pageCategory` 自算。

---

## 3. 规范路径格式（写入注册表的干净路径）

### 3.1 标准形态

```
/{terminal?}dynamic/{subCat}/{pageCode}
```

| 段 | 取值 | 说明 |
|----|------|------|
| `terminal?` | 空 或 `mobile/` | PC 无前缀；移动端固定 `mobile/` |
| `dynamic` | 字面量 | 动态页标识；路由守卫仅对含 `/dynamic/`（或 `/mobile/dynamic/`）的路径做注册加载 |
| `subCat` | 见下表 | 业务分类段（节点下模型页 vs 独立页见 §2） |
| `pageCode` | 页面编码 | 与 `sys_lc_page_source.page_code` 一致 |

**`subCat` 推导优先级（与发布后端一致）：**

1. 有模型且 `modelTableName` 非空 → 物理表名（如 `lc_jcxxtbjd`）
2. 否则若有 `pageCategory` → 分类 ID 字符串（节点独立页常见）
3. 否则 → `common`
4. 前端发布弹窗兜底：无表名时用 `default` / `module`（预览侧），后端缺省仍为 `common`——**以注册表最终落库值为准**

### 3.2 正例 / 反例

| 场景 | `routePath`（注册表） |
|------|----------------------|
| PC + 模型表 `lc_order` + 页码 `list` | `/dynamic/lc_order/list` |
| PC + 详情页 `xxbsjdxqy_9844_1` | `/dynamic/lc_jcxxtbjd/xxbsjdxqy_9844_1` |
| 移动端同页 | `/mobile/dynamic/lc_jcxxtbjd/xxbsjdxqy_9844_1` |
| 无模型、挂节点 `9844` | `/dynamic/9844/{pageCode}` |
| 完全无分类兜底 | `/dynamic/common/{pageCode}` |

禁止写入注册表：

- 缺少前导 `/`（后端会自动补 `/`，前端生成时也应自带）
- 带查询串：`/dynamic/xxx/yyy?mode=edit`（`?` 及之后不属于 `routePath`）
- 带工作模式/子应用外壳：`/dev/...`、`/portal/...`、`/app/{appId}/...`（这些只出现在浏览器 URL，不进 `route_path`）
- 臆造 `subCat` 或与模型表名不一致的路径（跳转白名单与发布规则必须同源）

---

## 4. 生成与发布

### 4.1 前端生成（发布弹窗 / 预览）

```text
routePath = `/dynamic/${modelTableName || pageCategory || 'default'}/${pageCode}`
若 terminalType === 'mobile'：
  routePath = `/mobile` + routePath
```

（动态页管理列表无 `pageCategory` 时常用 `default`；一键编写页用 `modelTableName || pageCategory`。预览侧个别入口用 `module` 作无表名兜底。）

预览打开时，若存在 `sessionStorage['App-Id']`，仅在 **浏览器跳转 URL** 上再加 `/app/{appId}` 前缀，**不改变**已绑定的 `routePath`。

### 4.2 后端校验与兜底

`SysLcDynamicPageServiceImpl.validatePublishParams`：

1. 空路径时按 §3.1 自动推导并写回 DTO  
2. 不以 `/` 开头则补 `/`  
3. **全局唯一**：`selectByRoutePath` 若命中其他页面所有者 → 拒绝发布（「路由路径已被其他页面占用」）  
4. 同一页面重复发布可保留原 `routePath`

套件安装/表名替换时，`route_path` 中的表名段须随 `tableNameMapping` 同步替换。

### 4.3 产物分类目录（构建用，≠ routePath）

发布构建使用：

```text
category = {appBase}{termPart}/{subCat}
appBase  = 非 master 数据源 → appId，否则 main
termPart = mobile → /mobile，否则空
```

该路径用于模块产物落盘，与注册表 `route_path` 分工不同，勿混用。

---

## 5. 访问 URL 与路由解析

### 5.1 浏览器完整路径层

```text
[/app/{appId}] [/dev|/user-mode|/portal] {routePath} [?query]
```

| 前缀 | 作用 | 查注册表前是否剥离 |
|------|------|-------------------|
| `/app/{appId}` | 多租户子应用 | 是 |
| `/dev`、`/user-mode`、`/portal` | 工作模式外壳 | 是 |
| `{routePath}` | 注册表键 | 保留 |
| `?id=&mode=&_version=` | 业务/版本参数 | 查库前去掉 `?` 后部分 |

守卫实现：`dynamicPageGuard.js` 将 `to.path` 规范为干净 `requestRoute` 后请求：

```http
GET /api/lowcode/page/registry?route={requestRoute}&version={可选}
```

### 5.2 加载顺序

1. 本地 `views/pc|mobile/dynamic/**/*.vue` 命中 → 直接注册路由组件  
2. 否则按注册表 `remoteUrl` 加载 Module Federation 远程页  
3. 均无 → 提示「页面不存在」

移动端设备访问 PC 动态路径时，自动把 `/dynamic/` 改写为 `/mobile/dynamic/`。

### 5.3 菜单组件

路径含 `/dynamic/` 的菜单项，组件固定为 `lowCode/dynamicPage/renderer`，由动态守卫真正挂载页面；`menu.path` 使用与注册表一致的 `routePath`。

---

## 6. 页面内跳转与绑定引用

### 6.1 权威白名单（AI / 需求插入）

提示词占位 `{target_node_detail_templates}` / `{detail_templates}` 格式：

```text
页面显示名(/dynamic/{subCat}/{pageCode})
```

规则：

- **跳转详情优先使用该列表中的路径**，禁止自造 `/dynamic/...`
- 列表范围与 `subCat` 算法见 **§2**（按当前 `nodeId` 枚举）
- 插入面板「页面名(路由路径)」与上述格式一致；按模块拉取时见 §2.4 第 5 条
- `{target_node_modules_templates}` 只有页面名，不能当路径用

### 6.2 列表打开表单（`formPath` / `openForm`）

`createLcListRuntime` / `LcList` 约定：

| `formPath` 取值 | 行为 |
|-----------------|------|
| 空 | 优先自定义详情路由；否则默认 `/dynamic/{tableName}/form` |
| 不含 `/` 的表名 | 包装为 `/dynamic/{表名}/form` |
| 完整 `/dynamic/...` | 原样使用（可含 `:mode` / `:id` 占位） |

打开方式 `formOpenType`：

- `dialog`：路径去掉 query，交 `dynamic-renderer`
- `router`：`router.push(getRoutePath(path))`（自动补 `/app/{appId}`）
- `_blank`：`window.open` 同路径

无 `?` 时自动补 query：

- `add` → `?mode=add`
- 有行 id → `?id={id}&mode={mode}`

### 6.3 解包页脚本跳转

解包后无声明式 `lc-button.link`，页面级方法可使用：

```js
router.push(getAppPath('/dynamic/{subCat}/{pageCode}?id=' + row.id + '&mode=view'))
// 或 router.back()
```

`getAppPath` / 列表内 `getRoutePath`：有 `App-Id` 时补 `/app/{appId}`，注册表路径本身仍不带该前缀。

### 6.4 Query 约定（常用）

| 参数 | 含义 |
|------|------|
| `id` | 业务主键 |
| `mode` | `add` / `edit` / `view` / `audit` / `copy` 等 |
| `_version` | 指定预览/加载某一发布版本（可选） |

表单页从 `route.query` 读取 `id`/`mode` 时，仅当当前 path 属于动态页语境（含 `/dynamic/`）时采纳路由 query（与 sfc-generator 行为一致）。

---

## 7. 约束清单（CRITICAL）

1. **唯一性**：同一 `route_path` 不得绑定到不同页面所有者（pageCode + terminal + model/category）。  
2. **干净路径入库**：注册表只存 §3 形态；前缀与 query 只用于访问层。  
3. **跳转同源**：业务跳转、AI 补丁、`linkPath`/`formPath` 须来自**当前节点**已发布/白名单路径（§2），禁止臆造 `pageCode` 或表名段、禁止跨子系统抄路径。  
4. **终端一致**：PC 页勿链到 `/mobile/dynamic/...`（除非明确做跨端跳转）；移动端守卫会改写 PC 动态路径。  
5. **改表名必改路径**：模型/套件重命名后同步 `route_path` 与菜单 `path`，否则注册查不到页。  
6. **勿把构建 category 当路由**：`main/lc_xxx` 一类构建目录不是浏览器 path。  
7. **测试发布**：`isTest` 仍占用同一 `routePath` 槽位逻辑，冲突规则与正式发布相同。  
8. **节点独立页**：无 `modelId` 时 `subCat` 必须用 `pageCategory`（节点 ID），禁止误写成某个业务表名。

---

## 8. 速查

```text
# 节点下「模型页」
/dynamic/{modelTableName}/{pageCode}
/mobile/dynamic/{modelTableName}/{pageCode}

# 节点下「独立页 / 门户」（仅 pageCategory）
/dynamic/{nodeId}/{pageCode}

# 浏览器完整 URL 示例（子应用）
/app/{appId}/dynamic/{modelTableName}/{pageCode}?id=1&mode=edit

# 提示词详情白名单行
信息报送详情(/dynamic/lc_jcxxtbjd/xxbsjdxqy_9844_1)
节点工作台(/dynamic/9844/gzt_xxxx)
```

---

