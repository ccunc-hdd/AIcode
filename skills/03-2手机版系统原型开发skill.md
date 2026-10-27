# 手机版系统原型开发工作步骤与规范 · SKILL

> **一句话**：本 SKILL 规定「**开发手机版原型**」这一步怎么做——
> 以《系统详细设计说明书》里**电脑版页面的详细设计**为设计输入，按**手机版前端样式规范**逐项适配，用**与本平台手机端在线页面完全一致的技术栈**（**Vue 3 单文件组件 + Vant 4**）做出**一页一个 `.vue` 文件**的静态原型；
> 每个页面**自带手机版主框架**（资源引入 + **顶部** + **左侧菜单区域** + **底部区域**），**不靠父页面、不靠内嵌框架、不靠服务端布局继承**——因此每一页都能**单独打开、单独评审**，并**可直接粘进平台页面工作台**；
> 页面里只填 **Mock 数据**，并留下**四个可被技能识别的转换缝**，使《04-2 子系统手机版低代码开发》的「静态转动态」**在不改写正文的前提下**落到平台。
>
> **设计输入不是"重新设计一遍"**：手机版详细设计 = **电脑版页面详细设计 + 手机版样式规范**。电脑版是主体，本 SKILL 只做**版式与交互形态的适配**，不改字段、不改数据服务、不改业务流程。
>
> **前置依赖**：本 SKILL **必须在电脑版原型完成并验收之后执行**。电脑版（见本目录《03-1PC版系统原型开发skill.md》）已经交付三样东西——页面清单与 `page_code`、每页的结构（区块 / 列表 / 字段 / 模态）、四个转换缝与页顶结构；手机版逐页照这些做，**只改版式与交互形态**。
>
> **手机版的载体不是"文件名加 `.h5`"**：它是**同一个 `page_code` 下 `terminal_type='mobile'` 的另一条页面记录**（唯一键 `(page_code, terminal_type, model_id)`），落盘在 `huidiandian-ui/src/views/mobile/dynamic/<folder>/<page_code>.vue`。
>
> **本 SKILL 只做手机版**。只做电脑版的项目做完《03-1》即可停下——两个步骤**分开交付**。
>
> **适用对象**：原型开发人员、编写原型页面的 AI（有文件系统权限的本机编码 AI与平台内 AI 员工）、把原型落到平台的实施人员。

---

## 〇、开工前先记住三条（术语与纪律基石）

| # | 条 | 为什么 |
|---|---|---|
| 1 | **手机版原型页面就是"填了 Mock 数据的最终 Vue SFC（Vant 4 版）"**，不是 HTML 片段、不是 `.h5.html`、不是"另一种方言" | 当前平台手机端在线页面就是 `sys_lc_page_source.vue_source` 里的一份 **Vue SFC**（`<template>` + `<script setup>` + `<style scoped>`），由平台构建服务编译成远程模块。**本平台没有沙箱、没有 `lc.*` 运行时**（与《03-1》§3.5 同一份黑名单）。原型按同一形态写，落地时才可能"一字不改" |
| 2 | **页面自带手机版主框架，框架不是父页面**（§六） | 原型要能"单页单独打开就看到完整的顶部、左侧菜单与底部区域"。父页面 / 内嵌框架 / 服务端布局继承三条路在当前形态下都不成立（§6.1） |
| 3 | **手机版是同一 `page_code` 的另一条 `terminal_type='mobile'` 记录**，不是改文件名 | 活库已核验：`kcxxgzt_8344_0` 在 `sys_lc_page_source` 里有 **两条**记录——`pc`（id `362259429137190912`，76,475 字符）与 `mobile`（id `362279392887574528`，62,130 字符）；唯一键 `(page_code, terminal_type, model_id)` |

> **唯一口径**：本 SKILL 的数值与平台实际实现不一致时，**按平台实际实现执行**，并把出处在正文标出来。凡"平台入口 / 按钮 / 组件"都须可追溯到源码或活库；做不到就写「**当前平台无对应入口**」并给人工替代路径。
> **本次修订未能核验的事项集中列在附录 I**；正文凡引用未核验项，均就地标注「未核验」。

---

## 目录

| 章节 | 内容 |
|---|---|
| 〇 | 开工前的三条（原型即 Vue SFC / 框架自带 / 终端是另一条记录） |
| 一 | 本 SKILL 的定位与上下游 |
| 二 | **设计输入**：电脑版详细设计 + 手机版样式规范（★ 什么照搬、什么改；含**页面层级只有一级 / 二级**的口径） |
| 三 | 强制技术口径（Vue 3 SFC + Vant 4、三段形态、全局组件与 import 纪律） |
| 四 | 目录结构、命名、**终端判定与预览方式**（含设备模拟与反向验证） |
| 五 | 第 1 步 原型准备（吃透设计文件 / 建骨架 / 样式基线 / 素材） |
| 六 | 第 2 步 **手机版主框架**（★ 本 SKILL 的核心：顶部 + 左侧菜单 + 底部，怎么被页面包含） |
| 七 | 第 3 步 平台生成页面原型开发（列表 / 添加 / 修改 / 查看的手机版形态） |
| 八 | 第 4 步 在线页面原型开发（看板 / 门户端）＋ **生成页面**的观感与验收基线（通用工作台 / 角色工作门户 / 资源分配工作台，§8.1 / §8.3 / §8.4） |
| 九 | 第 5 步 手机版与电脑版的差异台账与回改规则 |
| 十 | 第 6 步 Mock 数据与交互（含**原型页面里不该有的东西**） |
| 十一 | 第 7 步 转换缝（★ 能"零改写正文"落到系统的关键） |
| 十二 | 第 8 步 样式与观感（移动端视觉规范、两区布局、触控与滚动） |
| 十三 | 第 9 步 交付前排查与静态扫描 |
| 十四 | 原型阶段的验收清单（门禁） |
| 十五 | 常见错误与排查 |
| 十六 | 原型落地到系统（复制清单、工作台粘贴条件、编译发布） |
| 附录 A | 一页纸检查表（= §十四 门禁的浓缩版） |
| 附录 B | 与当前平台资产的对应关系 |
| 附录 C | 手机端能力速查（可用依赖 / 必用真库 / 做不到的事） |
| 附录 D | 禁用清单（写进去就编译不过 / 落地必返工） |
| 附录 E | **一个完整样例（含手机版主框架，可整页照抄）** |
| 附录 F | **手机版主框架代码块（照抄）** |
| 附录 G | 依赖与资源清单 |
| 附录 H | **手机版原型基础样式表（每页 `<style scoped>` 末尾原文照抄）** |
| 附录 I | 本次核验记录与**未能核验项** |

---

## 一、本 SKILL 的定位与上下游

### 1.1 在五步作业中的位置

| 阶段 | 规范文档 | 产出物 | 本 SKILL 的关系 |
|---|---|---|---|
| ① 系统需求分析 | `01系统需求分析skill.md` | 《系统需求分析说明书》+ 四张表 | 间接输入（术语、角色、流程） |
| ② 系统详细设计 | `02系统详细设计skill.md` | 七份设计文件（页面清单与逐页详细设计，**§6.7 终端适配**给出手机版口径） | **本 SKILL 的直接输入**（经 §二 转换） |
| ③ 电脑版原型开发 | `03-1PC版系统原型开发skill.md` | PC 版 `pages/*.vue` + `subpages/*.vue`（每页自带主框架 + Mock + 四缝） | **本 SKILL 的前置产物**：逐页照其结构与缝 |
| **③′ 手机版原型开发** | **本 SKILL** | **`03-前端页面代码/mobile/pages|subpages/{pageCode}.vue`**（每页自带手机版主框架 + Mock + 四缝） | **本 SKILL 的范围** |
| ④ 子系统手机版低代码开发 | `04-2子系统手机版低代码开发skill.md` | 平台资产：`terminal_type='mobile'` 的页面记录 / 数据服务 / 菜单 / 权限 | **直接消费本 SKILL 的 `.vue` 文件与转换缝**（§十六） |
| ⑤ 子系统功能测试 | `05子系统功能测试skill.md` | 测试报告 | 按手机版原型逐页比对观感与交互 |

### 1.2 与其它文档 / 资产的关系

| 文档 / 资产 | 职责 | 与本 SKILL 的边界 |
|---|---|---|
| **本 SKILL** | 手机版原型阶段：页面写成什么形态、放哪里、主框架怎么被包含（**底部 + 左侧**两区）、转换缝怎么留、怎么用手机模拟预览、怎么自检 | — |
| **`03-1PC版系统原型开发skill.md`** | PC 版原型；**本 SKILL 的结构基线**。凡与 PC 版**完全相同**的规则（三段形态、Mock 数据纪律、四个缝的标记、无空按钮、模态关闭刷新、`LC_DYNAMIC_*` 之外的技术红线、静态扫描脚本骨架），本 SKILL **直接指向它**，不重述 | 本 SKILL 不重复定义 PC 版；只写手机版**不同的地方** |
| `02系统详细设计skill.md` | 上游设计；**§6.7「终端适配：手机版页面设计」**是本 SKILL 的适配口径来源；§六.7 的页面清单给出终端列 | 不重新设计页面 |
| `手机版前端技术栈参考文件.txt`（＝页面设计引擎**「自动编写页面手机版」提示词模板**，即 `ai_prompt` id **115**，6,070 字符，已逐字核对一致） | 依赖清单、Vant 组件调用规范、SEO 要求、交互要求、五条红线 | 与它冲突时**以仓库为准**（§3.5 已列出入出口径） |
| `前端技术栈参考文件.txt`（＝**「自动编写电脑版」提示词模板**，`ai_prompt` id 129） | 电脑版口径；手机版与之**不是同一套**（见 §2.4 对照表） | 电脑版页面照它写，手机版页面照手机版那份写 |
| `04-2子系统手机版低代码开发skill.md` | 直接下游，消费本 SKILL 的产物 | ⚠️ **该文档当前仍写在上一代平台上**（`.h5` 后缀、`/page/design/mobile`、`syncMobileMenu`、`linkPageId`、`lite-admin/lite-admin-front`、`public/lc-libs/`、沙箱）。**其第 1 步的接口表与附录 B 全部要重写**；本 SKILL 的缝标记与它**兼容**（同名标记），但接口口径要等它修订后对齐——见 §1.4 |
| `低代码开发主要操作步骤和功能说明.txt`、`智能开发平台POC操作手册.txt` | 入口与操作路径 | 入口一律写成 `/app/{appKey}/...` 模板 |
| `.agent/skills/`（`vue-one-click-write`、`vue-static-to-dynamic`、`lowcode-static-to-dynamic`） | 落地技能 | ⚠️ **`vue-one-click-write` / `vue-static-to-dynamic` 当前把路径硬限制为 `huidiandian-ui/src/views/pc/dynamic/`**（"仅支持该路径"，不符即中断）。**手机版页面必须先落到 `views/mobile/dynamic/` 才能被它们识别**；CLI 在线版 `lowcode-static-to-dynamic` 用元数据里的 `vue_path`，可以承载手机版——见 §16.4 |
| `附录B-接口映射-当前平台.md` | 端点与表映射 | 其 §B.3.2 判"页面设计工作台缺失"一节**已过时于命名**：当前平台的工作台是 `/app/{appKey}/ai/write/{pageId}`（PC 视图），`/page/design/*` 那 14 个端点确实不存在 |

**入口写法**：全文写 `/app/{appKey}/...` 模板。文中实机例子 `http://localhost:81/app/fs5s5c/...` 是**示例应用与示例端口**，照抄到别的环境打不开。

### 1.3 什么时候加载本 SKILL

任务出现下列任一意图时加载：

- 手机版原型、移动端原型页面、H5 原型、手机版主框架；
- 把电脑版原型页面改成手机上可用的形态（一行两个指标卡、题文/图文列表 + 行尾箭头、树抽屉、全屏或底部抽屉模态、九宫格入口）；
- 手机版原型的预览落位、手机模拟走查、验收与排查。

> **不加载本 SKILL 的情形**：任务要的是电脑版原型或父框架页——那是《03-1》的范围；若任务还在"写需求 / 写详细设计"，加载 `01` / `02`；若已经是"在平台上建模型 / 建页面 / 写数据服务 / 发布手机版"，加载 `04-2`。

### 1.4 与 PC 版的分工：哪些规则直接沿用，哪些手机版另定（★ 避免重复维护两套）

| 主题 | PC 版（03-1） | 手机版（本 SKILL） |
|---|---|---|
| 三段形态、无 HTML 外壳、首尾即文件首尾 | 《03-1》§3.2 / 附录 D.1 | **完全相同**，直接照它做 |
| 全局注册组件"直接用、不 import"、`@/api` `@/store` `@/components` 禁用 | 《03-1》§3.4 | **同一纪律**，但全局注册的是 **Vant 的 `van-*`**（§3.4） |
| 主框架是"页面自带的一段代码块"，不是父页面 / iframe / import | 《03-1》§6.1（**四条理由手机版同样成立**） | **同一原理**，但帧·界面段的**内容不同**：手机版是**顶部 + 左侧菜单抽屉 + 底部区域**（底部左侧菜单开关 + 三项 tabbar，§六） |
| 帧·资源段标记 `FRAME_ASSETS_START/END`；帧·界面段标记 `PROTO_ONLY_START: LC_FRAME` **恰好 3 处** | 《03-1》§6.2 / §11.4 | **标记名逐字相同**（同一套扫描/删除工具复用）；类名前缀手机版用 **`.lcm-`**（PC 用 `.lcf-`） |
| 四个转换缝 | 《03-1》§十一 | **同名同位置**；手机版只有 `OPEN_SUBPAGE` 的**落地目标**不同（指向 mobile 路由，§11.1） |
| Mock 数据纪律、无空按钮、模态关闭刷新 | 《03-1》§十 | **完全相同**，直接照它做 |
| 预览用 `?noLayout=1` 关掉平台自带布局 | 《03-1》§4.4 | **同一手法**；手机版关掉的是 `MobileLayout` 的**底部 tabbar**（§4.4） |
| 基础样式表 | 《03-1》附录 H（`.lc-page` + `:deep(.el-*)`，**Element Plus 专用**） | **不共用**——手机版有独立的**附录 H《手机版原型基础样式表》**（`:deep(.van-*)`）。旧稿"与电脑版共用一套基础样式表"的口径**作废** |
| 页面适配口径（列表 ≤6 列、左树右表 20%、操作列、查询行内 ≤3…） | 《03-1》§七、§12.5~12.10 | **不适用**，改按《02》§6.7 + 本 SKILL §七 / §十二（题文列表、树抽屉、九宫格、底部操作条） |
| `apiCode:` 页顶注释 | 《03-1》§11.1：**不写** | **同样不写** |
| `LC_DYNAMIC_START` 数据边界预标记 | 《03-1》§3.4 / §11 | **手机版不写**——见 §3.5（手机版提示词模板未要求，活库手机版页面 0 处命中） |

---

## 二、设计输入：电脑版详细设计 + 手机版样式规范（★ 本 SKILL 不是独立设计）

### 2.1 输入从哪来

| 输入 | 路径 | 从中取什么 |
|---|---|---|
| **电脑版逐页详细设计** | `02-详细设计/页面详细设计/{pageCode}.md` | 布局、区块、按钮跳转、列表列、查询条件、模态、字段与服务白名单——**这是手机版设计的主体** |
| **手机版样式规范** | `02系统详细设计skill.md` §6.7 + 本 SKILL §七 / §十二 | 把上面那份设计**逐项改写为移动端形态**的规则 |
| 手机版差异一节（若该页详细设计写了） | 同上文件"手机版差异 / 六、手机版差异"小节 | 哪些区块收敛、指标卡数量、列表改卡片还是题文列表、哪些操作折叠 |
| 电脑版原型页面 | `03-前端页面代码/pages|subpages/{pageCode}.vue` | 区块拆分、字段中文名与物理名、Mock 结构、四个缝的落点——**逐一对应** |
| 菜单与权限设计 | `02-详细设计/菜单与权限设计.md` | 主框架 `MENU_TREE`（**只有"是否生成菜单 = 是"的页面进菜单**） |
| 数据模型（表结构） | `02-详细设计/数据模型（表结构）.md` | Mock 数据的字段名（**无 `f_` 前缀**，如 `title` / `summary` / `category_id` / `audit_status`） |

### 2.2 逐项对应：什么照搬、什么改（★ 本 SKILL 的核心口径）

| 设计要素 | 处理 | 说明 |
|---|---|---|
| **页面清单与 `page_code`** | **照搬** | 电脑版每一行都要有手机版文件；`page_code` 与电脑版**完全相同** |
| **页面类型**（平台生成页面 / 在线页面） | **照搬** | 两端同类型；手机版不改页面类型 |
| **字段中文名与物理名** | **照搬，逐字一致** | 见《02》§6.7「数据服务：与电脑版共用同一套数据服务与字段名」 |
| **数据服务 / 在线接口** | **照搬** | 手机版**不新建接口**；`apiCode` / `code` 与电脑版一致 |
| **业务流程与页面串接顺序** | **照搬** | 手机版不改业务 |
| **区块清单** | **照搬，可收敛不可删除** | 收敛处（如批量操作折叠）必须在页面里写明替代路径 |
| **指标卡** | **改** | 数量 **2 个或 4 个**（上限 6）；**一行两个**、每卡占屏幕一半宽；每卡不同柔和渐变 + 右侧小图标；超宽超高自动隐藏；**需求里没有指标卡就不显示** |
| **查询条件区** | **改** | 一行内依次显示**一个查询条件、查询按钮、高级查询按钮**；条件只显示输入框、不显示名称；选择类第一项为「全部」；**高级查询从侧边弹出抽屉**（平台生成页用 `van-popup position="right"` 宽 86%） |
| **数据列表** | **改** | 多列宽表 → **标题行列表 / 题文列表 / 图文列表**（行尾右箭头，点击弹详情）或**卡片**（一行数据一个卡片、字段 ≤6、首行加粗） |
| **左树右表** | **改** | 树不常驻 → **点按钮从侧边弹出树抽屉**（平台生成页用 `van-popup position="left"` 宽 78%）；选中后关闭抽屉并按真实字段名过滤 |
| **统计图表** | **改** | **一行一个图表卡片**，卡片渲染完成后按卡片实际宽度初始化；**不写死像素宽** |
| **功能入口** | **改** | **九宫格**（图标 + 名称），触控区 ≥ **44 像素** |
| **表单** | **改** | **字段单列**；标题带浅色渐变背景；底部固定操作条 |
| **模态** | **改** | **全屏或底部抽屉**（`van-popup position="bottom"` round 或全屏） |
| **选择类 / 日期类** | **改** | 从**底部弹出面板**（`van-field readonly is-link` → `van-popup position="bottom"` → `van-picker` / `van-date-picker` / `van-cascader`） |
| **页签** | **改** | 电脑版左侧页签 → **顶部横向滚动页签**，不换行；**页签是页面内的内容切换，不是页面层级**（见下表后） |
| **列表勾选与批量** | **改** | **多选模式**；勾选集合与「修改 / 删除 / 导出选中」共用同一份；批量操作条在底部 |
| **操作列** | **改** | 电脑版"不设操作列 + 上方按钮点亮"的结论**保留**，但按钮区在手机版收进**顶部操作条**或**底部操作条**；行内只留首列链接与状态标签 |
| **查看页只读** | **照搬语义、重排列** | 字段**一行一个**（标签左、值右或标签上、值下）；只读字段浅灰底 + 灰字 |
| **字号与触控** | **改** | 正文 **≥12px**、触控区 **≥44px**；字号**不得小于 12px** |
| **左右滚动条** | **改** | 页面整体**任何宽度下都不出现左右滚动条** |
| **文案与空态** | **照搬** | 与电脑版同一套文案与样式；空态宽度自适应 |

> **★ 页面层级同电脑版：只有一级 / 二级，页签不是第三级**（与《03-1》§2.0 同一口径，两处不得漂移）：
> - **一级页面** = 点手机版主框架左侧菜单抽屉里的**一个菜单项**打开，**整页**承载，文件在 `mobile/pages/`，**一个菜单项 = 一个文件**；
> - **二级页面** = 点**一级页面上的按钮 / 链接**（添加 / 修改 / 查看 / 首列链接…）打开，用**全屏或底部抽屉**承载（§7.2），文件在 `mobile/subpages/`，**一个入口按钮 = 一个文件**，**不生成菜单**；
> - **页签是页面内的内容切换，不是页面层级**：点一个页签换的是**当前这张页面自己的内容区**（§7.4 的顶部横向滚动页签）——**不跳转、不打开新页面、不嵌入别的页面文件**；里面画的是**本页自己的字段重排与区块**（与《03-1》同一事实：生成器把**本表单字段**拆成页签），**不是"另一张二级页面被聚合进来"**；**一级页面与二级页面都可以有页签**（工作台 / 工作门户在一级，主模块查看 / 修改页在二级），长在哪一级都不改变那一页的层级；
> - 所以**手机版也没有第三级页面**：`mobile/pages/` 与 `mobile/subpages/` 之外**不新建页面目录**；页签**不新开文件、不占新 `page_code`、不落新的 `sys_lc_page_source` 行**；切页签**不能是"空按钮"**，不跳转也必须真的换出内容（§7.5 / §14.2）。
> **层级 ≠ 菜单树的"三级"**：《02》§9.1「菜单树（三级）」指**目录 / 菜单 / 按钮**，不是页面层级——**不要把它当成第三种页面**。

### 2.3 红线：不许把手机版当成一次独立设计

**硬约束（违反即返工）**

1. **不允许在没有电脑版详细设计的情况下开写手机版页面**。若某页详细设计里读不到任何手机版差异，**按本 SKILL §七 / §十二 的通用规范适配**，并在该页交付说明里写明"该页无手机版差异描述，按通用规范适配"。
2. **不允许在手机版里新增电脑版没有的字段、接口、区块与业务步骤**。手机版能"改版式、改交互形态、收敛入口"，**不能改业务**。
3. **不允许功能静默消失**：收敛的入口（批量、导入导出、工作流送审等）必须在页面上写清替代路径（例如"批量操作：先点『多选』"）。
4. **中文字段名 / 驼峰 / `f_` 前缀一律禁止**：字段名逐字取自 `sys_lc_model_column.column_name`。

> **为什么**：手机版与电脑版是**同一份详细设计的两端表达**，落地后共用同一套 `sys_lc_data_service` 与同一套字段。任一端跑偏，另一端的数据服务就接不上。

### 2.4 手机版与电脑版技术栈对照（两份技术栈参考文件的差异）

| 项 | 电脑版（`前端技术栈参考文件.txt` / prompt 129） | 手机版（`手机版前端技术栈参考文件.txt` / prompt 115） |
|---|---|---|
| 框架 | Vue 3 `<script setup>` | 同 |
| UI 组件库 | **Element Plus 2.13.1**（`el-*`） | **Vant 4**（`van-*`，`package.json` 为 `vant ^4.9.24`） |
| 全局注册 | `main.js` 注册 `el-*` 与平台组件 | `main.js:200` 的 **`app.use(Vant)`** 注册全部 `van-*`；平台组件同样全局可用 |
| 提示 | `ElMessage` / `ElMessageBox` | **`showToast` / `showDialog` / `showConfirmDialog`（从 `vant` 具名 import）**，**严禁原生 `alert` / `confirm`** |
| 列表 | `el-table` + 分页 | **`van-pull-refresh` 包 `van-list`**（下拉刷新 + 无限滚动，`onLoad` / `onRefresh`）或 `van-cell` 列表 |
| 表单控件 | `el-input` / `el-select` / `el-date-picker` | **`van-field`**；选择类 = `van-field(readonly, is-link)` → `van-popup(position=bottom)` → `van-picker` / `van-date-picker` / `van-cascader` |
| 上传 | `FileUpload` / `ImageUpload` 等平台组件 | **`van-uploader`**（图片 `accept="image/*"`；文档限格式 + `:preview-image="false"`） |
| 按钮 / 底部操作 | `el-button`；模态页脚吸底 | **`van-button`**；**`van-action-bar` 或固定定位**做底部操作条 |
| 图标 | Element Plus 图标组件 / 内联 SVG | **`van-icon`**（Vant 内置图标名），也可配 Font Awesome |
| 数据边界预标记 `LC_DYNAMIC_*` | prompt 129 §6 **强制** | **手机版模板未要求**（§3.5） |
| SEO | `<title>` / `<meta>` 写在 `<template>` 顶层 | 同样要求写；**但活库手机版页面是把 `document.title` 与 `meta` 在 `onMounted` 里写进 `document.head`**（§3.2） |
| 指标卡上限 | 6 | 6（本文与 `02` 进一步收口为 **2 或 4**） |
| `?noLayout=1` | 跳二级页带 | **同样带**，且是手机版预览的关键（§4.4） |
| 输出契约 | 只输出代码，`<template>` 开头 `</style>` 结尾 | **完全相同** |
| `{template_detail_page}` 占位符 | 提示词里有，**后端无替换实现** | 提示词里**也有**（§四（3）2）），**同样无替换实现**——活库手机版页面里就残留着这个字面量（附录 I / §11.1） |

---

## 三、强制技术口径

### 3.1 结论先行：就是平台的手机端在线页面技术栈

原型页面**就是**一份可以在平台里编译发布的 **Vue 3 单文件组件（Vant 4 版）**：

| 项目 | 判定 | 出处 |
|---|---|---|
| **Vue 3 `<script setup>` 组合式 API**（`vue` 3.5.26） | ✅ **必须** | `package.json` |
| **Vant 4**（`vant` ^4.9.24，全部 `van-*` 组件） | ✅ **必须** | `package.json:65`；`main.js:23` `import Vant from 'vant'`、`:200` `app.use(Vant)` |
| `vue-router` 4.6.4（`useRoute` / `useRouter`） | ✅ | `package.json:71` |
| `vant` 的函数式 API：`showToast` / `showDialog` / `showConfirmDialog` | ✅ **具名 import**（函数不在全局注册表里） | 活库手机版页面 `import { showToast, showDialog, showConfirmDialog } from 'vant'` |
| `@vant/area-data` ^2.2.0（省市区数据） | ✅ 需要时 | `package.json:32` |
| **专用可视化库**：`echarts` ^6.1.0 + `vue-echarts` ^8.0.1、`@fullcalendar/vue3` ^6.1.20、`dhtmlx-gantt` ^9.1.3(+CSS)、`@vuemap/vue-amap` ^2.1.17、`@vue-flow/core`+`background`/`controls`/`minimap` | ✅ **两端同一份依赖，照《03-1》§3.1 与附录 G 的版本用**，不在本文件重复列版本 | `package.json:29-70` |
| 平台全局注册组件（`LcChart` / `LcStats` / `LcCalendar` / `LcGantt` / `LcAuditRecord` / `LcFlowChart` / `DynamicRenderer` / `ImageUpload` / `FileUpload` … ） | ✅ **直接用，不要 import** | `main.js:148-201` |
| `<style scoped>` 内联样式 | ✅ **必须**；不引外部样式表、不引 CDN | 两份技术栈文件一致 |
| `import request from '@/utils/request'` | ✅（**落地后**才用；原型阶段是 Mock） | 《03-1》§3.1 |
| **HTML 片段 + 内联 `<script>` + `lc.*` 沙箱方言** | ❌ **本平台没有沙箱，也没有 `lc.*` 运行时** | 《03-1》§3.5 |
| `.h5.html` / `.h5` 后缀 / `uni-app` / `vant-weapp` / 任何"移动端手势库" | ❌ | 上一代平台的命名与形态 |
| Less / Sass、TypeScript、JSX | ❌（`<style>` 保持纯 CSS；**不写 `lang="scss"`**） | 两份技术栈文件一致 |
| 任何 npm 新依赖 / CDN / `<script src="http…">` | ❌ | — |
| `<iframe>` | ❌（原型里不用；见 §6.1 与 §11.1 注） | — |

