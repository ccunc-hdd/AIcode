-- 1. 为 sys_lc_page 表增加 page_type 字段
ALTER TABLE sys_lc_page ADD COLUMN `page_type` VARCHAR(32) DEFAULT 'page' COMMENT '页面类别(page:普通页面, form:表单)';

-- 2. 向系统数据字典中插入 lc_page_type 类型
INSERT INTO `sys_dict_type` (`dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES ('低代码页面类型', 'lc_page_type', '0', 'admin', NOW(), '', NULL, '定义低代码页面的业务类型：表单、普通页面等');

-- 3. 插入字典值: 普通页面 (page) => primary 蓝色
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES (1, '普通页面', 'page', 'lc_page_type', '', 'primary', 'Y', '0', 'admin', NOW(), '', NULL, '普通的渲染页面');

-- 4. 插入字典值: 表单页面 (form) => success 绿色
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES (2, '表单页面', 'form', 'lc_page_type', '', 'success', 'N', '0', 'admin', NOW(), '', NULL, '主要进行表单收集的页面');

-- 5. 插入字典值: 列表页面 (list) => info 蓝色
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES (3, '列表页面', 'list', 'lc_page_type', '', 'info', 'N', '0', 'admin', NOW(), '', NULL, '主要进行数据列表展示的页面');

-- 5.1 插入字典值: 新增页面 (add) => primary 蓝色
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES (4, '新增页面', 'add', 'lc_page_type', '', 'primary', 'N', '0', 'admin', NOW(), '', NULL, '数据新增页面');

-- 5.2 插入字典值: 编辑页面 (edit) => warning 黄色
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES (5, '编辑页面', 'edit', 'lc_page_type', '', 'warning', 'N', '0', 'admin', NOW(), '', NULL, '数据编辑页面');

-- 5.3 插入字典值: 详情页面 (view) => success 绿色
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES (6, '详情页面', 'view', 'lc_page_type', '', 'success', 'N', '0', 'admin', NOW(), '', NULL, '数据详情查看页面');

-- 6. 创建审核状态字典类型
INSERT INTO `sys_dict_type` (`dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES ('业务审核状态', 'lc_audit_status', '0', 'admin', NOW(), '', NULL, '低代码通用审核状态');

-- 7. 插入审核状态字典值: 待提交(0), 待审核(1), 审核通过(2), 审核驳回(3)
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `list_class`, `is_default`, `status`, `create_by`, `create_time`)
VALUES (1, '待提交', '0', 'lc_audit_status', 'info', 'Y', '0', 'admin', NOW());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `list_class`, `is_default`, `status`, `create_by`, `create_time`)
VALUES (2, '待审核', '1', 'lc_audit_status', 'warning', 'N', '0', 'admin', NOW());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `list_class`, `is_default`, `status`, `create_by`, `create_time`)
VALUES (3, '审核通过', '2', 'lc_audit_status', 'success', 'N', '0', 'admin', NOW());
INSERT INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `list_class`, `is_default`, `status`, `create_by`, `create_time`)
VALUES (4, '审核驳回', '3', 'lc_audit_status', 'danger', 'N', '0', 'admin', NOW());
