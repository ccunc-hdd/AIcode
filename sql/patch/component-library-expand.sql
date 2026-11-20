-- 慧点点智能开发平台组件库扩充
-- 目标库：生产主应用 base-ry；按 component_code 幂等新增，不更新或删除现有组件。
-- 生成组件数：73
SET NAMES utf8mb4;
USE `base-ry`;
START TRANSACTION;

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '用户管理', 'SysUserManage', 'advanced', 'User', '面向平台账户全生命周期管理，提供用户查询、新增、编辑、删除、导入导出、密码重置及角色分配能力。支持按组织和角色检索用户，适用于统一账户维护、权限分配和日常运维。', '### 编码（用户管理）
- 编码：`SysUserManage`
- 分类：高级/业务组件
- 描述：面向平台账户全生命周期管理，提供用户查询、新增、编辑、删除、导入导出、密码重置及角色分配能力。支持按组织和角色检索用户，适用于统一账户维护、权限分配和日常运维。

### 模块定位
面向平台账户全生命周期管理，提供用户查询、新增、编辑、删除、导入导出、密码重置及角色分配能力。支持按组织和角色检索用户，适用于统一账户维护、权限分配和日常运维。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 账户维护 | 分页查询、新增、修改、删除用户并维护基础资料 |
| 角色分配 | 查询已分配和未分配角色，完成用户授权或取消授权 |
| 批量处理 | 支持用户导入、导出和密码重置 |

### 使用方式
1. 通过平台菜单或路由 `/system/user` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`system:user:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/system/user/index.vue；huidiandian-system/src/main/java/com/huidiandian/system/service/ISysUserService.java`
', '0', 20, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'SysUserManage');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '角色权限管理', 'SysRoleManage', 'advanced', 'UserFilled', '用于建立角色、菜单权限和数据权限之间的关联，支持角色维护、用户分配及权限范围配置。适用于按岗位职责实施最小权限控制和批量授权管理。', '### 编码（角色权限管理）
- 编码：`SysRoleManage`
- 分类：高级/业务组件
- 描述：用于建立角色、菜单权限和数据权限之间的关联，支持角色维护、用户分配及权限范围配置。适用于按岗位职责实施最小权限控制和批量授权管理。

### 模块定位
用于建立角色、菜单权限和数据权限之间的关联，支持角色维护、用户分配及权限范围配置。适用于按岗位职责实施最小权限控制和批量授权管理。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 角色维护 | 角色查询、新增、修改、删除和导出 |
| 权限配置 | 关联菜单树并配置角色的数据权限范围 |
| 用户授权 | 查询角色已分配用户，执行批量授权或取消授权 |

### 使用方式
1. 通过平台菜单或路由 `/system/role` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`system:role:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/system/role/index.vue；huidiandian-system/src/main/java/com/huidiandian/system/service/ISysRoleService.java`
', '0', 21, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'SysRoleManage');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '菜单管理', 'SysMenuManage', 'advanced', 'Menu', '以树形结构维护目录、菜单和按钮权限，覆盖路由地址、组件路径、权限标识、图标、显示状态及排序配置。适用于平台导航、动态路由和细粒度访问控制。', '### 编码（菜单管理）
- 编码：`SysMenuManage`
- 分类：高级/业务组件
- 描述：以树形结构维护目录、菜单和按钮权限，覆盖路由地址、组件路径、权限标识、图标、显示状态及排序配置。适用于平台导航、动态路由和细粒度访问控制。

### 模块定位
以树形结构维护目录、菜单和按钮权限，覆盖路由地址、组件路径、权限标识、图标、显示状态及排序配置。适用于平台导航、动态路由和细粒度访问控制。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 菜单树维护 | 按层级查询、新增、修改和删除目录或菜单 |
| 路由配置 | 维护路由地址、组件路径、外链及显示范围 |
| 按钮权限 | 配置权限字符，为接口鉴权和按钮显隐提供依据 |

### 使用方式
1. 通过平台菜单或路由 `/system/menu` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`system:menu:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/system/menu/index.vue；huidiandian-system/src/main/java/com/huidiandian/system/service/ISysMenuService.java`
', '0', 22, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'SysMenuManage');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '组织机构管理', 'SysDeptManage', 'advanced', 'OfficeBuilding', '以树形模型维护企业或组织部门，支持部门层级、负责人、状态、排序及下属数据管理。适用于组织资料维护、用户归属和数据权限体系建设。', '### 编码（组织机构管理）
- 编码：`SysDeptManage`
- 分类：高级/业务组件
- 描述：以树形模型维护企业或组织部门，支持部门层级、负责人、状态、排序及下属数据管理。适用于组织资料维护、用户归属和数据权限体系建设。

### 模块定位
以树形模型维护企业或组织部门，支持部门层级、负责人、状态、排序及下属数据管理。适用于组织资料维护、用户归属和数据权限体系建设。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 部门树 | 展示部门层级并支持按名称和状态筛选 |
| 组织维护 | 新增、编辑、删除部门并维护负责人和显示顺序 |
| 数据关联 | 为用户归属、角色数据范围和组织选择器提供基础数据 |

### 使用方式
1. 通过平台菜单或路由 `/system/dept` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`system:dept:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/system/dept/index.vue；huidiandian-system/src/main/java/com/huidiandian/system/service/ISysDeptService.java`
', '0', 23, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'SysDeptManage');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '岗位管理', 'SysPostManage', 'advanced', 'Collection', '维护岗位编码、岗位名称、显示顺序和状态，支持岗位查询、新增、编辑、删除与导出。适用于人员岗位归属、组织档案管理和按岗位扩展业务规则。', '### 编码（岗位管理）
- 编码：`SysPostManage`
- 分类：高级/业务组件
- 描述：维护岗位编码、岗位名称、显示顺序和状态，支持岗位查询、新增、编辑、删除与导出。适用于人员岗位归属、组织档案管理和按岗位扩展业务规则。

### 模块定位
维护岗位编码、岗位名称、显示顺序和状态，支持岗位查询、新增、编辑、删除与导出。适用于人员岗位归属、组织档案管理和按岗位扩展业务规则。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 岗位检索 | 按岗位编码、名称和状态分页查询 |
| 岗位维护 | 维护岗位基础资料、状态和排序 |
| 数据导出 | 将岗位清单导出用于归档或外部处理 |

### 使用方式
1. 通过平台菜单或路由 `/system/post` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`system:post:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/system/post/index.vue；sql/init.sql`
', '0', 24, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'SysPostManage');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '数据字典管理', 'SysDictManage', 'advanced', 'Collection', '统一管理字典类型与字典数据，提供键值、标签、样式、排序和状态维护，并支持刷新缓存。适用于下拉选项、状态标签和跨页面标准化枚举。', '### 编码（数据字典管理）
- 编码：`SysDictManage`
- 分类：高级/业务组件
- 描述：统一管理字典类型与字典数据，提供键值、标签、样式、排序和状态维护，并支持刷新缓存。适用于下拉选项、状态标签和跨页面标准化枚举。

### 模块定位
统一管理字典类型与字典数据，提供键值、标签、样式、排序和状态维护，并支持刷新缓存。适用于下拉选项、状态标签和跨页面标准化枚举。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 字典类型 | 维护字典名称、类型编码及备注 |
| 字典数据 | 维护键值、标签、回显样式、排序和状态 |
| 缓存同步 | 刷新字典缓存，支撑 DictTag 和表单选项统一读取 |

### 使用方式
1. 通过平台菜单或路由 `/system/dict` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`system:dict:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/system/dict/index.vue；huidiandian-system/src/main/java/com/huidiandian/system/service/ISysDictTypeService.java`
', '0', 25, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'SysDictManage');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '系统参数配置', 'SysConfigManage', 'advanced', 'Setting', '集中维护系统级参数名称、参数键、参数值和内置标识，支持查询、新增、修改、删除、导出与缓存刷新。适用于开关配置、业务默认值和运行参数管理。', '### 编码（系统参数配置）
- 编码：`SysConfigManage`
- 分类：高级/业务组件
- 描述：集中维护系统级参数名称、参数键、参数值和内置标识，支持查询、新增、修改、删除、导出与缓存刷新。适用于开关配置、业务默认值和运行参数管理。

### 模块定位
集中维护系统级参数名称、参数键、参数值和内置标识，支持查询、新增、修改、删除、导出与缓存刷新。适用于开关配置、业务默认值和运行参数管理。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 参数维护 | 按名称、键名和类型检索并维护参数 |
| 内置保护 | 区分系统内置参数，约束关键配置修改和删除 |
| 缓存管理 | 刷新参数缓存，使运行期读取保持一致 |

### 使用方式
1. 通过平台菜单或路由 `/system/config` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`system:config:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/system/config/index.vue；huidiandian-system/src/main/java/com/huidiandian/system/service/ISysConfigService.java`
', '0', 26, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'SysConfigManage');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '通知公告', 'SysNoticeManage', 'advanced', 'Bell', '用于发布和维护平台通知公告，支持公告标题、类型、内容、状态以及消息阅读管理。适用于系统通知、业务公告和用户消息触达。', '### 编码（通知公告）
- 编码：`SysNoticeManage`
- 分类：高级/业务组件
- 描述：用于发布和维护平台通知公告，支持公告标题、类型、内容、状态以及消息阅读管理。适用于系统通知、业务公告和用户消息触达。

### 模块定位
用于发布和维护平台通知公告，支持公告标题、类型、内容、状态以及消息阅读管理。适用于系统通知、业务公告和用户消息触达。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 公告维护 | 分页查询、新增、修改和删除通知公告 |
| 内容管理 | 维护公告类型、正文和发布状态 |
| 消息触达 | 结合消息中心提供阅读状态和用户侧消息展示 |

### 使用方式
1. 通过平台菜单或路由 `/system/notice` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`system:notice:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/system/notice/index.vue；huidiandian-ui/src/views/pc/system/notice/noticeList.vue`
', '0', 27, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'SysNoticeManage');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '日志监控', 'SysLogMonitor', 'advanced', 'Document', '汇集操作日志与登录日志，支持条件检索、详情查看、删除、导出和账户解锁。适用于安全审计、异常追踪、登录行为分析和运维取证。', '### 编码（日志监控）
- 编码：`SysLogMonitor`
- 分类：高级/业务组件
- 描述：汇集操作日志与登录日志，支持条件检索、详情查看、删除、导出和账户解锁。适用于安全审计、异常追踪、登录行为分析和运维取证。

### 模块定位
汇集操作日志与登录日志，支持条件检索、详情查看、删除、导出和账户解锁。适用于安全审计、异常追踪、登录行为分析和运维取证。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 操作日志 | 按操作人员、模块、状态和日期查询操作记录 |
| 登录日志 | 记录登录地址、浏览器、操作系统和登录结果 |
| 审计处理 | 支持日志清理、导出以及登录失败账户解锁 |

### 使用方式
1. 通过平台菜单或路由 `/monitor/operlog；/monitor/logininfor` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`monitor:operlog:*；monitor:logininfor:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/monitor/operlog/index.vue；huidiandian-ui/src/views/pc/monitor/logininfor/index.vue`
', '0', 28, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'SysLogMonitor');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '在线用户管理', 'SysOnlineUser', 'advanced', 'Monitor', '展示当前在线会话及登录用户信息，支持按登录地址或用户名称检索，并提供单条和批量强制退出。适用于会话巡检、异常登录处置和账号安全管理。', '### 编码（在线用户管理）
- 编码：`SysOnlineUser`
- 分类：高级/业务组件
- 描述：展示当前在线会话及登录用户信息，支持按登录地址或用户名称检索，并提供单条和批量强制退出。适用于会话巡检、异常登录处置和账号安全管理。

### 模块定位
展示当前在线会话及登录用户信息，支持按登录地址或用户名称检索，并提供单条和批量强制退出。适用于会话巡检、异常登录处置和账号安全管理。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 在线检索 | 查看会话编号、用户、部门、地址和登录时间 |
| 单条强退 | 按会话编号使指定登录会话失效 |
| 批量强退 | 对选中的多个会话执行统一退出 |

### 使用方式
1. 通过平台菜单或路由 `/monitor/online` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`monitor:online:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/monitor/online/index.vue；sql/init.sql`
', '0', 29, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'SysOnlineUser');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '定时任务调度', 'SysJobSchedule', 'advanced', 'Timer', '提供定时任务配置、Cron 表达式维护、启停、执行策略和调度日志能力。适用于周期同步、数据清理、定时统计和后台自动化作业。', '### 编码（定时任务调度）
- 编码：`SysJobSchedule`
- 分类：高级/业务组件
- 描述：提供定时任务配置、Cron 表达式维护、启停、执行策略和调度日志能力。适用于周期同步、数据清理、定时统计和后台自动化作业。

### 模块定位
提供定时任务配置、Cron 表达式维护、启停、执行策略和调度日志能力。适用于周期同步、数据清理、定时统计和后台自动化作业。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 任务维护 | 新增、修改、删除任务并配置调用目标和 Cron 表达式 |
| 调度控制 | 修改任务状态，控制任务暂停与恢复 |
| 运行审计 | 导出任务信息并结合调度日志检查执行情况 |