**为什么必须是 Vue + Vant？** 因为**手机端在线页面的真实形态就是 Vue SFC + Vant**：`sys_lc_page_source.vue_source` 存的是 SFC 全文，平台构建服务编译成远程模块并在 `/mobile/dynamic/...` 路由下渲染（活库已核验编译产物路径 `/modules/fs5s5c/mobile/lc_kcxx/kcxxgzt_8344_0/v1.0.1/362280581758849024/remoteEntry.js`）。原型按同一形态写，才有"落地零改写"这件事。

### 3.2 页面的三段形态（硬性）

一份原型页面 = **`<template>` + `<script setup>` + `<style scoped>`**，**三段的边界就是文件的首尾**（与《03-1》§3.2 完全相同）：

- 文件**第一个字符**是 `<template>` 的 `<`，**最后一段**是 `</style>`；**只输出这三段**，不要解释、不要 Markdown 围栏；
- **不写 `<!doctype>` / `<html>` / `<head>` / `<body>` 外壳**；
- `<script setup>` 里**不许出现空段**；`<style scoped>` **必须有内容**（至少是附录 H）。

**SEO 的写法（手机版与电脑版的差异）**

两份技术栈文件都要求写 title / keywords / description，且"写在 `<template>` 顶层或组件内"都可编译。**活库的手机版页面实际用的是 `onMounted` 写 `document.head`**，电脑版页面实际用的是写在 `<template>` 里：

```js
/* 手机版实测写法（活库 id=362279392887574528 采用的形态） */
onMounted(() => {
  document.title = '课程信息工作台手机版_课程信息_课程资源管理子系统_企业内部学习系统';
  const setMeta = (name, content) => {
    let el = document.querySelector(`meta[name="${name}"]`);
    if (!el) { el = document.createElement('meta'); el.setAttribute('name', name); document.head.appendChild(el); }
    el.setAttribute('content', content);
  };
  setMeta('keywords', '课程信息工作台,手机版,课程资源管理,课程管理员');
  setMeta('description', '80~120 字的页面描述');
});
```

- **口径**：手机版**首选 `onMounted` 写 `document.title` + `meta`**（与活库手机版页面一致，且 `<template>` 里不再混入 `<title>`）；
- **title 命名**：`页面名称手机版_模块名称_子系统名称_系统名称`（《02》§十）；
- **description 长度**：80~120 字。

### 3.3 页面根元素固定写法

页面根元素**必须是 `<div class="lc-page …">`**，`class` 里**同时带 `lc-page`** 与一个页面语义类（如 `kcxxgzt-m` / `jxjh-list-m`）：

- **为什么要有 `lc-page`**：附录 H 的手机版基础样式表按 `.lc-page :deep(.van-xxx)` 组织，**没有这个类，Vant 组件的观感覆盖全部失效**；
- 活库手机版页面根类形如 `class="kc-page"`（已核验）——本 SKILL 在其前面追加 `lc-page` 即可，**不改动页面自身语义类**；
- **手机版建议在语义类后缀 `-m`**，方便与电脑版同名页面区分（仅约定，非硬性）。

### 3.4 全局注册组件与 import 纪律

**（1）直接用，不要 `import`**：

- **Vant 的全部 `van-*` 组件**——`main.js:23` `import Vant from 'vant'` + `:200` `app.use(Vant)` 已全局注册（`van-button` / `van-cell` / `van-cell-group` / `van-field` / `van-icon` / `van-list` / `van-pull-refresh` / `van-popup` / `van-action-sheet` / `van-tag` / `van-nav-bar` / `van-uploader` / `van-picker` / `van-date-picker` / `van-cascader` / `van-search` / `van-image` / `van-loading` / `van-dialog` / `van-tabbar` / `van-tabbar-item` / `van-badge` / `van-tabs` / `van-tab` / `van-progress` / `van-empty` … 全部）；
- **平台全局注册的组件**（清单见《03-1》§3.4（1）与 `main.js:148-201`），包括 `LcChart` / `LcStats` / `LcList` / `LcForm` / `LcCalendar` / `LcGantt` / `LcAuditRecord` / `LcFlowChart` / `DynamicRenderer` / `ImageUpload` / `FileUpload` / `AudioUpload` / `VideoUpload` / `ImagePreview` / `RelatedField` / `DictTag` / `SvgIcon` 等。

**（2）需要显式 `import` 的只有这几类**：

```js
import { ref, reactive, computed, onMounted, onUnmounted, nextTick, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { showToast, showDialog, showConfirmDialog } from 'vant';   // 函数式 API，必须具名 import
import * as echarts from 'echarts';                                 // 用图表时
import FullCalendar from '@fullcalendar/vue3';                      // 用日历时（plugin 另 import）
import { gantt } from 'dhtmlx-gantt';                               // 用甘特时
import 'dhtmlx-gantt/codebase/dhtmlxgantt.css';
import { VueFlow, useVueFlow, MarkerType } from '@vue-flow/core';   // 用流程/拓扑时
import { Background } from '@vue-flow/background';
import { Controls } from '@vue-flow/controls';
import { MiniMap } from '@vue-flow/minimap';
import VueAMap from '@vuemap/vue-amap';                             // 用地图时
```

**（3）一律禁止的 `import`**：`@/api/*`、`@/store/*`、`@/components/*`（与《03-1》§3.4（3）同一条最严口径）。

**（4）五条编译红线**（手机版技术栈文件 §五，逐条遵守）：

1. **零运行时 `ReferenceError`**：`<script setup>` 里用到的每一个 Vue API、`useRoute` / `useRouter`、第三方符号，**都必须在顶部显式 import**；
2. **零重复导入**：所有 `'vue'` 的导入**合并成唯一一行**，严禁多行 `import … from 'vue'`（Vite 会报 `Identifier has already been declared`）；
3. **自定义组件只能用手册里列出并给了导入路径的那些**，严禁捏造组件名（写错即"加载组件失败"）；
4. **100% 细节还原**：指标卡 ≤6、卡片不同渐变、右侧图标、区块标题浅色渐变行、细滚动条、跳详情路由带 `?noLayout=1`；
5. **纯代码输出**：`<template>` 开头、`</style>` 结尾，无寒暄无 Markdown。

**（5）图标**：优先 **`van-icon` 内置图标名**（如 `wap-home` / `manager` / `share-o` / `apps-o` / `bars` / `filter-o` / `cross` / `arrow` / `arrow-left` / `arrow-down` / `search` / `plus` / `passed` / `chart-trending-o` / `friends-o` / `clock-o` / `label-o` / `fire-o`）。**Vant 4 没有名为 `list` 的图标**；要"List 样式"就用 **`bars`**（左圆点 + 右横线 ×3，与平台 `assets/icons/svg/list.svg` 同形）——见 §6.5（2）的核验记录。
`@fortawesome/fontawesome-free` 在 `main.js:19` 全局引入，活库手机版页面也确实在用 `<i class="fa-solid fa-…">`；但《03-1》§3.4（4）的默认口径是**不用图标字体**。**手机版口径：默认用 `van-icon`，确需与既有页面观感对齐时才用 Font Awesome，并在该页详细设计里写明理由。** 一律**不得用 emoji**。

### 3.5 本平台不存在的旧能力（写作黑名单）

```text
lc.call()  lc.param()  lc.page  lc.message()  lc.formatDate()  lc.sum()  lc.escape()
lc.chart()  lc.calendar()  lc.gantt()  lc.flow()  lc.map()  lc.icon()  lc.libs
/lc-page/{pageCode}   /lc-api/{apiCode}   /lc/page/compile   /lc/page/render
LowCodeCodeRuntime.vue 的 srcdoc 沙箱   BASE_CSS 常量   LcCodeGuard 的 FORBIDDEN_APIS 与 200000 上限
lite-admin/lite-admin-front/**   public/lc-libs/**   tools/init-sandbox-libs.mjs
src/views/suite/{套件编码}/   src/views/dynamic/form-page-list.vue
/page/design/**   /formPage/**   GET /formPage/syncMobileMenu   linkPageId   页面类型 MOBILE
{pageCode}.h5    {pageCode}.h5.html    lc-sandbox.js
```

> **手机版附加黑名单**（旧稿 03-2 里出现过、当前平台**不存在**的写法）：`.h5.html` 文件后缀、`{pageCode}.h5` 页面编码、`/page/design/mobile`「手机版按钮」、`syncMobileMenu`、`linkPageId` 双向关联、`lite-admin/lite-admin-front/src/views/dynamic/form-page-list-h5.vue`、`public/lc-libs/`（ECharts 5.4.3 / FullCalendar 6.1.15 本地副本）、`LcPageMobileMenuService`、页面级 `lc.*` 能力。

> **写作纪律**：任何一处引用到上面这些名字，都说明稿子还停在**上一代平台**。
> **手机版不写 `LC_DYNAMIC_START` / `data-lc-*`**：该契约只写在电脑版技术栈文件里（prompt 129 §6），手机版技术栈文件（prompt 115）**未要求**；活库手机版页面 `LC_DYNAMIC` 与 `data-lc-` 命中数均为 **0**，而同页电脑版为 52 / 26。**手机版流程当前不消费这套标记，硬加只会增加噪声**（若要启用，应先补手机版提示词模板，属平台侧决策——见附录 I）。

---

## 四、目录结构、命名与预览方式

### 4.1 原型根（固定，不要改）

```text
{工作区}/prototype/{appKey}/
```

- `{appKey}` = 当前应用的 `appKey`（＝当前工作区绑定的库 `db_{appKey}` 的后半段，如 `fs5s5c`）；**一个工作区 ↔ 一个应用 ↔ 一个库**；
- 原型放在**工作区外层根目录**（与 `01-需求分析/`、`02-详细设计/` 同级），**不放进 `huidiandian-ui/`**（该工程本机固定在**平台仓库** `D:\idea_pro\newhdd\huidiandian-ui\`，仓库根 `D:\idea_pro\newhdd\`；只有 04-2 把手机版页面写进去，原型阶段一个字都不写它）；
- 命名用英文 / 拼音短名，**显示名用中文**。

### 4.2 目录树（本阶段涉及的部分）

```text
prototype/{appKey}/
├─ README.md                                   # 索引：系统名、appKey、页面清单、页面类型分配、负责人
├─ 01-需求分析/                                 # 阶段①（已完成）
├─ 02-详细设计/                                 # 阶段②（已完成）
├─ 03-前端页面代码/
│   ├─ pages/                                  # 电脑版一级页面：{pageCode}.vue        （03-1 产物）
│   ├─ subpages/                               # 电脑版二级页面：{pageCode}.vue        （03-1 产物）
│   ├─ mobile/                                 # ★ 本阶段的产物根（手机版）
│   │   ├─ pages/                              # 手机版一级页面：{pageCode}.vue
│   │   └─ subpages/                           # 手机版二级页面：{pageCode}.vue
│   └─ preview-notes.md                        # 预览落位记录：哪一页复制到了哪个目录、什么 URL、用哪个设备档
└─ 06-验收/
    └─ 验收清单.md
```

> **没有 `index.html`、没有 `assets/menu.js`、没有 `assets/proto.js`、没有 `*.h5.html`**——旧稿的"父框架页 + 内嵌框架 + 站点脚本 + `.h5.html` 后缀"整体取消，改由**每个页面自带手机版主框架**（§六）。
> 电脑版与手机版**同 `page_code`、不同目录**，与平台 `views/pc/dynamic` / `views/mobile/dynamic` 的分目录方式一一对应。

### 4.3 命名与路由规则

| 对象 | 规则 | 示例 |
|---|---|---|
| 手机版页面文件名 | 与 `page_code` **同名**，扩展名 `.vue`，放在 `mobile/pages|subpages/` | `kcxxgzt_8344_0.vue` |
| 页面 title | `页面名称手机版_模块名称_子系统名称_系统名称` | `课程信息工作台手机版_课程信息_课程资源管理子系统_企业内部学习系统` |
| 落地目录（平台） | `huidiandian-ui/src/views/mobile/dynamic/{模型表名}/{page_code}.vue` | `.../mobile/dynamic/lc_kcxx/kcxxgzt_8344_0.vue` |
| 落地路由（平台） | `/mobile/dynamic/{模型表名或 page_category}/{pageCode}`（`sys_lc_page_registry.route_path`） | `/mobile/dynamic/lc_kcxx/kcxxgzt_8344_0` |
| 访问地址（平台，产品态） | `/app/{appKey}` + 路由，**不带** `noLayout` | `/app/fs5s5c/mobile/dynamic/lc_kcxx/kcxxgzt_8344_0` |
| 访问地址（平台，**原型预览态**） | 同上 **补 `?noLayout=1`** | `/app/fs5s5c/mobile/dynamic/lc_kcxx/kcxxgzt_8344_0?noLayout=1` |
| 页面记录 id（工作台 pageId） | `sys_lc_page_source.id`，**手机版另有独立 id** | 手机版 `362279392887574528`；电脑版 `362259429137190912`（同一 `page_code`） |
| 菜单 `route`（主框架 `MENU_TREE` 用） | **手机版路由**（带 `/mobile`），取自 `sys_lc_page_registry.route_path`，**不要臆造** | `/mobile/dynamic/lc_kcxx/kcxxgzt_8344_0` |

> **`?noLayout=1` 是手机版预览的关键**（`layout/MobileLayout.vue:81-88`）：带这个参数（**或页面处于 iframe 内**）时，`MobileLayout` **隐藏它自己的底部 `van-tabbar`**，于是你看到的顶部、左侧菜单与底部区域**完全来自页面自带的手机版主框架**——这正是"页面自带框架"的验收方式。

### 4.4 平台怎么决定"这个 URL 返回手机版"（★ 终端判定链路，已逐行核验）

**结论：不是 URL 自己决定的，是"设备判定 + 守卫改写 + 外层外壳选择"三段链路决定的。**

| 环节 | 文件 / 行 | 行为 |
|---|---|---|
| ① 设备判定 | `huidiandian-ui/src/utils/device.js:4-10` | `isMobile()` = **UA 命中** `/android|webos|iphone|ipad|ipod|blackberry|iemobile|opera mini/i` **或** **`window.innerWidth < 992`** |
| ② 设备状态 | `store/modules/app.js:17` | `device: isMobile() ? 'mobile' : 'desktop'`，getter `isMobileDevice`。**在 store 初始化时定一次**（`layout/index.vue:60-67` 的 `watchEffect` 只在 PC `Layout` 挂载后才按宽度 `toggleDevice`） |
| ③ 路径改写 | `router/guards/dynamicPageGuard.js:32-38` | **若 `isMobile()` 为真，且路径含 `/dynamic/` 但不含 `/mobile/dynamic/`，自动把 `/dynamic/` 改写成 `/mobile/dynamic/` 并 `replace` 跳转**——所以"在手机浏览器打开电脑版 URL 会返回手机版"这条用户说法**成立**，机制是这一行 |
| ④ 外壳选择 | `dynamicPageGuard.js:101` | 外层组件 = `isMobileDevice ? MobileLayout : Layout`（门户端另有 `views/mobile/portal.vue`，`:104-108`） |
| ⑤ 页面来源 | `dynamicPageGuard.js:15-16 / 71-91` | 本地文件优先：`/mobile/dynamic/…` 路径**先**在 `import.meta.glob('../../views/mobile/dynamic/**/*.vue')` 里找，找不到才回退 `pc` 目录；仍没有则 `GET /api/lowcode/page/registry?route=…` 拿远程产物 `loadRemoteModule` |
| ⑥ 外壳隐藏 | `layout/MobileLayout.vue:81-88` | `route.query.noLayout === '1'` **或** `window.self !== window.top` → 隐藏底部 `van-tabbar` |
| ⑦ 路由注册 | `dynamicPageGuard.js:140-149 / 216-225` | 动态页注册为 `LayoutComponent` 的子路由；注册前**强制移除同路径旧路由**（"避免远程版本覆盖本地文件"）——这就是"把文件放进 `views/mobile/dynamic/` 就能本地热重载预览"的原因 |

> **活库佐证**：`sys_lc_page_registry` 里手机版那一行的 `route_path` 正是 `/mobile/dynamic/lc_kcxx/kcxxgzt_8344_0`（`terminal_type='mobile'`、`current_version='v1.0.1'`），因此 `/app/fs5s5c` + 该 `route_path` = 用户给出的 `http://localhost:81/app/fs5s5c/mobile/dynamic/lc_kcxx/kcxxgzt_8344_0`。
> **注意**：该 `page_code` 目前**没有本地文件**（`views/mobile/dynamic/lc_kcxx/` 不存在），所以它是走 ⑤ 的**远程产物**分支渲染的。

### 4.5 手机版原型怎么打开（两种预览方式 + 设备模拟，★ 必须按这个顺序）

**预览方式（按环境选一种）**

| 环境 | 方式 | 做法 |
|---|---|---|
| 开发机 | A：本地源码优先 | 落位到 `huidiandian-ui/src/views/mobile/dynamic/{模型表名}/`，`npm run dev`（端口 81）后打开预览 URL；不落库、不发布 |
| **生产/容器化** | B：**测试版发布** | `POST {平台}/api/lowcode/page/source/save`（`terminalType='mobile'`）→ `POST {平台}/api/lowcode/page/publish` 带 `isTest=true`（版本号固定 `test`）→ 打开同一预览 URL；该页没有正式版本时运行时**自动回退到 test 版本**（04-1 §10.3、04-2 §9.1） |

> **方式 A 在生产不存在**：生产前端是构建产物，`import.meta.glob` 在构建期固化，落位进 `src/` 的文件不会被编译；接口带 `@PreAuthorize`，需要平台令牌（04-1 §1.5）。

**方式 A 的第 1 步：落位**

```text
把 prototype/{appKey}/03-前端页面代码/mobile/pages/{pageCode}.vue
复制到  huidiandian-ui/src/views/mobile/dynamic/{模型表名}/{pageCode}.vue
（目录不存在就新建；守卫用 import.meta.glob('../../views/mobile/dynamic/**/*.vue') 匹配本地页）
```

- **必须先落位再预览**：动态页由路由守卫**按路径注册路由**（`dynamicPageGuard.js`），文件不在 `src/views/mobile/dynamic/**` 下就没有路由、打不开（本地没命中时它还会去查注册表，没发布过就报"页面不存在"）；
- `{模型表名}` = `sys_lc_model_table.table_name`（如 `lc_kcxx`）；没有模型表的门户类页面用 `page_category`。

**第 2 步：先开设备模拟，再刷新（顺序不能反）**

| 项 | 做法 | 为什么 |
|---|---|---|
| 打开设备工具栏 | Chrome / Edge：`F12` → `Ctrl+Shift+M` | — |
| 选设备档 | **iPhone 12 Pro（390×844）** 与 **Galaxy S20（360×800）** 两档各走一遍 | 覆盖窄屏；《02》§6.7 的通用口径是 375/414 两档，任选两档即可 |
| **刷新页面** | 切完设备档后必须 **F5** | `appStore.device` 在 store 初始化时定一次（§4.4 表第 ② 行），不刷新可能仍按上一次的设备判定选外壳 |
| 兜底 | 若设备模拟只改宽度未改 UA，`window.innerWidth < 992` 同样命中 `isMobile()` | 双条件，任一命中即可 |

**第 3 步：打开预览 URL（原型态）**

```text
http://localhost:81/app/{appKey}/mobile/dynamic/{模型表名}/{pageCode}?noLayout=1
```

实例（与用户给出的实机 URL 对应）：

```text
http://localhost:81/app/fs5s5c/mobile/dynamic/lc_kcxx/kcxxgzt_8344_0?noLayout=1
```

**应当看到（成功判据，逐条核对）**

1. **顶部**：系统名 + 当前用户（**不放菜单开关**，开关在底部左侧，见 §6.2）；
2. **左侧菜单**：点**底部左侧的菜单开关（`bars` 图标 + 「菜单」）** → **从左边滑出抽屉**，含 `MENU_TREE` 的两级菜单，**初始化只展开第一个目录**，**当前页高亮**；
3. **正文**：本页业务区块（指标卡 / 九宫格 / 页签 / 列表 / 图表）；
4. **底部**：**左侧一个独立的菜单开关**（`bars` 图标 + 「菜单」，**不是 tabbar 的一项**）+ 右侧 `首页 / 我的 / 退出` 三项 tabbar（三项与顺序同平台 `MobileLayout`）；
5. **没有**平台自带的任何外壳——顶部、左侧、底部**三样都来自页面自带的手机版主框架**；
6. **无左右滚动条**、无控制台报错。

**第 4 步：两条反向验证（必须做，用来证明"框架确实是页面自带的"）**

| 反例 | 操作 | 应当出现 | 说明什么 |
|---|---|---|---|
| A | 去掉 `?noLayout=1`，打开同一 URL | **两条底部栏**：平台 `MobileLayout` 的一条 + 页面自带的一条 | 证明帧·界面段最终**必须删除**（§6.7），否则落地后是两套底栏 |
| B | **关掉设备模拟**、把浏览器拉到桌面宽度（> 992） | 同一 URL 上套的是 **PC 的 `Layout`**（顶部 navbar + 左侧 sidebar + tags-view），**不是** `MobileLayout` | 证明"打开这个 URL 返回手机版"依赖**设备判定**（①②④），不是 URL 本身 |

**第 5 步：产品态 URL（落地后）**

```text
http://localhost:81/app/{appKey}/mobile/dynamic/{模型表名}/{pageCode}      ← 不带 noLayout
```

这就是用户给出的形态。此时页面里**不能**再有帧·界面段——底部 tabbar 由平台 `MobileLayout` 提供（高 70px、顶部圆角 24px、`backdrop-filter: blur(10px)`，见 `MobileLayout.vue:137-174`），正文内边距由 `.mobile-main`（`min-height: calc(100vh - 70px); padding-bottom: 70px`）承接。

**第 6 步：归档**

走查通过后，把文件副本留在 `03-前端页面代码/mobile/`，并归档到平台仓库（§4.6），把"落到哪个目录、用的哪个 URL、哪个设备档"记进 `preview-notes.md`。

> **原型阶段不要发布**：预览走本地文件命中分支，**不需要 `sys_lc_page_source` 记录、不需要编译发布**。发布是 04-2 的动作。

### 4.6 归档到平台仓库（DSH 面板「查看详情」打开的地址）

手机版原型与电脑版**归档到同一个目录**：

```text
D:\idea_pro\newhdd\huidiandian-ui\public\modules\{appKey}\{appKey}-prototype\
└─ mobile/pages|subpages/ + assets/     # 与 03-前端页面代码/mobile/ 一致
```

- **启动页 `index.html` 由 03-1 建**（§4.5），手机版负责把手机版页面补进它的页面清单，每项 URL 用 `http://localhost:81/app/{appKey}/mobile/dynamic/{模型表名}/{pageCode}?noLayout=1`，并在预览时开设备模拟；
- **面板里配的地址固定是** `http://localhost:81/modules/{appKey}/{appKey}-prototype/index.html`；`public/` 被 dev server 与生产站点原样静态托管，所以这个目录下的 `index.html` 可以直接用 URL 打开；
- **归档与落位是两件事**：`huidiandian-ui/src/views/mobile/dynamic/{模型表名}/` 是平台路由认得的**预览落位**（§4.5），`public/modules/{appKey}/{appKey}-prototype/` 是**归档与入口**，两处内容一致。

---

## 五、第 1 步 原型准备

### 5.0 本步的四要素

| 项 | 内容 |
|---|---|
| **输入** | `02-详细设计/` 五份文件（页面清单 / 逐页详细设计 / 数据模型 / 菜单与权限 / 数据服务清单）+ `01-需求分析/系统需求分析说明书.md` + **已验收的电脑版原型** `03-前端页面代码/pages|subpages/*.vue` |
| **工具 / 入口** | 文件系统；PowerShell 建目录；不需要平台端点 |
| **产物** | `prototype/{appKey}/03-前端页面代码/mobile/{pages,subpages}/` 目录 + `assets/proto-base-mobile.css` + `preview-notes.md` |
| **成功判据** | 目录建好；每一页都能读出"电脑版结构 + 手机版差异"；电脑版验收清单已通过 |

### 5.1 吃透设计文件（缺一份都不能开工）

| 输入 | 从里面取什么 | 输入自检 |
|---|---|---|
| `03-前端页面代码/pages|subpages/*.vue`（电脑版，**已完成**） | 每页的区块、列表、字段、模态、四个缝、`LC_DYNAMIC_*` 落点 | 电脑版已通过《03-1》§十四 验收清单；每页都有 `DATA` / `NOTIFY`（有二级页还有 `OPEN_SUBPAGE`）与三处 `LC_FRAME` |
| `02-详细设计/页面详细设计/{pageCode}.md` | 布局、区块、按钮、字段白名单；**手机版差异**小节（若写了） | 每一页都能读出结构；读不出手机版差异的页按本 SKILL §七 / §十二 通用规范适配，并在该页交付说明里标注 |
| `02-详细设计/页面清单与页面类型分配表.md` | 终端列（是否要做手机版）、页面类型、`page_code` | 终端含"手机"的页必须有手机版文件 |
| `02-详细设计/数据模型（表结构）.md` | 字段中文名与物理名——Mock 数据的唯一依据 | 每个页面的字段都能在这里找到 |
| `02-详细设计/菜单与权限设计.md` | 菜单树（目录 / 菜单 / 按钮）、功能点 | 主框架的 `MENU_TREE` 按它录；**"是否生成菜单 = 是"的才进菜单** |
| `02-详细设计/数据服务清单.md` | 每个在线页面的 `code`、参数、返回字段 | 手机版**与电脑版同一套**，不新建 |
| `01-需求分析/系统需求分析说明书.md` | 系统名称、角色 | 系统名称用于主框架品牌区与页面 title |

**页面开发顺序（必须按此顺序，否则会返工）**

```text
1. 手机版主框架代码块定稿（附录 F 照抄；MENU_TREE 先按设计文件录入，route 用手机版路由）
2. 每个模型的平台生成页面（手机版）：列表页 → 查看页 → 添加页 → 修改页
3. 通用工作台（**配置 +「生成」产出**，手机版由同一配置行的「**生成手机版**」产出，§8.1）——依赖该模块的列表页与子模块页面
4. 业务统计看板 / 分析页（手机版在线页面）
5. 角色工作门户（**配置 +「生成」产出**，原型照生成结果画，§8.3）——依赖各模块列表页
6. 门户端 / 用户端的重点页面（手机版在线页面，**不带帧·界面段**，见 §8.5）
7. 逐页走查与静态扫描（§十三），过门禁（§十四）
```

### 5.2 建骨架

```powershell
$root   = '{工作区}'                 # 与 01-需求分析 / 02-详细设计 同级
$appKey = 'fs5s5c'                   # 换成本项目的 appKey
$dirs   = @(
  "prototype\$appKey\03-前端页面代码\mobile\pages",
  "prototype\$appKey\03-前端页面代码\mobile\subpages",
  "prototype\$appKey\06-验收"
)
foreach ($d in $dirs) { New-Item -ItemType Directory -Force -Path (Join-Path $root $d) | Out-Null }
```

### 5.3 落一份《手机版原型基础样式表》

把**附录 H** 的整段 CSS 存为 `03-前端页面代码/assets/proto-base-mobile.css`（**只为对账与逐页比对方便**），并在**每个页面** `<style scoped>` 的**末尾原文照抄**同一段。

- **页面不得用 `<link>` 引这个文件**——SFC 里样式一律内联，落地后 `proto-base-mobile.css` 不在平台上；
- **不要复用电脑版附录 H**：电脑版附录 H 是 `.lc-page :deep(.el-*)` 的 Element Plus 覆盖，在 Vant 页面上**一条都不生效**；手机版附录 H 是 Vant 版；
- 平台升级后若附录 H 有变，**逐页同步**。

### 5.4 准备素材

