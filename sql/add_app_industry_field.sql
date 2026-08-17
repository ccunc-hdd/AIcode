-- 应用管理新增行业领域字段及对应字典类型、字典数据

ALTER TABLE `sys_app`
  ADD COLUMN `industry_field` varchar(100) DEFAULT NULL COMMENT '行业领域（字典类型：sys_app_industry）' AFTER `app_name`;

INSERT INTO `sys_dict_type`
  (`id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `remark`)
SELECT UUID_SHORT(), '应用行业领域', 'sys_app_industry', '0', 'admin', NOW(), '应用管理行业领域字典'
WHERE NOT EXISTS (
  SELECT 1 FROM `sys_dict_type` WHERE `dict_type` = 'sys_app_industry'
);

-- 行业领域字典数据（按业务给定顺序；「电子商务」去重只保留一条）
INSERT INTO `sys_dict_data`
  (`id`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `remark`)
SELECT UUID_SHORT(), t.dict_sort, t.dict_label, t.dict_value, 'sys_app_industry', '', 'default', 'N', '0', 'admin', NOW(), NULL
FROM (
  SELECT 1 AS dict_sort, '企业信息化' AS dict_label, 'enterprise_it' AS dict_value UNION ALL
  SELECT 2, '政府机构', 'government' UNION ALL
  SELECT 3, '教育行业', 'education' UNION ALL
  SELECT 4, '医疗行业', 'healthcare' UNION ALL
  SELECT 5, '能源行业', 'energy' UNION ALL
  SELECT 6, '农业农村', 'agriculture' UNION ALL
  SELECT 7, '政法信息化', 'politics_law' UNION ALL
  SELECT 8, '电子商务', 'ecommerce' UNION ALL
  SELECT 9, '大数据', 'big_data' UNION ALL
  SELECT 10, '人工智能', 'ai' UNION ALL
  SELECT 11, '物联网', 'iot' UNION ALL
  SELECT 12, '云计算', 'cloud' UNION ALL
  SELECT 13, '信息安全', 'security' UNION ALL
  SELECT 14, '新一代信息技术', 'next_gen_it' UNION ALL
  SELECT 15, '其他信息化', 'other_it' UNION ALL
  SELECT 16, '金融行业', 'finance' UNION ALL
  SELECT 17, '制造行业', 'manufacturing' UNION ALL
  SELECT 18, '零售行业', 'retail' UNION ALL
  SELECT 19, '房地产行业', 'real_estate' UNION ALL
  SELECT 20, '物流行业', 'logistics' UNION ALL
  SELECT 21, '科技行业', 'technology' UNION ALL
  SELECT 22, '文化传媒', 'media' UNION ALL
  SELECT 23, '旅游行业', 'tourism' UNION ALL
  SELECT 24, '餐饮行业', 'catering' UNION ALL
  SELECT 25, '汽车行业', 'automotive' UNION ALL
  SELECT 26, '通用软件', 'general_software'
) t
WHERE NOT EXISTS (
  SELECT 1 FROM `sys_dict_data` d
  WHERE d.dict_type = 'sys_app_industry' AND d.dict_value = t.dict_value
);
