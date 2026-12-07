# OpenAPI 规范

`openapi.json` 从运行中后端 springdoc（`/v3/api-docs/all`）导出后，按 MCP 场景精简。

## 保留规则

- **增 / 改 / 查**：各模块仅保留创建、更新、查询类 operation
- **附件上传**：保留（如 `/system/file/upload`）
- **下载**：不保留流式下载接口；通过查询接口返回的文件链接使用
- **逻辑删除**：保留（如 `DELETE .../{ids}`、`remove*`、`trash`）；硬删除/清空回收站等不保留
- **认证**：保留 login / getInfo / getRouters / captcha 等

## 排除范围

- 包/路径：`thirdparty`、`/ai/**`、`/agent/**`、`/lowcode/**`（小写配置台；保留 `/lowCode/**`）
- `/lowCode` 去掉：`modelDataScope`、`modelRole`、`report`、`sync`；`file` 仅保留 `upload`
- 整段去掉：`/sysintro`、`/business`、`/teach`、`/subsystem`、`/visitor`、`/monitor`
- `/api` 仅保留：`/api/lc/flow/**`、`/api/lc/model/**`
- `/flow` 仅保留：`/flow/execute/toDoPage`、`/flow/execute/donePage`
- `/system` 去掉：`app`、`visitorRegister`、`quota`、`dict`、`categoryTree`、`config`
- `/system/message` 仅保留：`inbox`、`tasks`、`{id}`
- `/system/user` 去掉：`authRole`、`authRole/{id}`、`deptTree`、`profile/portalConfig`
- `/system/role` 去掉：`optionselect`、`dataScope`、`deptTree/{id}`、`authUser/*`
- 周边动作：export/import/copy、发信回复、标已读、refreshCache 等
- 再砍周边：首页 `/`、多端 `get*Routers`、`register`、`auth/refresh`、菜单树/岗位下拉、部门树与 exclude、个人中心、文件预览/文件库、关联查询、模型字段辅助查询、流程辅助查询；上传仅保留单文件接口
- **schema**：写回前按 `paths` 的 `$ref` 闭包清理 `components.schemas`；去掉响应体 content（统一 AjaxResult）、tags、schema 的 title/description/format
- **格式**：写出为紧凑 JSON（无缩进），减小 MCP 上下文体积；人工查阅用 `INDEX.md`

## 重新导出

1. 启动后端（`http://localhost:8080`）
2. 执行：`python doc/openapi/rebuild_openapi.py`（需本机后端已启动）
3. 仅清理死 schema：`python doc/openapi/rebuild_openapi.py --prune-only`
4. 对现有文件再过滤+结构压缩（不连后端）：`python doc/openapi/rebuild_openapi.py --slim`
5. 修改 `springdoc.group-configs` 后需先重启后端再导出

相关配置：`huidiandian-admin/src/main/resources/application.yml` → `springdoc.group-configs`
（`paths-to-exclude: /ai/**,/agent/**`；`packages-to-exclude: com.huidiandian.thirdparty,com.huidiandian.ai`）

`swagger-annotations-jakarta` 需与 springdoc 自带 `swagger-core-jakarta` 对齐（当前 `2.2.38`）。
