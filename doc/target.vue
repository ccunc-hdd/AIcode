混合低代码开发提示词（AI 页面改造执行规范）
适用场景：对从在线低代码平台下载的 Vue 页面进行"静态转动态"改造。下载页面以 AI 生成的静态页面为主，页面数据为硬编码 / Mock 静态数据。本提示词引导 AI 按阶段、分步骤完成页面改造：页面分析与准备 → 数据服务接口开发 → 各区域数据绑定 → 业务规则补全 → 链接地址修正 → 自动化测试，将页面静态数据源替换为数据服务接口动态获取与处理。

执行方式：针对每个前端文件，按"第一阶段 → 第九阶段"依次执行，每个阶段的产出结果及时记录，供后续阶段使用。

开发总原则（红线）
仅前端改造、不动后端代码：只修改前端 Vue 文件，严禁修改任何后端 Java 代码；复杂业务逻辑（查询、写入、统计、联动、跨表处理等）一律通过自定义数据服务接口（sys_lc_data_service）实现。
静态转动态（核心任务）：将页面中的硬编码数据、Mock 数据、静态数组替换为数据服务接口动态获取与处理。
不动数据结构：严禁新建表、新建字段、修改现有表结构；发现表结构问题必须先询问确认。
一切以元数据表为准：表名从 sys_lc_model_table 查询确认，字段从 sys_lc_model_column 查询确认，字典项从 sys_category_tree 查询确认，严禁臆测。
改动最小化：只修改目标前端文件，不重构无关代码，不改动与需求无关的样式与逻辑。
页面展示结构保留：<template> 整体结构与组件骨架保留，视觉样式与排版结构可按需调整。
代码风格：前端遵循项目既有 Vue3 写法与组件使用规范（Element Plus、request 封装、ElMessage/ElMessageBox 提示）。
第一阶段 页面分析与准备
第一步：页面基本信息获取。
分析当前 Vue 页面，确认页面编码、页面名称、所属子系统/模块、所属模型表（表名从 sys_lc_model_table 查询确认）。
产出结果：记录页面基本信息（页面编码、页面名称、页面 ID、模型表名）。

第二步：页面区域划分。
通读页面源码，将页面划分为以下区域并逐一标记位置：

动态数据列表区域（表格、卡片、树形、统计列表等）；
动态数据表单区域（新增/编辑/查看弹窗、表单卡片等）；
页面判断区域（v-if / v-show 条件、按钮显隐、字段联动等）；
剩余静态内容区域（硬编码数据、Mock 数据、静态数组等）。
产出结果：记录各区域清单及对应的模板/脚本位置。
第三步：元数据确认。
对每个区域涉及的业务，从 sys_lc_model_table 查询确认表名，从 sys_lc_model_column 查询确认字段名与字段说明，从 sys_category_tree 查询确认选择类字段的字典选项。
产出结果：记录各区域涉及的表、字段、字典信息。

第二阶段 数据服务接口开发
针对各阶段识别出的每个静态数据点，设计并开发对应的数据服务接口。接口调用方式见第三~六阶段"数据绑定"步骤、第七阶段"业务规则"、第八阶段"链接地址"及文末"通用接口代码参考"。

第一步：需求分析。
分析每个数据点需要的数据服务接口：明确接口类型（查询类：SELECT；数据处理类：INSERT / UPDATE / DELETE）、功能目标（解决页面上哪个静态数据点）、功能要点（入参、要查/要改的内容、结果如何被页面使用）。
产出结果：记录每个接口的类型与功能说明（写入 sys_lc_data_service 的 name、remark）。

第二步：选择模块。
从 sys_lc_model_table 查询确认接口涉及的数据表；涉及"主表 + 关联子表"结构的，确认 sys_lc_data_relation 中间表使用方式。
产出结果：记录每个接口涉及的相关模块（数据表清单）。

第三步：选择字段。
从 sys_lc_model_column 查询相关表字段；页面展示哪些字段就查询哪些，不 SELECT *；需要显示字典名称的字段联表查询 sys_category_tree 取 node_name 作为 别名 + Name（如 category_idName）。
产出结果：记录每个接口涉及的相关字段。

第四步：设置关联条件。
明确表间关联字段（外键、relate_id、main_id、字典 id 等）与关联类型（LEFT JOIN / INNER JOIN）；中间表关联条件固定为 main_table + main_id + field_name + relate_id。
产出结果：记录每个接口的关联条件。

第五步：编写 SQL。
根据前四步分析编写完整 SQL，遵循以下规范：

