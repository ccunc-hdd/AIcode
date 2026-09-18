-- 角色智配权限：标识标签「当前角色名称」
-- id 为雪花主键（表无自增），脚本可重复执行
INSERT INTO sys_dict_data (id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2100395274504638464, 90, '当前角色名称', '{current_role_name}', 'ai_prompt_tag', '', '', 'N', '0', 'admin', NOW(), '角色智配权限场景注入当前角色（名称+权限字符+职责备注），占位符 {current_role_name}'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict_data WHERE dict_type = 'ai_prompt_tag' AND dict_value IN ('{current_role_name}', 'current_role_name')
);

-- 兼容历史错误写入的 dict_value（无花括号）
UPDATE sys_dict_data
SET dict_value = '{current_role_name}',
    remark = '角色智配权限场景注入当前角色（名称+权限字符+职责备注），占位符 {current_role_name}'
WHERE dict_type = 'ai_prompt_tag' AND dict_value = 'current_role_name';

-- 同步更新「角色智配权限」提示词内容（id = 350819779176697856），强调按角色职责差异化分配
UPDATE ai_prompt
SET content = '1、背景情况。
{web_info}已配置以下菜单目录和菜单（格式：[id] 名称 (目录|菜单)）。
{menus}。
2、概念定义。
软件系统的角色是指系统中一系列权限的集合，包括页面功能菜单权限、模块数据范围权限和模块功能按纽权限等。软件系统的角色通常分为业务角色和系统角色，系统角色是指系统管理员、平台管理员、超级管理员、安全保密员、系统审计员等对系统进行管理和维护的角色，业务角色是系统角色之外的角色，业务角色的主要功能权限是参与其职责相关业务模块的数据管理、业务协同和流程管控等业务工作。功能菜单权限是指系统中的功能菜单目录和功能菜单可以分配给角色。功能类型分为“目录”和“菜单”两类，给角色分配了功能菜单时，则需要自动分配其所属菜单目录的权限。
3、分配原则。
（1）必须结合当前角色的名称、权限字符、职责备注进行差异化分配，不同角色不得返回完全相同的菜单集合。
（2）系统角色侧重系统管理、监控、审计、安全等管理端菜单；业务角色只分配与其职责直接相关的业务菜单，不要默认分配全部业务菜单。
（3）返回的 id 必须来自上述菜单列表中的真实 id，禁止编造；分配菜单时一并返回其所属目录。
4、具体提问。
请问{web_info}的{current_role_name}角色需要分配哪些菜单目录和菜单？
5、格式要求。
仅返回标准 JSON 数组，不要任何描述性文字：[{"id": 菜单或目录id,"name": 功能菜单或功能菜单目录名称,"type": "目录或菜单"}]。'
WHERE id = 350819779176697856;