### 使用方式
1. 通过平台菜单或路由 `/monitor/job` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`monitor:job:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/monitor/job/index.vue；huidiandian-ui/src/components/Crontab/index.vue`
', '0', 30, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'SysJobSchedule');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '服务运行监控', 'SysServerMonitor', 'advanced', 'Cpu', '集中展示服务器 CPU、内存、JVM、磁盘和操作系统运行信息，用于掌握应用主机状态。适用于容量检查、性能排查和上线后的运行巡检。', '### 编码（服务运行监控）
- 编码：`SysServerMonitor`
- 分类：高级/业务组件
- 描述：集中展示服务器 CPU、内存、JVM、磁盘和操作系统运行信息，用于掌握应用主机状态。适用于容量检查、性能排查和上线后的运行巡检。

### 模块定位
集中展示服务器 CPU、内存、JVM、磁盘和操作系统运行信息，用于掌握应用主机状态。适用于容量检查、性能排查和上线后的运行巡检。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 主机信息 | 查看操作系统、主机地址和运行环境 |
| 资源指标 | 查看 CPU、内存和磁盘使用情况 |
| JVM 指标 | 检查 Java 版本、内存占用、启动时间与运行时长 |

### 使用方式
1. 通过平台菜单或路由 `/monitor/server` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`monitor:server:list`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/monitor/server/index.vue`
', '0', 31, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'SysServerMonitor');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '缓存监控', 'SysCacheMonitor', 'advanced', 'Coin', '提供 Redis 服务信息、内存与关键指标查看，以及缓存键列表和缓存内容管理入口。适用于缓存巡检、键值排查和运行状态分析。', '### 编码（缓存监控）
- 编码：`SysCacheMonitor`
- 分类：高级/业务组件
- 描述：提供 Redis 服务信息、内存与关键指标查看，以及缓存键列表和缓存内容管理入口。适用于缓存巡检、键值排查和运行状态分析。

### 模块定位
提供 Redis 服务信息、内存与关键指标查看，以及缓存键列表和缓存内容管理入口。适用于缓存巡检、键值排查和运行状态分析。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 缓存概况 | 查看 Redis 版本、运行模式、内存和客户端等指标 |
| 键值查询 | 按缓存名称检索并查看指定键值内容 |
| 缓存维护 | 按权限清理指定缓存或对应缓存分组 |

### 使用方式
1. 通过平台菜单或路由 `/monitor/cache` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`monitor:cache:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/monitor/cache/index.vue；huidiandian-ui/src/views/pc/monitor/cache/list.vue`
', '0', 32, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'SysCacheMonitor');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '数据源监控', 'SysDruidMonitor', 'advanced', 'DataAnalysis', '集成 Druid 数据源监控入口，用于查看连接池和 SQL 运行统计，辅助分析数据库访问情况。适用于慢 SQL 定位、连接池巡检和数据源性能排查。', '### 编码（数据源监控）
- 编码：`SysDruidMonitor`
- 分类：高级/业务组件
- 描述：集成 Druid 数据源监控入口，用于查看连接池和 SQL 运行统计，辅助分析数据库访问情况。适用于慢 SQL 定位、连接池巡检和数据源性能排查。

### 模块定位
集成 Druid 数据源监控入口，用于查看连接池和 SQL 运行统计，辅助分析数据库访问情况。适用于慢 SQL 定位、连接池巡检和数据源性能排查。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 监控入口 | 从系统监控进入 Druid 控制台 |
| 数据源观察 | 查看连接池配置与运行指标 |
| SQL 分析 | 结合 SQL 统计定位耗时和异常访问 |

### 使用方式
1. 通过平台菜单或路由 `/monitor/druid` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`monitor:druid:list`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/monitor/druid/index.vue`
', '0', 33, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'SysDruidMonitor');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '数据类别管理', 'SysCategoryTree', 'advanced', 'FolderOpened', '以通用树结构维护业务数据类别，支持节点查询、新增、修改和删除。适用于资料分类、知识目录、业务分组及层级化基础数据维护。', '### 编码（数据类别管理）
- 编码：`SysCategoryTree`
- 分类：高级/业务组件
- 描述：以通用树结构维护业务数据类别，支持节点查询、新增、修改和删除。适用于资料分类、知识目录、业务分组及层级化基础数据维护。

### 模块定位
以通用树结构维护业务数据类别，支持节点查询、新增、修改和删除。适用于资料分类、知识目录、业务分组及层级化基础数据维护。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 节点检索 | 查询类别节点和层级关系 |
| 节点维护 | 新增子节点、修改节点资料并维护排序状态 |
| 分类复用 | 为其他业务模块提供统一树形分类基础 |

### 使用方式
1. 通过平台菜单或路由 `/system/categoryTree` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`system:categoryTree:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/system/categoryTree/index.vue；sql/init.sql`
', '0', 34, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'SysCategoryTree');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '文件资源管理', 'SysFileLibrary', 'advanced', 'Files', '对平台上传文件和资源库记录进行统一管理，提供文件检索、预览、上传及资源维护能力。适用于附件归集、素材复用和业务文件全生命周期管理。', '### 编码（文件资源管理）
- 编码：`SysFileLibrary`
- 分类：高级/业务组件
- 描述：对平台上传文件和资源库记录进行统一管理，提供文件检索、预览、上传及资源维护能力。适用于附件归集、素材复用和业务文件全生命周期管理。

### 模块定位
对平台上传文件和资源库记录进行统一管理，提供文件检索、预览、上传及资源维护能力。适用于附件归集、素材复用和业务文件全生命周期管理。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 资源列表 | 按文件属性检索资源记录 |
| 文件预览 | 通过预览接口查看图片、视频或文档资源 |
| 资源维护 | 结合上传服务保存文件元数据并管理资源 |

### 使用方式
1. 通过平台菜单或路由 `/system/library` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`system:file:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/system/library/index.vue；huidiandian-expand/huidiandian-file/src/main/java/com/huidiandian/file/controller/SysFileLibraryController.java`
', '0', 35, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'SysFileLibrary');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '子应用管理', 'SysAppManage', 'advanced', 'Grid', '管理平台子应用档案及应用运行所需配置，支撑多应用隔离和应用入口管理。适用于低代码应用创建、独立业务空间维护和跨应用资源管理。', '### 编码（子应用管理）
- 编码：`SysAppManage`
- 分类：高级/业务组件
- 描述：管理平台子应用档案及应用运行所需配置，支撑多应用隔离和应用入口管理。适用于低代码应用创建、独立业务空间维护和跨应用资源管理。

### 模块定位
管理平台子应用档案及应用运行所需配置，支撑多应用隔离和应用入口管理。适用于低代码应用创建、独立业务空间维护和跨应用资源管理。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 应用维护 | 查询和维护子应用基础信息 |
| 应用识别 | 通过应用编码与 X-App-Id 等上下文区分数据空间 |
| 资源协同 | 为页面、模型、组件和站点等模块提供应用归属 |

### 使用方式
1. 通过平台菜单或路由 `/system/app` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`system:app:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/system/app/index.vue；huidiandian-expand/huidiandian-lowCode/src/main/java/com/huidiandian/lowcode/controller/SysLcSubsystemController.java`
', '0', 36, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'SysAppManage');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '游客门户与注册配置', 'SysVisitorConfig', 'advanced', 'Guide', '维护游客端站点名称、Logo、头部与底部模板，以及自定义注册页配置。适用于公开门户个性化展示和按 pageCode 提供注册入口。', '### 编码（游客门户与注册配置）
- 编码：`SysVisitorConfig`
- 分类：高级/业务组件
- 描述：维护游客端站点名称、Logo、头部与底部模板，以及自定义注册页配置。适用于公开门户个性化展示和按 pageCode 提供注册入口。

### 模块定位
维护游客端站点名称、Logo、头部与底部模板，以及自定义注册页配置。适用于公开门户个性化展示和按 pageCode 提供注册入口。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 门户基础配置 | 维护站点名称、标识及头尾展示内容 |
| 注册配置 | 维护自定义注册页面和相关注册策略 |
| 页面路由 | 通过 /register/{pageCode} 访问指定注册页 |

### 使用方式
1. 通过平台菜单或路由 `/system/visitorConfig` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`system:visitorConfig:*；system:visitorRegister:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/system/visitorConfig/index.vue；huidiandian-expand/huidiandian-lowCode/src/main/java/com/huidiandian/lowcode/controller/SysVisitorRegisterConfigController.java`
', '0', 37, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'SysVisitorConfig');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '消息中心', 'SysMessageCenter', 'advanced', 'Message', '面向用户提供系统、工作和个人消息的统一查看入口，支持消息主题、摘要、优先级、已读状态、星标和文件夹管理。适用于通知聚合、工作消息追踪和个人信息归档。', '### 编码（消息中心）
- 编码：`SysMessageCenter`
- 分类：高级/业务组件
- 描述：面向用户提供系统、工作和个人消息的统一查看入口，支持消息主题、摘要、优先级、已读状态、星标和文件夹管理。适用于通知聚合、工作消息追踪和个人信息归档。

### 模块定位
面向用户提供系统、工作和个人消息的统一查看入口，支持消息主题、摘要、优先级、已读状态、星标和文件夹管理。适用于通知聚合、工作消息追踪和个人信息归档。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 消息查看 | 按消息类型、主题和状态查看消息内容 |
| 状态管理 | 维护已读、阅读时间、星标及回复标记 |
| 消息归档 | 区分收件箱、已发送、草稿和垃圾箱等文件夹 |

### 使用方式
1. 通过平台菜单或路由 `/system/notice/noticeList` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`system:notice:list`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/system/notice/noticeList.vue；sql/init.sql 中 sys_message 表定义`
', '0', 38, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'SysMessageCenter');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '确定性模板出码实验', 'AiTemplateCodegenExperiment', 'advanced', 'MagicStick', '提供确定性 Vue 模板出码对照实验能力，支持实验开关与阈值查询、mapping 资格校验、骨架预览和五项阈值门禁评估。该能力默认关闭，仅用于对照实验，不调用大模型、不触发生产提交。', '### 编码（确定性模板出码实验）
- 编码：`AiTemplateCodegenExperiment`
- 分类：高级/业务组件
- 描述：提供确定性 Vue 模板出码对照实验能力，支持实验开关与阈值查询、mapping 资格校验、骨架预览和五项阈值门禁评估。该能力默认关闭，仅用于对照实验，不调用大模型、不触发生产提交。

### 模块定位
提供确定性 Vue 模板出码对照实验能力，支持实验开关与阈值查询、mapping 资格校验、骨架预览和五项阈值门禁评估。该能力默认关闭，仅用于对照实验，不调用大模型、不触发生产提交。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 实验状态 | 查询实验开关、阈值指标及当前限制说明 |
| 资格校验 | 检查 mapping 与 overlay 是否具备模板出码资格 |
| 骨架预览 | 生成确定性 Vue 骨架及模型填充锚点，不调用 LLM、不提交 |
| 门禁评估 | 对纯模型与模板辅助两组聚合指标执行五项阈值检查 |

### 使用方式
1. 通过平台菜单或路由 `/ai/templateCodegenExperiment/status` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`ai:templateCodegenExperiment:list`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-expand/huidiandian-ai/src/main/java/com/huidiandian/ai/controller/TemplateCodegenExperimentController.java`
', '0', 39, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'AiTemplateCodegenExperiment');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '低代码数据模型', 'LcModelManager', 'advanced', 'DataBoard', '以可视化方式维护低代码数据表、字段、模型角色和数据范围，支撑表单与列表运行。适用于快速建立业务数据结构、字段控件配置和模型权限控制。', '### 编码（低代码数据模型）
- 编码：`LcModelManager`
- 分类：高级/业务组件
- 描述：以可视化方式维护低代码数据表、字段、模型角色和数据范围，支撑表单与列表运行。适用于快速建立业务数据结构、字段控件配置和模型权限控制。

### 模块定位
以可视化方式维护低代码数据表、字段、模型角色和数据范围，支撑表单与列表运行。适用于快速建立业务数据结构、字段控件配置和模型权限控制。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 模型维护 | 查询、新增、修改和删除低代码模型 |
| 字段配置 | 维护字段类型、控件、字典、校验及列表展示属性 |
| 模型权限 | 配置模型角色与数据范围，服务运行期数据访问 |

### 使用方式
1. 通过平台菜单或路由 `/lowCode/model` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`lowcode:model:*；lowcode:column:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/lowCode/model/index.vue；huidiandian-expand/huidiandian-lowCode/src/main/java/com/huidiandian/lowcode/controller/SysLcModelController.java`
', '0', 50, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'LcModelManager');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '低代码页面设计', 'LcPageDesigner', 'advanced', 'SetUp', '提供低代码页面新增、编辑、设计和运行配置能力，将数据模型、组件、布局与事件编排为业务页面。适用于表单、列表和综合业务界面的快速交付。', '### 编码（低代码页面设计）
- 编码：`LcPageDesigner`
- 分类：高级/业务组件
- 描述：提供低代码页面新增、编辑、设计和运行配置能力，将数据模型、组件、布局与事件编排为业务页面。适用于表单、列表和综合业务界面的快速交付。