| 素材 | 要求 |
|---|---|
| 图片 / 音视频示例 | 用**真实可访问的公网 URL**（Unsplash、placehold.co、sample-videos、`img.yzcdn.cn/vant/…` 等），**不要留空 `src`**、不要用不存在的本地路径；活库手机版页面用的就是 `https://img.yzcdn.cn/vant/cat.jpeg` 与 `https://www.w3schools.com/html/mov_bbb.mp4` 这类地址 |
| 图表数据 | 用真实量级的模拟数据（不要 1、2、3 占位数字） |
| 图标 | **`van-icon` 内置图标名**；不得用 emoji（§3.4（5）） |
| 品牌与导航 | **主框架里写一次**（品牌区、菜单树、底部左侧菜单开关、底部 tabbar 各项）；**业务正文不要重复实现顶部与左侧菜单** |

---

## 六、第 2 步 手机版主框架（★ 本 SKILL 的核心）

### 6.0 本步的四要素

| 项 | 内容 |
|---|---|
| **输入** | 菜单与权限设计（`MENU_TREE` 数据）+ 系统名称与当前角色（品牌区与用户区）+ `sys_lc_page_registry.route_path`（每项菜单的 `route`） |
| **工具 / 入口** | 文件编辑；`GET /api/lowcode/page/registry?route=…` 或直接读 `sys_lc_page_registry` 取真实路由 |
| **产物** | 每个页面里的 **帧·资源段**（`FRAME_ASSETS_START/END`）与 **帧·界面段**（三处 `PROTO_ONLY_START: LC_FRAME`） |
| **成功判据** | §6.7 验收清单全过：`?noLayout=1` 预览时**顶部 / 左侧菜单 / 正文 / 底部**四区齐全，无平台布局叠加 |

### 6.1 手机版主框架是什么、不是什么

**手机版主框架**＝原型页面的**外壳区域**：**资源引入（JS / CSS `import`）＋ 顶部区域 ＋ 左侧菜单区域 ＋ 内容承载区 ＋ 底部区域**。它让一页原型看起来"像一个已经在跑的手机端系统"，而不是一块孤零零的内容。

| 主框架**是** | 主框架**不是** |
|---|---|
| 一段**固定的代码块**（帧·资源段 + 帧·界面段，附录 F 照抄） | **不是父页面 / 外层页面**：没有 `index.html`，没有独立的"框架页面文件" |
| **由每个页面自己渲染**（页面自己的 `<template>` 最外层就是框架） | **不是服务端布局继承**：静态原型没有服务端，也没有"布局路由"这回事 |
| 页面**内容区**（`.lcm-main`）里装本页正文 | **不是内嵌框架**：**不用 `<iframe>` 承载原型子页面** |
| 落地时**帧·界面段整块删除**（平台 `MobileLayout` 已提供底部导航） | **不是 import 进来的公共组件**（理由见下） |

**为什么必须是"页面自己包含"，不能是父页面 / iframe / import**（四条与《03-1》§6.1 同源，逐条对手机版的落点）：

1. **父页面 + iframe 是上一代平台的产物**：判断依据是"沙箱禁用内嵌框架，所以原型站只能自己用 iframe 拼外壳"。**当前平台没有沙箱**，页面本身就是最终 SFC，再套一层 iframe 会把模态、`showToast`、滚动、`position: fixed`、`:deep()` 样式全部切在框里，观感与最终页面必然不一致；
2. **服务端布局继承不存在**：原型是静态文件。即使把页面放到平台 dev 服务器上预览，平台自带的外壳也是**要关掉的**（`?noLayout=1`），否则你会看到"平台底部 tabbar + 页面底部 tabbar"两条底栏；
3. **不能 import 公共框架组件**：页面要能**原样粘进页面工作台**（`/app/{appKey}/ai/write/{pageId}`）并被平台编译，`import LcMobileFrame from './__frame.vue'` 在平台构建服务里**解析不到**这个文件；`@/components/*` 又是**明令禁止**的 import（§3.4（3））；平台全局注册表里**也没有**手机版主框架组件（已核验 `main.js:148-201`）；
4. **手机版另有"帧·界面段必须删"的硬证据**：平台 `MobileLayout.vue` 本来就渲染 `van-tabbar`（首页 / 我的 / 退出）；`dynamicPageGuard.js:101` 在移动设备上把动态页注册为 `MobileLayout` 的子路由。**不删就是两套底部栏**（§4.5 反向验证 A 会当场暴露）。

> **与电脑版主框架的差别（一句话）**：PC 帧是 **顶部 + 左侧菜单**；手机版帧是 **顶部 + 左侧菜单抽屉 + 底部区域**，并且**没有** PC 那种常驻侧栏——左侧菜单在手机版是**默认收起、点底部左侧的菜单开关从左滑出的抽屉**。

### 6.2 手机版主框架的"顶部 / 左侧菜单 / 底部"三区，平台里对应什么（★ 已核验，含未能核验项）

这一节把用户要求的"**底部与左侧菜单区域**"落到平台上到底有没有对应物，逐条说清：

| 区域 | 原型主框架里的形态 | 平台**已核验**的对应实现 | 结论 |
|---|---|---|---|
| **底部区域** | `<van-tabbar>` 三项 `首页 / 我的 / 退出`，**左侧另加一个独立的菜单开关**（`<van-icon name="bars">` + 「菜单」，不是 tabbar 的一项） | `layout/MobileLayout.vue:14-25` 渲染 `van-tabbar`，三项正是 `wap-home/首页`、`manager/我的`、`share-o/退出`；`:137-174` 样式（高 70px、上圆角 24px、`blur(10px)`）；`:81-88` 在 `noLayout=1` 或 iframe 内隐藏。**平台底栏只有三项、没有底部菜单开关** | tabbar 三项**照抄平台**，落地删掉后由它提供，观感一致；**左侧菜单开关是本 SKILL 新增的控件，平台没有同款**（它随帧·界面段一起删除，删掉后无残留） |
| **左侧菜单区域** | `<van-popup position="left" :style="{width:'78%',height:'100%'}">` 内放两级菜单树 | ⚠️ **平台的手机端外壳没有左侧菜单**：`MobileLayout.vue` 只有底部 tabbar，`src/layout/` 与 `src/views/mobile/` 下**没有任何**左侧菜单 / 侧栏组件（`van-sidebar` 全仓 0 命中）；平台的手机端菜单是在 `views/mobile/index.vue` 里以**底部弹层「功能导航」九宫格**呈现（`<van-popup position="bottom">` + `menuGroups`，按 `sys_menu.is_mobile='0'` 过滤）。**"从左侧滑出"的抽屉写法平台是有的**，但用途是**分类树筛选**：`sfc-generator/builder/mobile-list.js:110` 用 `van-popup position="left" :style="{width:'78%',height:'100%'}"` | **用户在原型里要求的左侧菜单区域，平台当前没有同款**；原型按用户要求实现（左侧抽屉 + 两级菜单，**开关放在底部左侧**，见 §6.5（2）），并在页面/交付说明里标注这一点。**它落地时随帧·界面段整块删除**——落地后的手机端导航 = 底部 tabbar + 手机端首页的「全部」功能导航 |
| **顶部区域** | 轻量条：系统名 + 当前用户（**不放菜单开关**） | ⚠️ `MobileLayout.vue` **不渲染顶栏**；平台手机端页面自带 `MobilePageHeader.vue`（`sticky; top:0; z-index:99`，高 52px，深色渐变）或 `van-nav-bar`（`mobile-form.js:56`、`views/mobile/lc_nrfb/form.vue:3`） | 原型顶栏的存在意义是**显示系统名与当前用户**（与 `MobilePageHeader` 同款），**开关不在这里**；落地随帧删除。**二级页（添加/修改/查看）应自写 `<van-nav-bar left-arrow>`**（平台生成页已这么做） |

> **给读者的实话**：本 SKILL 照用户要求把"左侧菜单区域"写进手机版主框架；**平台当前没有手机端左侧导航**，这条**未能在平台侧核验**。原型阶段的左侧菜单是**页面自带外壳**的一部分，只服务于"单页可独立走查"，**不代表平台最终会有左侧菜单**。附录 I 记录了这条。
> **开关为什么在底部左侧**：用户要求"**在底部左侧加一个 icon 打开菜单树**"。平台里**没有页面从底部控件开左侧抽屉**（`position="left"` 全仓只有 `mobile-list.js:110` 的分类抽屉，触发它的是**顶部**工具条的按钮），所以这一条同样是**原型自定义**，随帧删除；图标与位置的取舍见 §6.5（2）。

### 6.3 主框架的三段结构（标记方式与落地命运）

主框架拆成**三段**（与 PC 的"资源段 + 界面段"同构，界面段内部再分三区）：

| 段 | 内容 | 标记 | 落地（04-2）时 |
|---|---|---|---|
| **帧·资源段** | `import` 语句：`vue` / `vue-router` / `vant`（函数式 API）/ 需要时加 `echarts`、`@fullcalendar/vue3`、`dhtmlx-gantt`(+CSS)、`@vuemap/vue-amap`、`@vue-flow/*` | `/* FRAME_ASSETS_START */ … /* FRAME_ASSETS_END */` | **保留**（平台允许这些 import，页面本来就要用） |
| **帧·界面段·模板** | ① `.lcm-top` 顶部条（系统名 + 当前用户）；② `.lcm-drawer` 左侧菜单抽屉；③ `.lcm-main` 内容承载区；④ `.lcm-bottom` 底部区域（**`.lcm-menu-fab` 菜单开关 + `.lcm-tabbar` 三项**） | `<!-- PROTO_ONLY_START: LC_FRAME -->` … `<!-- PROTO_ONLY_END -->` | **整块删除** |
| **帧·界面段·脚本** | `APP_KEY` / `SYSTEM_NAME` / `USER_NAME` / `PAGE_CODE` / `MENU_TREE` / `navOpen` / `openDir` / `activeTabBar` / `goPage` / `onTabChange` | `/* PROTO_ONLY_START: LC_FRAME */ … /* PROTO_ONLY_END */` | **整块删除** |
| **帧·界面段·样式** | `.lcm-*` 类名下的全部样式 | `/* PROTO_ONLY_START: LC_FRAME */ … /* PROTO_ONLY_END */` | **整块删除** |

> **一句话记法**：**资源段留着，界面段（顶部 / 左侧 / 底部 / `.lcm-*` 样式）全删；业务正文一个字不动。**
> **标记名与《03-1》逐字相同**（`FRAME_ASSETS_*` / `PROTO_ONLY_START: LC_FRAME`），这样同一套"扫描 → 删除 → 转动态"的工具链对两端都能用。**类名前缀必须换成 `.lcm-`**，避免与 PC 帧的 `.lcf-` 以及页面自身类名冲突。

### 6.4 每个页面怎么包含主框架（三步照抄）

**第 1 步**：把**附录 F.1** 的「资源段」原样粘到 `<script setup>` 的**最前面**。

**第 2 步**：把**附录 F.2** 的「界面段·模板」原样粘到 `<template>` 里，**页面正文写在 `.lcm-main` 的内容承载区里**：

```vue
<template>
  <div class="lc-page kcxxgzt-m">
    <!-- ============ 手机版主框架 · 界面段（PROTO_ONLY：落到平台时整块删除） ============ -->
    <div class="lcm">
      <header class="lcm-top"> … </header>
      <van-popup v-model:show="navOpen" position="left" class="lcm-drawer"> … </van-popup>
      <main class="lcm-main">
        <!-- ▼▼▼ 本页正文从这里开始 ▼▼▼ -->
        <!-- 业务区块写在这里 -->
        <!-- ▲▲▲ 本页正文到此结束 ▲▲▲ -->
      </main>
      <div class="lcm-bottom">
        <div class="lcm-menu-fab" @click="navOpen = true"><van-icon name="bars" /> 菜单</div>
        <van-tabbar v-model="activeTabBar" class="lcm-tabbar" :fixed="false"> … </van-tabbar>
      </div>
    </div>
    <!-- ============ 手机版主框架 · 界面段 END ============ -->
  </div>
</template>
```

**第 3 步**：把**附录 F.3** 的「界面段·脚本」与**附录 F.4** 的「界面段·样式」原样粘进 `<script setup>` / `<style scoped>`，并**只改一处**：

```js
const PAGE_CODE = 'kcxxgzt_8344_0';   // ★ 每页唯一要改的地方：本页 page_code（用于菜单高亮）
```

**只改这一处**是硬要求：`MENU_TREE`、`APP_KEY`、`SYSTEM_NAME`、`USER_NAME`、底部 tabbar 三项、底部左侧的菜单开关、抽屉开关逻辑都来自同一份附录 F 代码，**逐页保持一致**才不会出现"同一系统两种顶部/两种底栏"。

**硬约束**

| 约束 | 值 / 做法 | 理由 |
|---|---|---|
| 帧标记数量 | 每页**恰好 3 处** `PROTO_ONLY_START: LC_FRAME`（模板 / 脚本 / 样式各一处） | 下游按标记整块删除；多一处少一处都会删错 |
| 唯一改动点 | 只改 `PAGE_CODE` | 逐页手改帧会导致同一系统出现多种外壳。**新增的底部菜单开关不需要新常量**——它复用已有的 `navOpen`（`@click="navOpen = true"`），所以"每页只改一个常量"这条规则不变 |
| `MENU_TREE` 的 `route` | **手机版路由**（`/mobile/dynamic/…`），取自 `sys_lc_page_registry.route_path` | 手机版菜单点击必须落在手机版页面 |
| 类名前缀 | 帧内一律 `.lcm-` | 与 `.lcf-`（PC）和页面自身类名隔离 |
| 正文位置 | 只写在 `.lcm-main` 内 | 落地删帧后正文仍是一个完整页面（§6.6） |
| 底部左侧菜单开关 | **独立控件** `.lcm-menu-fab`（`van-icon name="bars"` + 「菜单」），与 `.lcm-tabbar` 同一行；**不是第四个 `van-tabbar-item`**；**不新增常量** | 平台底栏恰好三项；Vant 没有 `list` 图标、`bars` 才是"List 样式"——核验与取舍见 §6.5（2） |
| `<van-popup>` 的 `position="left"` | 宽 **78%**、高 `100%` | 与平台分类抽屉同款写法（`mobile-list.js:110`） |

### 6.5 两区的数据口径

**（1）左侧菜单区域 —— `MENU_TREE`**

写在帧·界面段（附录 F.3），形如：

```js
{ name: '课程资源管理', children: [
  { name: '课程信息工作台', page: 'kcxxgzt_8344_0', route: '/mobile/dynamic/lc_kcxx/kcxxgzt_8344_0' }
] }
```

**规则**：

1. **只有详细设计里"是否生成菜单 = 是"的页面才进菜单**；工作台、工作门户里的子页面、模态/抽屉承载的二级页面**不进菜单**（由入口按钮打开）；
2. `page` = 目标页面的 `page_code`；`route` = **平台落地路由（手机版）**，取自设计文件或 `sys_lc_page_registry.route_path`——**不要臆造**；
3. 菜单点击用帧·界面段里已写好的 `goPage`：先关抽屉，再 `router.push({ path: '/app/' + APP_KEY + m.route, query: { noLayout: '1' } })`；
4. **目录顺序固定**：**「工作门户」目录排在最上方（第一位）**，其余目录按详细设计的子系统顺序排列，门户端 / 用户端目录排在最后；
5. 目录内的菜单项按业务流程先后排列；**初始化只展开第一个目录**（`openDir = ref(0)`）；
6. 当前页对应项**高亮**（`m.page === PAGE_CODE`）；
7. **未核验项**：菜单树**不请求** `/system/menu/list`，是页面内常量（与 PC 同法）。平台手机端真实的菜单来源是 `sys_menu.is_mobile = '0'` 过滤（`views/mobile/index.vue` 的 `filterMobileRouters`）——**在示例库 `db_fs5s5c` 中 223 条菜单全部为 `is_mobile='1'`（手机端=否）**，即该库当前没有任何菜单被标记为手机端。原型阶段仍按设计文件的菜单树录常量。

**（2）底部区域 —— 菜单开关 + `TABBAR`**

照平台 `MobileLayout.vue` 的三项与顺序写，**不要自创第四项 tabbar**：

| 项 | `name` | 图标 | 行为 |
|---|---|---|---|
| 首页 | `/index` | `wap-home` | `router.push('/app/' + APP_KEY + '/index')` |
| 我的 | `/user/profile` | `manager` | `router.push('/app/' + APP_KEY + '/user/profile')` |
| 退出 | `logout` | `share-o` | **不是路由**，是动作：`showConfirmDialog(...)` 二次确认后登出 |

- 当前页不属于这三项时，`activeTabBar` 置空（与平台 `MobileLayout.vue:91-104` 的"匹配不到就重置"一致）；
- **正文自己的底部固定操作条**不放进底部 tabbar，而是放在 `.lcm-main` 的**最后**并用 `position: sticky; bottom: 0`（`.lc-action-bar`，附录 H）——这样它贴在内容区底部、**不压住帧的底部 tabbar**，且落地后 `.lcm-main` 消失时它自然落到视口底部，**不需要改样式**。

**底部左侧的菜单开关（本 SKILL 新增，平台无同款）**——用户要求"在底部左侧加一个 icon（List 样式），点击后向左弹出菜单树"：

1. **图标取 `van-icon name="bars"`；Vant 4 里没有叫 `list` 的图标。** 核验：装的是 **vant 4.10.2**（`huidiandian-ui/node_modules/vant/package.json`；`package.json` 写 `^4.9.24`），图标名与码点表就在 `vant/es/icon/index.css`（字体以 base64 woff2 内嵌在同一文件），**259 个图标名里没有 `list`**；含 `list` 的只有 `todo-list` / `todo-list-o`（带时钟的待办清单）、`balance-list` / `balance-list-o`（带 ¥ 的结算清单）、`list-switch` / `list-switching`。把内嵌字体解成 TTF 逐字形比对后，**`bars`（`U+E672`）就是通用的"List"字形：左三圆点 + 右三横线**，与平台 `assets/icons/svg/list.svg` 同形。所以"List 样式"在 Vant 里就是 `bars`；**不要写 `list`**——那是平台 SVG 图标体系（`vite-plugin-svg-icons` + 全局 `SvgIcon`，得用 `<svg-icon icon-class="list" />`）的名字，写进 `van-icon` 只会渲染成空白。帧内只用 `van-icon`、不混第二套图标体系（§3.4（5））。
2. **顶部原来的汉堡按钮（`.lcm-nav-btn` / `wap-nav`）删掉，全帧只留这一个开关。** 用户要的是"**加**一个底部开关"；同一个抽屉只保留一个入口：`.lcm-top` 退化成纯"系统名 + 当前用户"信息条（更接近平台的 `MobilePageHeader`，它本就没有抽屉开关）。两个入口要多一份状态与一条验收项，而这段外壳**落地就删**，没有兼容负担；`wap-nav` 与 `bars` 形状又接近，两个图标指向同一动作容易被当成两个功能。
3. **它是独立控件，不是第四个 `van-tabbar-item`**（`van-tabbar` 等分整条底栏，插第四项会挤掉平台三项的位置，也会把"打开抽屉"这个**动作**混进 `activeTabBar` 那份导航选中态）。做法：`.lcm-bottom` 一行 = 左 `.lcm-menu-fab`（`bars` + 「菜单」，56×70px、与底栏同高）＋ 右 `.lcm-tabbar`（`flex: 1 1 auto`）。**帧的底栏因此与平台不一致**（平台只有三项）——可以接受，因为整个帧·界面段落地即删（§6.7）。同一行里 `van-tabbar` 改写为 **`:fixed="false"`**（`.lcm` 已是 `height:100vh` 弹性列），顺带解决旧写法 fixed 底栏压住正文最后 70px 的问题。开关**不引入新常量**：`@click="navOpen = true"` 复用已有的 `navOpen`，"每页只改 `PAGE_CODE`"不变（§6.4）。

### 6.6 为什么这样才能"单独打开也看到完整框架"

四条同时成立，页面才真的能"自己站得住"（与《03-1》§6.5 同构）：

| # | 做法 | 为什么这样就成立 |
|---|---|---|
| 1 | **框架代码在页面文件里**（复制粘贴式包含），不引用任何兄弟文件 | 页面文件被移动、被复制、被单独粘进工作台，框架都跟着走，**不会缺文件** |
| 2 | 资源引入**只写包名**（`vue`、`vue-router`、`vant`、`echarts`），**不写 `./` `../` 相对路径**，也不引用同目录的 `.vue` | 资源解析**与文件所在目录无关**：这一页放在 `mobile/pages/`、放在 `src/views/mobile/dynamic/lc_kcxx/`、还是被粘贴到别处，都能解析到同一份依赖 |
| 3 | 菜单与 tabbar 数据是**页面内的常量**（`MENU_TREE` + 三项），**不请求 `/system/menu/list`** | 没有接口也能渲染出菜单与底栏；不需要登录态、不需要服务端菜单 |
| 4 | 顶部、左侧菜单、底部区域由**页面自己渲染**，预览时用 `?noLayout=1` 关掉平台自带外壳 | **不依赖任何"父路由 / 布局路由"**；平台外壳在不在，页面自己那一套都在 |

> **验收动作**：复制单页到 `huidiandian-ui/src/views/mobile/dynamic/{模型表名}/`，`npm run dev`，**开设备模拟并刷新**，打开
> `http://localhost:81/app/{appKey}/mobile/dynamic/{模型表名}/{pageCode}?noLayout=1`
> ——应当看到**完整的顶部（系统名 + 当前用户）、底部左侧的菜单开关（`bars`）、可滑出的左侧两级菜单、正文、底部三项 tabbar，且当前页菜单项高亮**。

### 6.7 落地时怎么处理主框架

```text
1. 删掉帧·界面段：三处标记之间的一切
   （<template> 里的 LC_FRAME 注释块、<script setup> 里的 LC_FRAME 注释块、<style scoped> 里的 LC_FRAME 注释块）
2. 保留帧·资源段（import 语句）——平台本来就允许这些 import
3. 页面正文（业务区块）不动；接着按 §十一 替换三个缝
4. 删完之后页面根仍是 <div class="lc-page …">，正文直接由平台 MobileLayout 的 .mobile-main 承载
5. 正文自带的内边距与区块外边距必须仍然成立（附录 H 已按此设计；见 §6.5（2）与 §12.4）
```

> **为什么必须删**：动态页在移动设备上是 `MobileLayout` 的子路由（`dynamicPageGuard.js:101 / 140-149`），`MobileLayout` 已经渲染 `van-tabbar`。**不删就会出现两条底部栏**（§4.5 反向验证 A），且 04-2 的观感比对必然不过。

### 6.8 验收

- [ ] 每个页面 `<script setup>` 顶部有 `FRAME_ASSETS_START / END`；帧·界面段在 `<template>` 最外层
- [ ] 帧·界面段三处都有 `PROTO_ONLY_START: LC_FRAME` / `PROTO_ONLY_END`，且**只有这三处**
- [ ] 每页只改了 `PAGE_CODE` 一个常量（`MENU_TREE` / `SYSTEM_NAME` / 底部三项 / 状态与他人逐字一致）
- [ ] 预览时（`?noLayout=1`）**顶部 / 左侧菜单 / 正文 / 底部** 四区齐全，**无平台自带布局叠加**（只有一条底栏）
- [ ] **底部左侧的菜单开关**（`bars`，独立控件、**不算 tabbar 的一项**）能**从左滑出**左侧菜单；初始化**只展开第一个菜单目录**；当前页菜单项**高亮**；右侧三项 tabbar 与平台一致，"退出"走二次确认
- [ ] 每个菜单项都能跳到对应页面（`page` 与 `route` 都指向真实存在的手机版原型文件 / 手机版路由）
- [ ] 页面没有任何 `./` `../` 形式的资源引用、没有 `<iframe>`、没有 `<script src>`
- [ ] 删掉帧·界面段后，页面正文仍是一个结构完整的 SFC（试删一次再还原），**且正文左右内边距与区块间距不塌**

---

## 七、第 3 步 平台生成页面原型开发（手机版）

> **平台生成页面**（`page_type` = `list` / `form`）是**将由字段组件 + 字段属性生成**的页面。手机版的那一份由**集中配置一次生成两端**（《02》§6.2 与 `sfc-generator/builder/mobile-list.js`、`mobile-form.js`）。原型要做的不是"实现"，而是**把生成结果应该长什么样画出来**，并与详细设计的配置结论**逐项对齐**。

### 7.0 本步的四要素

| 项 | 内容 |
|---|---|
| **输入** | `{pageCode}.md` 详细设计 + 电脑版同页原型 + `数据模型（表结构）.md` 字段白名单 |
| **工具 / 入口** | 文件编辑；字段白名单可查活库 `sys_lc_model_column`（`table_id` = 模型 id）；生成器口径可读 `huidiandian-ui/src/utils/sfc-generator/builder/mobile-*.js` 与 `mapping/mobile-vant.js` |
| **产物** | `mobile/pages/{列表页 pageCode}.vue`、`mobile/subpages/{添加|修改|查看页 pageCode}.vue` |
| **成功判据** | §7.4 验收清单；字段中文名与物理名、列表形态、查询条件、`component_type` 映射与生成器口径一致 |

### 7.1 列表页规范（手机版）

平台生成的手机版列表页的真实形态（已核验 `mobile-list.js`）：

```text
<div class="mobile-list-container">
  <div class="ml-topbar">                 ← 一行：van-search 一个查询条件 + 「分类」按钮 + 「筛选」按钮
  <van-pull-refresh> <van-list>           ← 下拉刷新 + 无限滚动（onLoad / onRefresh）
     <van-cell>  标题 + 摘要若干行           ← 题文 / 图文 / 卡片三种形态
        └ 行尾操作按钮 或 行尾箭头
  <van-button round icon="plus" class="add-btn">   ← 悬浮新增按钮
  <van-popup position="left"  width 78%>   ← 左侧分类抽屉
  <van-popup position="right" width 86%>   ← 右侧高级查询抽屉
  <van-popup position="right" 全屏>        ← 表单承载（DynamicRenderer）
</div>
```

原型逐项照这个形态画：

| 项 | 规范 | 理由 / 出处 |
|---|---|---|
| **顶部工具条** | 一行内：**一个查询条件**（`van-search`，只显示输入框、**不显示字段名**，`placeholder` 为「请输入XXX」）+ **分类按钮**（有左树字段时）+ **筛选按钮**（有高级查询条件时） | `mobile-list.js:183-184 / 96-105` |
| **分类树** | 点「分类」→ **从左滑出抽屉**（`position="left"`、宽 78%）；抽屉内第一项固定「全部」，其余按层级缩进；选中后**关闭抽屉**并按**真实字段名**过滤 | `mobile-list.js:108-120`；《02》§6.7 |
| **高级查询** | 点「筛选」→ **从右滑出抽屉**（`position="right"`、宽 86%）；抽屉底部「重置 / 查询」两个按钮 | `mobile-list.js:123-137` |
| **列表形态** | 三选一：**标题行列表**（只显示标题）/ **题文列表**（标题 + 1~2 行摘要）/ **图文列表**（左侧图位 + 右侧题文）；模型级 `list_display_type` 决定 | 《02》§6.7；`mobile-list.js:139-155` |
| **行尾** | 行尾显示**右箭头小图标**（`van-icon name="arrow"`），点击弹出该条**详情**（底部抽屉或全屏） | 《02》§6.7 |
| **卡片形态** | 一行数据一个卡片；卡片内**一行一个字段、首行加粗、字段 ≤6** | 《02》§6.7 |
| **分页** | **下拉刷新加载一屏，滚到底自动加载更多**（`van-list` 的 `finished-text="没有更多了"`）；**不做电脑版那种右下分页条** | `mobile-list.js:186-187` |
| **勾选与批量** | 列表用**多选模式**；勾选集合与「修改 / 删除 / 导出选中」**共用同一份**；批量操作条固定在**底部** | 《02》§6.2.2 |
| **操作按钮** | 电脑版"不设操作列 + 上方按钮点亮"的结论**保留**；手机版把按钮区收进**顶部操作条**或**底部操作条**（优先底部），**行内只留首列链接与状态标签** | 《03-1》§12.5（4）的手机版改写 |
| **状态类字段** | 渲染为**状态标签**（`van-tag` round 或 `.lc-tag`），不显示裸文本 | 《03-1》§12.5（2）的手机版改写 |
| **空态** | `van-empty` 或 `.lc-empty` + 业务文案，宽度自适应屏幕 | — |
| **左右滚动** | 任何宽度下**不出现左右滚动条** | 《02》§6.7 |

