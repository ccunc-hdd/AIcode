-- 彻底清空并重新初始化十个核心低代码组件的说明数据
DELETE FROM `sys_lc_component` WHERE `component_code` IN (
  'LcAuditRecord', 
  'LcButton', 
  'LcButtonLink', 
  'LcChart', 
  'LcForm', 
  'LcList', 
  'LcMessageList', 
  'LcRelateFormList', 
  'LcStats', 
  'LcTodoList'
);

INSERT INTO `sys_lc_component` (`component_name`, `component_code`, `category`, `icon`, `description`, `doc_content`, `status`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES
-- 1. LcAuditRecord
('审核记录组件', 'LcAuditRecord', 'advanced', 'Clock', 
'工作流审核流转轨迹组件。垂直时间线Timeline布局，用于实时加载展示业务单据的所有历史流转记录、办理人及审核意见。', 
'# ⏳ LcAuditRecord 审核记录组件

## 1. 介绍
\`LcAuditRecord\` 组件用于在低代码工作流审批页面或者业务单据详情页面中，以时间线（Timeline）的形式直观展示该单据在流转过程中的审核历史记录，包含各审批节点名称、办理人、所属部门、办理状态以及具体的审批意见。

## 2. 属性 (Props)
| 属性名 | 说明 | 类型 | 默认值 | 是否必填 |
| :--- | :--- | :--- | :--- | :--- |
| instanceId | 工作流流程实例 ID | String / Number | \`''''\` | 是 |

## 3. 功能特性
- **时间线自适应展现**：根据接口拉取的流转历史节点数动态渲染垂直时间线。
- **状态色彩适配**：自动识别审批状态并进行色彩标记：
  - **已通过**：绿色 Tag (\`success\`)
  - **已驳回**：红色 Tag (\`danger\`)
  - **审核中**：黄色 Tag (\`warning\`) / 虚线时间节点
- **审批意见框**：包含审批意见时，以深灰色小背景框突出显示，优化长段字排版。

## 4. 示例代码
```html
<lc-audit-record :instance-id="businessForm.instanceId" />
```', '0', 1, 'admin', NOW(), 'admin', NOW(), '审核轨迹'),

-- 2. LcButton
('自定义按钮', 'LcButton', 'basic', 'Mouse', 
'通用按钮组件。除继承 Element Plus 基础按钮样式外，提供基于微租户的应用内路由自适应跳转、外部超链接新开页，并内置精美悬浮动效。', 
'# 🖱️ LcButton 自定义按钮

## 1. 介绍
\`LcButton\` 提供了低代码平台中标准的控制操作按钮。除了完整适配 Element Plus 按钮的外观属性外，内置了应用级路由补全，支持配置内联跳转路由及外部链接。

## 2. 属性 (Props)
| 属性名 | 说明 | 类型 | 默认值 |
| :--- | :--- | :--- | :--- |
| name | 按钮文字（若使用默认插槽则此属性失效） | String | \`''''\` |
| link | 跳转的链接。若是以 \`http\` 开头的外部链接会新窗打开；若是内部地址，会自动补全应用路由前缀 | String | \`''''\` |
| type | 按钮类型：\`primary\` / \`success\` / \`warning\` / \`danger\` / \`info\` | String | \`''primary''\` |
| icon | 按钮图标（Element Plus Icons 库中对应的组件名，如 Edit, Plus） | String | \`''''\` |
| plain | 是否为朴素按钮样式 | Boolean | \`false\` |
| round | 是否为圆角按钮 | Boolean | \`false\` |
| circle | 是否为圆形按钮 | Boolean | \`false\` |
| size | 按钮尺寸：\`large\` / \`default\` / \`small\` | String | \`''''\` |
| disabled | 是否禁用 | Boolean | \`false\` |
| loading | 是否处于加载中状态 | Boolean | \`false\` |

## 3. 功能特效
- **升起特效**：按钮悬浮时，会自动向上移动 2px 并产生微妙的阴影反射，增加点击交互的物理感知。

## 4. 示例代码
```html
<!-- 普通点击路由跳转 -->
<lc-button name="返回门户" link="/portal" type="info" icon="HomeFilled" plain />

<!-- 外链打开 -->
<lc-button name="开发规范" link="https://www.example.com" type="success" />
```', '0', 2, 'admin', NOW(), 'admin', NOW(), '基础操作按钮'),

-- 3. LcButtonLink
('按钮链接组件', 'LcButtonLink', 'basic', 'Link', 
'按钮链接导航组件。可根据提供的链接地址自动识别内部路由跳转与外部URL打开，默认支持在弹窗(Dialog)中内嵌 DynamicRenderer 渲染动态页。', 
'# 🔗 LcButtonLink 按钮链接组件

## 1. 简介
一个低代码平台中极其通用的按钮导航链接组件，可根据提供的链接地址自动识别内部单页面路由跳转与外部 URL 新窗口打开，并且带有微妙悬浮微动画。默认使用 dialog 弹窗打开内部页面。

## 2. 属性 (Props)
| 属性名 | 类型 | 默认值 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| name | String | ''跳转链接'' | 否 | 按钮展示的中文标签名 |
| link | String | - | 是 | 跳转目标地址，如 \`/dynamic/lc_cgd/form\` 或 \`https://www.example.com\` |
| type | String | ''primary'' | 否 | 按钮样式类型，同 Element Plus 规范 |
| icon | String | '''' | 否 | 图标名称，如 \`Plus\`, \`Search\`, \`Edit\`, \`Delete\` 等 |
| target | String | ''dialog'' | 否 | 打开窗口模式：\`dialog\` (弹窗打开，默认)、\`_self\` (当前窗口跳转)、\`_blank\` (新窗口打开) |
| dialogTitle | String | '''' | 否 | 弹窗标题，未设置时使用 name 属性 |
| size | String | '''' | 否 | 按钮尺寸：\`large\` / \`default\` / \`small\` |
| plain | Boolean | false | 否 | 是否为朴素按钮样色 |
| round | Boolean | false | 否 | 是否为圆角按钮 |
| circle | Boolean | false | 否 | 是否为圆形按钮 |
| disabled | Boolean | false | 否 | 是否禁用按钮 |

## 3. 插槽 (Slots)
- \`default\` 默认插槽：如未设置 \`name\` 属性，可通过插槽自定义按钮内部显示内容（如文本和复杂标签）。

## 4. 调用示例
```html
<!-- 默认弹窗打开内部页面 -->
<lc-button-link name="新增采购单" link="/dynamic/lc_cgd/form" type="primary" icon="Plus" />

<!-- 外部网站新开窗口 -->
<lc-button-link name="访问官网" link="https://www.example.com" type="success" target="_blank" />
```', '0', 3, 'admin', NOW(), 'admin', NOW(), '弹窗与链接组件'),

-- 4. LcChart
('可视化图表组件', 'LcChart', 'data', 'PieChart', 
'通用 ECharts 展现容器。内置强适应性数据自动解析机制，可直接读取 SQL 的列维度与数值，自动适配生成折线图、柱状图、饼图。', 
'# 📊 LcChart ECharts 可视化常用图表组件

## 1. 简介
基于 ECharts 构建的数据可视化标准组件。支持折线图（line）、柱状图（bar）、饼图（pie）。本组件最大特色是内置了极强的智能数据映射规则，可直接读取 SQL 的任意列数据进行图形适配，省去了繁琐的前端映射代码。

## 2. 属性 (Props)
| 属性名 | 类型 | 默认值 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| serviceCode | String | - | 是 | 数据服务接口编码（调用对应的 SQL） |
| params | Object | {} | 否 | 数据服务执行时所使用的参数对象 |
| chartType | String | ''line'' | 否 | 图表绘制类型：\`line\` (折线图)、\`bar\` (柱状图)、\`pie\` (饼/环形图) |
| chartTitle | String | '''' | 否 | 图表左上方展示的标题名称 |
| height | String | ''350px'' | 否 | 图表画布的高度 (支持 px、vh 等) |
| labelsMap | Object | {} | 否 | 字段别名到图例 Legend 显示中文的翻译映射对照表 |
| chartOptions | Object | {} | 否 | 用于深合并的自定义额外 ECharts 配置，满足所有复杂个性化要求 |

## 3. 图表自动解析适配规则

### 折线图 (line) 与 柱状图 (bar)
- **X 轴维度**：组件会自动抓取 SQL 返回的第一行记录中，首个**字符串/文本类型**的列（如 \`date_str\` / \`month\` 等）作为 X 轴时间或分类坐标；若没有文本字段，则默认以序号填充。
- **Y 轴度量 (一条或多条折线/柱子)**：组件会将 SQL 中所有**数值类型**的列提取为独立的数据线。有多少数值度量，就会在图中并排显示多少条曲线或柱子。
- **图例 Legends**：通过 \`labelsMap\` 属性对数值列别名进行中文翻译。

**SQL 写法示例：**
```sql
SELECT 
  DATE_FORMAT(create_time, ''%m-%d'') AS dayStr,
  SUM(hjje) AS totalJe,
  COUNT(*) AS totalNum
FROM lc_cgd 
WHERE del_flag = ''0'' 
GROUP BY DATE(create_time)
ORDER BY create_time ASC
```

### 饼图 / 环形图 (pie)
- **饼图的 Name**：同上，提取 SQL 中第一个文本类型列的值作为扇区标签。
- **饼图的 Value**：提取第一个数值类型列的值作为扇区大小占比。

## 4. 深度配置图表 (chartOptions)
如果您有其他更个性的绘图诉求（比如修改调色盘、多轴联动等），可以使用 \`chartOptions\`。该属性会使用深合并覆盖默认的 option。', '0', 4, 'admin', NOW(), 'admin', NOW(), 'ECharts 可视化图表'),

-- 5. LcForm
('表单组件', 'LcForm', 'layout', 'Document', 
'低代码核心表单组件，用于在页面中快速渲染并绑定实体模型的所有属性字段，自动解析并实施各字段的必填验证规则。', 
'# 📝 LcForm 表单组件

## 1. 介绍
\`LcForm\` 是慧点点低代码开发平台中最重要的组件之一，通常作为各种物理模型（如：用户信息、审批单等）数据创建和编辑的数据输入容器。

## 2. 核心属性 (Props)
| 属性名 | 说明 | 类型 | 默认值 | 是否必填 |
| :--- | :--- | :--- | :--- | :--- |
| modelValue | 表单绑定的物理模型数据对象 | Object | \`{}\` | 是 |
| config | 表单字段的控件排版与布局配置列表 | Array | \`[]\` | 否 |

## 3. 功能特性
- **自适应栅格排版**：支持配置单列布局（100% 宽度）或双列布局（50% 宽度）。
- **字段类型自动路由**：根据元数据定义的字段类别，自动路由到输入框、下拉框、单/多选、日期选择器、附件上传等内置输入子组件。
- **表单必填校验**：自动读取元数据列配置中是否必填（\`isRequired\`），在表单项左上角亮显红色星号，并在提交前触发校验。

## 4. 使用示例
```vue
<lc-form 
  v-model="formData" 
  :config="formConfig" 
/>
```', '0', 5, 'admin', NOW(), 'admin', NOW(), '表单核心组件'),

-- 6. LcList
('列表组件', 'LcList', 'data', 'Grid', 
'支持海量数据呈现的高性能数据表格容器。集成条件检索体、标准分页栏、Excel一键导入/导出以及单条和批量CRUD操作。', 
'# 📊 LcList 列表组件

## 1. 介绍
\`LcList\` 提供了极速展现的多功能表格组件，并针对大数据量查询和导出进行了架构级优化，是实施人员在配置工作门户和报表看板时常用的展现组件。

## 2. 功能特征
- **条件模糊检索**：支持对列表内指定的任何业务列开启模糊检索和精确匹配。
- **分页引擎**：基于 PageHelper 物理分页，极大减小大数据量对服务端的开销。
- **一键导出**：支持通用 Excel 数据批量导出。

## 3. 常见参数 (API)
- \`tableName\`: (String) 需要绑定的物理表名，系统在运行期依据此参数向数据服务请求表格数据。
- \`showSearch\`: (Boolean) 控制是否渲染顶部搜索区。', '0', 6, 'admin', NOW(), 'admin', NOW(), '数据列表组件'),

-- 7. LcMessageList
('消息公告列表', 'LcMessageList', 'data', 'Bell', 
'嵌入式系统收件箱消息列表组件。自带已读/未读状态标记、已读一键过滤、详情抽屉查看等功能，提供消息通知展示。', 
'# 🔔 LcMessageList 消息公告列表组件

## 1. 介绍
\`LcMessageList\` 供实施人员快速在工作门户或个人工作台中嵌入用户的系统通知和公告收件箱列表。提供直观的已读/未读标记以及详情查看功能。

## 2. 属性与状态参数
- **queryParams**: 默认支持传入分页参数以及 \`readFlag\`（读取状态：\`0\` 未读，\`1\` 已读）。
- **消息类别识别**：支持对消息类型进行 Tag 配色渲染：
  - **1 系统通知**：灰色 Tag (\`info\`)
  - **2 公告**：黄色 Tag (\`warning\`)
  - **3 消息**：蓝色 Tag (\`primary\`)
  - **4 提醒**：绿色 Tag (\`success\`)

## 3. 核心 API 依赖
- 查询接口：\`listInbox\`
- 已读更新：\`markAsRead\`

## 4. 示例代码
```html
<lc-message-list />
```', '0', 7, 'admin', NOW(), 'admin', NOW(), '收件箱消息组件'),

-- 8. LcRelateFormList
('关联表单列表', 'LcRelateFormList', 'advanced', 'Connection', 
'用于在表单内嵌套子表的多表关联（一对多关系）组件，完美解决单子表配置场景下的一键批量录入与删除。', 
'# 🔗 LcRelateFormList 关联子表

## 1. 介绍
用于展现和处理与主表对象有一对多关联关系（One-to-Many）的子表对象列表。通过配置关联的外键字段，自动在数据库中进行子数据的插入、更新或失效物理级删除。

## 2. 使用方法
该组件可平铺配置或以内置 Tabs 方式存在，通常在表单页或详情页用于录入“家庭成员”、“工作经历”等子数据。

## 3. 规范
在 LcForm 中嵌套本组件时，需要注意确保主表已存在 ID（或在事务提交时由后端主键自增后回写关联外键）。', '0', 8, 'admin', NOW(), 'admin', NOW(), '多表关联子表'),

-- 9. LcStats
('统计指标卡片', 'LcStats', 'data', 'TrendCharts', 
'统计指标大字报组件。内置彩虹渐变、亮白、科技暗色和磨砂玻璃4种高颜值风格，支持多行多度量和单行多列指标的智能转化。', 
'# 📈 LcStats 统计数字区域组件

## 1. 简介
用于快速拉取数据服务（Data Service）SQL 执行的结果，并自动以“简单单值大字”或“绚丽指标卡片网格”样式进行渲染。组件内置强大的双数据模式自适应解析机制。

## 2. 属性 (Props)
| 属性名 | 类型 | 默认值 | 必填 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| serviceCode | String | - | 是 | 数据服务编码（调用该编码的 SQL） |
| params | Object | {} | 否 | 数据服务执行所需要的请求参数对象 |
| layout | String | ''grid'' | 否 | 布局方式：\`simple\` (单值展示)、\`grid\` (多卡片网格展示) |
| cols | Number | 4 | 否 | 网格模式下等分列数：\`1\`/\`2\`/\`3\`/\`4\`/\`6\` |
| gutter | Number | 20 | 否 | 卡片之间的间距 (px) |
| theme | String | ''gradient'' | 否 | 卡片视觉风格：\`gradient\` (渐变炫彩)、\`light\` (亮白)、\`dark\` (暗黑)、\`glass\` (高光玻璃拟态) |
| title | String | '''' | 否 | \`simple\` 单值模式时的中文标题标签 |
| unit | String | '''' | 否 | 指标数值的物理单位（如 件, 个, % 等） |
| valueKey | String | '''' | 否 | \`simple\` 单值模式时要抓取的字段（默认取首个数字） |
| labelsMap | Object | {} | 否 | 单行多列模式下字段名到中文名称的映射表 |
| defaultIcon | String | '''' | 否 | 卡片右下角的默认展示图标 (Element Plus Icon) |

## 3. 数据源适配说明
LcStats 支持以下两种数据服务返回结果的自动解析：

### A 模式：多行数据指标模式 (Rows as Stats)
如果数据服务返回多行数据，且每行数据均包含 \`title\` (或 label / name) 和 \`value\` (或 amount / count / num) 属性时，组件会将每一行作为一个卡片。
**数据服务配置对应的 SQL 示例：**
```sql
SELECT ''待审批任务'' AS title, COUNT(*) AS value, ''Ticket'' AS icon, 5.2 AS trend, ''up'' AS trendDirection FROM lc_cgd WHERE audit_status = ''0''
```

### B 模式：单行多列映射模式 (Columns as Stats)
如果数据服务返回仅一行，且包含多列数据时，组件会遍历这行数据中的每一列（非 ID 和审计字段），将每一列渲染为一个独立卡片。可以通过 \`labelsMap\` 属性对列名进行翻译映射。', '0', 9, 'admin', NOW(), 'admin', NOW(), '指标大字报组件'),

-- 10. LcTodoList
('待办任务组件', 'LcTodoList', 'advanced', 'Checked', 
'流程审批待办项处理组件。支持极简时间轴列表和包含检索、办理、转办、追溯流程图等多操作列的完整列表页。', 
'# 📋 LcTodoList 待办任务组件

## 1. 介绍
\`LcTodoList\` 提供用户待处理流程任务的列表。支持简易版本（Timeline 垂直列表展示）和完整版本（包含检索体、操作列、流程图追踪等多功能的表格视图）。

## 2. 属性与布局模式 (Props)
| 属性名 | 说明 | 类型 | 默认值 |
| :--- | :--- | :--- | :--- |
| simple | 是否启用简易精简版本（常用于工作门户小卡片挂载） | Boolean | \`false\` |

## 3. 核心功能与流转
- **办理任务**：点击“办理”，根据流程定义中配置的 \`formPath\` (表单路由路径) 动态载入对应的审批详情对话框，进行通过、驳回、加签审批。
- **转办/委派**：调用流程 API 进行任务人员的转交。
- **流程图追溯**：集成 Warm Flow 的流程轨迹图组件，可视化查看当前流程走到了哪个节点。

## 4. 示例代码
```html
<!-- 门户工作台简易待办列表 -->
<lc-todo-list :simple="true" />
```', '0', 10, 'admin', NOW(), 'admin', NOW(), '流程待办组件');