### 模块定位
提供低代码页面新增、编辑、设计和运行配置能力，将数据模型、组件、布局与事件编排为业务页面。适用于表单、列表和综合业务界面的快速交付。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 页面管理 | 维护页面基础资料、路由与状态 |
| 可视化设计 | 编排组件、字段、布局及页面交互 |
| 运行衔接 | 将设计成果发布到动态页面并提供运行访问 |

### 使用方式
1. 通过平台菜单或路由 `/lowCode/list` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`lowcode:design:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/lowCode/list/index.vue；huidiandian-ui/src/components/lowCode/DynamicRenderer.vue`
', '0', 51, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'LcPageDesigner');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '低代码数据服务', 'LcDataService', 'advanced', 'Connection', '将 SQL 和接口参数封装为可复用的数据服务，提供测试、发布、版本查看、差异比较和回滚能力。适用于页面数据源、开放接口和跨模块数据复用。', '### 编码（低代码数据服务）
- 编码：`LcDataService`
- 分类：高级/业务组件
- 描述：将 SQL 和接口参数封装为可复用的数据服务，提供测试、发布、版本查看、差异比较和回滚能力。适用于页面数据源、开放接口和跨模块数据复用。

### 模块定位
将 SQL 和接口参数封装为可复用的数据服务，提供测试、发布、版本查看、差异比较和回滚能力。适用于页面数据源、开放接口和跨模块数据复用。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 服务维护 | 配置服务编码、SQL、参数和访问属性 |
| 在线测试 | 通过测试对话框输入参数并检查执行结果 |
| 版本治理 | 查看历史版本、SQL 差异并执行版本回滚 |
| 运行日志 | 查询服务调用日志并定位执行问题 |

### 使用方式
1. 通过平台菜单或路由 `/lowCode/dataService` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`lowcode:dataService:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/lowCode/dataService/index.vue；huidiandian-expand/huidiandian-lowCode/src/main/java/com/huidiandian/lowcode/controller/SysLcDataServiceController.java`
', '0', 52, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'LcDataService');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '低代码站点管理', 'LcSiteManager', 'advanced', 'Monitor', '维护多站点资料并提供站点一键生成能力，将站点配置与低代码页面资源关联。适用于多门户建设、站点快速初始化和站点内容统一管理。', '### 编码（低代码站点管理）
- 编码：`LcSiteManager`
- 分类：高级/业务组件
- 描述：维护多站点资料并提供站点一键生成能力，将站点配置与低代码页面资源关联。适用于多门户建设、站点快速初始化和站点内容统一管理。

### 模块定位
维护多站点资料并提供站点一键生成能力，将站点配置与低代码页面资源关联。适用于多门户建设、站点快速初始化和站点内容统一管理。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 站点维护 | 查询、新增、修改和删除站点配置 |
| 一键生成 | 按站点配置生成所需页面或资源 |
| 多站管理 | 以站点为边界组织门户展示和访问内容 |

### 使用方式
1. 通过平台菜单或路由 `/system/site` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`lowcode:site:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/system/site/index.vue；huidiandian-expand/huidiandian-lowCode/src/main/java/com/huidiandian/lowcode/controller/SysLcSiteController.java`
', '0', 53, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'LcSiteManager');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '自定义页面管理', 'LcDynamicPage', 'advanced', 'CopyDocument', '管理独立自定义页面及其发布版本，支持新增、查询、发布和回滚。适用于特殊交互页面、个性化门户及不完全由标准设计器覆盖的扩展场景。', '### 编码（自定义页面管理）
- 编码：`LcDynamicPage`
- 分类：高级/业务组件
- 描述：管理独立自定义页面及其发布版本，支持新增、查询、发布和回滚。适用于特殊交互页面、个性化门户及不完全由标准设计器覆盖的扩展场景。

### 模块定位
管理独立自定义页面及其发布版本，支持新增、查询、发布和回滚。适用于特殊交互页面、个性化门户及不完全由标准设计器覆盖的扩展场景。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 页面维护 | 查询和新增自定义页面内容 |
| 版本发布 | 将编辑成果发布为可访问版本 |
| 版本回滚 | 在异常或需求变更时恢复历史版本 |

### 使用方式
1. 通过平台菜单或路由 `/lowCode/dynamicPage` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`lowcode:dynamicPage:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/lowCode/dynamicPage/index.vue；huidiandian-expand/huidiandian-lowCode/src/main/java/com/huidiandian/lowcode/controller/SysLcDynamicPageController.java`
', '0', 54, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'LcDynamicPage');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '子系统模块管理', 'LcSubsystem', 'advanced', 'Grid', '维护 AI 辅助建设过程中的子系统模块和需求结构，支撑从需求到页面的分模块组织。适用于大型应用拆分、建设范围梳理和模块级生成管理。', '### 编码（子系统模块管理）
- 编码：`LcSubsystem`
- 分类：高级/业务组件
- 描述：维护 AI 辅助建设过程中的子系统模块和需求结构，支撑从需求到页面的分模块组织。适用于大型应用拆分、建设范围梳理和模块级生成管理。

### 模块定位
维护 AI 辅助建设过程中的子系统模块和需求结构，支撑从需求到页面的分模块组织。适用于大型应用拆分、建设范围梳理和模块级生成管理。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 模块维护 | 查看和修改子系统模块资料 |
| 需求关联 | 将模块与需求分析结果建立对应关系 |
| 建设组织 | 为后续模型、页面和代码生成提供模块边界 |

### 使用方式
1. 通过平台菜单或路由 `/lowCode/subsystem` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`lowcode:subsystem:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/lowCode/subsystem/index.vue；huidiandian-expand/huidiandian-ai/src/main/java/com/huidiandian/ai/controller/SubsystemController.java`
', '0', 55, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'LcSubsystem');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '应用套件与市场', 'LcSuiteManager', 'advanced', 'Goods', '提供应用套件维护、发布、安装、升级、卸载和功能重构能力。适用于将成熟应用打包复用，并在不同应用环境之间分发和持续升级。', '### 编码（应用套件与市场）
- 编码：`LcSuiteManager`
- 分类：高级/业务组件
- 描述：提供应用套件维护、发布、安装、升级、卸载和功能重构能力。适用于将成熟应用打包复用，并在不同应用环境之间分发和持续升级。

### 模块定位
提供应用套件维护、发布、安装、升级、卸载和功能重构能力。适用于将成熟应用打包复用，并在不同应用环境之间分发和持续升级。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 套件管理 | 新增、修改和删除套件定义 |
| 市场发布 | 发布套件并在套件市场展示 |
| 安装升级 | 安装、升级或卸载套件并处理功能重构 |

### 使用方式
1. 通过平台菜单或路由 `/lowCode/suite/manage/index；/lowCode/suite/market/index` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`lowcode:suite:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-expand/huidiandian-lowCode/src/main/java/com/huidiandian/lowcode/controller/SysSuiteController.java；sql/init.sql`
', '0', 56, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'LcSuiteManager');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '通用工作门户', 'LcWorkPortal', 'advanced', 'Guide', '通过配置生成通用工作门户，支持门户资料维护和角色工作门户关联。适用于按岗位聚合常用入口、待办信息和业务导航。', '### 编码（通用工作门户）
- 编码：`LcWorkPortal`
- 分类：高级/业务组件
- 描述：通过配置生成通用工作门户，支持门户资料维护和角色工作门户关联。适用于按岗位聚合常用入口、待办信息和业务导航。

### 模块定位
通过配置生成通用工作门户，支持门户资料维护和角色工作门户关联。适用于按岗位聚合常用入口、待办信息和业务导航。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 门户配置 | 查询、新增、修改和删除门户配置 |
| 页面生成 | 根据配置生成工作门户页面 |
| 角色关联 | 结合角色工作门户配置提供差异化入口 |

### 使用方式
1. 通过平台菜单或路由 `/lowCode/workPortal` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`lowcode:workPortal:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/lowCode/workPortal/index.vue；huidiandian-expand/huidiandian-lowCode/src/main/java/com/huidiandian/lowcode/controller/SysLcWorkPortalConfigController.java`
', '0', 57, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'LcWorkPortal');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '通用工作台', 'LcWorkbench', 'advanced', 'DataBoard', '以配置化方式生成业务工作台，将常用功能、数据内容和业务区域组合为统一工作界面。适用于管理驾驶舱、岗位工作台和业务首页。', '### 编码（通用工作台）
- 编码：`LcWorkbench`
- 分类：高级/业务组件
- 描述：以配置化方式生成业务工作台，将常用功能、数据内容和业务区域组合为统一工作界面。适用于管理驾驶舱、岗位工作台和业务首页。

### 模块定位
以配置化方式生成业务工作台，将常用功能、数据内容和业务区域组合为统一工作界面。适用于管理驾驶舱、岗位工作台和业务首页。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 配置维护 | 管理工作台基础信息和展示配置 |
| 页面生成 | 按配置生成可运行的工作台页面 |
| 区域编排 | 组合数据、图表、列表及快捷入口形成工作视图 |

### 使用方式
1. 通过平台菜单或路由 `/lowCode/workbench` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`lowcode:workbench:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/lowCode/workbench/index.vue；huidiandian-expand/huidiandian-lowCode/src/main/java/com/huidiandian/lowcode/controller/SysLcWorkbenchConfigController.java`
', '0', 58, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'LcWorkbench');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '资源分配工作台', 'LcResourceAlloc', 'advanced', 'Operation', '维护资源分配工作台配置，支持资源模板选择、资源配置和页面生成。适用于人员、资料或业务资源集中分配及分配结果可视化。', '### 编码（资源分配工作台）
- 编码：`LcResourceAlloc`
- 分类：高级/业务组件
- 描述：维护资源分配工作台配置，支持资源模板选择、资源配置和页面生成。适用于人员、资料或业务资源集中分配及分配结果可视化。

### 模块定位
维护资源分配工作台配置，支持资源模板选择、资源配置和页面生成。适用于人员、资料或业务资源集中分配及分配结果可视化。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 配置管理 | 查询、新增、修改和删除资源分配配置 |
| 模板应用 | 选择资源模板并回显对应配置内容 |
| 页面生成 | 将资源配置生成可操作的工作台页面 |

### 使用方式
1. 通过平台菜单或路由 `/lowCode/resourceAlloc` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`lowcode:resourceAlloc:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/lowCode/resourceAlloc/index.vue；huidiandian-expand/huidiandian-lowCode/src/main/java/com/huidiandian/lowcode/controller/SysLcResourceAllocConfigController.java`
', '0', 59, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'LcResourceAlloc');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '数据同步管理', 'LcDataSync', 'advanced', 'Refresh', '配置并执行数据同步任务，提供同步配置维护、手动执行和同步日志管理。适用于跨表或跨系统数据迁移、周期同步和结果追踪。', '### 编码（数据同步管理）
- 编码：`LcDataSync`
- 分类：高级/业务组件
- 描述：配置并执行数据同步任务，提供同步配置维护、手动执行和同步日志管理。适用于跨表或跨系统数据迁移、周期同步和结果追踪。

### 模块定位
配置并执行数据同步任务，提供同步配置维护、手动执行和同步日志管理。适用于跨表或跨系统数据迁移、周期同步和结果追踪。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 同步配置 | 维护来源、目标及同步规则 |
| 任务执行 | 按权限手动触发同步并观察执行结果 |
| 日志追踪 | 查询同步日志并清理无效历史记录 |

### 使用方式
1. 通过平台菜单或路由 `/lowCode/sync` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`lowCode:sync:*；lowCode:sync:log:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/lowCode/sync/index.vue；huidiandian-expand/huidiandian-sync/src/main/java/com/huidiandian/sync/controller/SysLcSyncConfigController.java`
', '0', 60, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'LcDataSync');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT 'AI 智能对话', 'AiChatAssistant', 'advanced', 'ChatDotRound', '基于已配置的大模型提供对话式辅助能力，并结合提示词、上下文和业务工具完成问答或任务处理。适用于知识咨询、操作辅助和自然语言业务交互。', '### 编码（AI 智能对话）
- 编码：`AiChatAssistant`
- 分类：高级/业务组件
- 描述：基于已配置的大模型提供对话式辅助能力，并结合提示词、上下文和业务工具完成问答或任务处理。适用于知识咨询、操作辅助和自然语言业务交互。

### 模块定位
基于已配置的大模型提供对话式辅助能力，并结合提示词、上下文和业务工具完成问答或任务处理。适用于知识咨询、操作辅助和自然语言业务交互。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 模型接入 | 使用模型配置中的服务地址、模型和密钥调用大模型 |
| 上下文对话 | 围绕用户输入组织提示词和会话上下文 |
| 业务协同 | 与开发助手、智能助手或代理任务能力结合 |

### 使用方式
1. 通过平台菜单或路由 `/ai/assist；/thirdParty/assist` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`ai:assist:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-expand/huidiandian-ai/src/main/java/com/huidiandian/ai/controller/AiChatController.java；huidiandian-expand/huidiandian-thirdparty/src/main/java/com/huidiandian/thirdparty/controller/AiAssistController.java`
', '0', 70, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'AiChatAssistant');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT 'AI 页面生成', 'AiPageGenerator', 'advanced', 'MagicStick', '通过大模型辅助完成低代码页面构建、组件同步和页面优化，将自然语言需求转化为可继续设计的页面成果。适用于原型搭建、标准 CRUD 页面生成和页面智能改造。', '### 编码（AI 页面生成）
- 编码：`AiPageGenerator`
- 分类：高级/业务组件
- 描述：通过大模型辅助完成低代码页面构建、组件同步和页面优化，将自然语言需求转化为可继续设计的页面成果。适用于原型搭建、标准 CRUD 页面生成和页面智能改造。