### 7.2 添加 / 修改页规范（手机版）

平台生成的手机版内容页真实形态（已核验 `mobile-form.js`）：`<div class="mobile-form-container form-{mobileFormStyle}">` + `<van-nav-bar :title left-arrow @click-left="onBack" />` + `van-cell-group inset` 内的 `van-field`。

| 项 | 规范 | 出处 |
|---|---|---|
| **打开方式** | 两种，按详细设计选：① 从列表页**从右滑出全屏抽屉**（`van-popup position="right"`，`{width:'100%',height:'100%'}`，内部 `DynamicRenderer`）——平台生成页的默认做法；② `router.push` 到独立的手机版表单页 | `mobile-list.js:206-208` |
| **页面顶部** | 独立表单页用 **`<van-nav-bar :title="页面名" left-arrow @click-left="onBack" />`**；抽屉内承载时用抽屉自己的标题行 | `mobile-form.js:56`、`views/mobile/lc_nrfb/form.vue:3` |
| **字段布局** | **字段单列**；`:deep(.van-field__label)` 宽约 84px；长文本用 `type="textarea"` + `:rows` / `autosize` | 《02》§6.7 |
| **内容页风格** | 模型级 `mobile_form_style`：`single-bg` / `double-bg` / `single-plain` / `double-plain`（一行一字段 / 两行一字段 × 标题带背景 / 无背景） | 《02》§6.7；`mobile-form.js:12-18` |
| **选择类字段** | `van-field`（`readonly` `is-link`）→ 点击弹**底部面板**（`van-popup position="bottom" round`）→ 内嵌 `van-picker` / `van-date-picker` / `van-cascader` | 手机版技术栈文件 §四（5） |
| **标签选择** | 用 `:field-names` 显式绑定字段名：分类树 `{ text: 'name', value: 'id', children: 'children' }`；部门树 `{ text: 'label', value: 'id', children: 'children' }` | 《03-1》§12.9 / 分类树接口约定 |
| **上传** | `van-uploader`；图片 `accept="image/*"`；文档限格式并 `:preview-image="false"`，自定义列表展示已上传文件 | 手机版技术栈文件 §四（5） |
| **必填** | 标签后**红色 `*`**（`.lc-required::after`）；提交时校验，**不通过不关抽屉**，失败字段下方给一行红色提示 | 《03-1》§7.2 的手机版改写 |
| **底部操作** | 底部固定操作条：**保存（主）+ 取消**；用 `van-action-bar` 或 `.lc-action-bar`（`position: sticky; bottom: 0`，附录 H） | 手机版技术栈文件 §四（5） |
| **保存后** | **关闭抽屉/返回，并刷新背后的列表、分类树计数与统计** | 《03-1》§7.2 的手机版改写 |
| **页面顶部不显示** | 不重复显示系统名与位置导航（主框架已有）；只显示**返回 + 页面名称 + 必要操作** | 《02》§6.7 |

### 7.3 查看页规范（手机版）

| 项 | 规范 |
|---|---|
| 打开方式 | 与修改页相同的两种承载方式；页脚只有**关闭 / 返回** |
| 字段排布 | **一行一个字段**（标签在左、值在右，或标签在上、值在下）；`.lc-field-row`（附录 H） |
| 只读观感 | 输入类字段**浅灰底 + 灰字**；`van-field` 用 `:readonly="true"` 并加 `.is-readonly`；不出现「选择 / 添加 / 上传」按钮 |
| 富文本 | 按**只读文本块**渲染（`.lc-readonly-block`），**不要渲染成可编辑编辑器** |
| 关联字段 | **只显示已关联数据**，不出现「选择」入口 |
| 禁止做法 | **不要用"整个表单一起禁用"代替字段级只读**——那样富文本与关联数据不回显（与《03-1》§7.3 同一条理由） |

### 7.4 页签式聚合（主模块的查看页 / 修改页，手机版）

主模块的查看页 / 修改页在电脑版用**左侧**页签；手机版改成**顶部横向滚动页签**：

> **这些页签是这一页内部的内容切换，不是页面层级**（§2.2）：点一个页签换的是**本页自己的内容区**，里面画的是**本页自己的**字段重排与区块——**不跳转、不新开文件、不嵌入别的页面文件**，页签也**不占新的 `page_code`**。

1. 页签条在正文顶部，`overflow-x: auto; overflow-y: hidden; white-space: nowrap`，**不换行**，用 `.lc-tabbar-scroll` + `.lc-tab`（附录 H）；
2. 第一个页签名称 = **`{主模块名称}详情`**；
3. **点中的页签高亮**（主色渐变底 + 白字）；
4. **页签数量 >4 时允许横向滚动**，不换行、不折行；
5. 点击页签切换下方内容；**页签内的图表必须在页签激活后初始化**（`v-if` + `nextTick` + `resize()`）；
6. **子模块的详情页 / 修改页不要使用页签**（与《03-1》§7.4 第 6 条一致）。

### 7.5 验收

- [ ] 四类页面（列表 / 添加 / 修改 / 查看）**都有手机版 `.vue` 文件**，可从列表页的按钮 / 链接打开
- [ ] 列表页：顶部一行 = 一个查询条件 + 分类 + 筛选；**分类是左侧抽屉、筛选是右侧抽屉**；列表为题文/图文/卡片 + 行尾箭头；下拉刷新 + 加载更多；**无右下分页条**
- [ ] 指标卡：**2 个或 4 个、一行两个**；需求里没有指标卡就**整块不显示**
- [ ] 添加 / 修改页：**字段单列**、必填有红 `*`、选择类走底部面板、底部固定操作条、保存后**关闭并刷新背后数据**
- [ ] 查看页：**字段一行一个 + 字段级只读 + 灰化**；无保存按钮
- [ ] 主模块查看 / 修改页为**顶部横向滚动页签**（首页签为「{主模块名}详情」、>4 个可横滚、子模块页无页签）
- [ ] 字段名 / 字段顺序 / 列表形态 / 查询条件与详细设计**逐字一致**；**无左右滚动条**

---

## 八、第 4 步 在线页面原型开发（手机版）

> **在线页面**是要**在线编写前端代码 + 在线开发数据服务**的重点页面。原型阶段**完整实现**它——除三个缝与帧·界面段以外，其余代码在落地时一字不改。
>
> **★ 本节有三处写的是「生成页面」，不写原型**：§8.1 通用工作台、§8.3 角色工作门户、§8.4 资源分配工作台**由平台按配置生成**（业务模型引擎），**不产出 `.vue` 原型文件**，页面类型在《页面清单与页面类型分配表》里一律填**表单页面（生成页面）**。这三节保留为**生成结果的观感与验收基线**——照此验收生成结果，**不是照此手写原型**。

### 8.0 本步的四要素

| 项 | 内容 |
|---|---|
| **输入** | 该页详细设计（布局 + 功能 + 数据服务 + 区块拆分）+ 电脑版同页原型 + `数据服务清单.md` |
| **工具 / 入口** | 文件编辑；原型阶段不调端点（Mock）；落地走 `/app/{appKey}/ai/write/{pageId}` |
| **产物** | `mobile/pages/{pageCode}.vue`（看板 / 门户端重点页）；工作台 / 工作门户 / 资源分配为**生成页面**，本节只作观感与验收基线（§8.1 / §8.3 / §8.4） |
| **成功判据** | §8.6 验收清单；四区分明、专用可视化用真库、指标卡与图表按手机版口径 |

### 8.1 通用工作台（手机版，★ 配置生成，不写代码）

**不存在「主模块工作台」这个概念**：工作台只有一种——**通用工作台**，它是平台的一个业务模型，**由配置生成**；手机版由同一配置行的「**生成手机版**」产出（配置页 `/app/{appKey}/lowCode/workbench`；口径见《02》§6.5.1）。页面类型在《页面清单与页面类型分配表》里填**表单页面（生成页面）**，**不是重点页面**。

下面这一组**保留为「生成结果的观感与验收基线」**，不再是需要手写的在线页面原型。

以活库已核验的**课程信息工作台手机版**（`kcxxgzt_8344_0`，61,130 字符）为形态基准，生成结果应呈现：

| 区域 | 规范 |
|---|---|
| **顶部信息条** | 业务标题（可点开标题详情）+ 状态标签行 + **一行操作按钮**（保存 / 提交审核 / 更多）；**不重复显示系统名**（主框架已有） |
| **指标卡** | **2 或 4 个、一行两个**；每卡**不同柔和渐变** + 右侧 `van-icon`；数值 18px 上下、标签 11~12px；超宽超高自动隐藏 |
| **九宫格功能入口** | 3 列；每格 = 圆角图标底 + 名称；**触控区 ≥44px**；点击打开对应功能（抽屉 / 跳转 / 提示） |
| **页签** | **顶部横向滚动页签**（不换行）；页签切换正文；页签内图表在激活后 `nextTick` 初始化 |
| **区块** | 每个功能区块是一张**白卡片**（`.lc-card`），标题行**浅色渐变背景** + 左侧图标 + 标题，标题右侧可放一个「更多 / 操作」按钮 |
| **列表** | 题文 / 图文列表 + **行尾箭头**；点击弹出该条**详情卡**（底部抽屉） |
| **抽屉** | ① 高级查询（右滑，宽 86%）；② 分类 / 章节树（左滑，宽 78%）；③ 功能操作面板（底部 `van-action-sheet`）；④ 表单承载（底部或全屏 `van-popup`） |
| **提示** | 全部走 `showToast` / `showDialog` / `showConfirmDialog`；**严禁原生 `alert` / `confirm`** |
| **AI / 耗时操作** | 要有进度展示与结果展示（`van-loading` + 逐条消息 + 结果框） |
| **一对一 / 一对多分流** | 与电脑版同一口径（《03-1》§8.2），只是版式改卡片 / 列表 + 底部抽屉 |
| **无左右滚动条** | 任何宽度下 |

### 8.2 统计看板 / 数据分析页（手机版）

| 项 | 规范 |
|---|---|
| 指标卡 | **2 或 4 个、一行两个**（上限 6）；每卡不同渐变 + 右侧图标；超宽超高自动隐藏 |
| 图表 | `import * as echarts from 'echarts'`；容器**不写死像素宽**（`.lc-chart { width:100%; height:240px; }`）；**一行一个图表卡片**；`onMounted` 或页签激活后 `nextTick` 初始化，`resize()` 按卡片实际宽度自适应；`onUnmounted` `dispose()` |
| 图例 / 容器滚动 | 需要横向滚动时加 `scrollbar-width: thin`；**页面整体不出现横向滚动条** |
| 列表区块 | 若含明细列表，按 §7.1 的列表规范 |
| 空态 / 加载态 | `van-empty` / `.lc-empty`；`van-loading` 或骨架屏，不得留白 |

### 8.3 角色工作门户页面（手机版，★ 配置生成，不写代码）

**角色工作门户不是手写页面**：它也是平台的一个业务模型，**由配置 +「生成」产出**（在角色管理页按角色配置；口径见《02》§6.5.1），页面类型在《页面清单与页面类型分配表》里填**表单页面（生成页面）**，**不是重点页面**。

**本节怎么用**：照平台按同一套配置生成出来的页面形态，对照验收生成结果——下面这一组是**生成结果的观感与验收基线**，不是照此手写原型。

- **名称格式**：`角色名称 + 子系统名称 + 工作门户`；**生成菜单**，入口为手机版菜单；
- **布局**：电脑版是"左 20%~30% 阶段页签 + 右列表"；手机版改成**顶部横向滚动阶段页签**（最后一个阶段是**统计分析**）+ 下方数据列表；
- 数据列表按 §7.1；**第一列带链接**、**不设操作列**；
- 单个阶段对应多个模块时，用**页签组**（一个模块一个页签）或**分组卡片**；
- **工作门户只是数据列表和功能按钮的聚合**：不展示数据详情、不处理数据业务。

### 8.4 资源分配工作台页面（手机版，★ 配置生成，不写原型）

**判定**：是否需要资源分配业务模型，要根据子系统实际功能需求分析判断；不使用该模型时本节不适用。

**该页面已由「资源分配业务模型」按配置生成**（平台的**第四类业务模型**：配置页 `/app/{appKey}/lowCode/resourceAlloc`、配置表 `sys_lc_resource_alloc_config`；**一次配置产出四类页面**——资源分配工作台 `zyfp_gzt_{配置id}` / 我的资源列表 `zyfp_my_{配置id}` / 资源使用概况 `zyfp_sygk_{配置id}` / 资源使用工作台 `zyfp_sygzt_{配置id}`，**电脑版与手机版共用同一 `page_code`**、靠 `terminal_type='mobile'` 区分；另有 11 个 `api_ra_{配置id}_*` 数据服务与两张分配表。口径见《02》§6.5.2、《04-1》附录 I.8）。它的产物是**表单页面（生成页面）**，**不是重点页面**，**不手写前端代码、也不需要画原型**。

**本节因此改成「照此验收生成结果」**：下面这一组是**手机版生成结果的观感与验收基线**，**不再是需要手写的在线页面原型**。

- **名称格式**：`主模块名称 + 分配`；**不生成菜单**，入口为工作门户主模块数据列表中的**分配按钮**；
- **顶部通栏**：单个资源名称、概要信息、**已分配用户数量**；
- **下方**：电脑版是"左按钮列表 + 右用户信息列表"；手机版改成**顶部操作按钮行（加入分配 / 取消分配 / 已分配 / 未分配）+ 下方用户信息列表**；
- 列表上方查询条件与操作按钮控制在**两行内**：第一行 = 一个查询条件 + 查询 + 重置 + 筛选（右侧抽屉显示全部条件）；第二行 = 操作按钮；
- 列表行尾箭头打开用户详情（底部抽屉）。

### 8.5 门户端 / 用户端重点页面（手机版，★ 不带帧·界面段）

门户端（`/portal`）与用户端渲染的**仍是同一份在线页面**，只是外层承载不同。手机端门户另有**手机端门户壳**：

- 移动设备访问 `/portal/mobile/dynamic/...` 时，外层换成 `views/mobile/portal.vue`（`dynamicPageGuard.js:104-108`）；
- 门户壳负责**头部 / 底部模板**（`visitor_header_m01` / `visitor_footer_m01`，由「游客端配置」在线编辑发布），**内容区页面只输出正文**；
- **生成器已按这个分工产出**：`sfc-generator/builder/visitor-mobile-form.js` 与 `visitor-mobile-list.js` 的头注释写明"**输出仅内容区（头部/底部由手机端门户壳 mobile/portal.vue 渲染）**"。

**因此本 SKILL 的口径**：

| 页面类别 | 帧·资源段 | 帧·界面段（顶部 / 左侧菜单 / 底部） |
|---|---|---|
| 管理端手机版页面（`/app/{appKey}/mobile/dynamic/...`） | ✅ 保留 | ✅ **要**（本 SKILL 的主体） |
| **手机端门户 / 用户端页面**（`/app/{appKey}/portal/mobile/dynamic/...`） | ✅ 保留 | ❌ **不写**——头部 / 底部由手机端门户壳提供 |

在《页面清单与页面类型分配表》里，这些页面的"终端"列写 **门户端（手机）**，页面类型仍写**在线页面**。

### 8.6 验收

- [ ] 每个手机版在线页面**都有 `.vue` 文件**，且可从入口（菜单 / 列表页按钮 / 工作门户数据行）打开；所有抽屉/模态都能开关，关闭后**背后数据会刷新**
- [ ] 工作台：顶部信息条 + 指标卡（2 或 4，一行两个）+ 九宫格入口（触控 ≥44px）+ 顶部横滚页签；左滑分类抽屉、右滑高级查询抽屉、底部操作面板都可用
- [ ] 看板：指标卡口径正确；`echarts` 真库渲染成功，窗口缩放自适应；**一行一个图表卡片**
- [ ] 工作门户：顶部横向阶段页签（最后是统计分析）+ 下方数据列表；点数据行能弹出详情抽屉
- [ ] **资源分配**（按子系统功能需求判定是否使用）：判定要用的，四类页面（资源分配工作台 `zyfp_gzt_{配置id}` / 我的资源列表 `zyfp_my_{配置id}` / 资源使用概况 `zyfp_sygk_{配置id}` / 资源使用工作台 `zyfp_sygzt_{配置id}`）由资源分配业务模型按配置生成（§8.4），**手机版与电脑版是同一 `page_code` 的两条记录、靠 `terminal_type='mobile'` / `'pc'` 区分**；生成结果与 §8.4 的观感与验收基线一致；**分配表已由「生成分配表」建出**；页面类型在页面清单里填**表单页面（生成页面）**，不是重点页面
- [ ] 门户端 / 用户端页面**不带帧·界面段**（头部 / 底部由门户壳提供）
- [ ] **无左右滚动条**；触控 ≥44px；正文 ≥12px；控制台无报错

---

## 九、第 5 步 手机版与电脑版的差异台账与回改规则

> 这一步手机版独有：把"为了移动端而改掉的东西"显式记账，避免在落地阶段被误认为"实现漏了"。

### 9.1 差异台账（每页交付时随页附一份，可写在交付说明里）

| # | 电脑版原样 | 手机版改成 | 替代路径是否写明 |
|---|---|---|---|
| 1 | 多列宽表（≤6 列） | 题文 / 图文 / 卡片列表 + 行尾箭头 | 列信息在详情抽屉里完整呈现 |
| 2 | 左侧常驻分类树（宽度 20%） | 左侧抽屉（点「分类」按钮弹出，宽 78%） | 选中节点名称显示在列表标题行 |
| 3 | 右侧高级查询抽屉 | **右侧**抽屉（宽 86%） | 与电脑版同一组条件、同一「查询 / 重置」 |
| 4 | 操作列（不设）+ 上方按钮点亮 | 底部批量操作条 + 顶部操作行 | "先点『多选』再选行"写进页面 |
| 5 | 横向页签（主模块查看 / 修改页在左侧） | **顶部横向滚动页签** | 页签内容一一对应 |
| 6 | 模态 90%×90% | **底部抽屉或全屏** | 关闭方式（关闭 / 取消 / 点遮罩）三种都要能关 |
| 7 | 选择类 / 日期类下拉 | 底部弹出面板 | — |
| 8 | 图表一行一个、`el-*` 表单 | 同左，控件换 `van-*` | — |
| 9 | 分页条（右下） | 下拉刷新 + 加载更多 | "没有更多了"文案 |
| 10 | 顶部 / 左侧菜单来自主框架（PC 帧） | 顶部 / 左侧菜单抽屉 / 底部区域（**左侧菜单开关** + 三项 tabbar）（手机版帧） | 落地后由平台 `MobileLayout` 与手机端首页「全部」承接（**菜单开关随帧删除**） |

**硬约束**：台账里每一行若**没有**写明替代路径，视为"功能减少"，**验收不通过**。

### 9.2 回改规则（发现差异要回到哪里改）

| 发现的问题 | 回到哪里改 | 不要怎么做 |
|---|---|---|
| 手机版发现**详细设计本身就缺**移动端口径（例如没写指标卡数量、没写列表形态） | **回到 `02-详细设计/{pageCode}.md` 的"手机版差异"小节**补写，再同步原型 | 不要只在原型页里"就地发明"，否则两端不一致 |
| 手机版发现**电脑版原型**的区块 / 字段 / 接口写错了 | **回到《03-1》的原型页与详细设计**先修正，再同步手机版 | 不要在手机版里单边改字段名或 `code` |
| 手机版发现某入口在移动端确实无法承载 | 在详细设计与两版原型里**同时**写明替代路径 | 不要静默删除 |
| 手机版发现平台生成器的移动端产物不符合预期 | 记录到验收清单，**作为平台侧问题上报**（生成器在 `sfc-generator/builder/mobile-*.js`），**不要改原型去迁就** | 不要把生成器的缺陷复制进原型 |

---

## 十、第 6 步 Mock 数据与交互

> **与《03-1》§十 完全相同的部分不在此重述**（Mock 必须写成 `async` 函数、字段名逐字取自数据模型、无空按钮、模态关闭刷新、提示文案用业务语言、错误注入不得出现"模拟/演示"字样）。下面是**手机版另需遵守的**部分。

### 10.1 手机版补充要求

1. **列表 Mock ≥10 条**，覆盖典型值 / 边界值 / 空值；时间有间隔；
2. **卡片 / 题文列表的摘要字段**要与数据模型的字段对得上（如 `title` + `summary`）；
3. **图片用真实可访问的公网 URL**（`img.yzcdn.cn/vant/*`、Unsplash、placehold.co），**不要留空 `src`**；
4. **耗时操作**要有进度展示（`van-loading` 或 `van-progress`）与结果展示（`showDialog`）；
5. **九宫格每个入口都要有动作**（打开抽屉 / 跳页面 / 发提示），**不允许空按钮**；
6. **底部 tabbar 三项都要有动作**（跳首页 / 跳我的 / 退出确认）；**底部左侧的菜单开关要有动作**（打开左侧菜单抽屉）。

### 10.2 模态与抽屉的手机版规范

| 项 | 规范 |
|---|---|
| 承载形态 | **底部抽屉**（`van-popup position="bottom" round :style="{ maxHeight:'80%' }"`）或**全屏**（`:style="{ height:'90%' }"` / `width:100%;height:100%`） |
| 关闭方式 | 关闭按钮（`van-icon name="cross"`）、取消按钮、**点遮罩**；三种都要能关 |
| **关闭后必须刷新** | 新增、修改、删除、批量删除、导入，以及**任意抽屉/模态关闭后**（保存成功、取消、点关闭、点遮罩），都必须**重新加载数据**——**禁止只提示成功或只关窗口却不刷新** |
| 刷新范围 | 列表数据 + 分类树节点计数 + 指标卡 / 图表 |
| 实现口径 | 抽屉/模态统一绑定 `@close` / `@closed` → 调 `getList()`（及 `loadStats()` / `initChart()`） |

### 10.3 原型页面里**不该有**的东西（★ 明确清单）

| 不该有 | 为什么 |
|---|---|
| `<!doctype>` / `<html>` / `<head>` / `<body>` 外壳 | 不是 SFC，工作台编译不过 |
| `<script src="…">` / `<link rel="stylesheet">` | 平台不允许引外部脚本与样式；依赖已在 `node_modules` |
| `<iframe>` | 不用内嵌框架承载页面（§6.1）。**注**：活库手机版页面把"详情操作页"放进 `<iframe class="detail-frame">`，**那是上一代做法的残留**，原型里不要复制 |
| `fetch(` / `XMLHttpRequest` / `localStorage` / `sessionStorage` / `document.cookie` / `eval(` / `new Function` / `parent.` `top.` / `javascript:` | 平台红线（与《03-1》附录 D.2 同一份） |
| `import … from '@/api/…'` / `'@/store/…'` / `'@/components/…'` | 明令禁止的 import |
| `lc.*` 任何调用 | 当前平台没有该运行时 |
| `.h5.html` / `{pageCode}.h5` / `/page/design/*` / `syncMobileMenu` / `linkPageId` | 上一代平台的命名与端点 |
| **`{xxx}` 形式的提示词占位符残留**（典型：`{template_detail_page}`） | 后端**没有替换实现**；活库手机版页面里就残留着 `formUrl.value = '{template_detail_page}?noLayout=1&module=' + …`（§11.1） |
| 相对路径引用（`from './…'` / `from '../…'`） | 页面被复制到别处就解析不到 |
| `lang="scss"` / `lang="less"` / `lang="ts"` / JSX | 无编译步骤 |
| emoji、图标字体（除非该页详细设计写明理由） | 图标用 `van-icon`（§3.4（5）） |
| "原型 / 演示 / 模拟 / 示例" 等字样 | 文案红线（业务文案要真实）。**注**：活库手机版页面里有 `showToast('已删除（模拟）')` 这类文案，**原型里严禁复制** |
| `// TODO` / `// 这里写逻辑` 等占位符 | 交付前必须为零 |
| 空按钮、死链接 | 《03-1》§10.2 |

---

## 十一、第 7 步 转换缝（★ 本节是"能零改写正文落到系统"的关键）

### 11.1 四个缝（标记与替换关系）

**标记与《03-1》§11.1 逐字相同**（同一套下游工具复用）；只有 `OPEN_SUBPAGE` 的落地目标不同。

| 缝 | 标记 | 原型阶段实现 | 落到系统时（04-2） |
|---|---|---|---|
| **取数** | `/* PROTO_SEAM_START: DATA */` … `/* PROTO_SEAM_END */` | `async loadXxx(params)` 返回 Mock 数组 | 函数体换成 `await request({ url: '/lowCode/data/{tableName}/list', params })` 或 `await request({ url: '/api/lc/data-service/{code}', method:'post', data: params })` |
| **打开二级页** | `/* PROTO_SEAM_START: OPEN_SUBPAGE */` … `/* PROTO_SEAM_END */` | `openSubpage(pageCode, params)` 内用**底部抽屉 / 全屏 `van-popup`** 承载 | **换成手机版二级页**：`router.push('/app/' + APP_KEY + '/mobile/dynamic/{模型表名}/' + pageCode + '?noLayout=1')`；或承载真实子页面的抽屉 |
| **提示** | `/* PROTO_SEAM_START: NOTIFY */` … `/* PROTO_SEAM_END */` | `notify(text)` 内调用 `showToast(text)` | **无需改**（`showToast` 两边都能用）；保留缝只为统一提示口径 |
| **手机版主框架·界面段** | `<!-- PROTO_ONLY_START: LC_FRAME -->` … `<!-- PROTO_ONLY_END -->`（模板 / 脚本 / 样式各一处） | 顶部 + 左侧菜单抽屉 + 底部区域（**左侧菜单开关 + 三项 tabbar**）+ `.lcm-*` 样式 | **整块删除**（平台 `MobileLayout` 已提供底部导航，§6.7） |

**`OPEN_SUBPAGE` 的目标路由怎么来（硬约束）**

- **不要臆造**：优先查 `sys_lc_page_registry.route_path`（按 `page_code` + `terminal_type='mobile'` + `model_id`/`page_category`）；
- 或者调 **`GET /api/lowcode/page/customDetailPage?tableName={主表}&terminalType=mobile`**——该端点按 `page_function_type` = 数据详情 + `terminal_type` 查页面记录，并**自动拼出带 `/mobile` 前缀的 route_path**（`SysLcDynamicPageController.java:256-295`，已核验）；
- **找不到任何目标页时**：不得中断，也不得自写弹窗表单；在没有对应详情页的情况下按详细设计的替代路径处理，并在页面里写明。

> **⚠️ `{template_detail_page}` 是坏占位符**：手机版技术栈文件 §四（3）2）要求"当前模块的详情操作页面的网址是：`{template_detail_page}`"，但**后端没有替换实现**，它会以**字面量**残留在生成的代码里（活库手机版页面第 1160 行就是 `'{template_detail_page}?noLayout=1&module=' + …`；平台《页面设计引擎使用说明》§2.4 与常见问题表也把它列为已知残留问题）。
> **本 SKILL 的口径**：原型里**绝不写** `{template_detail_page}`；`OPEN_SUBPAGE` 缝里直接写**可读的本地二级页调用**，落地时按上面两条真路由改写。

### 11.2 缝的放置要求

1. **每页都要有 `DATA` 与 `NOTIFY` 两个缝**；有二级页面的页面还要有 `OPEN_SUBPAGE` 缝；**每页都要有帧·界面段的三处 `PROTO_ONLY_START: LC_FRAME`**；
2. 缝内**只放"将来要改的东西"**；
3. 缝的起止标记**必须逐字一致**，不要在标记中间插注释；
4. 位置固定：`DATA` 缝在 `<script setup>` 的 Mock 区，`OPEN_SUBPAGE` 紧跟其后，`NOTIFY` 在其后；帧·界面段的 `PROTO_ONLY` 三处分别落在 `<template>` / `<script setup>` / `<style scoped>`；
5. **正文里的 `DATA` / `OPEN_SUBPAGE` / `NOTIFY` 三个缝不允许被 `PROTO_ONLY` 包住**——它们落地时是"替换"，不是"删除"。

