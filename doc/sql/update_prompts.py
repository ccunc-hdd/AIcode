import re
import pymysql

# 1. 定义替换逻辑，修正 SQL 文件内容并强化约束

def update_sql_file():
    print("开始读取并修改本地 SQL 文件...")
    
    # 读取 6 步 SQL 文件
    with open('doc/sql/update_prompts_6_steps.sql', 'r', encoding='utf-8', errors='replace') as f:
        content_6 = f.read()

    # ==================== 步骤 1.1 (ID: 320000000000000001) 优化 ====================
    # 修复错乱的附录 B 拼接，并加上多表列表强制自定义服务判定
    # 我们定位 1.1 的 content
    target_1_1_old = """- **多表联合/复杂跨表列表/查询/分页**：必须通过编写并调用自定义数据服务接口实现（如 `api_get_combined_xxx`），**绝对不要使用通用列表接口**。"""
    replacement_1_1_new = """- **多表联合/复杂跨表列表/查询/分页**：必须通过编写并调用自定义数据服务接口实现（如 `api_get_combined_xxx`），**绝对不要使用通用列表接口**。
- **【重要判定规则：多表列表强制自定义服务】** 如果表格列表中展示的数据列包含了关联表的数据（例如需要展示分类的名称 `c.name`，而不是只展示分类的 ID `t.category_id`，或者展示了其它模型表的字段），则**必须**判定为“是否需要自定义服务 = 是”，绝对不能为了省事而走单表通用接口！必须为此设计多表联合查询的自定义数据服务 SQL！"""

    content_6 = content_6.replace(target_1_1_old, replacement_1_1_new)

    # 修复 1.1 尾部乱入的 1.2 的 3.5 规则及混乱的附录
    target_1_1_appendix_old = """## 附录 B：数据库表结构
- 业务### 3.5 绝对零物理字段与物理表捏造防幻觉红线（最高优先级红线）
- **绝对物理表白名单原则**：你在 SQL 中作为物理表使用的每一个表名（如 `FROM lc_xxx`），**必须且只能**存在于附录 B 的业务表名清单中！静态 Vue 页面中可能包含硬编码的 Mock 表名（如 `lc_cg`, `lc_cglx`），如果它们不在附录 B 中，你**绝对禁止**在 SQL 中查询它们。你必须使用步骤 1.1 语义映射出来的真实物理表名（如 `lc_xmjs`, `lc_xmlx`, `lc_jdgz` 等）！
- **物理列白名单原则**：你在 SQL 中作为物理列使用的每一个字段（如 `t.column_name`），**必须且只能**存在于附录 B 的物理列明细表中。
- **严禁根据 Mock 属性猜测物理字段**：如果前端页面中展示了某项数据（如 `row.creator` 或 `row.phone`），但你在附录 B 对应的表字段明细中**找不到**对应的下划线物理列，你**绝对不能**在 SQL 中编写 `t.creator` 或 `t.phone` 等臆造字段！
- **对于物理缺失字段的替代方案**：如果前端有数据请求，但物理表结构中确实没有提供该列：
  - **在 SELECT 中**：你可以直接在 SQL 中选择 `NULL AS creator` 或 `'''' AS phone`，或者**直接在 SELECT 中删掉这列**，绝对允许前端展示为空，也坚决不允许在 SQL 中编造字段。
  - **在 WHERE/ON/GROUP BY/ORDER BY 中**：如果过滤条件对应的字段在物理表中不存在，**必须彻底删掉该过滤条件**，绝对禁止将其写入 SQL 语句中，否则会导致数据库直接报错崩溃！
  - **字段大小写规范**：表中的物理列名均为**下划线命名**（如 `create_time`）。任何在 SQL 物理字段位置出现驼峰拼写字段名（如 `WHERE t.createTime = ...`）的行为，或者将别名写到了 WHERE 中的行为，均属严重违规！页面 VUE 文件代码开始—————————
{target_template_html}
———————{target_template} 页面 VUE 文件代码结束—————————
```

**开始进行数据分析与字段映射：**
```"""

    replacement_1_1_appendix_new = """## 附录 B：数据库表结构
- 业务表名清单：`{target_node_modules_tableNames}`
- 业务表字段明细：`{target_node_modules_columns_columnNames}`
- 业务表关联关系：`{target_nodes_modules_columns_relate}`
- 角色详情：`{roles}`

## 附录 C：现有 Vue 源文件
———————{target_template} 页面 VUE 文件代码开始—————————
{target_template_html}
———————{target_template} 页面 VUE 文件代码结束—————————

**开始进行数据分析与字段映射：**"""

    content_6 = content_6.replace(target_1_1_appendix_old, replacement_1_1_appendix_new)


    # ==================== 步骤 2.1 (ID: 320000000000000003) 优化 ====================
    # 1. 优化 formPagePath 初始化
    target_2_1_path_old = """const formPagePath = ref('''');"""
    replacement_2_1_path_new = """// 绝对禁止直接初始化为空 ref('''') 或 ''/dynamic/lc_xxx/xxx_form_path''，必须在代码生成时根据专属路由或通用兜底规则直接拼出真实的路由路径字符串！
const formPagePath = ref(''/dynamic/lc_实际业务表名/实际表单页编码_或form'');"""

    content_6 = content_6.replace(target_2_1_path_old, replacement_2_1_path_new)

    # 2. 优化 getList 分流请求逻辑
    target_2_1_getlist_old = """- `getList()`：发起 `GET /lowCode/data/${tableName}/list` 请求。
  **【特别注意】** 接口返回的列表数据必须解析自 `res.rows`，总条数解析自 `res.total`（或 `res.data?.rows` / `res.data?.total` 兼容兜底），即：
  `dataList.value = res.rows || res.data?.rows || []; total.value = res.total || res.data?.total || 0;`
  绝对禁止使用 res.data.records 或者是 res.data.list 以免无法呈现数据！"""
    
    replacement_2_1_getlist_new = """- `getList()`：列表查询接口。请根据数据加载方案进行分流设计：
    - 如果属于单表无关联列表加载，使用内置通用列表接口，发起 `GET /lowCode/data/${tableName}/list` 请求，查询参数 `queryParams` 必须作为 `params` 传入。请求返回时解析格式为：`dataList.value = res.rows || res.data?.rows || []; total.value = res.total || res.data?.total || 0;`。
    - 如果属于多表联合/复杂跨表列表加载，统一且必须调用自定义数据服务接口。发起 `POST /api/lc/data-service/服务编码` 请求，查询参数作为请求体传入。接口返回时列表数组通常在 `res.data`（可能直接是数组），必须写：`dataList.value = Array.isArray(res.data) ? res.data : (res.rows || (res.data && (res.data.records || res.data.list)) || []); total.value = res.total || (Array.isArray(res.data) ? res.data.length : 0) || (res.data && res.data.total) || 0;`。"""

    content_6 = content_6.replace(target_2_1_getlist_old, replacement_2_1_getlist_new)


    # ==================== 步骤 2.2 (ID: 318622790901174272) 优化 ====================
    # 增加 categoryType 入参物理字段校验规范
    target_2_2_category_old = """  - 编写异步加载方法 `loadXxxOptions`，调用标准分类树接口 `/system/categoryTree/tree`（参数为 ``categoryType: `${tableName.value}_物理列名```）。"""

    replacement_2_2_category_new = """  - 编写异步加载方法 `loadXxxOptions`，调用标准分类树接口 `/system/categoryTree/tree`。参数 `categoryType` 必须是严格的 `表名_物理列名` 格式的纯字符串字面量，例如 `categoryType: ''lc_cgsqd_category_id''`，绝对禁止使用任何变量或模板字符串进行动态拼接。
    **【特别注意】** 其中的 `表名` 必须是本表真实的物理表名（如 `lc_cgsqd`），`物理列名` 必须使用该下拉框/树控件在附录 A（上游 Base Script）的 `form` 或 `queryParams` 响应式对象中实际绑定的下划线物理列名，**绝对不能**使用静态 HTML（附录 C）中绑定的 Mock 字段名（例如：若 HTML 中绑定的是 `form.category`，但在 Base Script 中已被映射并声明为 `form.category_id`，则必须使用物理列名 `category_id`，即 `categoryType: ''lc_cgsqd_category_id''`，绝对不能写成 `lc_cgsqd_category`）。
    **【红线警告：接口入参 categoryType 拼写规范】** 获取通用分类树时，传入的 categoryType 属性值格式必须为 ''[当前主业务表名]_[下划线物理列名]''。其中的 `下划线物理列名` 必须来源于上游已完成对齐的真实字段（即 Base Script 中定义的下划线字段名，例如 category_id, type_id 等），绝对禁止直接使用静态模板 HTML 中的 mock 字段名（例如直接使用 category, type 等不带 _id 的 mock 属性），更不得凭空胡乱捏造字段名！"""

    content_6 = content_6.replace(target_2_2_category_old, replacement_2_2_category_new)


    # ==================== 步骤 3 (ID: 154) 优化 ====================
    # 1. 列表数据 100% 动态化约束
    target_3_list_old = """- [ ] **表格数据源绑定**：所有表格组件（如 `<el-table>`）的 `:data` 属性必须统一替换并绑定为上游 Script Setup 中声明的动态数据列表变量（通常为 `dataList`，若是统计表格或特定表格，对应其声明的动态变量名），绝对禁止在表格 `:data` 中残留静态 mock 数组（如 `:data="[...]"`）或未在 Script 中定义的静态 Mock 变量名！
- [ ] **循环列表替换**：如果有使用 `v-for` 循环遍历 Mock 数据列表渲染多行数据的区域（如 `v-for="item in mockList"`），必须将其中的 Mock 数据源替换为 Script Setup 中对应的动态数据源变量（如 `dataList` 或图表数据源变量）。"""

    replacement_3_list_new = """- [ ] **表格数据源绑定**：所有表格组件（如 `<el-table>`）的 `:data` 属性必须统一替换并绑定为上游 Script Setup 中声明的动态数据列表变量（通常为 `dataList`，若是统计表格或特定表格，对应其声明的动态变量名），绝对禁止在表格 `:data` 中残留静态 mock 数组（如 `:data="[...]"`）或未在 Script 中定义的静态 Mock 变量名！
- [ ] **循环列表替换**：如果有使用 `v-for` 循环遍历 Mock 数据列表渲染多行数据的区域（如 `v-for="item in mockList"`），必须将其中的 Mock 数据源替换为 Script Setup 中对应的动态数据源变量（如 `dataList` 或图表数据源变量）。
- [ ] **【红线警告：列表数据 100% 动态化】** 所有展示列表或表格数据的组件，其 `:data` 数据源必须统一绑定为上游 Script 中声明的动态变量（如 `dataList`）。对于列表中的行数据（`row.xxx`），其属性名必须 100% 使用真实的下划线物理列名（或自定义 SQL 中返回的小驼峰别名），绝对禁止使用任何静态 Mock 数据中的属性或写死静态数组！"""

    content_6 = content_6.replace(target_3_list_old, replacement_3_list_new)

    # 2. dialog 表单彻底清空和重构约束
    target_3_dialog_old = """### 4.1 弹窗与表单重构 [CRITICAL]
- **静态表单替换**：所有用于新增、修改、查看的弹窗（如 `<el-dialog>`），必须将对话框内的整个表单内容（如 `<el-form>` 容器及其内部的所有静态表单项 `<el-form-item>` 等，或 `<iframe>` 等静态容器）**彻底删除，绝对禁止在弹窗内保留任何静态表单元素或静态表单项**！
- **动态组件加载**：弹窗内只能放置包裹着 `<dynamic-renderer>` 的容器。弹窗的 Footer 中不要放置确定/取消等保存按钮（这些按钮由 dynamic-renderer 加载的内容页自行提供）。
- 弹窗重构模板："""

    replacement_3_dialog_new = """### 4.1 弹窗与表单重构 [CRITICAL]
- **静态表单替换**：所有用于新增、修改、查看的弹窗（如 `<el-dialog>`），必须将对话框内的整个表单内容（如 `<el-form>` 容器及其内部的所有静态表单项 `<el-form-item>` 等，或 `<iframe>` 等静态容器）**彻底删除，绝对禁止在弹窗内保留任何静态表单元素或静态表单项**！
- **动态组件加载**：弹窗内只能放置包裹着 `<dynamic-renderer>` 的容器。弹窗的 Footer 中不要放置确定/取消等保存按钮（这些按钮由 dynamic-renderer 加载的内容页自行提供）。
- **【红线警告：弹窗中禁止残留静态表单】** 只要是用于添加、修改、查看的弹窗，不论原静态页面里表单多么复杂、绑定什么变量，在重构后的 HTML 模板里**必须全部清空其内部的静态表单项**，必须且只能替换为使用 `:path="getRoutePath(formPagePath)"` 的 `<dynamic-renderer>` 动态渲染组件！
- 弹窗重构模板："""

    content_6 = content_6.replace(target_3_dialog_old, replacement_3_dialog_new)

    # 3. 补充静态 HTML 模板占位符与附录 [CRITICAL - 修复样式布局丢失]
    target_3_params_old = """## 2. 输入参数 (由平台注入)
| 占位符 | 含义 |
|--------|------|
| `{generated_script_setup}` | 步骤 2.2 生成的完整 Script Setup 代码（附录 A） |
| 上轮上下文 | 静态 Vue 源码与表结构 |

**读取优先级**：先阅读附录 A 确定所有 ref/函数名，再参考静态 HTML，保留原有 CSS 类名和页面布局结构，仅替换数据展示与交互。"""

    replacement_3_params_new = """## 2. 输入参数 (由平台注入)
| 占位符 | 含义 |
|--------|------|
| `{generated_script_setup}` | 步骤 2.2 生成的完整 Script Setup 代码（附录 A） |
| `{target_template_html}` | 原始静态 Vue 页面源码（附录 B） |

**读取优先级**：先阅读附录 A 确定所有 ref/函数名，再参考附录 B 里的静态 HTML，100% 保留原有 CSS 类名和页面布局结构，仅替换数据展示与交互。"""

    content_6 = content_6.replace(target_3_params_old, replacement_3_params_new)

    target_3_appendix_old = """## 附录 A：上游 Script Setup 代码 (强对齐依据)
```javascript
{generated_script_setup}
```

**开始重写 `<template>` 模板：**"""

    replacement_3_appendix_new = """## 附录 A：上游 Script Setup 代码 (强对齐依据)
```javascript
{generated_script_setup}
```

## 附录 B：原有静态 Vue 页面源码
———————{target_template} 页面 VUE 文件代码开始—————————
{target_template_html}
———————{target_template} 页面 VUE 文件代码结束—————————

**开始重写 `<template>` 模板：**"""

    content_6 = content_6.replace(target_3_appendix_old, replacement_3_appendix_new)

    # 写回 6 步 SQL 文件
    with open('doc/sql/update_prompts_6_steps.sql', 'w', encoding='utf-8', errors='replace') as f:
        f.write(content_6)
    print("本地 update_prompts_6_steps.sql 修改成功！")

    # ==================== 独有文件 update_prompt_320000000000000003.sql 优化 ====================
    # 读独有 prompt_3 文件
    with open('doc/sql/update_prompt_320000000000000003.sql', 'r', encoding='utf-8', errors='replace') as f:
        content_3 = f.read()

    # 应用同样的 2.1 优化
    content_3 = content_3.replace(target_2_1_path_old, replacement_2_1_path_new)
    content_3 = content_3.replace(target_2_1_getlist_old, replacement_2_1_getlist_new)

    with open('doc/sql/update_prompt_320000000000000003.sql', 'w', encoding='utf-8', errors='replace') as f:
        f.write(content_3)
    print("本地 update_prompt_320000000000000003.sql 修改成功！")