### 模块定位
通过大模型辅助完成低代码页面构建、组件同步和页面优化，将自然语言需求转化为可继续设计的页面成果。适用于原型搭建、标准 CRUD 页面生成和页面智能改造。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 需求理解 | 结合页面目标和业务描述形成生成任务 |
| 页面构建 | 协调模型、组件和页面结构生成低代码配置 |
| 质量优化 | 执行页面优化、组件同步和阶段质量检查 |
| 过程留痕 | 结合 AI SQL 生成日志与步骤质量记录追踪生成过程 |

### 使用方式
1. 通过平台菜单或路由 `/lowCode/list` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`lowcode:design:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-expand/huidiandian-lowCode/src/main/java/com/huidiandian/lowcode/service；huidiandian-expand/huidiandian-lowCode/src/main/java/com/huidiandian/lowcode/controller/AiLowcodeStepQualityLogController.java`
', '0', 71, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'AiPageGenerator');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '大模型配置', 'AiModelConfig', 'advanced', 'Setting', '集中维护大模型连接、模型名称和调用参数，为 AI 对话、需求分析和页面生成提供统一配置。适用于多模型接入、环境切换和密钥集中管理。', '### 编码（大模型配置）
- 编码：`AiModelConfig`
- 分类：高级/业务组件
- 描述：集中维护大模型连接、模型名称和调用参数，为 AI 对话、需求分析和页面生成提供统一配置。适用于多模型接入、环境切换和密钥集中管理。

### 模块定位
集中维护大模型连接、模型名称和调用参数，为 AI 对话、需求分析和页面生成提供统一配置。适用于多模型接入、环境切换和密钥集中管理。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 配置维护 | 查询、新增、修改和删除模型配置 |
| 连接参数 | 维护模型服务所需的基础配置 |
| 配置导出 | 按权限导出模型配置资料，敏感信息应受控处理 |

### 使用方式
1. 通过平台菜单或路由 `/ai/modelConfig` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`ai:modelConfig:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/ai/modelConfig/index.vue；huidiandian-expand/huidiandian-ai/src/main/java/com/huidiandian/ai/controller/AiModelConfigController.java`
', '0', 72, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'AiModelConfig');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '提示词管理', 'AiPromptManager', 'advanced', 'Document', '统一维护 AI 场景使用的提示词内容和用途，支持提示词查询、新增、修改、删除及综合管理。适用于提示词复用、生成规则沉淀和输出质量稳定化。', '### 编码（提示词管理）
- 编码：`AiPromptManager`
- 分类：高级/业务组件
- 描述：统一维护 AI 场景使用的提示词内容和用途，支持提示词查询、新增、修改、删除及综合管理。适用于提示词复用、生成规则沉淀和输出质量稳定化。

### 模块定位
统一维护 AI 场景使用的提示词内容和用途，支持提示词查询、新增、修改、删除及综合管理。适用于提示词复用、生成规则沉淀和输出质量稳定化。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 提示词维护 | 按场景管理提示词名称与正文 |
| 综合检索 | 在综合管理视图查询和组织提示词 |
| 场景复用 | 为需求分析、SQL、页面或代码生成提供规则输入 |

### 使用方式
1. 通过平台菜单或路由 `/ai/prompt/index；/ai/prompt/manage` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`ai:prompt:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/ai/prompt/index.vue；huidiandian-expand/huidiandian-ai/src/main/java/com/huidiandian/ai/controller/PromptController.java`
', '0', 73, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'AiPromptManager');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT 'AI 需求分析', 'AiRequirementAnalysis', 'advanced', 'Document', '对业务需求进行结构化分析，并维护需求分析结果与子系统模块之间的关系。适用于项目初期需求梳理、功能边界确认和低代码建设输入准备。', '### 编码（AI 需求分析）
- 编码：`AiRequirementAnalysis`
- 分类：高级/业务组件
- 描述：对业务需求进行结构化分析，并维护需求分析结果与子系统模块之间的关系。适用于项目初期需求梳理、功能边界确认和低代码建设输入准备。

### 模块定位
对业务需求进行结构化分析，并维护需求分析结果与子系统模块之间的关系。适用于项目初期需求梳理、功能边界确认和低代码建设输入准备。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 需求分析 | 利用 AI 能力整理业务诉求和功能结构 |
| 结果维护 | 查询和修改需求分析成果 |
| 模块拆解 | 为子系统模块和后续页面建设提供结构化输入 |

### 使用方式
1. 通过平台菜单或路由 `/ai/requirementAnalysis` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`ai:requirementAnalysis:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/ai/requirementAnalysis/index.vue；huidiandian-expand/huidiandian-ai/src/main/java/com/huidiandian/ai/controller/RequirementAnalysisController.java`
', '0', 74, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'AiRequirementAnalysis');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT 'AI 测试助手', 'AiTestAssistant', 'advanced', 'Checked', '面向低代码应用建设提供分步测试辅助，覆盖关联模块检查、字段分组设置、工作流配置和测试数据添加，并记录各步骤进度。适用于页面交付前的数据准备、关联配置检查和业务验证。', '### 编码（AI 测试助手）
- 编码：`AiTestAssistant`
- 分类：高级/业务组件
- 描述：面向低代码应用建设提供分步测试辅助，覆盖关联模块检查、字段分组设置、工作流配置和测试数据添加，并记录各步骤进度。适用于页面交付前的数据准备、关联配置检查和业务验证。

### 模块定位
面向低代码应用建设提供分步测试辅助，覆盖关联模块检查、字段分组设置、工作流配置和测试数据添加，并记录各步骤进度。适用于页面交付前的数据准备、关联配置检查和业务验证。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 关联检查 | 检查子系统模块关联情况，并配置选项卡、左树和左图字段 |
| 字段分组 | 维护字段分组，支持 AI 分组及批量操作 |
| 工作流配置 | 为模块选择流程，支持 AI 判定和批量配置 |
| 测试数据 | 生成、维护、关联或清理测试数据，并持久化步骤完成进度 |

### 使用方式
1. 通过平台菜单或路由 `/ai/testAssistant` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`ai:testAssistant:list`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/ai/testAssistant/index.vue；huidiandian-expand/huidiandian-sysIntro/src/main/java/com/huidiandian/sysintro/controller/SysAssistController.java`
', '0', 75, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'AiTestAssistant');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT 'AI 代理任务', 'AiAgentTask', 'advanced', 'Connection', '提供代理任务执行、内部协作和运行监控接口，支撑复杂 AI 任务的异步编排与过程追踪。适用于多步骤生成、后台智能任务和代理执行状态管理。', '### 编码（AI 代理任务）
- 编码：`AiAgentTask`
- 分类：高级/业务组件
- 描述：提供代理任务执行、内部协作和运行监控接口，支撑复杂 AI 任务的异步编排与过程追踪。适用于多步骤生成、后台智能任务和代理执行状态管理。

### 模块定位
提供代理任务执行、内部协作和运行监控接口，支撑复杂 AI 任务的异步编排与过程追踪。适用于多步骤生成、后台智能任务和代理执行状态管理。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 任务管理 | 创建或查询代理任务及其执行信息 |
| 内部协作 | 通过内部接口衔接代理执行过程 |
| 运行监控 | 查看代理任务状态并辅助异常定位 |

### 使用方式
1. 通过平台菜单或路由 `/ai/agent` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`ai:agent:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/ai/agent/index.vue；huidiandian-expand/huidiandian-ai/src/main/java/com/huidiandian/ai/controller/AgentTaskController.java`
', '0', 76, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'AiAgentTask');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT 'AI 辅助规则', 'AiAuxiliaryRule', 'advanced', 'Operation', '维护 AI 生成和辅助处理所需的规则配置，用于约束输出过程和统一生成行为。适用于页面生成规范、业务约束沉淀和可复用规则管理。', '### 编码（AI 辅助规则）
- 编码：`AiAuxiliaryRule`
- 分类：高级/业务组件
- 描述：维护 AI 生成和辅助处理所需的规则配置，用于约束输出过程和统一生成行为。适用于页面生成规范、业务约束沉淀和可复用规则管理。

### 模块定位
维护 AI 生成和辅助处理所需的规则配置，用于约束输出过程和统一生成行为。适用于页面生成规范、业务约束沉淀和可复用规则管理。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 规则维护 | 查询和维护辅助规则内容 |
| 生成约束 | 为 AI 处理过程提供额外规则输入 |
| 规则复用 | 在多个生成场景中复用已验证的规则 |

### 使用方式
1. 通过平台菜单或路由 `/ai/auxiliaryRule` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`ai:auxiliaryRule:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/ai/auxiliaryRule/index.vue；huidiandian-expand/huidiandian-ai/src/main/java/com/huidiandian/ai/controller/AuxiliaryRuleController.java`
', '0', 77, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'AiAuxiliaryRule');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '工作流流程引擎', 'FlowProcessEngine', 'advanced', 'Share', '提供流程定义、流程设计、发布、导入和跳转规则配置能力，驱动业务审批流转。适用于请假、采购、用章和各类可配置审批过程。', '### 编码（工作流流程引擎）
- 编码：`FlowProcessEngine`
- 分类：高级/业务组件
- 描述：提供流程定义、流程设计、发布、导入和跳转规则配置能力，驱动业务审批流转。适用于请假、采购、用章和各类可配置审批过程。

### 模块定位
提供流程定义、流程设计、发布、导入和跳转规则配置能力，驱动业务审批流转。适用于请假、采购、用章和各类可配置审批过程。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 流程定义 | 查询、新增、修改和删除流程定义 |
| 流程设计 | 编排节点、连线和处理规则 |
| 发布管理 | 发布或取消发布流程，并支持定义导入 |
| 跳转规则 | 配置流程节点的条件跳转逻辑 |

### 使用方式
1. 通过平台菜单或路由 `/flow/definition` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`flow:definition:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/flow/definition/index.vue；huidiandian-expand/huidiandian-flow/src/main/java/com/huidiandian/flow/controller/DefController.java`
', '0', 78, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'FlowProcessEngine');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '流程审批中心', 'FlowApprovalCenter', 'advanced', 'Checked', '聚合待办、已办和抄送任务，支持审批办理与历史记录查询。适用于统一处理审批事项、追踪个人办理记录和查看流程抄送信息。', '### 编码（流程审批中心）
- 编码：`FlowApprovalCenter`
- 分类：高级/业务组件
- 描述：聚合待办、已办和抄送任务，支持审批办理与历史记录查询。适用于统一处理审批事项、追踪个人办理记录和查看流程抄送信息。

### 模块定位
聚合待办、已办和抄送任务，支持审批办理与历史记录查询。适用于统一处理审批事项、追踪个人办理记录和查看流程抄送信息。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 待办任务 | 分页查看当前用户需要办理的任务 |
| 审批办理 | 进入办理页面提交审批处理 |
| 已办追踪 | 查看已办任务及历史处理记录 |

### 使用方式
1. 通过平台菜单或路由 `/flow/task/todo/index；/flow/task/done/index` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`flow:execute:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-expand/huidiandian-flow/src/main/java/com/huidiandian/flow/controller/ExecuteController.java；sql/init.sql`
', '0', 79, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'FlowApprovalCenter');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '流程表单设计', 'FlowFormDesigner', 'advanced', 'EditPen', '维护工作流使用的表单定义，并与流程节点和审批办理过程衔接。适用于审批字段配置、业务表单复用和流程数据展示。', '### 编码（流程表单设计）
- 编码：`FlowFormDesigner`
- 分类：高级/业务组件
- 描述：维护工作流使用的表单定义，并与流程节点和审批办理过程衔接。适用于审批字段配置、业务表单复用和流程数据展示。

### 模块定位
维护工作流使用的表单定义，并与流程节点和审批办理过程衔接。适用于审批字段配置、业务表单复用和流程数据展示。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 表单定义 | 维护流程表单结构和内容 |
| 流程绑定 | 将表单用于流程定义或节点办理 |
| 运行展示 | 在审批过程中呈现并保存业务表单数据 |

### 使用方式
1. 通过平台菜单或路由 `/form/definition` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`flow:form:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/form/definition/index.vue；huidiandian-expand/huidiandian-flow/src/main/java/com/huidiandian/flow/controller/FormController.java`
', '0', 80, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'FlowFormDesigner');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '流程抄送中心', 'FlowCopyNotice', 'advanced', 'Message', '集中展示流程抄送任务，帮助用户及时了解与本人相关但无需办理的审批进展。适用于知会管理、过程透明和跨岗位信息共享。', '### 编码（流程抄送中心）
- 编码：`FlowCopyNotice`
- 分类：高级/业务组件
- 描述：集中展示流程抄送任务，帮助用户及时了解与本人相关但无需办理的审批进展。适用于知会管理、过程透明和跨岗位信息共享。

### 模块定位
集中展示流程抄送任务，帮助用户及时了解与本人相关但无需办理的审批进展。适用于知会管理、过程透明和跨岗位信息共享。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 抄送列表 | 分页查询当前用户收到的流程抄送 |
| 内容查看 | 查看关联流程和业务摘要 |
| 任务区分 | 与待办、已办分开呈现，避免误操作审批 |

### 使用方式
1. 通过平台菜单或路由 `/flow/notice` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`flow:execute:copyPage`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/flow/notice/index.vue；huidiandian-expand/huidiandian-flow/src/main/java/com/huidiandian/flow/controller/ExecuteController.java`
', '0', 81, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'FlowCopyNotice');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '报表设计', 'JimuReportDesigner', 'advanced', 'PieChart', '集成积木报表设计和预览入口，支持报表数据集与设计内容管理。适用于业务统计报表、打印报表和管理分析页面建设。', '### 编码（报表设计）
- 编码：`JimuReportDesigner`
- 分类：高级/业务组件
- 描述：集成积木报表设计和预览入口，支持报表数据集与设计内容管理。适用于业务统计报表、打印报表和管理分析页面建设。