### 11.3 图表 / 日历 / 甘特 / 地图 / 流程**不是转换缝**

原型里就用 `echarts` / `@fullcalendar/vue3` / `dhtmlx-gantt` / `@vuemap/vue-amap` / `@vue-flow/*` 直调，**落到系统后一字不改**——这些库在 `huidiandian-ui/package.json` 里都有（附录 G）。

**必须调真库、禁止假实现**（手机版技术栈文件 §四（8）与 §二同口径）：

| 类型 | 触发词 | 强制实现 | 禁止的假实现 |
|---|---|---|---|
| 图表 | 图表 / 折线 / 柱状 / 饼图 / 趋势 / 统计图 | `echarts.init` 或 `<LcChart>` / `<VChart>` | 纯 `div` / `van-progress` 拼"图"、假 SVG |
| 日历 | 日历 / 日程 / 排期 / 月视图 | `<FullCalendar>` 或 `<LcCalendar>` | 纯 CSS 月历格子 |
| 甘特 | 甘特 / Gantt / 时间轴排程 | `gantt.init`（dhtmlx-gantt）或 `<LcGantt>` | `div` + 百分比条、`van-progress` / `van-steps` 冒充 |
| 地图 | 地图 / 标注点 / 区位 / 高德 | `VueAMap` / `<MapSelect>` | 静态图片 / `div` 假地图 |
| 流程 / 拓扑 | 流程图 / 拓扑图 / 节点连线 | `<VueFlow>` + Background / Controls / MiniMap | 纯 `div` + `border` 假节点 |

**手写 dhtmlx-gantt 时的硬约束**（`dhtmlx-gantt@^9`，`gantt` 是**全局单例**）：任务用**扁平数组 + `parent` 字段**（根为 `0`），**不要嵌套 `children`**；遍历用 `gantt.eachTask`（**没有 `getTaskByType`**）；预警用 `gantt.templates.task_class`（**没有 `addTaskCss`**）；悬停用 `gantt.plugins({ tooltip: true })` + `gantt.templates.tooltip_text`；切换页签时先 `destructor()` 再 `init()`，刷新优先 `clearAll` + `parse`；导出前先 `typeof gantt.exportToPNG === 'function'`；时间尺度用 `gantt.config.scales`（v9 里 `scale_unit` 无效）。**能用 `<LcGantt>` 就不要手写。**

**手机版图表适配（技术栈文件 §四（8））**：统计图表需在 `onMounted` **或页签切换后**初始化，并调用 `resize()` 确保宽度 100% 适配容器。

**工作流组件按模块开关**（`sys_lc_model_table.is_workflow_enabled` / 提示词里的「是否已启用工作流」）：**启用时**表单 / 详情页用 `<LcAuditRecord :instance-id="…" />` + `<LcFlowChart :instance-id="…" />`，列表页加 `audit_status` 标签与送审 / 审核按钮（`'0'` 待提交 / `'1'` 审核中 / `'2'` 已通过 / `'3'` 已驳回）；**未启用时禁止硬塞**这些组件与假时间线。

### 11.4 `PROTO_ONLY` 块的标准写法（业务页面固定三处）

```vue
<!-- ① <template> 里：帧·界面段（整段用 PROTO_ONLY 包住） -->
<!-- PROTO_ONLY_START: LC_FRAME —— 落到平台时整块删除（平台 MobileLayout 已提供底部导航） -->
<div class="lcm"> … <main class="lcm-main"> <!-- ▼ 本页正文 ▼ --> … <!-- ▲ 本页正文 ▲ --> </main> … </div>
<!-- PROTO_ONLY_END -->
```

```js
/* ② <script setup> 里：帧·界面段的脚本 */
/* PROTO_ONLY_START: LC_FRAME */
const PAGE_CODE = 'kcxxgzt_8344_0';  /* ★ 每页唯一要改的地方 */
/* …MENU_TREE / navOpen / openDir / activeTabBar / goPage / onTabChange… */
/* PROTO_ONLY_END */
```

```css
/* ③ <style scoped> 里：帧·界面段的样式（只作用于 .lcm-*） */
/* PROTO_ONLY_START: LC_FRAME */
.lcm { … } .lcm-top { … } .lcm-drawer { … } .lcm-main { … } .lcm-tabbar { … }
/* PROTO_ONLY_END */
```

### 11.5 排查命令（交付前必须为预期结果）

```powershell
$base  = 'prototype\{appKey}\03-前端页面代码\mobile'
$pages = Get-ChildItem "$base\pages","$base\subpages" -Filter *.vue -ErrorAction SilentlyContinue

# 1) 四个缝齐全性（每页都要有 DATA / NOTIFY / LC_FRAME；有二级页的还要有 OPEN_SUBPAGE）
foreach ($p in $pages) {
  $t = Get-Content $p.FullName -Raw
  $miss = @()
  foreach ($m in 'PROTO_SEAM_START: DATA','PROTO_SEAM_START: NOTIFY','PROTO_ONLY_START: LC_FRAME') {
    if ($t -notmatch [regex]::Escape($m)) { $miss += $m }
  }
  if ($miss.Count) { "缺缝: $($p.Name) -> $($miss -join ' / ')" }
}

# 2) 禁用项（结果应为空）
Select-String -Path $pages.FullName -Pattern `
  '<script\s+src|<iframe|<!doctype|<html|<head|<body|fetch\(|XMLHttpRequest|localStorage|sessionStorage|document\.cookie|eval\(|new Function|require\(|parent\.|top\.|javascript:|lc\.|@/api/|@/store/|@/components/|lang="scss"|lang="ts"'

# 3) 主框架完整性：每页都应恰好 3 处 LC_FRAME 起点
foreach ($p in $pages) {
  $n = (Select-String -Path $p.FullName -Pattern 'PROTO_ONLY_START: LC_FRAME').Count
  if ($n -ne 3) { "帧标记异常: $($p.Name) -> $n 处（应为 3）" }
}

# 4) 三段完整性与首尾
foreach ($p in $pages) {
  $t = Get-Content $p.FullName -Raw
  if ($t -notmatch '^\s*<template>') { "缺 template 起头: $($p.Name)" }
  if ($t -notmatch '</style>\s*$')    { "缺 style 结尾: $($p.Name)" }
  if (($t | Select-String -Pattern '<script setup>' -AllMatches).Matches.Count -ne 1) { "script setup 数量异常: $($p.Name)" }
}

# 5) 相对路径引用（结果应为空）
Select-String -Path $pages.FullName -Pattern 'from\s+[''"](\.\.?/|/)' -ErrorAction SilentlyContinue

# 6) 手机版特有：坏占位符 / 旧平台命名 / 文案红线（三条都应为空）
Select-String -Path $pages.FullName -Pattern '\{[a-zA-Z_]+\}|\.h5\.html|page/design|syncMobileMenu|linkPageId|lc-libs|原型|演示|模拟|示例'

# 7) 手机版特有：固定像素宽与写死整页高度的疑似写法（人工复核命中）
Select-String -Path $pages.FullName -Pattern 'width:\s*\d{3,}px|min-width:\s*[3-9]\d{2,}px'
```

**浏览器实测（必须做，不能只看代码）**：用 §4.5 的设备模拟（两档）逐页打开，确认**无左右滚动条**、内容不溢出、**底部操作条不遮挡内容也不压住帧的底部 tabbar**、抽屉/模态可关且关闭后刷新、图表按卡片宽度自适应。

---

## 十二、第 8 步 样式与观感（移动端）

### 12.1 字号与触控：以"不覆盖平台、不低于下限"为准

| 位置 | 取值 | 来源 |
|---|---|---|
| 页面正文 | **14px** | 活库手机版页面（`.kc-page { font-size: 14px }`） |
| 指标卡数值 / 标签 | **18px 700** / **11~12px `#5b6b82`** | 活库手机版页面（`.metric-value` / `.metric-name`） |
| 卡片标题行 | **13~14px 600** | 活库手机版页面（`.card-head`） |
| 列表标题 / 摘要 | **14px 600** / **12px 次要字色** | 《02》§6.7 |
| 按钮文字 | **13~14px** | Vant 默认 |
| **触控区域** | **≥ 44px** | 《02》§6.7（硬门禁） |
| **正文字号下限** | **≥ 12px** | 《02》§6.7（硬门禁） |

**规则**

- **不要覆盖平台/Vant 已定义的字号**（`van-field` / `van-cell` / `van-button` 的默认字号）；只在确需新增文字层级时自定义，**下限 12px**；
- 触控 ≥44px 是**硬门禁**：九宫格格子、列表行、底部按钮都要满足（`.lc-grid-item { min-height:44px }`、`van-button--normal` 高度 44px，附录 H 已内置）。

### 12.2 视觉基准（配色 / 圆角 / 间距 / 阴影）

| 项 | 取值 | 出处 |
|---|---|---|
| 页面底色 | `#f5f7fa`（活库页面用 `#f5f7fa`；平台生成页用 `#f7f8fa`——**原型的页面底色取 `#f5f7fa`**，与《03-1》一致） | 活库 + 《03-1》§12.2 |
| 内容容器 | 一律**白卡片**浮在底色上（`.lc-card`：10px 圆角 + `0 1px 4px rgba(15,23,42,.05)`） | 活库手机版页面 |
| 卡片圆角 | **10px**（与 `02`/`03-1` 一致） | 活库手机版页面 |
| 主色 | `#3b82f6`（手机端渐变起点）→ `#6366f1`；**平台管理端主色 `#1677ff` 仍用于文字链接与状态** | 活库手机版页面 `linear-gradient(135deg,#3b82f6 0%,#6366f1 100%)` |
| 顶栏渐变 | `linear-gradient(180deg,#0F172A 0%,#1E293B 100%)` | `MobilePageHeader.vue:46`（平台手机端页面头） |
| 底栏 | 高 70px、上圆角 24px、`rgba(255,255,255,.9)` + `backdrop-filter: blur(10px)`、`box-shadow: 0 -10px 30px rgba(0,0,0,.03)`；选中色 `#3B82F6`、未选中 `#94A3B8`；**底部左侧的菜单开关（`.lcm-menu-fab`）与它同高、同底色** | `MobileLayout.vue:158-174` |
| 状态标签 | `van-tag` round 或 `.lc-tag`（11px、圆角 999px、按语义着色 green `#07c160` / orange `#ff976a` / red `#ee0a24`） | 活库 + 附录 H |
| 间距 | 卡片间距 10px、卡片内边距 10~12px、栅格间距 8px | 活库手机版页面 |
| 动效 | 仅 `border-color / box-shadow / background / transform` 的 `.15s` 过渡；**不引入动画库** | 《03-1》§12.2 |
| 滚动条 | 细滚动条（`scrollbar-width: thin`）；**页面整体不出现横向滚动条** | 手机版技术栈文件 §四（2） |
| 图标 | `van-icon` 内置图标名；不得用 emoji | §3.4（5） |

### 12.3 按钮体系（移动端）

| 类别 | 写法 | 用在哪 |
|---|---|---|
| **主按钮** | `<van-button type="primary" block size="normal">` | 每屏**只允许一个**：查询、保存、提交 |
| **次按钮** | `<van-button plain>` | 重置、取消、返回、关闭 |
| **危险按钮** | `<van-button type="danger" plain>` | 删除、批量删除、下线、撤销 |
| **小按钮（行内）** | `<van-button size="mini" type="primary" plain>` | 卡片右下角的「修改 / 删除」（平台生成页就放在卡片右下角，不占横向空间） |
| **文字 / 图标按钮** | `<van-button size="small" plain icon="…">` | 更多、筛选、分类 |

规则：

1. 同一行内**主按钮最多一个**；
2. 删除类动作**必须用危险按钮**，且必须二次确认（`showConfirmDialog`），确认文案写明条数；
3. 禁用态用 `:disabled="true"`（浅灰底 + 灰字），不得只降低透明度；
4. 按钮文字为**动宾短语**（「添加」「批量删除」「提交审核」），不得用「确定」「操作」这类含糊词；
5. **触控高度 ≥44px**（`size="normal"` 为 44px；`size="small"` 32px 仅用于不承担主操作的辅助按钮）。

### 12.4 正文区的内边距与"落地后不塌"（★ 手机版独有的一条）

帧·界面段删除后，`.lcm-main`（承载内边距与滚动）会一起消失。因此：

| 位置 | 允许的样式方式 |
|---|---|
| **帧·界面段（`.lcm-*`）** | `<style scoped>` 内、被 `PROTO_ONLY` 包住；**类名一律 `.lcm-` 前缀**；只放"外壳几何"（100vh 弹性列、抽屉、底栏、内容区滚动），**不要在这里写正文区块的内边距** |
| **业务正文** | 每个区块自带外边距（`.lc-card { margin-bottom:10px }`）与卡片内边距（`padding:10px 12px`）；页面根 `.lc-page` 负责底色与字号 |
| 落地后 | 正文直接由平台 `MobileLayout` 的 `.mobile-main`（`min-height: calc(100vh - 70px); padding-bottom: 70px`）承载；`.lc-page` 只有底色与字号，**不会因为少了 `.lcm-main` 而塌掉** |
| 正文的底部固定操作条 | `.lc-action-bar`（`position: sticky; bottom: 0`）放在 `.lcm-main` 的**最后**：现在贴在内容区底、不压帧的底栏；落地后 `.lcm-main` 消失，它自然贴到视口底 |
| 任何位置 | **不用 `<link>`**、**不引 CDN**、**不用 `lang="scss"`** |

### 12.5 基础样式表（每页 `<style scoped>` 末尾，照抄）

**每页 `<style scoped>` 的末尾必须原样带上附录 H 的《手机版原型基础样式表》**，它是"原型观感 ＝ 手机端在线页面观感"的统一样式基准。

- 业务页面**不得**用 `<link>` 引外部样式表，**只能内联**；
- 页面可在基础样式表**之前**追加自身样式，但**不得改写基础样式表已定义的颜色、圆角、阴影与控件高度**；
- 基础样式表里针对 Vant 内部结构的规则**统一用 `:deep(...)`**，页面根元素**必须带 `lc-page` 类**（§3.3），否则这些规则不生效；
- **不得复用电脑版附录 H**（那是 Element Plus 版，在 Vant 页面上一条都不生效，§5.3）。

### 12.6 文案红线

页面上**不得出现"原型""演示""模拟""示例""自动演示""模拟操作"等字样**，让使用者获得真实的沉浸体验。
（**代码注释里可以出现，但可见文案一律禁止**。）
> 活库手机版页面里存在 `showToast('已删除（模拟）')`、`showToast('AI 结果已应用到页面（模拟）')` 这类残留——**原型里严禁复制**。

### 12.7 无左右滚动条（硬门禁）

- 页面整体**任何宽度（360 / 390 / 414）下都不出现左右滚动条**；
- 需要横向滚动的只有两类：**顶部页签条**（`.lc-tabbar-scroll`）与**表格/图例容器**，且必须是**容器内部滚动**，加 `scrollbar-width: thin`；
- 常见成因：固定像素宽（`.lc-page` 加 `overflow-x: hidden` 只是兜底，**必须找到并改掉宽度来源**）、长英文串不换行（加 `word-break: break-all`）、图片未设 `max-width: 100%`。

---

## 十三、第 9 步 交付前排查与静态扫描

### 13.1 逐页手工走查（每页必做）

1. 复制单页到 `huidiandian-ui/src/views/mobile/dynamic/{模型表名}/` → `npm run dev` → **开设备模拟并刷新** → 打开 `…?noLayout=1` → **无白屏、无控制台报错**；
2. 确认**顶部 / 左侧菜单 / 底部三区来自页面自己**（`?noLayout=1` 下平台底栏已关）；**底部左侧的菜单开关**能滑出左侧菜单；初始化只展开第一个目录；当前页高亮；每个菜单项都能跳到真实存在的页面；
3. 页面上**每个按钮都点一遍**，确认都有动作（含九宫格每一格、底部 tabbar 三项）；
4. 每个抽屉 / 模态**开一次、关一次**，确认关闭后数据被刷新；
5. 列表下拉刷新、加载更多、分类抽屉、筛选抽屉、页签切换逐个试；
6. 页面里**没有"原型 / 演示 / 模拟 / 示例"**字样；
7. 页面里**没有横向滚动条**；字号未被覆盖；**触控区 ≥44px**（用设备工具栏量九宫格格子与列表行高）；
8. **反向验证 A / B**（§4.5 第 4 步）各做一次。

### 13.2 静态扫描（命令行）

见 §11.5 的七段脚本。**交付时七段都必须为预期结果**：第 1~4 段"零输出"，第 5~6 段"零命中"，第 7 段命中项**逐条人工判定**（确有需要的固定宽必须写明理由）。

### 13.3 结构一致性检查

| 检查 | 方法 |
|---|---|
| 页面文件与页面清单一一对应 | 比对 `mobile/pages/`、`mobile/subpages/` 文件名与详细设计的 `page_code` |
| **两端一一对应** | `pages/` 与 `mobile/pages/` 的 `page_code` 集合**完全一致**（数量可不同：无手机版终端的页面除外，但必须在详细设计的终端列写明） |
| 菜单可达 | 主框架 `MENU_TREE` 里每个 `page` 都有对应手机版 `.vue` 文件，每个 `route` 都能在 `sys_lc_page_registry.route_path` 或设计文件里找到 |
| 无孤儿页面 | 不在页面清单里的文件要删除或补进清单 |
| 无孤儿菜单 | 只出现在 `MENU_TREE`、没有对应页面的菜单项要删掉 |

---

## 十四、原型阶段的验收清单（门禁）

### 14.1 结构与可达性

- [ ] 每页都是**单个 `.vue`**：首段 `<template>`、末段 `</style>`、`<script setup>` 恰好一个
- [ ] 每页**自带手机版主框架**（帧·资源段 + 帧·界面段），三处 `LC_FRAME` 标记齐全
- [ ] 预览（`?noLayout=1`）时**顶部 / 左侧菜单 / 正文 / 底部**四区齐全，且**没有平台布局叠加**（**只有一条底栏**）
- [ ] **底部左侧的菜单开关**能滑出左侧菜单；初始化**只展开第一个菜单目录**；当前页高亮；底部三项与平台一致
- [ ] 每个菜单项都能打开对应一级页面；**一级与二级页面都有物理文件**（**没有第三级页面**；页签是页面内的内容切换，**不新开文件、不占新 `page_code`**，§2.2）
- [ ] 页面清单里**终端含手机的页面都有着落**：**手机版在线页面**都有 `.vue` 文件；**平台生成页面（通用工作台 / 角色工作门户 / 资源分配的四类页面）不产出物理文件**（§七）
- [ ] **资源分配**（判定要用的）：四类页面（`zyfp_gzt_{配置id}` / `zyfp_my_{配置id}` / `zyfp_sygk_{配置id}` / `zyfp_sygzt_{配置id}`）已由资源分配业务模型按配置生成（§8.4）——手机版与电脑版是同一 `page_code` 的两条记录、靠 `terminal_type` 区分；生成结果与 §8.4 的观感与验收基线一致；**分配表已由「生成分配表」建出**；页面类型在页面清单里填**表单页面（生成页面）**，不是重点页面；**不使用该模型时本项不适用**

### 14.2 交互与技术合规

- [ ] 每个一级页面上的**每个按钮 / 链接都有动作**，**无空按钮**；二级页面在**抽屉 / 全屏模态**中打开且**关闭后列表会刷新**
- [ ] 列表：下拉刷新 + 加载更多；分类抽屉 + 筛选抽屉；行尾箭头打开详情；勾选集合共用一份
- [ ] **指标卡 2 或 4 个、一行两个**；需求里没有指标卡就整块不显示
- [ ] 图表（`echarts`）、日历（`FullCalendar`）、甘特（`dhtmlx-gantt`）能正常渲染；**页签内的图表在页签激活后才初始化**并 `resize()`；**页签切的是本页自己的内容**（§2.2），一、二级页面都可带页签，**不跳页、不新开文件、不嵌入别的页面**
- [ ] 查看页**字段级只读**且灰化不可操作、无保存按钮
- [ ] 页面里**没有覆盖平台字号**；**无"原型 / 演示 / 模拟 / 示例"字样**
- [ ] **禁用项零命中**（附录 D）：无 `<script src>` / `<iframe>` / HTML 外壳 / `fetch` / 存储 / `eval` / `parent.` / `javascript:` / `@/api` / `@/store` / `@/components` / **任何 `lc.*` 调用** / `{xxx}` 占位符 / `.h5.html`
- [ ] 浏览器控制台**无报错**（含未处理异常与"Failed to resolve component"）
- [ ] 转换缝齐全：`DATA` / `NOTIFY` /（有二级页）`OPEN_SUBPAGE` 都在，**且没有被 `PROTO_ONLY` 包住**；Mock 字段名与数据模型**逐字一致**；页面里**没有任何 `./` `../` 相对路径引用**
- [ ] `openSubpage` 打开的是**手机版**对应的二级页（不是电脑版）

### 14.3 移动端观感门禁（★ 每一页都要过）

- [ ] 每页 `<style scoped>` 末尾**原样带上了附录 H《手机版原型基础样式表》**；页面根元素带 `lc-page` 类
- [ ] 页面底色为 `#f5f7fa`，内容全部放在**白色卡片**里；没有"裸元素直接摆在页面底色上"
- [ ] **触控区 ≥44px**；**正文 ≥12px**
- [ ] **无左右滚动条**（360 / 390 / 414 三档实测）
- [ ] 指标卡**一行两个、每卡半屏**、不同柔和渐变 + 右侧图标
- [ ] 列表为题文 / 图文 / 卡片 + **行尾箭头**；卡片内字段 ≤6
- [ ] 树改为**左侧抽屉**；高级查询为**右侧抽屉**
- [ ] 表单**字段单列** + 底部固定操作条；模态为**全屏或底部抽屉**
- [ ] 页签为**顶部横向滚动条**且不换行；图表**一行一个**且自适应
- [ ] **主框架观感独立**：`.lcm-*` 类名不与页面类名冲突；删掉帧·界面段后正文样式不塌（试删一次再还原）
- [ ] 浏览器实测：**同一条数据在不同页面的观感一致**（同一组件不出现两种写法）

### 14.4 电脑版（不在本 SKILL 范围）

电脑版单独验收，清单见《03-1》§十四。

---

## 十五、常见错误与排查

| 现象 | 根因 | 处置 |
|---|---|---|
| 工作台里报编译错误 / 页面打不开 | 写了 HTML 外壳（`<!doctype>` / `<html>` / `<body>`）或 HTML 片段形态 | 改回 **SFC 三段**：`<template>` + `<script setup>` + `<style scoped>`（§3.2） |
| `ReferenceError: computed is not defined` / `useRoute is not defined` | `<script setup>` 顶部漏了 import | 手机版技术栈文件 §（9）（10）与 §五 1：所有 Vue API 与 `useRoute` / `useRouter` **必须显式 import** |
| `Identifier 'ref' has already been declared` | 写了多行 `import … from 'vue'` | 合并成**唯一一行**（§3.4（4）2） |
| `Failed to resolve component: van-xxx` | 用了不存在的 `van-*` 名，或在平台之外的环境打开 | 组件名照 Vant 4 文档写；`van-*` 已全局注册，**不要再 import**（§3.4（1）） |
| 底部出现**两条栏** | 帧·界面段没删就落了地，或预览时忘带 `?noLayout=1` | 落地时删掉三处 `PROTO_ONLY_START: LC_FRAME` 之间的全部内容（§6.7）；原型预览补 `?noLayout=1`（§4.5） |
| 预览时看到 PC 的 sidebar / navbar | 没开设备模拟（或开着模拟但没刷新），`isMobile()` 为假 → 平台上套的是 PC `Layout` | 先开设备工具栏、选手机档、**刷新页面**，再打开 `…?noLayout=1`（§4.5） |
| 在手机浏览器打开**电脑版** URL 却返回了手机版 | 正常：守卫会把 `/dynamic/` 改写成 `/mobile/dynamic/` | 这不是 bug；要在电脑上看电脑版，用桌面浏览器（宽度 >992）（§4.4） |
| 打开 `/mobile/dynamic/...` 报"页面不存在" | 本地没有该文件，且 `sys_lc_page_registry` 里也没有该 `route_path`（页面未发布） | 落位到 `views/mobile/dynamic/{模型表名}/{pageCode}.vue` 再预览；或先编译发布 |
| 页面单独复制到别处就打不开 | 用了 `./` `../` 相对引用或引用了同目录兄弟文件 | 资源引入只写包名；框架代码复制进页面（§6.6） |
| 页面里冒出一个 `{template_detail_page}` 字面量 | 提示词模板占位符**后端无替换实现** | 删掉它，按 §11.1 改成 `router.push` 到真实手机版路由或调 `customDetailPage` |
| 手机版出现左右滚动条 | 有固定像素宽 / 长英文串不换行 / 图片未设 `max-width` | 字段单列、列表改卡片或题文、树改抽屉、模态改全屏；逐条查 §12.7 |
| 图表被裁切 / 只显示一半 | 图表容器写死了像素宽 | 容器宽度交给卡片（`.lc-chart{width:100%}`），渲染完成后按卡片实际宽度初始化并 `resize()` |
| 底部操作条遮住最后一行，或压住底栏 | 内容区没有为固定条留出内边距；或正文操作条用了 `position: fixed` | 正文操作条改用 `.lc-action-bar`（`sticky; bottom:0`）放在 `.lcm-main` 最后（§12.4） |
| 落地后正文左右贴边 | 内边距只写在了 `.lcm-main` 上 | 内边距写在**正文区块**上（`.lc-card` 自带），不要依赖帧（§12.4） |
| 指标卡只有一个 / 三个 | 未按"2 个或 4 个"收敛 | 合并或补齐；需求里没有指标卡就整块去掉 |
| 电脑版有的功能在手机版消失了 | 把"收敛"做成了"删除" | 按 §9.1 台账写明替代路径，功能不减少 |
| 分类树筛不动 / 报字段不存在 | 树联动赋值用了臆造字段名 | 赋值给 `queryParams.{物理列名}`（如 `queryParams.category_id = data.id`）；树 `:field-names` 分类树用 `name`、部门树用 `label` |
| 抽屉关闭后列表不刷新 | 关闭回调里没重载 | 绑定 `@closed` / `@close` → 调 `getList()` 并刷新分类树计数与统计 |
| 字段名对不上、落地后取数为空 / 查看页仍可编辑 / 高级查询抽屉少了条件 / 页面上出现"演示""模拟"字样 | **这些是两端通用的老毛病**，根因与处置同电脑版 | 见《03-1》§十五对应行；手机版额外注意"收敛 ≠ 删除"（§9.1） |
| 落地时页面张冠李戴（写进了电脑版记录） | 工作台 URL 用的是电脑版的 `pageId` | 手机版走**手机版那一行**的 id（§16.2）；同一 `page_code` 两端 id 不同 |
| 落地后观感走样 | 覆盖了平台/Vant 字号，或把电脑版附录 H 抄了进来 | 恢复字号；手机版只用**附录 H（手机版）**（§5.3 / §12.5） |

---

## 十六、原型落地到系统（复制清单与工作台条件）

### 16.1 通道判定（与详细设计一致）

```text
这个页面在哪个端？
├─ 手机端门户 / 用户端（/portal/mobile/dynamic/...） ──► 手机版在线页面（同一份 SFC，**不带帧·界面段**）
└─ 管理端手机版（/app/{appKey}/mobile/dynamic/...）
   ├─ 标准主 / 子表增删改查？ ────────────────────► 平台生成页面（字段 + 字段属性生成，原型只作观感基准）
   ├─ 工作台 / 看板 / 跨表明细 / 自由布局 / 复杂交互？ ► 手机版在线页面（复制原型正文 + 替换三个缝）
   └─ 在线页面承载不了（要改平台组件 / 后端）？ ────► 工程源码页面（当前平台无入口，需单独决策）
```