# 6 步一键转换：步骤序号 + 数据库 ID + 文档路径 + 基础名称
SIX_STEP_DEFINITIONS = [
    ('1.1', 320000000000000001, 'doc/prompt_step1_analysis.text', '页面静态转动态_分析'),
    ('1.2', 320000000000000002, 'doc/prompt_step1_sql.text', '页面静态转动态_编写SQL'),
    ('1.3', 114, 'doc/prompt_step1_json.text', '页面静态数据转动态_生成json'),
    ('2.1', 320000000000000003, 'doc/prompt_step2_script_base.text', '页面静态转动态_生成Vue基础脚本'),
    ('2.2', 318622790901174272, 'doc/prompt_step2_script.text', '页面静态数据转动态_script'),
    ('3', 154, 'doc/prompt_step3_vue.text', '页面静态数据转动态_生成vue'),
]


def step_prompt_title(step, base_title):
    """生成带步骤序号的提示词名称，如：步骤1.1_页面静态转动态_分析"""
    return f'步骤{step}_{base_title}'


# 一键转换 Agent 专用提示词定义：数据库 ID + 文档路径 + 数据库内标题名称
AGENT_PROMPT_DEFINITIONS = [
    (320000000000000010, 'doc/agent/prompt_agent_0d_api_dynamic.text', '一键转换Agent_步骤0d_API优先生成动态Vue'),
    (320000000000000011, 'doc/agent/prompt_agent_1_1_analysis.text', '一键转换Agent_步骤1.1_字段映射分析'),
    (320000000000000012, 'doc/agent/prompt_agent_1_1b_page_layout.text', '一键转换Agent_步骤1.1b_页面区域布局'),
    (320000000000000013, 'doc/agent/prompt_agent_1_2_sql.text', '一键转换Agent_步骤1.2_编写SQL'),
    (320000000000000014, 'doc/agent/prompt_agent_1_3_json.text', '一键转换Agent_步骤1.3_数据服务JSON'),
    (320000000000000015, 'doc/agent/prompt_agent_2_1_script_base.text', '一键转换Agent_步骤2.1_Vue基础脚本'),
    (320000000000000016, 'doc/agent/prompt_agent_2_2_script_advanced.text', '一键转换Agent_步骤2.2_高级脚本补全'),
    (320000000000000017, 'doc/agent/prompt_agent_3_vue_layout.text', '一键转换Agent_步骤3_布局Template'),
]

