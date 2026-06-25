-- 插入测试组件数据
DELETE FROM `sys_lc_component` WHERE `component_code` IN ('LcForm', 'LcList', 'LcRelateFormList', 'CitySelect');

INSERT INTO `sys_lc_component` (`component_name`, `component_code`, `category`, `icon`, `description`, `doc_content`, `status`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES
('表单组件', 'LcForm', 'layout', 'Document', 
'低代码核心表单组件，用于在页面中快速渲染并绑定实体模型的所有属性字段，自动解析并实施各字段的必填验证规则。', 
'# 📝 LcForm 表单组件

## 1. 介绍
\`LcForm\` 是慧点点低代码开发平台中最重要的组件之一，通常作为各种物理模型（如：用户信息、审批单等）数据创建和编辑的数据输入容器。

## 2. 核心属性 (Props)
| 属性名 | 说明 | 类型 | 默认值 | 必填 |
| :--- | :--- | :--- | :--- | :--- |
| modelValue | 表单绑定的物理模型数据对象 | Object | \`{}\` | 是 |
| config | 表单字段的控件排版与布局配置列表 | Array | \`[]\` | 否 |

## 3. 使用示例
```vue
<lc-form 
  v-model="formData" 
  :config="formConfig" 
/>
```', '0', 1, 'admin', NOW(), 'admin', NOW(), '表单核心组件'),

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
- \`showSearch\`: (Boolean) 控制是否渲染顶部搜索区。', '0', 2, 'admin', NOW(), 'admin', NOW(), '数据列表组件'),

('关联表单列表', 'LcRelateFormList', 'advanced', 'Connection', 
'用于在表单内嵌套子表的多表关联（一对多关系）组件，完美解决单子表配置场景下的一键批量录入与删除。', 
'# 🔗 LcRelateFormList 关联子表

## 1. 介绍
用于展现和处理与主表对象有一对多关联关系（One-to-Many）的子表对象列表。通过配置关联的外键字段，自动在数据库中进行子数据的插入、更新或失效物理级删除。

## 2. 使用方法
该组件可平铺配置或以内置 Tabs 方式存在，通常在表单页或详情页用于录入“家庭成员”、“工作经历”等子数据。

## 3. 规范
在 LcForm 中嵌套本组件时，需要注意确保主表已存在 ID（或在事务提交时由后端主键自增后回写关联外键）。', '0', 3, 'admin', NOW(), 'admin', NOW(), '多表关联子表'),

('城市选择器', 'CitySelect', 'basic', 'Location', 
'级联选择全国省、市、区的级联下拉框组件，默认绑定标准国家行政区划，提供地址及区划代码的快捷录入。', 
'# 📍 CitySelect 城市选择

## 1. 介绍
针对中国省、市、区行政区划层级设计的级联下拉组件。默认读取系统预置的基础字典区域库。

## 2. 属性声明
- \`modelValue\`: (String) 绑定的行政区划编码，支持双向绑定。
- \`level\`: (Number) 深度层级，默认值为 \`3\`（代表省-市-区三级联动）。

## 3. 优势
支持搜索过滤，完美支持高保真行政区划代码的一键级联获取。', '0', 4, 'admin', NOW(), 'admin', NOW(), '全国省市区级联选择器');