### 16.2 复制清单

| 原型产物 | 落到哪 | 处理方式 |
|---|---|---|
| `mobile/pages/*.vue`、`mobile/subpages/*.vue` | 手机版在线页面 `sys_lc_page_source.vue_source`（`terminal_type='mobile'` 的那一行） | **先删帧·界面段**，再逐缝替换三个缝；然后二选一落地：<br>① 复制到 `huidiandian-ui/src/views/mobile/dynamic/{模型表名}/{page_code}.vue`，切到 `/app/{appKey}/ai/write/{pageId}` 走「CLI 静态转动态」；<br>② 直接粘进工作台的代码编辑器（**必须粘到手机版那一行的工作台**） |
| 同一批文件（平台生成页面的原型） | **不落库** | 它是"生成结果应该长什么样"的替身；**在零代码层生成同名手机版页面后，生成结果会覆盖它**，原型归档留档即可 |
| `03-前端页面代码/assets/proto-base-mobile.css` | **不落库** | 附录 H 的内容按页内联在 `<style scoped>` 里，独立副本只用于对账 |
| `04-2` 数据服务 SQL（若项目另建） | `sys_lc_data_service.custom_sql` | 走 `/app/{appKey}/ai/write/{pageId}` 的「数据接口 / 组件开发」页签新建或保存（**保存即生效，没有"发布"动作**）。**手机版与电脑版共用同一套数据服务**（`page_id` 填当前页面记录 id） |
| `01-需求分析/*`、`02-详细设计/*` | 需求文档章节 / `page_description` / `requirement_understanding` | 供平台内 AI 员工读取 |
| `05-测试数据/*` | 通过平台页面或工具导入 | — |

### 16.3 复制粘贴到页面设计工作台的**确切条件**（★ 用户要求的"零返工"）

| # | 条件 | 说明 / 出处 |
|---|---|---|
| 1 | **完整的 Vue 3 SFC**：文件第一个字符是 `<`，最后一段是 `</style>`；**无 Markdown 围栏、无任何解释文字** | 技术栈文件 §五 5「纯代码输出红线」 |
| 2 | **目标是手机版那一行记录**：`sys_lc_page_source` 里 `terminal_type='mobile'` 的 id | 同一 `page_code` 的两条记录 id 不同：手机版 `362279392887574528`、电脑版 `362259429137190912`。**用错 id 就会写进电脑版** |
| 3 | **工作台地址** `"/app/{appKey}/ai/write/{pageId}"`（`router/index.js:337` 的 `write/:id`） | 手机版实例：`http://localhost:81/app/fs5s5c/ai/write/362279392887574528` |
| 4 | **粘到「3、代码编写」步骤的编辑器**，然后**点「保存」** | 平台**不自动保存**；AI 回填 ≠ 保存（《页面设计引擎使用说明》§2.4 / §3.5） |
| 5 | **落地前先删帧·界面段**（三处 `PROTO_ONLY_START: LC_FRAME` 之间，**含底部左侧的菜单开关 `.lcm-menu-fab`**） | 否则落地后平台外壳 + 页面外壳两套（§6.7）。菜单开关是帧的一部分，**平台没有同款入口**，落地后靠平台底栏 + 手机端首页的「功能导航」弹层导航 |
| 6 | **三个缝已替换**（DATA → `request`；OPEN_SUBPAGE → 手机版真实路由；NOTIFY 保留） | §11.1 |
| 7 | **依赖全部在 `package.json` 里**：不新增 npm 包、不写 CDN、`van-*` 直接用不 import、平台组件直接用不 import | §3.1 / §3.4 |
| 8 | **无形式错误**：无 `{xxx}` 占位符、无 `./` `../` 引用、无 `@/api` `@/store` `@/components`、无 `lc.*`、无 `<script src>`、无 `<iframe>`、无 `lang="scss"` | §11.5 第 2 / 5 / 6 段扫描零命中 |
| 9 | **字段名与表名来自白名单**：`v-model` / `prop` / Mock 键名 == `sys_lc_model_column.column_name` | 《03-1》§10.1（2） |
| 10 | **保存 ≠ 生效**：保存后还要「编译测试版」或「正式编译发布」；预览前必须已发布 | `handlePreview` 会校验版本，未发布时提示"该页面尚未发布" |
| 11 | **保存成功判据**：`GET /api/lowcode/page/source/{id}?lite=false` 的 `vue_source` 与本地文件**逐字一致** | 《03-1》§16.3 |
| 12 | **手机版记录可以复用电脑版记录派生**：工作台右上角「移动端」按钮（`handleTerminalSwitch`）会以当前页面为模板**新建另一终端记录**（含已加载的 `vue_source`）并跳到新记录的工作台 | `views/pc/ai/write/index.vue:1254-1310`（源码核验；**未实测**）。这正是"手机版原型 = 电脑版页面的移动端适配"在平台里的对应动作 |

**落库与发布端点**（与《03-1》§16.2 同一套，手机版只多一个 `terminal_type` 维度）：

```text
GET  /api/lowcode/page/source/list?modelId=&pageCode=&terminalType=mobile
GET  /api/lowcode/page/source/{id}?lite=false        ← 取 vue_source（lite=true 不返回代码）
POST /api/lowcode/page/source/save                   ← id 为空即新建（本平台无独立 add）
POST /api/lowcode/page/publish                       ← body PagePublishDTO（异步，编译产物落 modules/{appKey}/mobile/…）
GET  /api/lowcode/page/listVersions?pageCode=&terminalType=mobile&modelId=
POST /api/lowcode/page/rollback                      ← 回滚
GET  /api/lowcode/page/registry?route=/mobile/dynamic/{模型表名}/{pageCode}
```

### 16.4 与下游技能的接口（★ 当前有阻碍，必须知道）

| 下游 | 能否直接吃手机版原型 | 说明 |
|---|---|---|
| `vue-one-click-write` / `vue-static-to-dynamic`（本机 AI IDE） | ⚠️ **需要先改路径约束** | 两个 SKILL 都把路径**硬限制**为 `huidiandian-ui/src/views/pc/dynamic/`，不符即 `[EXCEPTION INTERRUPT]` 终止；且 SQL 模板里 `terminal_type` 写死 `'pc'`。**手机版必须先补一条"`views/mobile/dynamic/` + `terminal_type='mobile'`"的放行规则**，否则只能手工落库 |
| `lowcode-static-to-dynamic`（CLI 在线，平台代落库） | ✅ **可以** | 它用元数据里的 `vue_path`（示例 `huidiandian-ui/src/views/pc/dynamic/<folder>/<page_code>.vue`）编辑落盘；其九阶段参考文档已写明**移动端路由 `/mobile/dynamic/{模型表名}/{页面编码}`**（`reference/16-nine-stages.md:167`）。把元数据的 `vue_path` 指向 mobile 目录即可 |
| `vue-static-to-data-service` | ✅ 部分 | 该 SKILL 明确处理过 `huidiandian-ui/src/views/mobile/dynamic/<id>/<page_code>.vue` 形态的路径（§SKILL 第 24 行） |
| `04-2子系统手机版低代码开发skill.md` | ❌ **当前不可用** | 见 §1.2：该文档仍写在上一代平台（`.h5`、`/page/design/mobile`、`syncMobileMenu`、`linkPageId`、`lite-admin/*`、`public/lc-libs/`、沙箱）。**缝标记与本 SKILL 兼容，但接口口径要等它重写** |

**建议的 04-2 修订要点**（供后续修订参考，本 SKILL 不代改）：

1. 删除"`.h5` 后缀 + `linkPageId` + 页面类型 `MOBILE`"，改为"同一 `page_code` 的 `terminal_type='mobile'` 独立记录"；
2. 删除 `/page/design/mobile`、`synchMobileMenu`、`/formPage/regenerate`、`/formPage/compile` 等**不存在的端点**，改为「工作台右上角『移动端』按钮派生记录」+ `POST /api/lowcode/page/source/save`；
3. 删除沙箱与 `public/lc-libs/`，改为"Vue 3 SFC + Vant 4，平台构建服务编译"；
4. 把 §三、§四 的页面形态描述与 §1.2 / §七 的接口表按本 SKILL 附录 B / 附录 C 重写；
5. 把"生成页面 H5 那一端"由"本步再生成"改为"集中配置一次生成两端，本步只验收"（这一条旧稿已经写对，保留）。

### 16.5 落地的验收（抽样）

- [ ] 手机版菜单出现，能进到每个页面；页面打开后**只有一条底部栏**（平台 `MobileLayout` 的）
- [ ] 列表有数据、下拉刷新与加载更多可用、分类与筛选抽屉可用；数据服务能跑
- [ ] 在线页面能渲染，图表 / 日历 / 甘特正常（真库，不是假 UI）
- [ ] **桌面浏览器打开同一路由（宽度 >992）会套 PC Layout**；手机模拟或真实手机上才是手机版外壳——**这是预期行为**（§4.4）

---

## 附录 A 一页纸检查表（= §十四 门禁的浓缩版）

**技术**：① 单页单 `.vue`、三段齐全、**无 HTML 外壳**；② **Vue 3 + Vant 4 + 白名单可视化库**，**无 `lc.*` / 无沙箱 / 无 CDN / 无新增依赖 / 无 `lang="scss"`**；③ `van-*` 与平台组件**全局注册直接用、不 import**，只 import `vue` / `vue-router` / `vant` 函数式 API / 可视化库；**禁止 `@/api/*`、`@/store/*`、`@/components/*`**；④ Vue API 与 `useRoute`/`useRouter` **必须显式 import 且 `'vue'` 只一行**；⑤ 提示一律 `showToast` / `showDialog` / `showConfirmDialog`，**无原生 `alert`/`confirm`**；⑥ 无 `<script src>` / `<iframe>` / `fetch` / 浏览器存储 / `eval` / `parent.` / `javascript:` / `{xxx}` 占位符 / `.h5.html`；⑦ 每页三处 `PROTO_ONLY_START: LC_FRAME`，`DATA` / `NOTIFY`（有二级页再加 `OPEN_SUBPAGE`）齐全且**不被 `PROTO_ONLY` 包住**。

**主框架**：⑧ 每页**自带**「资源引入 + 顶部（系统名 + 当前用户）+ 左侧菜单抽屉 + 底部（**左侧菜单开关 `bars`** + 三项 tabbar）」，**不是父页面、不是 iframe、不是 import 的公共组件**；⑨ 帧·资源段只写包名，帧·界面段**只允许改 `PAGE_CODE` 一个常量**（菜单开关复用已有的 `navOpen`，不新增常量）；⑩ 预览用 `…?noLayout=1`（**先开设备模拟再刷新**）：**四区齐全、只有一条底栏**、**底部左侧菜单开关**能滑出抽屉、菜单只展开第一个目录、当前页高亮、菜单项可达；⑪ 反向验证 A（去掉 `noLayout` → 两条底栏）与 B（桌面宽度 → PC Layout）都符合预期。

**路径**：⑫ 原型根 `prototype/{appKey}/`，手机版在 `03-前端页面代码/mobile/pages|subpages/`，文件名 = `page_code` + `.vue`；⑬ 平台落位 `huidiandian-ui/src/views/mobile/dynamic/{模型表名}/{page_code}.vue`，路由 `/mobile/dynamic/{模型表名}/{pageCode}`；⑭ 落地记录 = **`terminal_type='mobile'` 那一行的 id**，工作台 `/app/{appKey}/ai/write/{pageId}`。

**页面**：⑮ **页面层级同电脑版、只有一级 / 二级**（§2.2）：一级页 `mobile/pages/`、二级页 `mobile/subpages/` 都有物理文件，一级从**底部左侧菜单开关**打开的抽屉里进、二级在**全屏 / 底部抽屉**中开；**页签是页面内的内容切换，不是第三级**——不新开文件、不占新 `page_code`（§2.2 / §7.4）；⑯ **无空按钮**，抽屉/模态关闭后刷新数据（四条关闭路径都要刷新）；⑰ 列表为题文/图文/卡片 + 行尾箭头、下拉刷新 + 加载更多、分类左抽屉 + 筛选右抽屉；⑱ 顶部横向滚动页签（首页签「{主模块名}详情」、>4 个可横滚、子模块页无页签）；⑲ 查看页字段级只读 + 灰化，添加/修改页**字段单列** + 底部操作条、保存后刷新；⑳ 门户端/用户端页面**不带帧·界面段**。

**数据与观感**：㉑ 列表 ≥10 条 Mock 数据、字段名与数据模型**逐字一致**（**无 `f_` 前缀**）、时间有间隔；㉒ 指标卡 **2 或 4 个、一行两个**、不同渐变 + 右侧图标；㉓ 字号**未覆盖**平台默认且**正文 ≥12px**；㉔ **触控区 ≥44px**；㉕ **无左右滚动条**（三档实测）；㉖ 页面上**无"原型 / 演示 / 模拟 / 示例"字样**，图标用 `van-icon`、无 emoji，控制台无报错；㉗ 每页 `<style scoped>` 末尾原样带上**附录 H（手机版）**，根元素带 `lc-page` 类，**不抄电脑版附录 H**。

**资源分配（按子系统功能需求判定是否使用）**：㉘ 判定要用的，四类页面（资源分配工作台 `zyfp_gzt_{配置id}` / 我的资源列表 `zyfp_my_{配置id}` / 资源使用概况 `zyfp_sygk_{配置id}` / 资源使用工作台 `zyfp_sygzt_{配置id}`）由资源分配业务模型按配置 +「生成」产出（§8.4），**不产出原型文件**；手机版与电脑版是同一 `page_code` 的两条记录、靠 `terminal_type` 区分；生成结果与 §8.4 的观感与验收基线一致；分配表已由「生成分配表」建出；页面类型在页面清单里填**表单页面（生成页面）**、不是重点页面。

---

## 附录 B 与当前平台资产的对应关系

| 本 SKILL 的环节 | 当前平台的真实实现 |
|---|---|
| 手机版页面代码形态与存放 | `sys_lc_page_source.vue_source`（Vue SFC 全文）+ `terminal_type='mobile'`；同一 `page_code` 另有 `pc` 行（活库已核验 `kcxxgzt_8344_0` 两行） |
| 唯一键 | `sys_lc_page_source` 的 `UNIQUE KEY (page_code, terminal_type, model_id)`（`sql/init.sql:6583-6584`，**同一约束重复定义了两个索引名** `idx_page_unique_key` 与 `idx_code_terminal_model`，属建表脚本冗余，不影响语义） |
| 手机版落盘路径与本地命中 | `huidiandian-ui/src/views/mobile/dynamic/**/{page_code}.vue`；守卫 `dynamicPageGuard.js:16` `import.meta.glob('../../views/mobile/dynamic/**/*.vue')` |
| 终端判定 | `utils/device.js:4-10` `isMobile()`（UA 或宽 <992）；`store/modules/app.js:17` `device` |
| 手机→电脑自动改写 | `dynamicPageGuard.js:32-38`（`/dynamic/` → `/mobile/dynamic/`，`replace` 跳转） |
| 外层布局 | `dynamicPageGuard.js:101` `isMobileDevice ? MobileLayout : Layout`；`:104-108` 门户端手机壳 `views/mobile/portal.vue` |
| 平台手机端外壳（底部导航） | `layout/MobileLayout.vue:14-25`（`van-tabbar`：首页 / 我的 / 退出）、`:81-88`（`noLayout=1` 或 iframe 内隐藏）、`:137-174`（70px / 24px 圆角 / blur） |
| 关闭平台外壳 | `MobileLayout.vue:81-88`：`route.query.noLayout === '1'` |
| 平台手机端页面头 | `views/mobile/components/MobilePageHeader.vue`（`sticky top:0; z-index:99`，52px，深色渐变）；表单页用 `van-nav-bar`（`mobile-form.js:56`） |
| 手机端菜单数据 | `sys_menu.is_mobile`（'0是 1否'）；`views/mobile/index.vue` 的 `filterMobileRouters` 按 `meta.isMobile === '0'` 过滤后以**底部弹层「功能导航」**呈现。**示例库 `db_fs5s5c` 223 条菜单全部为 `is_mobile='1'`（无手机端菜单）** |
| 手机端左侧抽屉的**写法先例** | `sfc-generator/builder/mobile-list.js:110`（分类树：`van-popup position="left"` 宽 78%） |
| 手机端右侧抽屉的**写法先例** | `mobile-list.js:125`（高级查询：`van-popup position="right"` 宽 86%） |
| 手机端可用的**图标名表** | `vant/es/icon/index.css`（vant 4.10.2，字体以 base64 woff2 内嵌，共 259 个 `.van-icon-*`）；**没有 `list`**，List 样式 = `bars`（`U+E672`）。平台自己的 `src/assets/icons/svg/list.svg` 属另一套 SVG 图标体系（`SvgIcon` 全局注册，`main.js:184-185`） |
| 手机版页面生成器 | `huidiandian-ui/src/utils/sfc-generator/builder/mobile-list.js`、`mobile-form.js`、`visitor-mobile-list.js`、`visitor-mobile-form.js`；控件映射 `src/utils/sfc-generator/mapping/mobile-vant.js` |
| 手机版内容页风格 | 模型级 `mobile_form_style`（`single-bg` / `double-bg` / `single-plain` / `double-plain`），`mobile-form.js:12-18` |
| 手机版表单承载 | 列表页内 `van-popup position="right"` 全屏 + `DynamicRenderer`（`mobile-list.js:206-208`） |
| 编译产物路径 | `sys_lc_page_version.module_path`；手机版含 `mobile` 段：`/modules/fs5s5c/mobile/lc_kcxx/kcxxgzt_8344_0/v1.0.1/362280581758849024/remoteEntry.js`（电脑版无 `mobile` 段） |
| 路由注册表 | `sys_lc_page_registry.route_path`；手机版 `/mobile/dynamic/lc_kcxx/kcxxgzt_8344_0`（`terminal_type='mobile'`、`current_version='v1.0.1'`） |
| 页面工作台（写代码） | `/app/{appKey}/ai/write/{pageId}`（`router/index.js:337` 的 `write/:id`）；六个步骤：需求概要 / 需求分析 / 代码编写 / 组件开发 / 前后端开发 / 自动演示（`views/pc/ai/write/index.vue:424`）；**保存不自动** |
| 终端切换（派生另一终端记录） | `views/pc/ai/write/index.vue:1254-1310` `handleTerminalSwitch`（以当前页面为模板新建 `terminalType` 相反并跳转） |
| 手机版提示词模板 | `ai_prompt` id **115**《自动编写页面手机版》= `手机版前端技术栈参考文件.txt`（**6,070 字符，逐字一致**）；需求分析手机版 = id **125** |
| 详情页路由推导 | `GET /api/lowcode/page/customDetailPage?tableName=&terminalType=mobile`（`SysLcDynamicPageController.java:256-295`，自动带 `/mobile` 前缀） |
| 落库 / 发布 / 版本 / 回滚 | `POST /api/lowcode/page/source/save`、`POST /api/lowcode/page/publish`、`GET /api/lowcode/page/listVersions`、`POST /api/lowcode/page/rollback` |
| 数据服务（在线数据接口） | `sys_lc_data_service`；`POST /api/lc/data-service/{code}`；**两端共用，保存即生效，无发布动作** |
| 默认页面生成器（电脑版） | `huidiandian-ui/src/utils/sfcGenerator.js` + `sfc-generator/builder/pc-*.js` + `mapping/pc-element.js` |

> **本表里没有出现的名字都不存在于当前平台**：`lite-admin/*`、`LowCodeCodeRuntime.vue`、`LcCodeGuard.java`、`public/lc-libs/`、`tools/init-sandbox-libs.mjs`、`src/views/suite/`、`src/views/dynamic/form-page-list.vue`、`/lc-page/*`、`/lc-api/*`、`/page/design/*`、`syncMobileMenu`、`linkPageId`、`LcPageMobileMenuService`。

---

## 附录 C 手机端能力速查

### C.1 可用依赖

**清单与版本见 §3.1 的表**（来源 `huidiandian-ui/package.json`）。**只允许这些**，不要新增依赖、不要换版本；原型阶段也不需要安装任何东西：把页面文件复制进 `huidiandian-ui/src/views/mobile/dynamic/`，它的 `node_modules` 里已经有全部依赖。

**手机端特别提醒**：`vant ^4.9.24` 与 `@vant/area-data ^2.2.0` 是手机端专属依赖；**电脑版不引 Vant**，**手机版不引 Element Plus 的 `el-*` 组件**（虽然它在同一份 `package.json` 里且全局注册了，混用会造成两套观感）。

### C.2 原型**必须用真库**的专用可视化

图表 / 日历 / 甘特 / 地图 / 流程拓扑 —— 触发词命中即**必须**调真库或平台组件，见 §11.3 的映射表与 dhtmlx-gantt 硬约束。

### C.3 当前平台**做不到**的事（原型里不要出现）

| 能力 | 现状 |
|---|---|
| `lc.*` 运行时（取数 / 提示 / 图表 / 日历 / 甘特 / 流程 / 地图 / 图标） | **不存在** |
| 沙箱预览端点 / 在线编译禁用 API 扫描 / 单页 20 万字符上限 | **不存在** |
| `/lc-page/{pageCode}`、`/lc-api/{apiCode}`、`/page/design/*`、`/formPage/*` | **不存在** |
| `.h5` / `.h5.html` 手机版文件形态 | **不存在**（手机版是 `terminal_type='mobile'` 的独立记录） |
| 手机版菜单同步端点（`syncMobileMenu`） | **不存在**；手机版沿用电脑版菜单，用 `sys_menu.is_mobile` 标记 |
| `linkPageId` 双向关联 | **不存在**（同一 `page_code` 的 `terminal_type` 区分两端即为关联） |
| **手机端的左侧导航菜单** | **不存在**：`MobileLayout` 只有底部 `van-tabbar`；手机端菜单以 `views/mobile/index.vue` 的底部弹层「功能导航」呈现。原型里的左侧菜单区域是**页面自带外壳**（§6.2），落地即删 |
| 数据服务的发布 / 下线 / 版本 / 回滚 | **不存在**（保存即生效） |
| `vue-static-to-dynamic` / `vue-one-click-write` 直接支持手机版路径 | **当前不支持**（路径硬限制为 `views/pc/dynamic/`）——见 §16.4 |
| 手机版页面的 `LC_DYNAMIC_*` 数据边界预标记契约 | **未建立**：手机版提示词模板未要求，活库手机版页面 0 处命中（§3.5） |

---

## 附录 D 禁用清单（写进去就编译不过 / 落地必返工）

### D.1 文件形态

```text
<!doctype html>   <html>   <head>   <body>            ← 不是 SFC
<script src="…">  <link rel="stylesheet" href="…">   ← 不引外部脚本 / 样式
<iframe>                                             ← 不用内嵌框架承载页面
<style lang="scss"> / <style lang="less"> / <style lang="ts">   ← 不写预处理器
{pageCode}.h5     {pageCode}.h5.html                 ← 不是当前平台的手机版形态
```

### D.2 API 与语法

```text
lc.call  lc.param  lc.page  lc.message  lc.formatDate  lc.sum  lc.escape
lc.chart  lc.calendar  lc.gantt  lc.flow  lc.map  lc.icon  lc.libs
fetch(   XMLHttpRequest   localStorage   sessionStorage   document.cookie   indexedDB
WebSocket   EventSource   sendBeacon   eval(   new Function   Function(   require(
parent.   top.   window.parent   window.top   document.domain   javascript:
alert(   confirm(                      ← 手机版额外红线：必须用 showToast / showDialog / showConfirmDialog
import … from '@/api/…'   import … from '@/store/…'   import … from '@/components/…'
多行 import … from 'vue'                ← 只能一行，否则 Identifier has already been declared
```

### D.3 其它硬约束

| 约束 | 值 / 做法 |
|---|---|
| 三段齐全 | `<template>` + `<script setup>` + `<style scoped>`；文件首段是 `<template>`、末段是 `</style>` |
| 页面根元素 | `<div class="lc-page …">`（`lc-page` 必须存在，否则附录 H 覆盖失效） |
| 主框架标记 | 恰好 3 处 `PROTO_ONLY_START: LC_FRAME` / `PROTO_ONLY_END` |
| 转换缝 | `DATA` / `NOTIFY` 必有；有二级页加 `OPEN_SUBPAGE`；三者**不得**被 `PROTO_ONLY` 包住 |
| 字段名 | 必须来自 `sys_lc_model_column.column_name`（**无 `f_` 前缀**），不得臆造 / 驼峰 / 中文键名 |
| 相对路径 | 页面里**不得**出现 `from './…'` / `from '../…'`（只写包名或 `@/utils/request`） |
| 占位符 | 不得残留 `{xxx}` 形式的提示词占位符（尤其 `{template_detail_page}`） |
| `apiCode` 注释 | **不写**（上一代平台的打包要求） |
| 外部资源 | 不引 CDN、不引任何远端脚本 / 样式；示例媒体用可访问的公网地址 |
| 图标 | `van-icon` 内置图标名；**不得用 emoji**；图标字体仅在该页详细设计写明理由时用 |
| 触控与字号 | 触控区 **≥44px**；正文 **≥12px** |
| 横向滚动 | 页面整体**任何宽度下都不出现左右滚动条** |
| 文案 | 页面可见文案**不得**出现"原型 / 演示 / 模拟 / 示例" |
| 数据边界标记 | **不写** `LC_DYNAMIC_START` / `data-lc-*`（手机版当前不消费，§3.5） |

---

## 附录 E 一个完整样例：课程信息工作台手机版（含手机版主框架，可整页照抄）

> **骨架就是 §6.4 的三步**：`<script setup>` 最前面放帧·资源段（附录 F.1）→ `<template>` 最外层放帧·界面段模板（附录 F.2），正文写在 `.lcm-main` 的「本页正文」区间里 → `<script setup>` / `<style scoped>` 里放帧·界面段的脚本与样式（附录 F.3 / F.4）→ `<style scoped>` 末尾原文照抄附录 H。**唯一要改的常量是 `PAGE_CODE`。**
>
> **字段来源**：`lc_kcxx` 的真实物理列（活库 `sys_lc_model_column`，`table_id=362251738587205632`）——`id` / `title` / `summary` / `category_id` / `attachment` / `user_id` / `dept_id` / `unit_id` / `create_time` / `update_time` / `audit_status` / `del_flag`。**字段名一律使用这些物理列名**。
> **本样例对应**：`page_code = kcxxgzt_8344_0`，手机版记录 id `362279392887574528`，路由 `/mobile/dynamic/lc_kcxx/kcxxgzt_8344_0`。

### E.1 完整样例