# prompt 文档 -> 数据库 ID 映射（仅包含一键转换 Agent 专用提示词）
PROMPT_FILE_MAP = AGENT_PROMPT_DEFINITIONS

DB_CONFIG = {
    'host': 'localhost',
    'port': 3306,
    'user': 'root',
    'password': 'root',
    'database': 'db_5ahq0a',
    'charset': 'utf8mb4',
}


def escape_sql_string(content):
    """将内容转义为 SQL 单引号字符串（用于生成 UPDATE SQL 文件）"""
    return content.replace('\\', '\\\\').replace("'", "''")


def export_six_step_update_sql(output_sql='doc/sql/update_prompts_6_steps_update.sql'):
    """从 6 步 prompt 文档生成 UPDATE SQL 文件（含 title + content）"""
    lines = [
        '-- 6 步一键转换提示词 UPDATE 语句',
        '-- 由 doc/prompt_step*.text 自动导出',
        '-- 执行前请确认数据库表：ai_prompt',
        '',
    ]
    for step, prompt_id, filepath, base_title in SIX_STEP_DEFINITIONS:
        title = step_prompt_title(step, base_title)
        with open(filepath, 'r', encoding='utf-8') as f:
            content = f.read()
        escaped_title = escape_sql_string(title)
        escaped_content = escape_sql_string(content)
        lines.append(f'-- 步骤{step} | ID: {prompt_id} | {title}')
        lines.append(
            f"UPDATE `ai_prompt` SET `title` = '{escaped_title}', `content` = '{escaped_content}' WHERE `id` = {prompt_id};"
        )
        lines.append('')
    with open(output_sql, 'w', encoding='utf-8') as f:
        f.write('\n'.join(lines))
    print(f'已生成 6 步 UPDATE SQL: {output_sql}')