### 模块定位
集成积木报表设计和预览入口，支持报表数据集与设计内容管理。适用于业务统计报表、打印报表和管理分析页面建设。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 报表设计 | 进入报表设计器编排展示内容 |
| 报表预览 | 按报表标识访问预览页面 |
| 数据处理 | 结合数据源测试、SQL 解析和报表数据接口完成展示 |

### 使用方式
1. 通过平台菜单或路由 `/jimu/report/design；/jimu/report/view` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`jimu:report:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `sql/init.sql 中报表管理菜单与 drag:* 权限配置`
', '0', 82, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'JimuReportDesigner');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT 'BI 大屏设计', 'JimuBigScreen', 'advanced', 'DataBoard', '提供 BI 大屏设计和预览入口，用于将多项业务指标组织为可视化展示。适用于经营驾驶舱、实时监控大屏和专题分析展示。', '### 编码（BI 大屏设计）
- 编码：`JimuBigScreen`
- 分类：高级/业务组件
- 描述：提供 BI 大屏设计和预览入口，用于将多项业务指标组织为可视化展示。适用于经营驾驶舱、实时监控大屏和专题分析展示。

### 模块定位
提供 BI 大屏设计和预览入口，用于将多项业务指标组织为可视化展示。适用于经营驾驶舱、实时监控大屏和专题分析展示。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 大屏设计 | 进入 BI 设计器编排大屏内容 |
| 大屏预览 | 按大屏标识访问预览页面 |
| 数据集成 | 结合数据源与 SQL 解析能力提供展示数据 |

### 使用方式
1. 通过平台菜单或路由 `/jimu/bi/design；/jimu/bi/view` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`jimu:bi:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `sql/init.sql 中 BI 设计、预览和数据接口权限配置`
', '0', 83, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'JimuBigScreen');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '知识图谱管理', 'KnowledgeGraph', 'advanced', 'Share', '支持知识图谱、节点及节点资源维护，并提供导入导出、共建成员和发布设置。适用于知识体系构建、教学知识关联和图谱资源共享。', '### 编码（知识图谱管理）
- 编码：`KnowledgeGraph`
- 分类：高级/业务组件
- 描述：支持知识图谱、节点及节点资源维护，并提供导入导出、共建成员和发布设置。适用于知识体系构建、教学知识关联和图谱资源共享。

### 模块定位
支持知识图谱、节点及节点资源维护，并提供导入导出、共建成员和发布设置。适用于知识体系构建、教学知识关联和图谱资源共享。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 图谱维护 | 管理知识图谱及图谱节点 |
| 资源关联 | 维护节点对应的资源内容 |
| 导入导出 | 批量迁移或归档图谱数据 |
| 共建发布 | 管理共建成员、发布状态和图谱广场展示 |

### 使用方式
1. 通过平台菜单或路由 `/thirdParty/kg` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`ai:kg:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/thirdParty/kg/index.vue；huidiandian-expand/huidiandian-thirdparty/src/main/java/com/huidiandian/thirdparty/controller/KgGraphController.java`
', '0', 84, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'KnowledgeGraph');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '数字教员管理', 'DigitalTeacher', 'advanced', 'Avatar', '围绕数字教学场景管理数字人模型、素材、项目和模板，为数字教员内容制作提供资源组织。适用于数字课程、智能讲解和教学内容生产。', '### 编码（数字教员管理）
- 编码：`DigitalTeacher`
- 分类：高级/业务组件
- 描述：围绕数字教学场景管理数字人模型、素材、项目和模板，为数字教员内容制作提供资源组织。适用于数字课程、智能讲解和教学内容生产。

### 模块定位
围绕数字教学场景管理数字人模型、素材、项目和模板，为数字教员内容制作提供资源组织。适用于数字课程、智能讲解和教学内容生产。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 模型管理 | 维护数字人模型资料 |
| 素材管理 | 管理数字教员所需素材资源 |
| 项目与模板 | 组织数字教员项目并复用制作模板 |

### 使用方式
1. 通过平台菜单或路由 `/thirdParty/dh` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`ai:dh:*`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-ui/src/views/pc/thirdParty/dh/index.vue；huidiandian-expand/huidiandian-thirdparty/src/main/java/com/huidiandian/thirdparty/controller/DhProjectController.java`
', '0', 85, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'DigitalTeacher');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '课程管理', 'TeachCourseManage', 'advanced', 'Reading', '面向智慧教学模块提供课程信息查询、新增、修改、删除、导出和章节目录读取能力。适用于课程档案建设、教学内容组织和学习页面目录展示。', '### 编码（课程管理）
- 编码：`TeachCourseManage`
- 分类：高级/业务组件
- 描述：面向智慧教学模块提供课程信息查询、新增、修改、删除、导出和章节目录读取能力。适用于课程档案建设、教学内容组织和学习页面目录展示。

### 模块定位
面向智慧教学模块提供课程信息查询、新增、修改、删除、导出和章节目录读取能力。适用于课程档案建设、教学内容组织和学习页面目录展示。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 课程维护 | 通过 /business/kcxx 分页查询、新增、修改和删除课程信息 |
| 数据导出 | 按 business:kcxx:export 权限导出课程信息列表 |
| 章节目录 | 通过 /teach/course/chapters/{courseId} 获取课程章节目录 |

### 使用方式
1. 通过平台菜单或路由 `课程管理页面；接口 /business/kcxx、/teach/course` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`business:kcxx:*；章节目录接口标记 @Anonymous`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-expand/huidiandian-teach/src/main/java/com/huidiandian/teach/controller/LcKcxxController.java；CourseController.java`
', '0', 86, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'TeachCourseManage');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '在线考试与判分', 'TeachExamManage', 'advanced', 'EditPen', '面向智慧教学模块提供考生取卷、答卷提交、自动判分和考试记录查询能力，形成在线考试闭环。适用于课程考核、在线测评和学习效果检验。', '### 编码（在线考试与判分）
- 编码：`TeachExamManage`
- 分类：高级/业务组件
- 描述：面向智慧教学模块提供考生取卷、答卷提交、自动判分和考试记录查询能力，形成在线考试闭环。适用于课程考核、在线测评和学习效果检验。

### 模块定位
面向智慧教学模块提供考生取卷、答卷提交、自动判分和考试记录查询能力，形成在线考试闭环。适用于课程考核、在线测评和学习效果检验。

### 功能点
| 功能 | 说明 |
| --- | --- |
| 考生取卷 | 通过 /teach/exam/paper/{id} 获取不含答案的试卷全景 |
| 交卷判分 | 提交 PaperAnswerVO，自动判分并回写考试记录 |
| 记录查询 | 分页查询考试记录并获取单条考试记录详情 |

### 使用方式
1. 通过平台菜单或路由 `教学考试页面；接口 /teach/exam` 进入对应功能。
2. 按实际业务准备基础数据，并在授权范围内执行查询、维护或发布操作。
3. 需要嵌入低代码页面时，应通过页面路由、后端 API 或已有动态组件集成，不要虚构该编码对应的 Vue Props。

### 权限与依赖
- 主要权限标识：`考试接口标记 @Anonymous，业务数据按 X-App-Id 切换应用库`，按钮级权限以生产菜单配置为准。
- 数据访问遵循平台登录认证、角色授权及应用数据隔离规则。
- 本条目是平台模块能力目录，不代表已经注册同名动态渲染标签。

### 源码参考
- `huidiandian-expand/huidiandian-teach/src/main/java/com/huidiandian/teach/controller/ExamController.java`
', '0', 87, 'admin', NOW(), '', NOW(), '平台功能模块扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'TeachExamManage');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '文件上传', 'FileUpload', 'basic', 'Upload', '支持多文件上传、格式和大小校验、文件预览、禁用查看及拖拽排序，自动携带认证与应用上下文请求头。适用于合同、资料、附件等通用表单字段。', '### 编码（文件上传）
- 编码：`FileUpload`
- 分类：basic
- 描述：支持多文件上传、格式和大小校验、文件预览、禁用查看及拖拽排序，自动携带认证与应用上下文请求头。适用于合同、资料、附件等通用表单字段。

### 功能特性
支持多文件上传、格式和大小校验、文件预览、禁用查看及拖拽排序，自动携带认证与应用上下文请求头。适用于合同、资料、附件等通用表单字段。

### Props
| 参数 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `modelValue` | String/Object/Array | - | 文件值，支持字符串、对象或数组输入并规范化回写 |
| `action` | String | /common/upload | 上传接口地址 |
| `data` | Object | - | 上传时携带的额外参数 |
| `limit` | Number | 5 | 最大文件数量 |
| `fileSize` | Number | 5 | 单文件大小限制，单位 MB |
| `fileTotalSize` | Number | 0 | 文件合计大小限制，0 表示不限制 |
| `fileType` | Array | doc/docx/xls/xlsx/ppt/pptx/txt/pdf | 允许的扩展名 |
| `isShowTip` | Boolean | true | 是否显示上传提示 |
| `disabled` | Boolean | false | 是否禁用，仅查看文件 |
| `drag` | Boolean | true | 是否允许拖拽排序 |

### 事件与公开方法
| 名称 | 回调参数 | 说明 |
| --- | --- | --- |
| `update:modelValue` | 规范化后的文件值 | 上传、删除或排序后同步绑定值 |

### 使用示例
```vue
<FileUpload v-model="form.attachments" :limit="5" :file-size="5" />
```

### 集成说明
上传地址会拼接 VITE_APP_BASE_API；请求携带 Bearer Token，并在存在 App-Id 时附带 X-App-Id。文件类型除白名单校验外，还会执行全局扩展名黑名单检查。

### 源码参考
- `huidiandian-ui/src/components/FileUpload/index.vue`
', '0', 110, 'admin', NOW(), '', NOW(), '平台通用 Vue 组件扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'FileUpload');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '图片上传', 'ImageUpload', 'basic', 'Picture', '以图片卡片形式完成上传、预览、删除和拖拽排序，支持数量、单图大小、合计大小及格式限制，并兼容主应用与低代码文件预览地址。适用于头像、图集和影像资料。', '### 编码（图片上传）
- 编码：`ImageUpload`
- 分类：basic
- 描述：以图片卡片形式完成上传、预览、删除和拖拽排序，支持数量、单图大小、合计大小及格式限制，并兼容主应用与低代码文件预览地址。适用于头像、图集和影像资料。

### 功能特性
以图片卡片形式完成上传、预览、删除和拖拽排序，支持数量、单图大小、合计大小及格式限制，并兼容主应用与低代码文件预览地址。适用于头像、图集和影像资料。

### Props
| 参数 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `modelValue` | String/Object/Array | - | 图片绑定值 |
| `action` | String | /common/upload | 上传接口地址 |
| `data` | Object | - | 上传附加参数 |
| `limit` | Number | 5 | 最大图片数量 |
| `fileSize` | Number | 5 | 单图大小限制，单位 MB |
| `fileTotalSize` | Number | 0 | 图片合计大小限制 |
| `fileType` | Array | png/jpg/jpeg | 允许的图片扩展名 |
| `isShowTip` | Boolean | true | 是否显示提示 |
| `disabled` | Boolean | false | 是否禁用，仅查看图片 |
| `drag` | Boolean | true | 是否支持拖拽排序 |

### 事件与公开方法
| 名称 | 回调参数 | 说明 |
| --- | --- | --- |
| `update:modelValue` | 图片值 | 上传、删除或排序后同步绑定值 |

### 使用示例
```vue
<ImageUpload v-model="form.images" :limit="6" :file-size="5" />
```

### 集成说明
低代码上传地址使用 /lowCode/file/upload 时，图片回显会转换为对应文件流接口；普通上传使用系统文件预览能力。

### 源码参考
- `huidiandian-ui/src/components/ImageUpload/index.vue`
', '0', 111, 'admin', NOW(), '', NOW(), '平台通用 Vue 组件扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'ImageUpload');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '音频上传', 'AudioUpload', 'basic', 'Microphone', '用于音频文件上传和回显，提供格式、数量、大小校验以及拖拽排序能力。适用于录音、课程音频、语音材料等附件场景。', '### 编码（音频上传）
- 编码：`AudioUpload`
- 分类：basic
- 描述：用于音频文件上传和回显，提供格式、数量、大小校验以及拖拽排序能力。适用于录音、课程音频、语音材料等附件场景。