```vue
<template>
  <div class="lc-page kcxxgzt-m">
    <!-- ============ 手机版主框架 · 界面段（PROTO_ONLY：落到平台时整块删除） ============ -->
    <!-- PROTO_ONLY_START: LC_FRAME —— 落到平台时整块删除（平台 MobileLayout 已提供底部导航） -->
    <div class="lcm">
      <!-- ① 顶部区域：系统名 + 当前用户（菜单开关在底部左侧，见 ④） -->
      <header class="lcm-top">
        <span class="lcm-brand">{{ SYSTEM_NAME }}</span>
        <span class="lcm-user">{{ USER_NAME }}</span>
      </header>

      <van-popup v-model:show="navOpen" position="left" class="lcm-drawer"
                 :style="{ width: '78%', height: '100%' }">
        <div class="lcm-drawer-head">
          <span>功能菜单</span>
          <van-icon name="cross" @click="navOpen = false" />
        </div>
        <div class="lcm-menu-body">
          <div v-for="(dir, i) in MENU_TREE" :key="dir.name" class="lcm-dir">
            <div class="lcm-dir-name" @click="openDir = (openDir === i ? -1 : i)">
              <span>{{ dir.name }}</span>
              <van-icon :name="openDir === i ? 'arrow-up' : 'arrow-down'" size="12" />
            </div>
            <div v-show="openDir === i">
              <div v-for="m in dir.children" :key="m.page" class="lcm-menu-item"
                   :class="{ 'is-active': m.page === PAGE_CODE }" @click="goPage(m)">
                <van-icon name="label-o" size="14" />
                <span>{{ m.name }}</span>
              </div>
            </div>
          </div>
        </div>
      </van-popup>

      <main class="lcm-main">
        <!-- ▼▼▼ 本页正文从这里开始 ▼▼▼ -->

        <!-- 顶部信息条：业务标题 + 状态标签 + 操作按钮 -->
        <div class="lc-card kcxx-head">
          <div class="kcxx-title-row">
            <h2 class="kcxx-title" @click="openTitleSheet()">{{ form.title }}</h2>
            <van-icon name="arrow-down" size="14" @click="openTitleSheet()" />
          </div>
          <div class="kcxx-tag-row">
            <van-tag round type="success">{{ auditText }}</van-tag>
            <van-tag round plain type="primary">课时 {{ lessonCount }} 个</van-tag>
            <van-tag round plain>更新 {{ form.update_time }}</van-tag>
          </div>
          <div class="kcxx-actions">
            <van-button size="small" type="primary" icon="success" @click="handleSave">保存</van-button>
            <van-button size="small" type="warning" icon="passed" @click="handleSubmitAudit">提交审核</van-button>
            <van-button size="small" plain icon="ellipsis" @click="moreVisible = true">更多</van-button>
          </div>
        </div>

        <!-- 指标卡：2 或 4 个、一行两个 -->
        <div class="lc-stat-row">
          <div v-for="m in metrics" :key="m.label" class="lc-stat" :style="{ background: m.bg }"
               @click="notify('已切换到：' + m.label)">
            <div>
              <div class="label">{{ m.label }}</div>
              <div class="value" :style="{ color: m.color }">{{ m.value }}</div>
              <div class="trend">{{ m.trend }}</div>
            </div>
            <van-icon :name="m.icon" class="lc-stat-icon" :style="{ color: m.color }" />
          </div>
        </div>

        <!-- 九宫格功能入口：触控 ≥44px -->
        <div class="lc-grid">
          <div v-for="g in gridEntries" :key="g.name" class="lc-grid-item" @click="onGridClick(g)">
            <div class="lc-grid-icon" :style="{ background: g.bg }">
              <van-icon :name="g.icon" :color="g.color" size="20" />
            </div>
            <span class="lc-grid-name">{{ g.name }}</span>
          </div>
        </div>

        <!-- 顶部横向滚动页签 -->
        <div class="lc-tabbar-scroll">
          <div v-for="t in tabs" :key="t.name" class="lc-tab"
               :class="{ 'is-active': activeTab === t.name }" @click="switchTab(t.name)">{{ t.title }}</div>
        </div>

        <!-- 页签 1：课程概览（键值对 + 章节课时列表） -->
        <template v-if="activeTab === 'overview'">
          <div class="lc-card">
            <div class="lc-title"><van-icon name="info-o" /> 基本信息</div>
            <div class="lc-fields">
              <div v-for="f in overviewFields" :key="f.k" class="lc-field-row">
                <span class="k">{{ f.k }}</span>
                <span class="v">{{ f.v }}</span>
              </div>
            </div>
          </div>
        </template>

        <!-- 页签 2：章节课时（题文列表 + 行尾箭头） -->
        <template v-if="activeTab === 'chapter'">
          <div class="lc-list">
            <div v-for="row in chapterList" :key="row.id" class="lc-list-item" @click="openDetail(row)">
              <div class="lc-list-main">
                <div class="lc-list-title">{{ row.title }}</div>
                <div class="lc-list-sub">{{ row.summary }}</div>
              </div>
              <van-tag round plain>{{ row.audit_status === '2' ? '已发布' : '草稿' }}</van-tag>
              <van-icon name="arrow" class="lc-list-arrow" />
            </div>
          </div>
        </template>

        <!-- 页签 3：学习过程（图表，一行一个卡片） -->
        <template v-if="activeTab === 'learning'">
          <div class="lc-card">
            <div class="lc-title"><van-icon name="chart-trending-o" /> 近 8 周学习人数</div>
            <div ref="chartRef" class="lc-chart"></div>
          </div>
        </template>

        <!-- 页签 4/5/6 略（按详细设计的区块逐块补，形态同上） -->

        <!-- 正文自带的底部操作条：sticky 贴内容区底，不压住帧的底栏 -->
        <div class="lc-action-bar">
          <van-button plain type="primary" @click="openSubpage('kcksgl_8344_1', { mode: 'add' })">新增课时</van-button>
          <van-button type="primary" @click="handleSave">保存</van-button>
        </div>

        <!-- ▲▲▲ 本页正文到此结束 ▲▲▲ -->
      </main>

      <!-- ④ 底部区域：左侧菜单开关（独立控件，不是第四个 tabbar item）+ 右侧照平台 MobileLayout 的三项与顺序写 -->
      <div class="lcm-bottom">
        <div class="lcm-menu-fab" @click="navOpen = true">
          <van-icon name="bars" size="22" />
          <span class="lcm-menu-fab-text">菜单</span>
        </div>
        <van-tabbar v-model="activeTabBar" class="lcm-tabbar" :fixed="false" active-color="#3B82F6"
                    inactive-color="#94A3B8" @change="onTabChange">
          <van-tabbar-item icon="wap-home" name="/index">首页</van-tabbar-item>
          <van-tabbar-item icon="manager" name="/user/profile">我的</van-tabbar-item>
          <van-tabbar-item icon="share-o" name="logout">退出</van-tabbar-item>
        </van-tabbar>
      </div>
    </div>
    <!-- PROTO_ONLY_END -->

    <!-- ============ 正文的抽屉 / 底部面板（不属于主框架，落地保留） ============ -->

    <!-- 标题详情：底部面板 -->
    <van-popup v-model:show="titleVisible" round position="bottom" :style="{ maxHeight: '40%' }">
      <div class="lc-sheet">
        <div class="lc-sheet-head"><span>课程标题</span><van-icon name="cross" @click="titleVisible = false" /></div>
        <div class="lc-sheet-body"><p class="lc-muted">{{ form.summary }}</p></div>
      </div>
    </van-popup>

    <!-- 该条数据详情：底部面板 -->
    <van-popup v-model:show="detailVisible" round position="bottom" :style="{ maxHeight: '80%' }"
               @closed="loadList(queryParams)">
      <div class="lc-sheet">
        <div class="lc-sheet-head"><span>课时详情</span><van-icon name="cross" @click="detailVisible = false" /></div>
        <div class="lc-sheet-body">
          <div class="lc-fields">
            <div v-for="f in detailFields" :key="f.k" class="lc-field-row">
              <span class="k">{{ f.k }}</span><span class="v">{{ f.v }}</span>
            </div>
          </div>
          <div class="lc-action-bar">
            <van-button block type="primary" @click="openSubpage('kcksgl_8344_1', { mode: 'view', id: currentId })">查看详情</van-button>
          </div>
        </div>
      </div>
    </van-popup>

    <!-- 高级查询：右侧抽屉（正文级） -->
    <van-popup v-model:show="advVisible" position="right" :style="{ width: '86%', height: '100%' }">
      <div class="lc-sheet">
        <div class="lc-sheet-head"><span>高级查询</span><van-icon name="cross" @click="advVisible = false" /></div>
        <div class="lc-sheet-body">
          <van-cell-group inset>
            <van-field v-model="advanceParams.title" label="标题" placeholder="请输入标题" />
            <van-field v-model="advanceParams.category_id" label="类别" placeholder="请选择类别" readonly is-link
                       @click="notify('请选择类别')" />
            <van-field v-model="advanceParams.audit_status" label="审核状态" placeholder="请选择状态" readonly is-link
                       @click="notify('请选择状态')" />
          </van-cell-group>
          <div class="lc-action-bar">
            <van-button plain @click="resetQuery">重置</van-button>
            <van-button type="primary" @click="handleQuery">查询</van-button>
          </div>
        </div>
      </div>
    </van-popup>

    <!-- 更多操作：底部动作面板 -->
    <van-action-sheet v-model:show="moreVisible" :actions="moreActions" cancel-text="取消"
                      @select="onMoreSelect" />
  </div>
</template>

<script setup>
/* ==================== 手机版主框架 · 资源段（照附录 F.1 原文照抄；落地保留） ==================== */
/* FRAME_ASSETS_START */
import { ref, reactive, computed, onMounted, onUnmounted, nextTick, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { showToast, showDialog, showConfirmDialog } from 'vant';
import * as echarts from 'echarts';
/* FRAME_ASSETS_END */

/* ============ 手机版主框架 · 界面段（照附录 F.3 原文照抄；落地整块删除；只改 PAGE_CODE） ============ */
/* PROTO_ONLY_START: LC_FRAME */
const APP_KEY = 'fs5s5c';
const SYSTEM_NAME = '企业内部学习系统';
const USER_NAME = '张明（课程管理员）';
const PAGE_CODE = 'kcxxgzt_8344_0';            // ★ 每页唯一要改的地方
const MENU_TREE = [
  { name: '课程资源管理', children: [
    { name: '课程信息工作台', page: 'kcxxgzt_8344_0', route: '/mobile/dynamic/lc_kcxx/kcxxgzt_8344_0' }
  ] },
  { name: '统计分析', children: [] }
];
const router = useRouter();
const navOpen = ref(false);
const openDir = ref(0);                         // 初始化只展开第一个目录
const activeTabBar = ref('');
const goPage = (m) => {
  navOpen.value = false;
  router.push({ path: '/app/' + APP_KEY + m.route, query: { noLayout: '1' } });
};
const onTabChange = (name) => {
  if (name === 'logout') {
    showConfirmDialog({ title: '系统提示', message: '确定注销并退出系统吗？' }).then(() => {
      router.push('/app/' + APP_KEY + '/login');
    }).catch(() => { activeTabBar.value = ''; });
    return;
  }
  router.push('/app/' + APP_KEY + name);
};
/* PROTO_ONLY_END */

/* ---------------- SEO（手机版写法：onMounted 写 document.head） ---------------- */
onMounted(() => {
  document.title = '课程信息工作台手机版_课程信息_课程资源管理子系统_企业内部学习系统';
  const setMeta = (name, content) => {
    let el = document.querySelector(`meta[name="${name}"]`);
    if (!el) { el = document.createElement('meta'); el.setAttribute('name', name); document.head.appendChild(el); }
    el.setAttribute('content', content);
  };
  setMeta('keywords', '课程信息工作台,手机版,课程资源管理,课程管理员,章节课时');
  setMeta('description', '课程信息工作台手机版面向课程管理员，以单条课程为核心，聚合课程概览、章节课时、资源与标准、学习过程等数据，支持指标卡、九宫格入口、横向页签、题文列表与底部抽屉，完成课程全生命周期的移动端管理。');
});

/* ---------------- 基础状态 ---------------- */
const route = useRoute();
const courseId = computed(() => route.query.id || '315726473275248640');   // 工作台由列表页带 ?id= 打开
const activeTab = ref('overview');
const titleVisible = ref(false);
const detailVisible = ref(false);
const advVisible = ref(false);
const moreVisible = ref(false);
const currentId = ref('');
const tabs = [
  { name: 'overview', title: '课程概览' },
  { name: 'chapter', title: '章节课时' },
  { name: 'resource', title: '资源与标准' },
  { name: 'teacher', title: '讲师与适用对象' },
  { name: 'learning', title: '学习过程' },
  { name: 'interact', title: '互动与版本' }
];

/* ---------------- 模拟数据（DATA 缝：落地时把函数体换成 request({ url })） ---------------- */
/* PROTO_SEAM_START: DATA —— 落到系统时函数体替换为 request({ url }) / 数据服务调用 */
const loadCourse = async () => ({
  id: courseId.value,
  title: '新员工职业素养与岗位胜任力提升课程（2024 年度版）',
  summary: '面向入职一年内的新员工，围绕职业认知、角色转变、沟通协作与岗位胜任力四大模块展开。',
  category_id: '1024',
  attachment: '新员工培养手册V2.1.pdf',
  user_id: '1',
  dept_id: '100',
  unit_id: '1',
  create_time: '2024-01-15 09:20',
  update_time: '2024-06-08 16:45',
  audit_status: '2',
  del_flag: '0'
});

const loadStats = async () => ({ lessonCount: 24, studentCount: 1286, doneRate: 86, commentCount: 342 });

const loadList = async (params) => {
  const all = [
    { id: '1', title: '第一章 职业认知与角色转变', summary: '共 4 课时 · 已完成 4 课时', audit_status: '2', create_time: '2024-02-01 09:00' },
    { id: '2', title: '第二章 沟通协作与向上管理', summary: '共 6 课时 · 已完成 5 课时', audit_status: '2', create_time: '2024-02-18 14:20' },
    { id: '3', title: '第三章 岗位胜任力模型解读', summary: '共 5 课时 · 已完成 3 课时', audit_status: '2', create_time: '2024-03-05 10:10' },
    { id: '4', title: '第四章 业务工具与流程实操', summary: '共 6 课时 · 未开始', audit_status: '0', create_time: '2024-03-22 16:40' },
    { id: '5', title: '第五章 结业考核与复盘', summary: '共 3 课时 · 未开始', audit_status: '0', create_time: '2024-04-08 11:05' },
    { id: '6', title: '附录 常见问题与参考手册', summary: '共 2 课时 · 已完成 2 课时', audit_status: '2', create_time: '2024-04-19 15:30' },
    { id: '7', title: '拓展 跨部门协作工作坊', summary: '共 3 课时 · 已完成 1 课时', audit_status: '2', create_time: '2024-05-06 09:45' },
    { id: '8', title: '拓展 时间管理与精力管理', summary: '共 2 课时 · 未开始', audit_status: '0', create_time: '2024-05-21 13:15' },
    { id: '9', title: '拓展 职业发展与晋升路径', summary: '共 4 课时 · 已完成 4 课时', audit_status: '2', create_time: '2024-06-03 10:50' },
    { id: '10', title: '拓展 心理健康与压力应对', summary: '共 2 课时 · 未开始', audit_status: '0', create_time: '2024-06-18 17:20' }
  ];
  const kw = (params && params.title) || '';
  const rows = kw ? all.filter((r) => r.title.includes(kw)) : all;
  return { rows, total: rows.length };
};
/* PROTO_SEAM_END */

/* ---------------- 打开二级页（OPEN_SUBPAGE 缝：落地时换成真实手机版路由） ---------------- */
/* PROTO_SEAM_START: OPEN_SUBPAGE —— 落到系统时替换为 router.push('/app/{appKey}/mobile/dynamic/{模型表名}/' + pageCode) */
const openSubpage = (pageCode, params) => {
  // 原型阶段：用底部抽屉承载；落地阶段：router.push 到手机版二级页（route_path 取自 sys_lc_page_registry）
  detailVisible.value = false;
  notify('打开二级页：' + pageCode + (params && params.mode ? '（' + params.mode + '）' : ''));
};
/* PROTO_SEAM_END */

/* ---------------- 提示（NOTIFY 缝：showToast 两端通用，落地无需改） ---------------- */
/* PROTO_SEAM_START: NOTIFY */
const notify = (text) => showToast(text);
/* PROTO_SEAM_END */

/* ---------------- 页面状态 ---------------- */
const form = reactive({ title: '', summary: '', category_id: '', attachment: '', create_time: '', update_time: '', audit_status: '0', del_flag: '0' });
const stats = reactive({ lessonCount: 0, studentCount: 0, doneRate: 0, commentCount: 0 });
const queryParams = reactive({ title: '', category_id: '', audit_status: '', pageNum: 1, pageSize: 10 });
const advanceParams = reactive({ title: '', category_id: '', audit_status: '' });
const chartRef = ref(null);
let chart = null;

const auditText = computed(() => ({ '0': '待提交', '1': '审核中', '2': '已发布', '3': '已驳回' }[form.audit_status] || '待提交'));
const lessonCount = computed(() => stats.lessonCount);
const metrics = computed(() => ([
  { label: '课程完成度', value: stats.doneRate + '%', trend: '较上周 +4%', icon: 'chart-trending-o', color: '#0e7490', bg: 'linear-gradient(135deg,#e0f2fe 0%,#bae6fd 100%)' },
  { label: '学习人数', value: stats.studentCount.toLocaleString(), trend: '本月新增 132 人', icon: 'friends-o', color: '#1d4ed8', bg: 'linear-gradient(135deg,#e0e7ff 0%,#c7d2fe 100%)' },
  { label: '课时总数', value: stats.lessonCount, trend: '本周新增 3 个', icon: 'clock-o', color: '#a16207', bg: 'linear-gradient(135deg,#fef3c7 0%,#fde68a 100%)' },
  { label: '课程评价', value: stats.commentCount, trend: '好评率 96%', icon: 'comment-o', color: '#15803d', bg: 'linear-gradient(135deg,#dcfce7 0%,#bbf7d0 100%)' }
]));
const gridEntries = [
  { name: '课程信息', icon: 'records', color: '#3b82f6', bg: '#eff6ff' },
  { name: '章节课时', icon: 'bars', color: '#6366f1', bg: '#eef2ff' },
  { name: '课程附件', icon: 'description', color: '#0ea5e9', bg: '#e0f2fe' },
  { name: '关联讲师', icon: 'friends-o', color: '#f59e0b', bg: '#fef3c7' },
  { name: '学习进度', icon: 'chart-trending-o', color: '#10b981', bg: '#dcfce7' },
  { name: '课程版本', icon: 'cluster-o', color: '#ef4444', bg: '#fee2e2' }
];
const overviewFields = computed(() => ([
  { k: '类别', v: form.category_id === '1024' ? '人才培养 / 职业素养 / 新员工' : form.category_id },
  { k: '创建人', v: '张明' },
  { k: '所属部门', v: '人力资源部' },
  { k: '所属单位', v: '企业大学' },
  { k: '课程附件', v: form.attachment },
  { k: '创建时间', v: form.create_time },
  { k: '更新时间', v: form.update_time }
]));
const chapterList = ref([]);
const detailFields = ref([]);
const moreActions = [
  { name: '复制课程' }, { name: '导出课程' }, { name: '下线课程' }, { name: '删除课程', color: '#ee0a24' }
];

/* ---------------- 交互 ---------------- */
const openTitleSheet = () => { titleVisible.value = true; };
const switchTab = (name) => {
  activeTab.value = name;
  if (name === 'learning') { nextTick(initChart); }
};
const onGridClick = (g) => {
  if (g.name === '章节课时') { switchTab('chapter'); return; }
  if (g.name === '学习进度') { switchTab('learning'); return; }
  openSubpage('kcxxgzt_8344_0', { mode: 'detail', module: g.name });
};
const openDetail = (row) => {
  currentId.value = row.id;
  detailFields.value = [
    { k: '章节标题', v: row.title },
    { k: '章节说明', v: row.summary },
    { k: '审核状态', v: row.audit_status === '2' ? '已发布' : '草稿' },
    { k: '创建时间', v: row.create_time }
  ];
  detailVisible.value = true;
};
const loadCourseAndStats = async () => {
  const c = await loadCourse();
  Object.assign(form, c);
  Object.assign(stats, await loadStats());
};
const loadChapter = async () => {
  const res = await loadList(queryParams);
  chapterList.value = res.rows;
};
const handleQuery = async () => {
  Object.assign(queryParams, advanceParams);
  await loadChapter();
  advVisible.value = false;
  notify('已按当前条件刷新');
};
const resetQuery = async () => {
  Object.assign(advanceParams, { title: '', category_id: '', audit_status: '' });
  Object.assign(queryParams, { title: '', category_id: '', audit_status: '' });
  await loadChapter();
  notify('查询条件已重置');
};
const handleSave = async () => { notify('课程信息已保存'); await loadCourseAndStats(); };
const handleSubmitAudit = async () => {
  await showConfirmDialog({ title: '提交审核', message: '确定将当前课程提交审核吗？' });
  form.audit_status = '1';
  notify('已提交审核');
};
const onMoreSelect = (action) => {
  moreVisible.value = false;
  if (action.name === '删除课程') {
    showConfirmDialog({ title: '删除确认', message: '删除后课程将进入回收站，确定删除吗？' })
      .then(async () => { notify('课程已删除'); await loadChapter(); })
      .catch(() => {});
    return;
  }
  notify(action.name + ' 已执行');
};

/* ---------------- 图表 ---------------- */
const initChart = () => {
  if (!chartRef.value) return;
  if (chart) { chart.resize(); return; }
  chart = echarts.init(chartRef.value);
  chart.setOption({
    grid: { left: 34, right: 12, top: 16, bottom: 24 },
    xAxis: { type: 'category', data: ['W1', 'W2', 'W3', 'W4', 'W5', 'W6', 'W7', 'W8'] },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f0f2f5' } } },
    series: [{ type: 'line', smooth: true, areaStyle: { opacity: 0.15 }, data: [120, 168, 152, 210, 246, 232, 288, 316] }]
  });
  chart.resize();
};
const handleResize = () => { if (chart) chart.resize(); };

onMounted(async () => {
  await Promise.all([loadCourseAndStats(), loadChapter()]);
  window.addEventListener('resize', handleResize);
});
onUnmounted(() => {
  window.removeEventListener('resize', handleResize);
  if (chart) { chart.dispose(); chart = null; }
});
</script>

<style scoped>
/* ==================== 本页自身样式（正文） ==================== */
.kcxx-head { display: flex; flex-direction: column; gap: 8px; }
.kcxx-title-row { display: flex; align-items: center; gap: 6px; }
.kcxx-title { flex: 1; margin: 0; font-size: 16px; font-weight: 600; line-height: 1.35; }
.kcxx-tag-row { display: flex; gap: 6px; flex-wrap: wrap; }
.kcxx-actions { display: flex; gap: 8px; }
.kcxx-actions .van-button { flex: 1; }

/* ==================== 手机版主框架 · 界面段样式（照附录 F.4 原文照抄；落地整块删除） ==================== */
/* PROTO_ONLY_START: LC_FRAME */
.lcm { height: 100vh; display: flex; flex-direction: column; overflow: hidden; }
.lcm-top { flex: 0 0 auto; height: 52px; display: flex; align-items: center; gap: 8px;
  padding: 0 12px; color: #fff; background: linear-gradient(180deg, #0F172A 0%, #1E293B 100%); }
.lcm-brand { flex: 1 1 auto; min-width: 0; font-size: 16px; font-weight: 700;
  white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.lcm-user { flex: 0 0 auto; font-size: 12px; opacity: .8; }
.lcm-main { flex: 1 1 auto; min-height: 0; overflow-y: auto; overflow-x: hidden;
  -webkit-overflow-scrolling: touch; padding: 10px 12px 16px; }
.lcm-drawer { background: #fff; display: flex; flex-direction: column; }
.lcm-drawer-head { flex: 0 0 auto; display: flex; align-items: center; justify-content: space-between;
  padding: 16px 14px 12px; font-size: 15px; font-weight: 600; color: #1f2937; border-bottom: 1px solid #f2f3f5; }
.lcm-menu-body { flex: 1 1 auto; min-height: 0; overflow-y: auto; padding: 8px 0 16px; }
.lcm-dir-name { display: flex; align-items: center; justify-content: space-between;
  padding: 11px 14px; font-size: 13px; font-weight: 600; color: #334155; }
.lcm-menu-item { display: flex; align-items: center; gap: 8px; padding: 11px 14px 11px 26px;
  font-size: 13px; color: #5b6b82; min-height: 44px; }
.lcm-menu-item.is-active { color: #3b82f6; font-weight: 600; background: #eff6ff; }
.lcm-bottom { flex: 0 0 auto; display: flex; align-items: stretch; }
.lcm-menu-fab { flex: 0 0 56px; width: 56px; height: 70px; display: flex; flex-direction: column;
  align-items: center; justify-content: center; gap: 2px; color: #94A3B8; background: #fff;
  border-right: 1px solid #f2f3f5; }
.lcm-menu-fab-text { font-size: 11px; font-weight: 700; }
.lcm-tabbar { flex: 1 1 auto; height: 70px; }
/* PROTO_ONLY_END */

/* ================= 手机版原型基础样式表（附录 H 全文原文照抄在这里） ================= */
/* ================= 手机版原型基础样式表 END ================= */
</style>
```

**这个样例示范了全部硬要求**：单文件 SFC、手机版主框架三处 `PROTO_ONLY` 标记、`FRAME_ASSETS` 只在包名上消费依赖、`PAGE_CODE` 是唯一改动点、`lc-page` 根类、**底部左侧的 `bars` 菜单开关 + 平台同款三项 tabbar**、指标卡一行两个、九宫格触控 ≥44px、顶部横滚页签、题文列表 + 行尾箭头、底部与右侧抽屉（关闭后刷新）、正文底部 `sticky` 操作条、三个转换缝、字段名全部来自 `lc_kcxx` 的真实物理列、`echarts` 真库、`showToast` / `showConfirmDialog` 而**无原生 `alert` / `confirm`**、**没有** `LC_DYNAMIC_*` 标记、页面上**无"原型/演示/模拟/示例"字样**。

---

## 附录 F 手机版主框架代码块（照抄）

> **用法**：四段分别照抄进页面的 `<script setup>` 最前面、`<template>` 最外层、`<script setup>`（脚本区）、`<style scoped>`（在附录 H **之前**）。**唯一需要改的是 `PAGE_CODE`。**

### F.1 帧·资源段（`<script setup>` 最前面；**落地保留**）

```js
/* ==================== 手机版主框架 · 资源段（每页照抄；落地保留） ==================== */
/* FRAME_ASSETS_START */
import { ref, reactive, computed, onMounted, onUnmounted, nextTick, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { showToast, showDialog, showConfirmDialog } from 'vant';
/* Vant 的 van-* 组件已由 main.js 的 app.use(Vant) 全局注册，不要逐个 import。 */
/* 用到图表时打开：      import * as echarts from 'echarts'; */
/* 用到日历时打开：      import FullCalendar from '@fullcalendar/vue3'; */
/*                       import dayGridPlugin from '@fullcalendar/daygrid'; */
/* 用到甘特时打开：      import { gantt } from 'dhtmlx-gantt'; */
/*                       import 'dhtmlx-gantt/codebase/dhtmlxgantt.css'; */
/* 用到地图时打开：      import VueAMap from '@vuemap/vue-amap'; */
/* 用到流程/拓扑时打开： import { VueFlow } from '@vue-flow/core'; */
/*                       import { Background } from '@vue-flow/background'; */
/* 落地后才用：          import request from '@/utils/request'; */
/* FRAME_ASSETS_END */
```

> **注意**：`import` 只能有**一行 `'vue'`**、一行 `'vue-router'`（手机版技术栈文件 §五 2）。上表已合并；**不要**在页面里再写第二行 `from 'vue'`。

### F.2 帧·界面段·模板（`<template>` 最外层；**落地整块删除**）