def regenerate_update_sql_file(prompt_id, filepath, output_sql='doc/sql/update_prompt_320000000000000003.sql'):
    """从 text 文件重新生成单条 UPDATE SQL 文件（步骤 2.1 专用）"""
    if prompt_id != 320000000000000003:
        return
    with open(filepath, 'r', encoding='utf-8') as f:
        content = f.read()
    escaped = escape_sql_string(content)
    sql = f"UPDATE `ai_prompt` SET `content` = '{escaped}' WHERE `id` = {prompt_id};\n"
    with open(output_sql, 'w', encoding='utf-8') as f:
        f.write(sql)
    print(f"已重新生成 {output_sql}")


def regenerate_update_prompt_sql():
    """将 doc/agent/prompt_agent_3_vue_layout.text 重新生成到根目录的 update_prompt.sql 中"""
    filepath = 'doc/agent/prompt_agent_3_vue_layout.text'
    output_sql = 'update_prompt.sql'
    try:
        with open(filepath, 'r', encoding='utf-8') as f:
            content = f.read()
        escaped = escape_sql_string(content)
        sql = f"UPDATE `ai_prompt` SET `content` = '{escaped}' WHERE `id` = 320000000000000017;\n"
        with open(output_sql, 'w', encoding='utf-8') as f:
            f.write(sql)
        print(f"已自动生成/更新根目录: {output_sql}")
    except Exception as e:
        print(f"生成 {output_sql} 失败: {e}")