### 功能特性
用于音频文件上传和回显，提供格式、数量、大小校验以及拖拽排序能力。适用于录音、课程音频、语音材料等附件场景。

### Props
| 参数 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `modelValue` | String/Object/Array | - | 音频绑定值 |
| `action` | String | /common/upload | 上传接口地址 |
| `limit` | Number | 5 | 最大音频数量 |
| `data` | Object | - | 上传附加参数 |
| `fileSize` | Number | 20 | 单文件大小限制，单位 MB |
| `fileTotalSize` | Number | 0 | 合计大小限制 |
| `fileType` | Array | mp3/wav/ogg/m4a/aac | 允许的音频格式 |
| `isShowTip` | Boolean | true | 是否显示提示 |
| `disabled` | Boolean | false | 是否禁用 |
| `drag` | Boolean | true | 是否支持拖拽排序 |

### 事件与公开方法
| 名称 | 回调参数 | 说明 |
| --- | --- | --- |
| `update:modelValue` | 音频值 | 上传、删除或排序后同步绑定值 |

### 使用示例
```vue
<AudioUpload v-model="form.audios" :limit="3" />
```

### 集成说明
组件沿用平台上传认证和文件校验机制；实际接口默认值及提示以部署版本源码为准。

### 源码参考
- `huidiandian-ui/src/components/AudioUpload/index.vue`
', '0', 112, 'admin', NOW(), '', NOW(), '平台通用 Vue 组件扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'AudioUpload');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '视频上传', 'VideoUpload', 'basic', 'VideoCamera', '用于视频文件上传和回显，支持常见视频格式、数量与大小限制、禁用查看和拖拽排序。适用于教学视频、培训资料和影像附件。', '### 编码（视频上传）
- 编码：`VideoUpload`
- 分类：basic
- 描述：用于视频文件上传和回显，支持常见视频格式、数量与大小限制、禁用查看和拖拽排序。适用于教学视频、培训资料和影像附件。

### 功能特性
用于视频文件上传和回显，支持常见视频格式、数量与大小限制、禁用查看和拖拽排序。适用于教学视频、培训资料和影像附件。

### Props
| 参数 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `modelValue` | String/Object/Array | - | 视频绑定值 |
| `action` | String | /common/upload | 上传接口地址 |
| `limit` | Number | 5 | 最大视频数量 |
| `data` | Object | - | 上传附加参数 |
| `fileSize` | Number | 100 | 单文件大小限制，单位 MB |
| `fileTotalSize` | Number | 0 | 合计大小限制 |
| `fileType` | Array | mp4/webm/ogg/mov | 允许的视频格式 |
| `isShowTip` | Boolean | true | 是否显示提示 |
| `disabled` | Boolean | false | 是否禁用 |
| `drag` | Boolean | true | 是否支持拖拽排序 |

### 事件与公开方法
| 名称 | 回调参数 | 说明 |
| --- | --- | --- |
| `update:modelValue` | 视频值 | 上传、删除或排序后同步绑定值 |

### 使用示例
```vue
<VideoUpload v-model="form.videos" :file-size="50" />
```

### 集成说明
大文件上传除前端校验外，还受后端上传大小、网关和服务器存储配置约束。

### 源码参考
- `huidiandian-ui/src/components/VideoUpload/index.vue`
', '0', 113, 'admin', NOW(), '', NOW(), '平台通用 Vue 组件扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'VideoUpload');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '富文本编辑器', 'Editor', 'basic', 'Edit', '基于 Quill 的富文本输入组件，支持常用排版、链接、图片和视频，提供只读状态、高度控制、图片上传及拖拽调图能力。适用于公告、课程内容和长文本编辑。', '### 编码（富文本编辑器）
- 编码：`Editor`
- 分类：basic
- 描述：基于 Quill 的富文本输入组件，支持常用排版、链接、图片和视频，提供只读状态、高度控制、图片上传及拖拽调图能力。适用于公告、课程内容和长文本编辑。

### 功能特性
基于 Quill 的富文本输入组件，支持常用排版、链接、图片和视频，提供只读状态、高度控制、图片上传及拖拽调图能力。适用于公告、课程内容和长文本编辑。

### Props
| 参数 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `modelValue` | String | - | HTML 富文本内容 |
| `height` | Number | null | 编辑器高度 |
| `minHeight` | Number | null | 最小高度 |
| `maxHeight` | Number | null | 最大高度，超出后内部滚动 |
| `readOnly` | Boolean | false | 是否只读，并响应表单禁用状态 |
| `fileSize` | Number | 5 | 图片上传大小限制，单位 MB |
| `type` | String | url | 图片存储格式：url 或 base64 |
| `imageResizable` | Boolean | true | 图片是否可拖拽调整尺寸 |

### 事件与公开方法
| 名称 | 回调参数 | 说明 |
| --- | --- | --- |
| `update:modelValue` | HTML 字符串 | 编辑内容变化后同步绑定值 |

### 使用示例
```vue
<Editor v-model="form.content" :min-height="240" type="url" />
```

### 集成说明
图片上传使用 /common/upload 并携带认证头。保存和展示富文本时应继续遵循系统 XSS 过滤及内容安全策略。

### 源码参考
- `huidiandian-ui/src/components/Editor/index.vue`
', '0', 114, 'admin', NOW(), '', NOW(), '平台通用 Vue 组件扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'Editor');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '图标选择器', 'IconSelect', 'basic', 'Search', '提供本地 SVG 图标与 Font Awesome 图标分类检索和选择，支持高亮当前图标及重置搜索状态。适用于菜单图标、功能入口和展示配置。', '### 编码（图标选择器）
- 编码：`IconSelect`
- 分类：basic
- 描述：提供本地 SVG 图标与 Font Awesome 图标分类检索和选择，支持高亮当前图标及重置搜索状态。适用于菜单图标、功能入口和展示配置。

### 功能特性
提供本地 SVG 图标与 Font Awesome 图标分类检索和选择，支持高亮当前图标及重置搜索状态。适用于菜单图标、功能入口和展示配置。

### Props
| 参数 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `activeIcon` | String | - | 当前选中的图标名称 |

### 事件与公开方法
| 名称 | 回调参数 | 说明 |
| --- | --- | --- |
| `selected` | 图标名称 | 点击图标时触发并关闭外部弹出层 |
| `reset()` | 无 | 通过组件 ref 调用，清空搜索并恢复本地图标页 |

### 使用示例
```vue
<IconSelect :active-icon="form.icon" @selected="form.icon = $event" />
```

### 集成说明
该组件通过 selected 事件回传值，不是 v-model 组件；reset 是 defineExpose 暴露的公开方法。

### 源码参考
- `huidiandian-ui/src/components/IconSelect/index.vue`
', '0', 115, 'admin', NOW(), '', NOW(), '平台通用 Vue 组件扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'IconSelect');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '字典标签', 'DictTag', 'data', 'PriceTag', '将字典键值转换为文字或 Element Plus 标签，支持单值、多值、数组、分隔符、标签样式和未匹配值回显。适用于列表状态列和详情枚举展示。', '### 编码（字典标签）
- 编码：`DictTag`
- 分类：data
- 描述：将字典键值转换为文字或 Element Plus 标签，支持单值、多值、数组、分隔符、标签样式和未匹配值回显。适用于列表状态列和详情枚举展示。

### 功能特性
将字典键值转换为文字或 Element Plus 标签，支持单值、多值、数组、分隔符、标签样式和未匹配值回显。适用于列表状态列和详情枚举展示。

### Props
| 参数 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `options` | Array | null | 字典选项，包含 value、label、elTagType、elTagClass |
| `value` | Number/String/Array | - | 需要转换的当前值 |
| `showValue` | Boolean | true | 未找到匹配项时是否显示原值 |
| `separator` | String | , | 字符串多值分隔符 |

### 事件与公开方法
| 名称 | 回调参数 | 说明 |
| --- | --- | --- |
| `无自定义事件` | - | 纯展示组件，通过 Props 驱动 |

### 使用示例
```vue
<DictTag :options="statusOptions" :value="row.status" />
```

### 集成说明
options 通常由 useDict 或字典接口获得；数字和字符串值按宽松相等匹配，多值字符串会按 separator 拆分。

### 源码参考
- `huidiandian-ui/src/components/DictTag/index.vue`
', '0', 116, 'admin', NOW(), '', NOW(), '平台通用 Vue 组件扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'DictTag');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '分页组件', 'Pagination', 'data', 'Finished', '封装 Element Plus 分页器，统一维护页码、每页条数、页大小选项、布局和翻页后滚动行为。适用于后台列表和移动/桌面分页展示。', '### 编码（分页组件）
- 编码：`Pagination`
- 分类：data
- 描述：封装 Element Plus 分页器，统一维护页码、每页条数、页大小选项、布局和翻页后滚动行为。适用于后台列表和移动/桌面分页展示。

### 功能特性
封装 Element Plus 分页器，统一维护页码、每页条数、页大小选项、布局和翻页后滚动行为。适用于后台列表和移动/桌面分页展示。

### Props
| 参数 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `total` | Number | 必填 | 数据总条数 |
| `page` | Number | 1 | 当前页，配合 v-model:page |
| `limit` | Number | 20 | 每页条数，配合 v-model:limit |
| `pageSizes` | Array | [10,20,30,50] | 每页条数选项 |
| `pagerCount` | Number | 移动端 5，其他 7 | 页码按钮数量 |
| `layout` | String | total, sizes, prev, pager, next, jumper | 分页布局 |
| `background` | Boolean | true | 是否显示页码背景 |
| `autoScroll` | Boolean | true | 翻页后是否滚动到顶部 |
| `hidden` | Boolean | false | 是否隐藏分页 |

### 事件与公开方法
| 名称 | 回调参数 | 说明 |
| --- | --- | --- |
| `update:page` | 页码 | 当前页变化时同步 |
| `update:limit` | 每页条数 | 页大小变化时同步 |
| `pagination` | { page, limit } | 页码或页大小变化时触发查询 |

### 使用示例
```vue
<Pagination v-model:page="query.page" v-model:limit="query.limit" :total="total" @pagination="getList" />
```

### 集成说明
当调整页大小后当前页超出总数据范围时，组件会先回到第一页再抛出 pagination 事件。

### 源码参考
- `huidiandian-ui/src/components/Pagination/index.vue`
', '0', 117, 'admin', NOW(), '', NOW(), '平台通用 Vue 组件扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'Pagination');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '图片预览', 'ImagePreview', 'data', 'View', '封装图片预览交互，用于在列表、详情或表单中以统一方式查看图片资源。适用于附件缩略图、业务影像和只读图片展示。', '### 编码（图片预览）
- 编码：`ImagePreview`
- 分类：data
- 描述：封装图片预览交互，用于在列表、详情或表单中以统一方式查看图片资源。适用于附件缩略图、业务影像和只读图片展示。

### 功能特性
封装图片预览交互，用于在列表、详情或表单中以统一方式查看图片资源。适用于附件缩略图、业务影像和只读图片展示。

### Props
| 参数 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `src` | String | 空字符串 | 图片地址；纯数字按文件 ID 预览，逗号分隔值可形成预览列表 |
| `width` | String/Number | 空字符串 | 展示宽度，数字自动补 px |
| `height` | String/Number | 空字符串 | 展示高度，数字自动补 px |

### 事件与公开方法
| 名称 | 回调参数 | 说明 |
| --- | --- | --- |
| `无自定义事件` | - | 主要依赖 Element Plus 图片预览能力 |

### 使用示例
```vue
<ImagePreview :src="row.imageUrl" :width="80" :height="80" />
```

### 集成说明
图片地址需可由当前前端访问；受保护资源应使用平台预览或文件流接口，并携带必要应用上下文。

### 源码参考
- `huidiandian-ui/src/components/ImagePreview/index.vue`
', '0', 118, 'admin', NOW(), '', NOW(), '平台通用 Vue 组件扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'ImagePreview');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT 'Cron 表达式配置', 'Crontab', 'basic', 'AlarmClock', '通过秒、分、时、日、月、周、年等标签页配置 Cron 表达式，并提供最近运行时间结果展示。适用于定时任务调度和周期规则编辑。', '### 编码（Cron 表达式配置）
- 编码：`Crontab`
- 分类：basic
- 描述：通过秒、分、时、日、月、周、年等标签页配置 Cron 表达式，并提供最近运行时间结果展示。适用于定时任务调度和周期规则编辑。

### 功能特性
通过秒、分、时、日、月、周、年等标签页配置 Cron 表达式，并提供最近运行时间结果展示。适用于定时任务调度和周期规则编辑。

### Props
| 参数 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `expression` | String | 空字符串 | 用于反解析并回显的 Cron 表达式 |
| `hideComponent` | Array | [] | 隐藏 second/min/hour/day/month/week/year 中不需要的时间维度 |