```html
<!-- PROTO_ONLY_START: LC_FRAME —— 落到平台时整块删除（平台 MobileLayout 已提供底部导航） -->
<div class="lcm">
  <!-- ① 顶部区域：系统名 + 当前用户（菜单开关在底部左侧，见 ④） -->
  <header class="lcm-top">
    <span class="lcm-brand">{{ SYSTEM_NAME }}</span>
    <span class="lcm-user">{{ USER_NAME }}</span>
  </header>

  <!-- ② 左侧菜单区域：从左滑出的抽屉（与平台分类抽屉同款写法） -->
  <van-popup v-model:show="navOpen" position="left" class="lcm-drawer"
             :style="{ width: '78%', height: '100%' }">
    <div class="lcm-drawer-head">
      <span>功能菜单</span>
      <van-icon name="cross" @click="navOpen = false" />
    </div>
    <div class="lcm-menu-body">
      <div v-for="(dir, i) in MENU_TREE" :key="dir.name" class="lcm-dir">
        <div class="lcm-dir-name" @click="openDir = (openDir === i ? -1 : i)">
          <span>{{ dir.name }}</span>
          <van-icon :name="openDir === i ? 'arrow-up' : 'arrow-down'" size="12" />
        </div>
        <div v-show="openDir === i">
          <div v-for="m in dir.children" :key="m.page" class="lcm-menu-item"
               :class="{ 'is-active': m.page === PAGE_CODE }" @click="goPage(m)">
            <van-icon name="label-o" size="14" />
            <span>{{ m.name }}</span>
          </div>
        </div>
      </div>
    </div>
  </van-popup>

  <!-- ③ 内容承载区 -->
  <main class="lcm-main">
    <!-- ▼▼▼ 本页正文从这里开始 ▼▼▼ -->

    <!-- ▲▲▲ 本页正文到此结束 ▲▲▲ -->
  </main>

  <!-- ④ 底部区域：左侧菜单开关（独立控件，不是第四个 tabbar item）+ 右侧照平台 MobileLayout 的三项与顺序写 -->
  <div class="lcm-bottom">
    <div class="lcm-menu-fab" @click="navOpen = true">
      <van-icon name="bars" size="22" />
      <span class="lcm-menu-fab-text">菜单</span>
    </div>
    <van-tabbar v-model="activeTabBar" class="lcm-tabbar" :fixed="false"
                active-color="#3B82F6" inactive-color="#94A3B8" @change="onTabChange">
      <van-tabbar-item icon="wap-home" name="/index">首页</van-tabbar-item>
      <van-tabbar-item icon="manager" name="/user/profile">我的</van-tabbar-item>
      <van-tabbar-item icon="share-o" name="logout">退出</van-tabbar-item>
    </van-tabbar>
  </div>
</div>
<!-- PROTO_ONLY_END -->
```

### F.3 帧·界面段·脚本（`<script setup>` 里；**落地整块删除**）

```js
/* PROTO_ONLY_START: LC_FRAME */
const APP_KEY = '{appKey}';                    // 当前应用的 appKey（＝绑定库 db_{appKey} 的后半段）
const SYSTEM_NAME = '{系统名称}';               // 来自 01 需求分析说明书
const USER_NAME = '{当前角色}（{角色名称}）';      // 主框架右上角显示的用户
const PAGE_CODE = '{本页 page_code}';           // ★ 每页唯一要改的地方（用于菜单高亮）
const MENU_TREE = [                            // 与详细设计《菜单与权限设计》一致；route 用**手机版路由**
  { name: '工作门户', children: [] },           // ★ 「工作门户」目录固定排第一位
  { name: '{业务目录1}', children: [
    { name: '{菜单1}', page: '{page_code}', route: '/mobile/dynamic/{模型表名}/{page_code}' }
  ] },
  { name: '统计分析', children: [] }            // 门户端 / 用户端目录排在最后
];
const router = useRouter();
const navOpen = ref(false);                    // 左侧菜单抽屉的开关（由底部左侧的菜单开关打开）
const openDir = ref(0);                        // 初始化只展开第一个目录
const activeTabBar = ref('');                  // 底部 tabbar 当前项；不属于三项时留空
const goPage = (m) => {
  navOpen.value = false;
  router.push({ path: '/app/' + APP_KEY + m.route, query: { noLayout: '1' } });
};
const onTabChange = (name) => {
  if (name === 'logout') {                     // 「退出」不是路由，是动作
    showConfirmDialog({ title: '系统提示', message: '确定注销并退出系统吗？' })
      .then(() => { router.push('/app/' + APP_KEY + '/login'); })
      .catch(() => { activeTabBar.value = ''; });
    return;
  }
  router.push('/app/' + APP_KEY + name);
};
/* PROTO_ONLY_END */
```

### F.4 帧·界面段·样式（`<style scoped>` 里，放在正文样式之后、附录 H 之前；**落地整块删除**）

```css
/* PROTO_ONLY_START: LC_FRAME */
.lcm { height: 100vh; display: flex; flex-direction: column; overflow: hidden; }
.lcm-top { flex: 0 0 auto; height: 52px; display: flex; align-items: center; gap: 8px;
  padding: 0 12px; color: #fff; background: linear-gradient(180deg, #0F172A 0%, #1E293B 100%); }
.lcm-brand { flex: 1 1 auto; min-width: 0; font-size: 16px; font-weight: 700;
  white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.lcm-user { flex: 0 0 auto; font-size: 12px; opacity: .8; }
.lcm-main { flex: 1 1 auto; min-height: 0; overflow-y: auto; overflow-x: hidden;
  -webkit-overflow-scrolling: touch; padding: 10px 12px 16px; }
.lcm-drawer { background: #fff; display: flex; flex-direction: column; }
.lcm-drawer-head { flex: 0 0 auto; display: flex; align-items: center; justify-content: space-between;
  padding: 16px 14px 12px; font-size: 15px; font-weight: 600; color: #1f2937; border-bottom: 1px solid #f2f3f5; }
.lcm-menu-body { flex: 1 1 auto; min-height: 0; overflow-y: auto; padding: 8px 0 16px; }
.lcm-dir-name { display: flex; align-items: center; justify-content: space-between;
  padding: 11px 14px; font-size: 13px; font-weight: 600; color: #334155; }
.lcm-menu-item { display: flex; align-items: center; gap: 8px; padding: 11px 14px 11px 26px;
  font-size: 13px; color: #5b6b82; min-height: 44px; }
.lcm-menu-item.is-active { color: #3b82f6; font-weight: 600; background: #eff6ff; }
.lcm-bottom { flex: 0 0 auto; display: flex; align-items: stretch; }
.lcm-menu-fab { flex: 0 0 56px; width: 56px; height: 70px; display: flex; flex-direction: column;
  align-items: center; justify-content: center; gap: 2px; color: #94A3B8; background: #fff;
  border-right: 1px solid #f2f3f5; }
.lcm-menu-fab-text { font-size: 11px; font-weight: 700; }
.lcm-tabbar { flex: 1 1 auto; height: 70px; }
/* PROTO_ONLY_END */
```

> **手机端门户 / 用户端页面**：不写 F.2 / F.3 / F.4（头部 / 底部由 `views/mobile/portal.vue` 与 `visitor_header_m01` / `visitor_footer_m01` 提供），**只保留 F.1**（§8.5）。

---

## 附录 G 依赖与资源清单

### G.1 允许的依赖

**清单与版本见 §3.1**（来源 `huidiandian-ui/package.json`，**不要新增、不要换版本**）。原型阶段**不需要**安装任何东西：把页面文件复制进 `huidiandian-ui/src/views/mobile/dynamic/`，它的 `node_modules` 里已经有全部依赖（含 `vant` 与 `@vant/area-data`）。

示例媒体用可访问的**公网地址**（`img.yzcdn.cn/vant/*`、Unsplash、placehold.co、sample-videos）；附件用**业务化的假文件名**（`新员工培养手册V2.1.pdf`），不要 `xxx_test.pdf`。

### G.2 同步要求

`huidiandian-ui/package.json` 的依赖版本、`main.js` 的全局注册清单（尤其 `app.use(Vant)`）、`layout/MobileLayout.vue` 的底栏与 `noLayout` 判定、`utils/device.js` 的 `isMobile()` 判定、`dynamicPageGuard.js` 的手机端落位与路由规则、`sfc-generator/builder/mobile-*.js` 的生成形态、`sys_menu.is_mobile` 的语义、手机版提示词模板（`ai_prompt` id 115 / 125）**任一变化时，都要同步更新本 SKILL 与附录 B / C / D / F / H**。

---

## 附录 H 手机版原型基础样式表（每页 `<style scoped>` 末尾原文照抄）

**用法**：把下面整段原样追加到**每一个手机版原型页面** `<style scoped>` 的**末尾**。

- 页面可在**本表之前**追加自身样式，但**不得改写本表已定义的颜色、圆角、阴影与控件高度**；
- 本表以**平台真实手机端页面的观感**为基准，用 `:deep()` 覆盖 Vant 内部结构；
- **页面根元素必须带 `lc-page` 类**，否则本表全部失效（§3.3）；
- **不要与电脑版附录 H 混用**（那是 Element Plus 版）。

```css
/* ================= 手机版原型基础样式表（每页 <style scoped> 末尾；落到在线页面后同样保留） ================= */
/* 页面底色与盒模型；不加 padding（内边距由正文区块自带，落地删帧后不塌） */
.lc-page { min-height: 100vh; background: #f5f7fa; color: #1f2937; font-size: 14px;
  -webkit-text-size-adjust: 100%; -webkit-tap-highlight-color: transparent; overflow-x: hidden; }
.lc-page * { box-sizing: border-box; }

/* 帧内容区（帧·界面段删除后由平台 .mobile-main 承接；这里只给滚动与内边距） */
.lcm-main { padding: 10px 12px 16px; }

/* 卡片与区块标题（浅色渐变标题行 + 左侧图标） */
.lc-card { background: #fff; border-radius: 10px; margin-bottom: 10px; overflow: hidden;
  box-shadow: 0 1px 4px rgba(15,23,42,.05); padding: 10px 12px; }
.lc-title { display: flex; align-items: center; gap: 6px; margin: -10px -12px 10px; padding: 9px 12px;
  font-size: 14px; font-weight: 600; color: #1f2937;
  background: linear-gradient(90deg, #eef4ff 0%, #f8fbff 100%); }
.lc-muted { color: #8a94a6; font-size: 12px; }

/* 指标卡：一行两个、每卡半屏、不同柔和渐变、右侧小图标、超宽超高自动隐藏 */
.lc-stat-row { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; margin-bottom: 10px; }
.lc-stat { display: flex; align-items: center; justify-content: space-between; min-height: 62px;
  padding: 8px 10px; border-radius: 10px; overflow: hidden; box-shadow: 0 1px 4px rgba(15,23,42,.05); }
.lc-stat > div { min-width: 0; }
.lc-stat .value { font-size: 18px; font-weight: 700; line-height: 1.25; white-space: nowrap; overflow: hidden; }
.lc-stat .label { font-size: 11px; color: #5b6b82; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.lc-stat .trend { font-size: 10px; color: #7c8a9e; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.lc-stat .lc-stat-icon { font-size: 26px; opacity: .35; margin-left: 4px; flex: 0 0 auto; }

/* 九宫格功能入口：触控区 ≥44px */
.lc-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px 4px; padding: 10px 4px;
  background: #fff; border-radius: 10px; box-shadow: 0 1px 4px rgba(15,23,42,.05); margin-bottom: 10px; }
.lc-grid-item { display: flex; flex-direction: column; align-items: center; justify-content: center;
  gap: 4px; min-height: 44px; }
.lc-grid-icon { width: 38px; height: 38px; border-radius: 10px; display: flex; align-items: center;
  justify-content: center; }
.lc-grid-name { font-size: 11px; color: #4b5563; max-width: 100%; overflow: hidden;
  white-space: nowrap; text-overflow: ellipsis; }

/* 顶部横向滚动页签：不换行、只在容器内横滚 */
.lc-tabbar-scroll { display: flex; gap: 6px; margin: 0 0 10px; overflow-x: auto; overflow-y: hidden;
  scrollbar-width: thin; -webkit-overflow-scrolling: touch; padding-bottom: 2px; }
.lc-tabbar-scroll::-webkit-scrollbar { height: 3px; }
.lc-tabbar-scroll::-webkit-scrollbar-thumb { background: #d7dfea; border-radius: 3px; }
.lc-tab { flex: 0 0 auto; padding: 6px 12px; font-size: 13px; color: #5b6b82; background: #fff;
  border-radius: 16px; white-space: nowrap; }
.lc-tab.is-active { background: linear-gradient(135deg, #3b82f6 0%, #6366f1 100%); color: #fff; font-weight: 600; }

/* 标题行列表 / 题文列表 / 图文列表：行尾箭头 */
.lc-list { background: #fff; border-radius: 10px; overflow: hidden; margin-bottom: 10px;
  box-shadow: 0 1px 4px rgba(15,23,42,.05); }
.lc-list-item { display: flex; align-items: center; gap: 8px; padding: 12px; min-height: 44px;
  border-bottom: 1px solid #f2f3f5; }
.lc-list-item:last-child { border-bottom: 0; }
.lc-list-main { flex: 1 1 auto; min-width: 0; }
.lc-list-title { font-size: 14px; font-weight: 600; color: #1f2937; overflow: hidden;
  text-overflow: ellipsis; white-space: nowrap; }
.lc-list-sub { margin-top: 4px; font-size: 12px; color: #7c8a9e; overflow: hidden;
  text-overflow: ellipsis; white-space: nowrap; }
.lc-list-arrow { color: #c0c8d4; flex: 0 0 auto; }
.lc-thumb { width: 64px; height: 48px; border-radius: 8px; overflow: hidden; flex: 0 0 auto;
  background: #eef2f7; }
.lc-thumb img { width: 100%; height: 100%; object-fit: cover; display: block; }
.lc-page img { max-width: 100%; }

/* 键值对（查看页 / 详情卡）：一行一个字段 */
.lc-fields { display: flex; flex-direction: column; }
.lc-field-row { display: flex; gap: 10px; padding: 9px 0; border-bottom: 1px solid #f2f3f5; font-size: 13px; }
.lc-field-row:last-child { border-bottom: 0; }
.lc-field-row .k { flex: 0 0 88px; color: #7c8a9e; }
.lc-field-row .v { flex: 1 1 auto; min-width: 0; color: #1f2937; word-break: break-all; }
.lc-field-row .v.bold { font-weight: 600; }
.lc-field-row.is-readonly .v { color: #7a8699; }

/* 必填标记 */
.lc-required::after { content: '*'; color: #ee0a24; margin-left: 3px; }

/* 状态标签 */
.lc-tag { display: inline-block; padding: 1px 8px; border-radius: 999px; font-size: 11px;
  line-height: 18px; background: #f0f4fa; color: #4b5563; }
.lc-tag.is-ok { background: #eaf7ee; color: #07c160; }
.lc-tag.is-warn { background: #fff7e6; color: #ff976a; }
.lc-tag.is-danger { background: #fff1f0; color: #ee0a24; }

/* 正文自带的底部固定操作条：sticky 贴内容区底，不压住帧的底部 tabbar；落地后自然贴视口底 */
.lc-action-bar { position: sticky; bottom: 0; z-index: 5; display: flex; gap: 8px; margin-top: 10px;
  padding: 8px 12px; background: #fff; border-top: 1px solid #f0f2f5; border-radius: 10px; }
.lc-action-bar .van-button { flex: 1 1 0; }

/* 图表卡片：宽度交给卡片，不写死像素宽 */
.lc-chart { width: 100%; height: 240px; }

/* 底部抽屉 / 全屏面板的统一骨架 */
.lc-sheet { display: flex; flex-direction: column; height: 100%; }
.lc-sheet-head { flex: 0 0 auto; display: flex; align-items: center; justify-content: space-between;
  padding: 14px 12px 10px; font-size: 15px; font-weight: 600; color: #1f2937; }
.lc-sheet-body { flex: 1 1 auto; min-height: 0; overflow-y: auto; padding: 0 12px 12px; }

/* 空态 */
.lc-empty { padding: 32px 0; text-align: center; color: #98a2b3; font-size: 13px; }

/* Vant 组件微调：字号、控件高度（触控 ≥44px）、圆角 */
.lc-page :deep(.van-cell) { font-size: 14px; }
.lc-page :deep(.van-field__label) { width: 84px; color: #5b6b82; font-size: 13px; }
.lc-page :deep(.van-button) { border-radius: 8px; }
.lc-page :deep(.van-button--small) { height: 32px; }
.lc-page :deep(.van-button--normal) { height: 44px; }
.lc-page :deep(.van-popup--bottom) { border-top-left-radius: 16px; border-top-right-radius: 16px; }
.lc-page :deep(.van-cell-group--inset) { margin: 0; }

/* 细滚动条；页面整体不出现横向滚动条 */
.lc-page ::-webkit-scrollbar { width: 4px; height: 4px; }
.lc-page ::-webkit-scrollbar-thumb { background: #d7dfea; border-radius: 2px; }
/* ================= 手机版原型基础样式表 END ================= */
```

---

## 附录 I 本次核验记录与**未能核验项**

> 本节记录本次修订**实际核验到的证据**与**没有核验到的事**，供后续维护者判断哪些结论可以直接引用、哪些还要补证。

### I.1 已核验（可追溯）

| # | 结论 | 证据 |
|---|---|---|
| 1 | 手机版是同一 `page_code` 的 `terminal_type='mobile'` 独立记录 | 活库 `db_fs5s5c.sys_lc_page_source`：`kcxxgzt_8344_0` 两行（mobile id `362279392887574528` / 62,130 字符；pc id `362259429137190912` / 76,475 字符） |
| 2 | 唯一键 | `sql/init.sql:6583-6584`：`UNIQUE KEY (page_code, terminal_type, model_id)` |
| 3 | 手机版路由 | `sys_lc_page_registry`：`route_path='/mobile/dynamic/lc_kcxx/kcxxgzt_8344_0'`、`terminal_type='mobile'`、`current_version='v1.0.1'` |
| 4 | 手机版编译产物路径带 `mobile` 段 | `sys_lc_page_version.module_path='/modules/fs5s5c/mobile/lc_kcxx/kcxxgzt_8344_0/v1.0.1/362280581758849024/remoteEntry.js'` |
| 5 | 终端判定机制 | `utils/device.js:4-10`（UA 或宽 <992）、`store/modules/app.js:17`、`dynamicPageGuard.js:32-38 / 101` |
| 6 | 手机版外壳只有底部 tabbar | `layout/MobileLayout.vue:14-25 / 81-88 / 137-174` |
| 7 | 平台无手机端左侧菜单 | `src/layout/` 与 `src/views/mobile/` 全量文件清点；`van-sidebar` / `position="left"` 在 layout 与 mobile 视图下 0 命中（`position="left"` 仅出现在生成器的分类抽屉） |
| 8 | 手机端菜单按 `is_mobile='0'` 过滤、以底部弹层呈现 | `views/mobile/index.vue`（`filterMobileRouters` / `menuGroups` / `全部` 弹层） |
| 9 | 手机版生成页形态 | `sfc-generator/builder/mobile-list.js`（`.mobile-list-container` / `ml-topbar` / `van-pull-refresh`+`van-list` / 左抽屉 78% / 右抽屉 86% / 右侧全屏表单抽屉）、`mobile-form.js`（`van-nav-bar` / `mobile_form_style`） |
| 10 | 门户端手机页只输出内容区 | `visitor-mobile-form.js` / `visitor-mobile-list.js` 文件头注释 |
| 11 | Vant 全局注册 | `main.js:23 / 200`（`app.use(Vant)`） |
| 12 | 手机版技术栈参考文件 = `ai_prompt` id 115 | 活库导出 `id=115` 的 `content`（6,070 字符）与上传文件**逐字一致** |
| 13 | 手机版页面**没有** `LC_DYNAMIC_*` / `data-lc-*` | 活库手机版 `vue_source`：`LC_DYNAMIC` 0 命中、`data-lc-` 0 命中；同 `page_code` 的 pc 版本 52 / 26 命中 |
| 14 | 手机版页面**残留** `{template_detail_page}` | 活库手机版 `vue_source` 第 1160 行 `formUrl.value = '{template_detail_page}?noLayout=1&module=' + …`；平台《页面设计引擎使用说明》§2.4 与 §4.6 已把它列为已知残留 |
| 15 | 手机版页面**残留**"模拟"文案 | 同上源码：`showToast('已删除（模拟）')`、`showToast('AI 结果已应用到页面（模拟）')` 等 |
| 16 | 手机版页面用 `<iframe>` 承载"详情操作页" | 同上源码第 513-522 行（`<iframe :src="formUrl" class="detail-frame">`）与 `.detail-frame` 样式 |
| 17 | 手机版页面 SEO 用 `onMounted` 写 `document.head` | 同上源码第 572-589 行；电脑版同页则把 `<title>` / `<meta>` 写在 `<template>` 第 3-5 行 |
| 18 | 工作台与终端切换 | `router/index.js:336-341`（路由 `/ai/write/:id`，父级 `ai:assist:query` 权限）、`views/pc/ai/write/index.vue:424`（六步）、`:830-888`（预览需已发布）、`:1254-1310`（终端切换派生）、`:1504-1505`（导出目标路径按终端） |
| 19 | 页面工作台地址 | `router/index.js:336-341`：`/ai/write/:id`，`id` 即 `sys_lc_page_source.id` |
| 20 | `customDetailPage` 支持 `terminalType=mobile` 并自动拼 `/mobile` 前缀 | `SysLcDynamicPageController.java:256-295` |
| 21 | 下游技能的手机版支持现状 | `vue-one-click-write/SKILL.md:66 / :909`、`vue-static-to-dynamic/SKILL.md:31`（路径硬限制 `views/pc/dynamic/`）；`lowcode-static-to-dynamic/reference/16-nine-stages.md:167`（已写移动端路由）；`vue-static-to-data-service/SKILL.md:24`（处理过 mobile 路径） |
| 22 | `lc_kcxx` 的真实物理列 | 活库 `sys_lc_model_column`（`table_id=362251738587205632`） |
| 23 | 示例库没有手机端菜单 | 活库 `sys_menu`：223 行，`is_mobile='0'` 计 0 行 |
| 24 | 04-2 仍是上一代平台口径 | `04-2子系统手机版低代码开发skill.md` 全文（`.h5` / `linkPageId` / `MOBILE` / `/page/design/mobile` / `syncMobileMenu` / `formPage/*` / `lite-admin/*` / `public/lc-libs/` / 沙箱） |
| 25 | Vant 实际安装 **4.10.2**（`package.json` 写 `^4.9.24`） | `huidiandian-ui/node_modules/vant/package.json` |
| 26 | **Vant 4 没有 `list` 图标；图标名共 259 个** | `vant/es/icon/index.css` 的 `.van-icon-*:before` 规则逐个提取；含 `list` 的只有 `todo-list(-o)` / `balance-list(-o)` / `list-switch(ing)` |
| 27 | **`bars`（`U+E672`）就是通用的"List"字形**（左三圆点 + 右三横线） | 同一份 `index.css` 的 `@font-face` 把字体以 base64 woff2 内嵌，解成 TTF 后按码点渲染比对：`.van-icon-bars` = 圆点 + 横线 ×3，与平台 `src/assets/icons/svg/list.svg` 同形。另：`wap-nav`（`U+E73B`）= 三条等长横线、`apps-o` = 四宫格、`todo-list` = 带时钟的文档 |
| 28 | **平台没有"从底部控件打开左侧抽屉"的先例** | 全仓 `position="left"` 只有 `sfc-generator/builder/mobile-list.js:110`（分类树抽屉），触发它的是**顶部**工具条上的 `apps-o` 按钮（`:97-100` / `:183`）；`views/mobile/index.vue` 的「全部」是 `position="bottom"` 弹层、应用切换是 `position="right"` |
| 29 | 页面层级口径已与《03-1》§2.0 对齐 | 《03-1》§2.0 现为"只有一级 / 二级 + 页签是页面内的内容切换"（修订前含第三级口径）；本文件 §2.2 末补同一口径，§7.4 / §14.1 / 附录 A⑮ 同步 |

### I.2 **未能核验**（正文已就地标注）

| # | 未能核验的事 | 现状与影响 |
|---|---|---|
| 1 | **平台手机端是否存在"左侧菜单"导航** | `MobileLayout` 只有底部 tabbar；`src/layout/` 与 `src/views/mobile/` 下**没有**左侧菜单组件；手机端菜单以底部弹层呈现。**本 SKILL 按用户要求在原型主框架里实现左侧菜单区域，并明确它落地即删**（§6.2）。若后续平台补了手机端左侧导航，需同步本 SKILL §6.2 与附录 F |
| 2 | 真机（非模拟器）上的完整表现 | 本次**没有打开任何浏览器、没有真机测试**；§4.5 的预览步骤是从源码（`device.js` / `dynamicPageGuard.js` / `MobileLayout.vue`）推导的**可执行流程**，未实际跑通 |
| 3 | 平台 `sys_app` 多库环境下的 `appKey` 取值 | 本次只读了 `db_fs5s5c`；`appKey` 与库名的绑定关系沿用《03-1》§4.1 的口径（`appKey` ＝ `db_{appKey}` 后半段），未在 `sys_app` 表核验 |
| 4 | 工作台「移动端」按钮派生出来的记录内容 | 只读了 `handleTerminalSwitch` 源码（会把 `form.value`（含已加载的 `vueSource`）复制成另一终端的新记录）；**未实际执行**，故 §16.3 条件 12 标注"源码核验、未实测" |
| 5 | 手机版是否需要 `LC_DYNAMIC_*` 数据边界标记 | 手机版提示词模板未要求、活库手机版页面 0 命中；**但下游 CLI 静态转动态是否会消费该标记，本次未核验**。**本 SKILL 的处置：不写**；若要启用，应先改手机版提示词模板（平台侧决策） |
| 6 | 手机版专用样式表的官方基准 | 本 SKILL 附录 H 的取值来自**活库手机版页面实测样式** + 平台组件（`MobileLayout` / `MobilePageHeader`）+ 《02》§6.7 口径，**平台没有一份"手机版原型基础样式表"的官方文件**；与电脑版附录 H 的地位不同，这一份是**本 SKILL 自建的基准** |
| 7 | 375×667 / 414×896 与 390×844 / 360×800 的取舍 | 《02》§6.7 与旧稿写 375/414 两档；本次建议的 Chrome 设备档是 390/360。**两档任选均可**，验收只要求"窄屏两档" |
| 8 | Vant **组件**名的完整清单 | `vant ^4.9.24` 已核验（实际装 4.10.2）；**图标名表已逐个提取核对（259 个，见 I.1 #26/#27）**，但 `van-*` **组件**名仍只核验了源码里实际出现过的那些，未逐一核对 Vant 4 的全部组件名 |
| 9 | 底部左侧菜单开关的真实观感 | 开关的图标与名称已按 Vant 4 的字体核验（I.1 #27），但**本次没有打开浏览器渲染整条底栏**，`bars` 与三项 tabbar 同排后的实际间距 / 触控区（56×70px）**未实机比对** |

### I.3 本次没有创建或修改任何平台资源

- **没有创建任何账号**，因此也没有账号需要删除；
- 数据库只做**只读查询**（`SELECT` / `SHOW` / `DESC`），未执行任何写操作；
- 为比对源码，从活库导出过两份 `vue_source` 到工作区的临时目录 `D:\idea_pro\newhdd\.scratch\` 供阅读，**已删除**；
- 除目标文档 `03-2手机版系统原型开发skill.md` 外，**未修改仓库中的任何文件**。

---

> **本 SKILL 的维护要求**：
> 1. **平台实现变化时**（`huidiandian-ui` 的依赖版本与全局注册清单、`main.js` 的 Vant 注册、`layout/MobileLayout.vue` 的底栏与 `noLayout` 判定、`utils/device.js` 的 `isMobile()`、`dynamicPageGuard.js` 的手机端落位与路由规则、`sfc-generator/builder/mobile-*.js` 的生成形态、`sys_menu.is_mobile` 语义、`sys_lc_page_source` 的字段、两份前端技术栈参考文件的内容），**必须同步更新本 SKILL 与附录 B / C / D / F / H**；
> 2. **与 01 需求分析、02 系统详细设计、03-1 PC 版原型、04-2 手机版开发、05 功能测试的术语、路径、表头保持一致**：页面类型统一写「平台生成页面 / 在线页面」，页面编码统一用 `page_code`，终端统一用 `terminal_type`（`pc` / `mobile`），落地路由统一以 `sys_lc_page_registry.route_path` 为准，落库统一走 `POST /api/lowcode/page/source/save`；
> 3. **与《03-1》完全相同的规则一律指向它，不在本文件重复维护第二套**（§1.4 是这张分工表的汇总）；**只有手机版不同或手机版独有的规则**才写进本文件；
> 4. **能力写法纪律**：任何"平台入口 / 按钮 / 组件"都必须可追溯到源码或活库；做不到就写「当前平台无对应入口」并给人工替代路径（附录 C.3 与附录 I.2 就是这两张表的汇总）；
> 5. **04-2 修订后**，把 §16.4 的"当前有阻碍"一节改为实际口径。