def sync_from_text_files():
    """从 doc/prompt_step*.text 同步 prompt 内容到 ai_prompt 表"""
    print("开始从 prompt 文档同步到数据库...")
    try:
        conn = pymysql.connect(**DB_CONFIG)
        cursor = conn.cursor()
        updated = 0
        unchanged = 0
        for prompt_id, filepath, title in PROMPT_FILE_MAP:
            with open(filepath, 'r', encoding='utf-8') as f:
                content = f.read()
            cursor.execute("SELECT title, content FROM `ai_prompt` WHERE `id` = %s", (prompt_id,))
            row = cursor.fetchone()
            if row is None:
                print(f"  [WARN] ID={prompt_id} ({title}) 未找到记录，跳过")
                continue
            if row[0] == title and row[1] == content:
                print(f"  [SKIP] ID={prompt_id} ({title}) <- {filepath}，名称与内容无变化")
                unchanged += 1
                continue
            cursor.execute(
                "UPDATE `ai_prompt` SET `title` = %s, `content` = %s WHERE `id` = %s",
                (title, content, prompt_id)
            )
            changes = []
            if row[0] != title:
                changes.append('名称')
            if row[1] != content:
                changes.append('内容')
            print(f"  [OK] ID={prompt_id} ({title}) <- {filepath}，已更新{'+'.join(changes)}")
            updated += 1
        conn.commit()
        cursor.close()
        conn.close()
        print(f"同步完成：更新 {updated} 条，无变化 {unchanged} 条，共 {len(PROMPT_FILE_MAP)} 条 prompt。")
        regenerate_update_prompt_sql()
    except FileNotFoundError as e:
        print(f"读取 prompt 文件失败: {e}")
    except Exception as e:
        print(f"同步数据库失败: {e}")