### 事件与公开方法
| 名称 | 回调参数 | 说明 |
| --- | --- | --- |
| `fill` | 完整 Cron 表达式 | 点击确定时回传表达式 |
| `hide` | 无 | 取消或确定后关闭配置面板 |

### 使用示例
```vue
<Crontab :expression="form.cronExpression" @fill="form.cronExpression = $event" @hide="showCrontab = false" />
```

### 集成说明
该组件不是 v-model 组件，通过 expression 回显并通过 fill 事件回传。表达式包含秒、分、时、日、月、周和可选年，保存前应由任务模块校验。

### 源码参考
- `huidiandian-ui/src/components/Crontab/index.vue`
', '0', 119, 'admin', NOW(), '', NOW(), '平台通用 Vue 组件扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'Crontab');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '地图选点', 'MapSelect', 'basic', 'Location', '基于高德地图提供坐标拾取、路径或围栏绘制和行政区划选择，支持位置回显、POI 检索、手动坐标及路径纠偏。适用于地址采集、地理标注、轨迹区域和行政区业务。', '### 编码（地图选点）
- 编码：`MapSelect`
- 分类：basic
- 描述：基于高德地图提供坐标拾取、路径或围栏绘制和行政区划选择，支持位置回显、POI 检索、手动坐标及路径纠偏。适用于地址采集、地理标注、轨迹区域和行政区业务。

### 功能特性
基于高德地图提供坐标拾取、路径或围栏绘制和行政区划选择，支持位置回显、POI 检索、手动坐标及路径纠偏。适用于地址采集、地理标注、轨迹区域和行政区业务。

### Props
| 参数 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `modelValue` | String/Object/Array | 空字符串 | picker 为坐标或 lng/lat 对象，path 为坐标数组，area 为 adcode |
| `mode` | String | picker | 工作模式：picker、path 或 area |
| `placeholder` | String | 点击按钮选择 | 输入框占位文案 |
| `amapKey` | String | 空字符串 | 高德地图 Key，不传时读取 window 全局配置 |
| `mapHeight` | String | 460px | 地图容器高度 |
| `allowManualCoordinate` | Boolean | true | picker 模式是否允许手动输入坐标 |
| `valueFormat` | String | auto | picker 输出格式：auto、object 或 string |
| `enableRoadSnap` | Boolean | true | path 模式是否显示路径纠偏按钮 |
| `roadSnapMode` | String | driving | 路径纠偏类型：driving 或 riding |

### 事件与公开方法
| 名称 | 回调参数 | 说明 |
| --- | --- | --- |
| `update:modelValue` | 当前模式对应的位置值 | 确认选点、路径或区划后同步绑定值 |
| `change` | 当前模式对应的位置值 | 确认选择时与 update:modelValue 一并触发 |

### 使用示例
```vue
<MapSelect v-model="form.location" mode="picker" value-format="object" @change="handleLocationChange" />
```

### 集成说明
使用前应通过 amapKey 或 window.__AMAP_KEY__ / window.AMAP_KEY 配置可用的高德地图 Key。picker 的 auto 格式跟随输入类型；path 可绘制折线或多边形；area 返回行政区 adcode。

### 源码参考
- `huidiandian-ui/src/components/lowCode/MapSelect.vue`
', '0', 120, 'admin', NOW(), '', NOW(), '平台通用 Vue 组件扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'MapSelect');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '列表工具栏', 'RightToolbar', 'data', 'Operation', '为数据列表提供刷新、搜索显隐和列展示控制等统一操作入口，减少各管理页面重复工具栏代码。适用于标准 CRUD 列表和可配置表格。', '### 编码（列表工具栏）
- 编码：`RightToolbar`
- 分类：data
- 描述：为数据列表提供刷新、搜索显隐和列展示控制等统一操作入口，减少各管理页面重复工具栏代码。适用于标准 CRUD 列表和可配置表格。

### 功能特性
为数据列表提供刷新、搜索显隐和列展示控制等统一操作入口，减少各管理页面重复工具栏代码。适用于标准 CRUD 列表和可配置表格。

### Props
| 参数 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `showSearch` | Boolean | true | 是否显示搜索区域，可配合 v-model:showSearch |
| `columns` | Array/Object | {} | 需要控制显隐的表格列 |
| `search` | Boolean | true | 是否显示搜索显隐按钮 |
| `showColumnsType` | String | checkbox | 列控制方式：checkbox 或 transfer |
| `gutter` | Number | 10 | 右外边距，实际样式为其一半 px |

### 事件与公开方法
| 名称 | 回调参数 | 说明 |
| --- | --- | --- |
| `update:showSearch` | 布尔值 | 切换搜索区域显隐 |
| `queryTable` | 无 | 点击刷新时通知父页面重新查询 |

### 使用示例
```vue
<RightToolbar v-model:showSearch="showSearch" @queryTable="getList" />
```

### 集成说明
具体列控制属性和插槽以当前源码为准；通常与 el-table 列定义及页面查询表单组合使用。

### 源码参考
- `huidiandian-ui/src/components/RightToolbar/index.vue`
', '0', 121, 'admin', NOW(), '', NOW(), '平台通用 Vue 组件扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'RightToolbar');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT 'Excel 导入导出', 'ExcelUtil', 'advanced', 'Download', '基于 Apache POI 和 @Excel 注解实现对象集合导入、导出及模板下载，支持字典转换、字段包含/排除、合并与样式处理。适用于管理列表数据交换和批量导入。', '### 编码（Excel 导入导出）
- 编码：`ExcelUtil`
- 分类：高级/业务组件
- 描述：基于 Apache POI 和 @Excel 注解实现对象集合导入、导出及模板下载，支持字典转换、字段包含/排除、合并与样式处理。适用于管理列表数据交换和批量导入。

### 工具定位
基于 Apache POI 和 @Excel 注解实现对象集合导入、导出及模板下载，支持字典转换、字段包含/排除、合并与样式处理。适用于管理列表数据交换和批量导入。

### 公开能力
| 方法或配置 | 说明 |
| --- | --- |
| `ExcelUtil(Class<T> clazz)` | 指定导入导出实体类型并读取 Excel 注解 |
| `importExcel(InputStream)` | 将输入流转换为实体列表 |
| `importExcel(InputStream, int titleNum)` | 按标题行数读取 Excel 数据 |
| `exportExcel(List<T>, String)` | 导出实体集合并返回 AjaxResult |
| `exportExcel(HttpServletResponse, List<T>, String)` | 将导出文件直接写入 HTTP 响应 |
| `importTemplateExcel(String)` | 生成带表头的数据导入模板 |
| `includeFields / excludeFields` | 控制本次导入导出包含或排除的字段 |

### 使用与注意事项
实体字段通过 @Excel 定义列名、字典和格式。导出大数据量时应控制查询规模；导入后仍需执行业务校验，不能把 Excel 解析成功视为业务数据有效。

### 源码参考
- `huidiandian-common/src/main/java/com/huidiandian/common/utils/poi/ExcelUtil.java`
', '0', 140, 'admin', NOW(), '', NOW(), '平台后端工具类扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'ExcelUtil');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT 'ID 与序列生成', 'IdGenerator', 'advanced', 'Key', '聚合 UUID、雪花 ID 和业务序列生成能力，提供带连字符/精简 UUID、快速 UUID、雪花 ID 以及时间加循环序号。适用于主键、文件标识和通用业务编号。', '### 编码（ID 与序列生成）
- 编码：`IdGenerator`
- 分类：高级/业务组件
- 描述：聚合 UUID、雪花 ID 和业务序列生成能力，提供带连字符/精简 UUID、快速 UUID、雪花 ID 以及时间加循环序号。适用于主键、文件标识和通用业务编号。

### 工具定位
聚合 UUID、雪花 ID 和业务序列生成能力，提供带连字符/精简 UUID、快速 UUID、雪花 ID 以及时间加循环序号。适用于主键、文件标识和通用业务编号。

### 公开能力
| 方法或配置 | 说明 |
| --- | --- |
| `IdUtils.randomUUID()` | 生成带连字符的 UUID 字符串 |
| `IdUtils.simpleUUID()` | 生成不带连字符的 UUID 字符串 |
| `IdUtils.fastUUID() / fastSimpleUUID()` | 使用快速 UUID 实现生成标识 |
| `IdUtils.getSnowflakeId()` | 生成雪花算法长整型 ID |
| `Seq.getId()` | 生成通用时间序列号 |
| `Seq.getId(Seq.uploadSeqType)` | 生成上传场景使用的独立序列号 |

### 使用与注意事项
Seq 默认由时间、机器标识和循环递增值组成，不等同于全局唯一 ID；跨节点严格唯一场景应优先使用雪花 ID 或数据库唯一约束。

### 源码参考
- `huidiandian-common/src/main/java/com/huidiandian/common/utils/uuid/IdUtils.java；Seq.java；Snowflake.java`
', '0', 141, 'admin', NOW(), '', NOW(), '平台后端工具类扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'IdGenerator');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '编码与摘要工具', 'CryptoUtils', 'advanced', 'Lock', '汇总平台 Base64 编解码和 MD5 摘要能力，适用于二进制内容编码、简单数据转换及不可逆摘要场景。该条目对应 sign 包现有工具，不宣称提供 AES 或现代密码哈希。', '### 编码（编码与摘要工具）
- 编码：`CryptoUtils`
- 分类：高级/业务组件
- 描述：汇总平台 Base64 编解码和 MD5 摘要能力，适用于二进制内容编码、简单数据转换及不可逆摘要场景。该条目对应 sign 包现有工具，不宣称提供 AES 或现代密码哈希。

### 工具定位
汇总平台 Base64 编解码和 MD5 摘要能力，适用于二进制内容编码、简单数据转换及不可逆摘要场景。该条目对应 sign 包现有工具，不宣称提供 AES 或现代密码哈希。

### 公开能力
| 方法或配置 | 说明 |
| --- | --- |
| `Base64.encode(byte[])` | 将二进制数据编码为 Base64 字符串 |
| `Base64.decode(String)` | 将 Base64 字符串解码为字节数组 |
| `Md5Utils.hash(String)` | 使用 UTF-8 字节计算输入字符串的 MD5 十六进制摘要 |

### 使用与注意事项
Base64 只是编码而非加密，MD5 不适合存储用户密码。密码应使用平台 BCrypt 等密码编码器，敏感数据加密应选用受控密钥管理的现代算法。

### 源码参考
- `huidiandian-common/src/main/java/com/huidiandian/common/utils/sign/Base64.java；Md5Utils.java`
', '0', 142, 'admin', NOW(), '', NOW(), '平台后端工具类扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'CryptoUtils');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT 'HTTP 请求工具', 'HttpUtils', 'advanced', 'Link', '基于 JDK URLConnection 提供 GET、POST、表单或自定义 Content-Type 请求，以及 SSL POST 能力。适用于简单内部 HTTP 集成和第三方接口调用。', '### 编码（HTTP 请求工具）
- 编码：`HttpUtils`
- 分类：高级/业务组件
- 描述：基于 JDK URLConnection 提供 GET、POST、表单或自定义 Content-Type 请求，以及 SSL POST 能力。适用于简单内部 HTTP 集成和第三方接口调用。

### 工具定位
基于 JDK URLConnection 提供 GET、POST、表单或自定义 Content-Type 请求，以及 SSL POST 能力。适用于简单内部 HTTP 集成和第三方接口调用。

### 公开能力
| 方法或配置 | 说明 |
| --- | --- |
| `sendGet(String url)` | 发送无参数 GET 请求并返回字符串 |
| `sendGet(String url, String param)` | 发送 name=value&... 形式的 GET 请求 |
| `sendGet(String url, String param, String contentType)` | 指定响应字符编码读取 GET 结果 |
| `sendPost(String url, String param)` | 发送默认表单格式 POST 请求 |
| `sendPost(String url, String param, String contentType, Map headers)` | 自定义 Content-Type 和请求头 |
| `sendSSLPost(String url, String param)` | 发送 HTTPS POST 请求 |

### 使用与注意事项
调用方应校验目标 URL、控制敏感日志并处理空响应。sendSSLPost 使用信任任意证书的实现，仅限受控内部联调，生产跨公网调用应使用严格证书校验的 HTTP 客户端。

### 源码参考
- `huidiandian-common/src/main/java/com/huidiandian/common/utils/http/HttpUtils.java`
', '0', 143, 'admin', NOW(), '', NOW(), '平台后端工具类扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'HttpUtils');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '日期时间工具', 'DateUtils', 'advanced', 'Calendar', '继承并扩展日期处理能力，提供当前时间、常用格式、字符串与 Date 转换、日期差、相对时间及 Java 时间 API 转换。适用于查询条件、业务期限和日志时间处理。', '### 编码（日期时间工具）
- 编码：`DateUtils`
- 分类：高级/业务组件
- 描述：继承并扩展日期处理能力，提供当前时间、常用格式、字符串与 Date 转换、日期差、相对时间及 Java 时间 API 转换。适用于查询条件、业务期限和日志时间处理。

### 工具定位
继承并扩展日期处理能力，提供当前时间、常用格式、字符串与 Date 转换、日期差、相对时间及 Java 时间 API 转换。适用于查询条件、业务期限和日志时间处理。