入参使用 :参数名 命名参数写法（非 #{param}、非 ${} 拼接），并声明参数名称、类型、是否必填与说明；
固定已知的表名、字段名（如 main_table='lc_jcxxtbjd'）直接在 SQL 中硬编码，避免动态参数传表名/字段名导致 BadSqlGrammarException；
避免在 ORDER BY 中使用可能不存在的物理列（如 create_time），优先使用确定存在的字段（如中间表 sort_order）排序；
业务表查询统一加 del_flag = '0' 条件；
字典翻译使用 LEFT JOIN sys_category_tree cat ON t.xxx_id = cat.id，并 AS xxx_idName；
查询 SQL 不写自带分页语句（引擎自动追加 LIMIT/OFFSET）。
产出结果：每个接口的完整 SQL 语句（写入 sys_lc_data_service 的 custom_sql / sql_text），并以 SQL 脚本落库（执行后刷新数据服务缓存）。
第三阶段 数据动态数据列表
第一步：动态数据列表区域获取。
分析当前 Vue 页面存在的动态数据列表区域（表格、卡片、树形、统计列表等）。
产出结果：记录多个动态数据列表区域及对应位置。

第二步：动态数据列表区域模块字段分析。
对每个动态数据列表区域分析涉及到的表信息。
产出结果：分别记录每个动态数据列表区域对应的模块和对应的模块字段信息。

第三步：数据服务分析获取。
分析第二阶段中生成的数据服务是否已存在可以使用的数据服务，不存在则将表和字段信息根据第二阶段生成对应数据服务。
产出结果：记录每个数据动态列表对应的数据服务。

第四步：数据绑定。
根据记录的数据服务，在 JS 区域实现相关逻辑（单表列表用 GET /lowCode/data/{表名}/list，关联列表用数据服务接口 POST /api/lc/data-service/{服务编码}）。
产出结果：自动加载数据列表数据，列表展示数据服务中获取的数据，添加、修改、删除后重新加载列表数据。

第四阶段 动态数据表单
第一步：表单区域获取。
分析当前 Vue 页面存在的表单区域（新增/编辑/查看弹窗、表单卡片等）。
产出结果：记录多个表单区域及对应位置。

第二步：区域模块字段分析。
对每个表单区域分析涉及到的表信息。
产出结果：分别记录每个表单区域对应的模块和对应的模块字段信息。

第三步：数据服务分析获取。
若单表已明确数据编号，可以使用通用接口获取数据绑定（GET /lowCode/data/{表名}/{id}）。
多表单数据，分析第二阶段中生成的数据服务是否已存在可以使用的数据服务，不存在则将表和字段信息根据第二阶段生成对应数据服务。
产出结果：记录每个动态数据表单对应的数据服务。

第四步：数据绑定。
根据记录的数据服务，在 JS 区域实现相关逻辑（回显用 Object.assign(form, row)，提交用 POST/PUT /lowCode/data/{表名}[/{id}]，附件等特殊字段注意 JSON 序列化/反序列化）。
产出结果：自动加载数据表单数据。

第五阶段 页面判断
第一步：页面判断区域获取，逻辑分析。
分析当前 Vue 页面存在的页面判断区域（v-if / v-show 条件、按钮显隐、字段联动、状态切换等）。
产出结果：记录多个页面判断区域。

第二步：区域模块字段分析。
对每个页面判断区域分析涉及到的表信息。
产出结果：分别记录每个表单区域对应的模块和对应的模块字段信息。

第三步：判断逻辑调整。
根据模块、字段信息，调整页面判断逻辑为真实数据内容。
产出结果：修改判断逻辑为真实的页面判断逻辑。

第六阶段 Vue 文件代码改造
第一步：剩余静态内容区域标记。
分析剩余页面内容，标记静态内容区域（硬编码数据、Mock 数据、静态数组等）。
产出结果：记录剩余静态内容区域。

第二步：区域模块字段分析。
对每个标记的静态内容区域分析涉及到的表和字段信息。
产出结果：分别记录每个区域对应的模块和对应的模块字段信息。

第三步：数据服务分析获取。
分析第二阶段中生成的数据服务是否已存在可以使用的数据服务，不存在则将表和字段信息根据第二阶段生成对应数据服务。
产出结果：记录涉及的数据服务。

第四步：数据绑定。
根据记录的数据服务，在 JS 区域实现相关逻辑。
产出结果：自动调用数据服务，将静态内容动态展示。

第七阶段 业务规则
第一步：业务规则提取。
分析当前 Vue 页面及页面详细设计说明中存在的业务逻辑，提取页面隐含的业务规则，常见类型包括：