# 2. 执行数据库导入

def get_sql_statements(filename):
    with open(filename, 'r', encoding='utf-8', errors='replace') as f:
        content = f.read()
    
    # 简单解析 SQL 文件中的每个 statement
    # 由于 content 包含大量的换行和分号，通过 INSERT 关键字切分
    statements = []
    # 按 INSERT INTO 切分（使用多行模式 ^ 匹配行首，避免切开包含单词 INSERT 的提示词内容）
    parts = re.split(r'(?im)^INSERT\s+INTO\b', content)
    # 第一段可能是前缀注释，后面是插入语句
    # 如果有 UPDATE 语句，需要额外处理
    prefix_stmt = []
    
    # 检查是否有单独的 UPDATE 语句
    update_parts = re.split(r'(?i)\bUPDATE\b', content)
    if len(update_parts) > 1 and "INSERT" not in content:
        # 针对 update_prompt_320000000000000003.sql 的处理
        return [content.strip()]
        
    for part in parts[1:]:
        stmt = "INSERT INTO " + part.strip()
        # 移除可能的分号
        if stmt.endswith(';'):
            stmt = stmt[:-1]
        statements.append(stmt)
    return statements

def import_to_db():
    print("连接本地 MySQL 数据库中...")
    try:
        conn = pymysql.connect(
            host='localhost',
            port=3306,
            user='root',
            password='root',
            database='db_5ahq0a',
            charset='utf8mb4'
        )
        cursor = conn.cursor()
        
        # 1. 运行 6 步 SQL 语句
        print("开始导入 update_prompts_6_steps.sql...")
        statements_6 = get_sql_statements('doc/sql/update_prompts_6_steps.sql')
        for idx, stmt in enumerate(statements_6):
            try:
                cursor.execute(stmt)
                print(f"6步 SQL {idx+1}/{len(statements_6)} 执行成功。")
            except Exception as e:
                print(f"6步 SQL {idx+1} 执行失败: {e}")
                # print("失败 SQL 预览: ", stmt[:300])
                
        # 2. 运行 prompt_3 语句
        print("开始导入 update_prompt_320000000000000003.sql...")
        statements_3 = get_sql_statements('doc/sql/update_prompt_320000000000000003.sql')
        for idx, stmt in enumerate(statements_3):
            try:
                cursor.execute(stmt)
                print(f"Prompt_3 SQL {idx+1}/{len(statements_3)} 执行成功。")
            except Exception as e:
                print(f"Prompt_3 SQL {idx+1} 执行失败: {e}")
        
        conn.commit()
        cursor.close()
        conn.close()
        print("所有 SQL 执行并提交完成！数据库已更新。")
    except Exception as e:
        print("连接或操作数据库失败:", e)

if __name__ == '__main__':
    import sys
    if len(sys.argv) > 1 and sys.argv[1] == '--legacy':
        # 旧模式：修改 SQL 文件后通过 INSERT 导入
        update_sql_file()
        import_to_db()
    elif len(sys.argv) > 1 and sys.argv[1] == '--export-update':
        # 导出 6 步 UPDATE SQL 文件（不连数据库）
        export_six_step_update_sql()
    else:
        # 默认：从 doc/prompt_step*.text 直接同步到数据库
        sync_from_text_files()
