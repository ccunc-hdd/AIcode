-- =============================================================================
-- 资源分配工作台：分配表业务字段设计 提示词模板
-- 参照 ai_prompt.id=141「生成当前模块字段」的结构编写，用于根据资源分配工作台
-- 的配置信息与用户填写的业务字段说明，让大模型为分配表设计业务字段。
-- 适用库：主库 base-ry、子应用库 db_{appKey}（两处都要执行）
-- 执行方式：
--   mysql --default-character-set=utf8mb4 -h <host> -P <port> -uroot -p -D <库名> -e "source <本文件>"
-- 占位符由后端 ResourceAllocTableGenerator 替换，清单：
--   {config_name} {main_module_name} {main_module_table} {main_module_columns}
--   {sub_module_name} {sub_module_table} {sub_module_columns}
--   {business_field_desc} {alloc_table_name} {alloc_table_role} {base_columns}
-- =============================================================================

INSERT INTO ai_prompt (id, title, category, output_type, description, content, status, remark, del_flag, prompt_mode)
SELECT 352030000000000001, '资源分配表字段设计', 'general', '0',
'根据资源分配工作台配置与业务字段说明，为分配表设计业务字段',
'1、背景情况。
当前资源分配工作台的配置信息如下：
（1）配置名称：{config_name}
（2）资源模块：{main_module_name}，物理表名：{main_module_table}
（3）资源模块已包含的字段：
{main_module_columns}
（4）子资源模块：{sub_module_name}，物理表名：{sub_module_table}
（5）子资源模块已包含的字段：
{sub_module_columns}
（6）用户填写的业务字段说明如下。
－－－－－－业务字段说明开始－－－－－－
{business_field_desc}
－－－－－－业务字段说明结束－－－－－－

2、概念定义。
（1）资源分配表用于记录"某个用户被分配了某条资源数据"，以及该用户使用这条资源的过程数据与结果数据。
（2）本次需要设计业务字段的分配表是：{alloc_table_name}，它在业务上属于{alloc_table_role}。
（3）该分配表已经具备以下基础字段，不需要重复设计：
{base_columns}
（4）字段类型只能从以下 6 种中选择，必须严格使用给定的类型名称：
文本（短文本，映射为 varchar(255)）、多行文本（映射为 text）、数字（整数，映射为 int）、小数（映射为 decimal(12,2)）、日期（日期时间，映射为 datetime）、开关（映射为 char(1)）。
（5）命名规范：字段物理名只能使用小写字母、数字与下划线，不要使用 title、desc、status、id、user_id、dept_id、unit_id、create_time 等保留字或已有字段名。

3、具体提问。
请根据上述配置信息与业务字段说明，为 {alloc_table_name} 这张{alloc_table_role}设计业务字段。
要求覆盖该资源从"被分配"到"使用完成"全过程中需要记录的过程与结果数据，例如：使用时长、使用进度、完成状态、开始时间、最后使用时间、授权开始时间、授权结束时间等（以上仅为示例，请以用户填写的业务字段说明和资源模块的实际业务场景为准）。

4、要求。
（1）请以 {"table":"{alloc_table_name}","columns":[{"name":"字段物理名","desc":"中文名","type":"字段类型"}]} 的形式返回。
（2）desc 为字段中文名，字数不超过 8 个字。
（3）只返回一个合法的 JSON 对象，不要包含 markdown 代码块标记，不要任何解释性文字。
（4）字段总数控制在 4 到 16 个之间。',
'0', '资源分配工作台-分配表业务字段设计', '0', '0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM ai_prompt WHERE id = 352030000000000001);

UPDATE ai_prompt
SET title = '资源分配表字段设计',
    category = 'general',
    output_type = '0',
    description = '根据资源分配工作台配置与业务字段说明，为分配表设计业务字段',
    status = '0',
    remark = '资源分配工作台-分配表业务字段设计',
    del_flag = '0',
    prompt_mode = '0'
WHERE id = 352030000000000001;