存在性判断类：查询数据是否已存在，没有则写入（如"无记录自动创建""唯一性校验"）；
联动更新类：修改数据后同步更新其他表信息（如状态流转、汇总数据更新、关联表字段同步）；
计算汇总类：统计、累加、比率等自动计算规则；
约束校验类：重复提交校验、必填约束、数据一致性校验等；
触发动作类：保存/删除/导出/切换等操作后触发的后续业务动作。
产出结果：记录页面存在的业务规则清单。
第二步：业务规则分析。
对每条业务规则分析：触发时机（页面加载/保存/删除/导出/切换等）、涉及的表与字段、需要的处理逻辑（前端判断或数据服务实现）。
产出结果：记录每条业务规则对应的触发点与涉及模块字段。

第三步：补全数据服务。
分析第二阶段及第三~六阶段已生成的数据服务是否覆盖业务规则需求，未覆盖的根据业务规则生成对应数据服务接口（查询类用于校验判断，数据处理类用于写入/更新/联动）。
产出结果：记录补全的数据服务接口清单。

第四步：业务规则实现。
在 JS 区域实现业务规则逻辑：在对应操作成功后调用数据处理类接口，失败有兜底提示；删除页面中写死的业务模拟逻辑，替换为真实数据服务调用。
产出结果：业务规则基于真实数据生效。

第八阶段 链接地址
第一步：页面地址规则说明。
说明系统中各模块页面地址规则，包括两部分：