### 公开能力
| 方法或配置 | 说明 |
| --- | --- |
| `getNowDate()` | 获取当前 Date |
| `getDate() / getTime()` | 获取当前日期或日期时间字符串 |
| `dateTimeNow()` | 按 yyyyMMddHHmmss 生成当前时间 |
| `parseDateToStr(format, date)` | 将 Date 格式化为字符串 |
| `dateTime(format, text)` | 将字符串按格式解析为 Date |
| `parseDate(Object)` | 尝试按支持的格式解析日期对象 |
| `differentDaysByMillisecond(date1, date2)` | 计算两个日期的天数差 |
| `toDate(LocalDateTime / LocalDate)` | 将 Java 时间类型转换为 Date |

### 使用与注意事项
格式字符串使用 Java SimpleDateFormat 规则。跨时区业务应显式约定时区，不要把服务器默认时区当作跨环境一致保证。

### 源码参考
- `huidiandian-common/src/main/java/com/huidiandian/common/utils/DateUtils.java`
', '0', 144, 'admin', NOW(), '', NOW(), '平台后端工具类扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'DateUtils');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '文件上传工具', 'FileUploadUtils', 'advanced', 'Upload', '封装 MultipartFile 上传、文件名生成、扩展名和大小校验及目录路径处理。默认最大 50MB、文件名长度 100，适用于后端通用附件上传。', '### 编码（文件上传工具）
- 编码：`FileUploadUtils`
- 分类：高级/业务组件
- 描述：封装 MultipartFile 上传、文件名生成、扩展名和大小校验及目录路径处理。默认最大 50MB、文件名长度 100，适用于后端通用附件上传。

### 工具定位
封装 MultipartFile 上传、文件名生成、扩展名和大小校验及目录路径处理。默认最大 50MB、文件名长度 100，适用于后端通用附件上传。

### 公开能力
| 方法或配置 | 说明 |
| --- | --- |
| `upload(MultipartFile)` | 上传到默认目录 |
| `upload(baseDir, file)` | 上传到指定基础目录 |
| `upload(baseDir, file, allowedExtension)` | 按扩展名白名单校验后上传 |
| `upload(..., maxSize, fileNameLength)` | 按指定大小和文件名长度限制上传 |
| `extractFilename(MultipartFile)` | 生成日期路径与唯一文件名 |
| `assertAllowed(file, allowedExtension, maxSize)` | 校验文件大小、名称和扩展名 |
| `getAbsoluteFile(uploadDir, fileName)` | 获取上传目标文件并处理路径 |
| `getExtension(MultipartFile)` | 读取上传文件扩展名 |

### 使用与注意事项
allowedExtension 应使用 MimeTypeUtils 中明确的业务白名单；仅检查扩展名不能代替内容安全扫描，下载和预览同样需要访问控制。

### 源码参考
- `huidiandian-common/src/main/java/com/huidiandian/common/utils/file/FileUploadUtils.java`
', '0', 145, 'admin', NOW(), '', NOW(), '平台后端工具类扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'FileUploadUtils');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '字典缓存工具', 'DictUtils', 'advanced', 'Collection', '封装字典缓存读写与清理，按字典类型提供标签、键值转换及缓存访问。适用于后端 Excel 导入导出、枚举展示和业务字典标准化。', '### 编码（字典缓存工具）
- 编码：`DictUtils`
- 分类：高级/业务组件
- 描述：封装字典缓存读写与清理，按字典类型提供标签、键值转换及缓存访问。适用于后端 Excel 导入导出、枚举展示和业务字典标准化。

### 工具定位
封装字典缓存读写与清理，按字典类型提供标签、键值转换及缓存访问。适用于后端 Excel 导入导出、枚举展示和业务字典标准化。

### 公开能力
| 方法或配置 | 说明 |
| --- | --- |
| `setDictCache(key, dictDatas)` | 将指定类型字典数据写入缓存 |
| `getDictCache(key)` | 读取指定类型字典数据 |
| `removeDictCache(key)` | 移除指定类型缓存 |
| `clearDictCache()` | 清理字典缓存 |
| `getDictLabel(dictType, dictValue)` | 根据字典值获取标签 |
| `getDictValue(dictType, dictLabel)` | 根据标签反向获取字典值 |

### 使用与注意事项
字典维护后应刷新相关缓存；多值场景需使用源码提供的分隔符重载，避免自行拼接造成标签与值不一致。

### 源码参考
- `huidiandian-common/src/main/java/com/huidiandian/common/utils/DictUtils.java`
', '0', 146, 'admin', NOW(), '', NOW(), '平台后端工具类扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'DictUtils');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT 'IP 地址工具', 'IpUtils', 'advanced', 'Location', '提供客户端 IP 获取、代理请求头解析、内网地址识别及 IP 相关转换能力。适用于登录日志、访问审计和基于网络位置的辅助判断。', '### 编码（IP 地址工具）
- 编码：`IpUtils`
- 分类：高级/业务组件
- 描述：提供客户端 IP 获取、代理请求头解析、内网地址识别及 IP 相关转换能力。适用于登录日志、访问审计和基于网络位置的辅助判断。

### 工具定位
提供客户端 IP 获取、代理请求头解析、内网地址识别及 IP 相关转换能力。适用于登录日志、访问审计和基于网络位置的辅助判断。

### 公开能力
| 方法或配置 | 说明 |
| --- | --- |
| `getIpAddr()` | 从当前请求获取客户端 IP |
| `getIpAddr(HttpServletRequest)` | 解析指定请求中的客户端 IP |
| `internalIp(String)` | 判断 IPv4 地址是否为内网地址 |
| `getMultistageReverseProxyIp(ip)` | 从多级反向代理 IP 链提取有效地址 |
| `AddressUtils.getRealAddressByIP(ip)` | 通过 IP 地址查询对应地区描述 |

### 使用与注意事项
X-Forwarded-For 等请求头只有在可信反向代理链下才可靠，不应单独把客户端 IP 作为安全认证依据。

### 源码参考
- `huidiandian-common/src/main/java/com/huidiandian/common/utils/ip/IpUtils.java；AddressUtils.java`
', '0', 147, 'admin', NOW(), '', NOW(), '平台后端工具类扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'IpUtils');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '数据脱敏工具', 'DesensitizedUtil', 'advanced', 'Hide', '提供密码和车牌号码的专用脱敏处理，用于在接口返回或日志展示中隐藏部分内容。适用于密码遮蔽、普通车牌与新能源车牌的展示型隐私保护。', '### 编码（数据脱敏工具）
- 编码：`DesensitizedUtil`
- 分类：高级/业务组件
- 描述：提供密码和车牌号码的专用脱敏处理，用于在接口返回或日志展示中隐藏部分内容。适用于密码遮蔽、普通车牌与新能源车牌的展示型隐私保护。

### 工具定位
提供密码和车牌号码的专用脱敏处理，用于在接口返回或日志展示中隐藏部分内容。适用于密码遮蔽、普通车牌与新能源车牌的展示型隐私保护。

### 公开能力
| 方法或配置 | 说明 |
| --- | --- |
| `password(String)` | 将密码全部字符替换为等长度的 * |
| `carLicense(String)` | 7 位普通车牌隐藏第 4 至 6 位，8 位新能源车牌隐藏第 4 至 7 位 |
| `空值处理` | 空白输入返回空字符串，长度不符合约定的车牌保持原值 |

### 使用与注意事项
脱敏只适用于展示，不能替代传输加密、存储加密和权限控制；导出接口是否脱敏应依据业务授权明确决定。

### 源码参考
- `huidiandian-common/src/main/java/com/huidiandian/common/utils/DesensitizedUtil.java`
', '0', 148, 'admin', NOW(), '', NOW(), '平台后端工具类扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'DesensitizedUtil');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT 'SQL 过滤工具', 'SqlUtil', 'advanced', 'DataAnalysis', '提供 SQL 关键字过滤与排序字段检查，降低字符串拼接进入 SQL 后的注入风险。适用于动态排序和少量必须拼接的 SQL 场景。', '### 编码（SQL 过滤工具）
- 编码：`SqlUtil`
- 分类：高级/业务组件
- 描述：提供 SQL 关键字过滤与排序字段检查，降低字符串拼接进入 SQL 后的注入风险。适用于动态排序和少量必须拼接的 SQL 场景。

### 工具定位
提供 SQL 关键字过滤与排序字段检查，降低字符串拼接进入 SQL 后的注入风险。适用于动态排序和少量必须拼接的 SQL 场景。

### 公开能力
| 方法或配置 | 说明 |
| --- | --- |
| `escapeOrderBySql(value)` | 校验排序字符与最大 500 长度，不符合规范时抛出 UtilException |
| `isValidOrderBySql(value)` | 检查排序内容是否仅含字母、数字、下划线、空格、逗号和小数点 |
| `filterKeyword(value)` | 检查 SQL_REGEX 中的危险关键字并在命中时抛出异常 |

### 使用与注意事项
业务参数必须使用 MyBatis 预编译占位符，SQL 过滤不能替代参数化查询。表名、列名等无法预编译的标识符应使用服务端白名单。

### 源码参考
- `huidiandian-common/src/main/java/com/huidiandian/common/utils/sql/SqlUtil.java`
', '0', 149, 'admin', NOW(), '', NOW(), '平台后端工具类扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'SqlUtil');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '拼音首字母工具', 'PinyinUtils', 'advanced', 'EditPen', '基于 pinyin4j 提取汉字串的小写拼音首字母，英文字符保留，并清理非单词字符。适用于名称检索、首字母索引和中文列表辅助分组。', '### 编码（拼音首字母工具）
- 编码：`PinyinUtils`
- 分类：高级/业务组件
- 描述：基于 pinyin4j 提取汉字串的小写拼音首字母，英文字符保留，并清理非单词字符。适用于名称检索、首字母索引和中文列表辅助分组。

### 工具定位
基于 pinyin4j 提取汉字串的小写拼音首字母，英文字符保留，并清理非单词字符。适用于名称检索、首字母索引和中文列表辅助分组。

### 公开能力
| 方法或配置 | 说明 |
| --- | --- |
| `getStrFirstSpell(String)` | 逐字提取中文拼音首字母并转为小写；ASCII 字符原样追加，最后通过 \\W 清理非单词字符 |
| `空值处理` | null 或纯空白输入返回空字符串 |

### 使用与注意事项
该工具只生成拼音首字母，不生成完整拼音。多音字采用 pinyin4j 返回的首个结果，不应把转换结果作为唯一业务标识；检索场景可同时保留原始中文条件。

### 源码参考
- `huidiandian-common/src/main/java/com/huidiandian/common/utils/PinyinUtils.java`
', '0', 150, 'admin', NOW(), '', NOW(), '平台后端工具类扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'PinyinUtils');

INSERT INTO sys_lc_component (component_name, component_code, category, icon, description, doc_content, status, order_num, create_by, create_time, update_by, update_time, remark, backend_type, backend_script, vue_content, ddl_script, owner_app, is_market)
SELECT '高精度数值计算', 'Arith', 'advanced', 'DataAnalysis', '使用 BigDecimal 提供加、减、乘、除及舍入计算，避免 double 直接运算带来的精度损失。适用于金额、比例、统计值和需要明确小数位数的业务计算。', '### 编码（高精度数值计算）
- 编码：`Arith`
- 分类：高级/业务组件
- 描述：使用 BigDecimal 提供加、减、乘、除及舍入计算，避免 double 直接运算带来的精度损失。适用于金额、比例、统计值和需要明确小数位数的业务计算。

### 工具定位
使用 BigDecimal 提供加、减、乘、除及舍入计算，避免 double 直接运算带来的精度损失。适用于金额、比例、统计值和需要明确小数位数的业务计算。

### 公开能力
| 方法或配置 | 说明 |
| --- | --- |
| `add(double, double)` | 高精度加法 |
| `sub(double, double)` | 高精度减法 |
| `mul(double, double)` | 高精度乘法 |
| `div(double, double)` | 使用默认精度执行除法 |
| `div(double, double, int scale)` | 按指定小数位和默认舍入方式执行除法 |
| `round(double, int scale)` | 按指定小数位进行四舍五入 |

### 使用与注意事项
金额持久化仍建议使用数据库 DECIMAL 或明确的整数最小单位；除法必须确定 scale，避免不可整除时抛出算术异常。

### 源码参考
- `huidiandian-common/src/main/java/com/huidiandian/common/utils/Arith.java`
', '0', 151, 'admin', NOW(), '', NOW(), '平台后端工具类扫描整理', 'NONE', NULL, NULL, NULL, 'main', '0'
WHERE NOT EXISTS (SELECT 1 FROM sys_lc_component WHERE component_code = 'Arith');

COMMIT;

-- 执行后核验：总数、分类分布、重复编码与空文档。
SELECT COUNT(*) AS total_components FROM sys_lc_component;
SELECT category, COUNT(*) AS component_count FROM sys_lc_component GROUP BY category ORDER BY category;
SELECT component_code, COUNT(*) AS duplicate_count FROM sys_lc_component GROUP BY component_code HAVING COUNT(*) > 1;
SELECT component_code FROM sys_lc_component WHERE status = '0' AND (description IS NULL OR description = '' OR doc_content IS NULL OR doc_content = '');