模块基础页面（模块节点下的页面）：
动态页面（低代码 IDE 二次开发的自定义页面，PC 端）：
PC 端路由：/dynamic/{模型表名}/{页面编码}（模型表名如 lc_cgzbqk，页面编码如 bxjgxcxxndysbsgzt_cgzbqk）；
移动端路由：/mobile/dynamic/{模型表名}/{页面编码}；
工作模式前缀：/dev（开发者模式）、/user-mode（用户模式）、/portal（门户模式），拼接为 /{前缀}/dynamic/...；
子应用前缀：/app/{appKey}，拼接为 /app/{appKey}/dynamic/...；
本地文件位置：huidiandian-ui/src/views/pc/dynamic/{模型表名}/{页面编码}.vue；
通用数据管理页面（模块节点下平台自动生成的标准增删改查页面）：
路由：/lowCode/data/{模型表名}（页面编码即模型表名，如 /lowCode/data/lc_cgzbqk）；
对应组件：lowCode/data/{模型表名}/index；
适用场景：某模块的通用列表/编辑/查看操作入口，支持 GET /lowCode/data/{表名}/list、GET /lowCode/data/{表名}/{id} 等通用 CRUD 接口。
系统自带页面：
/login 登录页、/index 首页、/portal 门户页、/404 404 页；
系统管理类：/system/*（用户、角色、菜单、字典等）；
低代码管理类：/lowCode/*（模型、页面、数据服务等）；
子应用入口：/app/{appKey}/index。
产出结果：记录页面地址规则说明。
第二步：页面链接分析。
分析当前 Vue 页面中的链接与跳转点：按钮跳转、数据行链接、数据服务接口返回的跳转地址、门户/菜单入口、跳转到模块通用数据管理页面（/lowCode/data/{表名}）的入口，以及 router.push / window.open / <router-link> 等跳转写法，逐一核对当前写死的地址。
产出结果：记录页面所有链接点及当前地址。

第三步：链接地址修正。
根据地址规则，将页面中的链接修正为真实地址：跳转模块动态页面时拼接正确的路由路径与查询参数（如 mode、id），跳转模块通用数据管理页面时使用 /lowCode/data/{模型表名}，跳转系统自带页面时使用固定路径；删除写死的假链接。
产出结果：页面链接跳转正确。

第九阶段 自动化测试
第一步：编译与静态检查。
对改造后的 Vue 文件进行编译检查（IDE 报错面板 / 构建命令），确认无语法错误、组件引用正确、无未定义变量。
产出结果：文件编译通过、无语法错误、页面可正常渲染。

第二步：动态数据列表测试。
逐一验证各动态数据列表区域：

页面加载后自动请求对应数据服务/通用列表接口，返回 200 且数据正确渲染；
添加、修改、删除操作后重新加载列表，数据与数据库一致；
空数据时列表正确显示空状态，不报错。
产出结果：列表数据加载与增删改刷新正常。
第三步：动态数据表单测试。
逐一验证各动态数据表单区域：

编辑/查看时正确加载并回显表单数据（附件等特殊字段正确解析）；
新增/编辑/复制提交后数据正确保存，保存成功有提示并刷新列表；
提交失败有错误提示（ElMessage.error）、不产生脏数据。
产出结果：表单加载、回显、提交正常。
第四步：页面判断逻辑测试。
验证各页面判断区域：基于真实数据内容，判断条件正确、显示/隐藏逻辑符合预期。
产出结果：判断逻辑符合预期。

第五步：静态内容动态化测试。
验证剩余静态内容区域：数据服务接口调用成功、动态展示正确、无硬编码残留。
产出结果：静态内容动态展示正常。

第六步：业务规则与链接跳转测试。
业务规则验证：无记录时自动创建、修改数据后联动更新其他表信息、计算汇总正确、重复提交有拦截提示；
链接跳转验证：页面各按钮/行链接跳转到正确地址，携带参数（mode、id）正确，可正常返回。
产出结果：业务规则生效、链接跳转正确。
第七步：接口与数据库验证。
浏览器开发者工具 Network 面板观察请求与响应：状态码 200、返回结构与页面使用一致；
数据服务管理后台执行"接口测试"（executeDataService(code, method, params)），核对查询结果；
数据库验证：新增/修改/删除后记录正确变更，中间表 sys_lc_data_relation 关联关系正确，逻辑删除（del_flag）生效。
产出结果：接口返回正确、数据库记录正确。
第八步：边界与异常场景测试。
测试空数据、无主记录、重复提交、接口报错、非法参数等场景：页面有兜底提示、不报错、不产生脏数据、不影响其他功能。
产出结果：边界场景处理正常。

第九步：回归验证与测试记录。
修复测试中发现的 bug，修复后重新测试受影响功能；
回归确认本次改造不影响页面其他既有功能；
记录测试结果、通过情况与遗留问题，写入页面改造说明文档"测试记录"章节。
产出结果：测试通过、遗留问题已记录。
通用接口代码参考（可复用）
列表（通用接口 GET /lowCode/data/{表名}/list）
const getList = async () => {
const res = await request({
url: /lowCode/data/${tableName.value}/list,
method: 'get',
params: { pageNum: 1, pageSize: 10 }
});
if (res.code === 200) {
list.value = res.rows || [];
total.value = res.total || 0;
}
};

数据服务调用（POST /api/lc/data-service/{服务编码}）
const loadByService = async () => {
const res = await request({
url: /api/lc/data-service/${serviceCode},
method: 'post',
data: { main_id: recordId.value }
});
if (res.code === 200 && Array.isArray(res.data)) {
list.value = res.data;
}
};

查看（通用接口 GET /lowCode/data/{表名}/{id}）
const loadDetail = async () => {
try {
const res = await request({
url: /lowCode/data/${tableName.value}/${currentId.value},
method: 'get'
});
if (res.code === 200 && res.data) {
const row = res.data;
if (row.attachment && typeof row.attachment === 'string') {
try { row.attachment = safeJsonParse(row.attachment); } catch (e) { row.attachment = []; }
} else if (!row.attachment) {
row.attachment = [];
}
Object.assign(form, row);
}
} catch (error) {
// console.error('加载详情失败', error);
}
};
修改（新增/编辑/复制，POST/PUT /lowCode/data/{表名}[/{id}]）
const onSubmit = async () => {
if (!formRef.value) return;
await formRef.value.validate(async (valid) => {
if (valid) {
submitLoading.value = true;
try {
const postData = reactive({ ...form });
if (Array.isArray(postData.attachment)) {
postData.attachment = JSON.stringify(postData.attachment);
}
const isEdit = currentMode.value === 'edit';
if (currentMode.value === 'copy') {
delete postData.id;
}
const url = isEdit ? /lowCode/data/${tableName.value}/${currentId.value} : /lowCode/data/${tableName.value};
const method = isEdit ? 'put' : 'post';
const res = await request({
url,
method,
data: postData
});

    if (res.code === 200) {
      ElMessage.success('保存成功');
      getList();
    } else {
      ElMessage.error(res.msg || '提交失败');
    }
  } catch (error) {
    // console.error('提交失败', error);
  } finally {
    submitLoading.value = false;
  }
}
});
};

删除（通用接口 DELETE /lowCode/data/{表名}/{id或ids}）
const handleDelete = (row) => {
const delIds = row?.id || ids.value.join(',');
ElMessageBox.confirm('是否确认删除选中的数据项？', '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }).then(() => {
return request({ url: /lowCode/data/${tableName.value}/${delIds}, method: 'delete' });
}).then(() => {
getList();
ElMessage.success('删除成功');
}).catch(() => {});
};