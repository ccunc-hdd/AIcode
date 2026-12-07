# -*- coding: utf-8 -*-
"""从 springdoc /v3/api-docs/all 重建并按 MCP 精简规则过滤。"""
import json
import pathlib
import re
import urllib.request

OUT = pathlib.Path(r"c:\projects\base-ry\doc\openapi\openapi.json")
METHODS = ["get", "post", "put", "delete", "patch", "head", "options", "trace"]

# 整段丢弃的前缀
DROP_PREFIXES = (
    "/ai",
    "/agent",
    "/api/agent",
    "/lowcode",  # 小写：配置台（dataService/suite/门户等）；保留 /lowCode
    "/lowCode/modelDataScope",
    "/lowCode/modelRole",
    "/lowCode/report",
    "/lowCode/sync",
    "/sysintro",
    "/business",
    "/teach",
    "/subsystem",
    "/visitor",
    "/monitor",
    "/system/app",
    "/system/visitorRegister",
    "/system/quota",
    "/system/dict",
    "/system/categoryTree",
    "/system/config",
    "/system/file/library",  # 文件库管理；保留 /system/file/upload
    "/thirdparty",
    "/debug",
    "/test",
)

# 精确丢弃的 path（首页噪声、重复路由、周边查询等）
DROP_EXACT_PATHS = {
    "/",
    "/register",
    "/getAdminRouters",
    "/getDevRouters",
    "/getGuestRouters",
    "/getUserRouters",
    "/auth/refresh",
    "/common/uploads",
    "/system/menu/batchUpdate",
    "/system/menu/treeselect",
    "/system/menu/roleMenuTreeselect/{roleId}",
    "/system/post/optionselect",
    "/system/notice/listTop",
    "/system/file/preview",
    "/system/dept/list/exclude/{id}",
    "/system/dept/tree/list",
    "/system/user/profile",
    "/system/user/profile/updatePwd",
    "/lowCode/data/{tableName}/{id}/relations/{columnName}",
    "/lowCode/data/{tableName}/{id}/relations/batch",
    "/lowCode/data/{tableName}/relateList",
    "/lowCode/data/{tableName}/relate-fields",
    "/api/lc/model/column/sort",
    "/api/lc/model/column/batchSave",
    "/api/lc/model/column/listWithParam",
    "/api/lc/model/column/getConfig",
    "/api/lc/model/column/businessSimple",
    "/api/lc/model/column/page",
    "/api/lc/flow/instanceId",
    "/api/lc/flow/getFormData",
    "/api/lc/flow/batchTaskStatus",
}

# /flow 仅保留待办/已办分页（其余 /flow/** 丢弃）
FLOW_KEEP_PATHS = {
    "/flow/execute/toDoPage",
    "/flow/execute/donePage",
}

# /system/message 白名单
MESSAGE_KEEP_PATHS = {
    "/system/message/inbox",
    "/system/message/tasks",
    "/system/message/{id}",
}

# /system/user 额外丢弃
USER_DROP_PATHS = {
    "/system/user/authRole/{id}",
    "/system/user/deptTree",
    "/system/user/authRole",
    "/system/user/profile/portalConfig",
}

# /system/role 额外丢弃
ROLE_DROP_PATHS = {
    "/system/role/optionselect",
    "/system/role/dataScope",
    "/system/role/authUser/allocatedList",
    "/system/role/deptTree/{id}",
    "/system/role/authUser/selectAll",
    "/system/role/authUser/unallocatedList",
    "/system/role/authUser/cancelAll",
    "/system/role/authUser/cancel",
}

# /api 仅保留这两类
API_KEEP_PREFIXES = ("/api/lc/flow", "/api/lc/model")

# 二进制下载（流式写出），MCP 不保留；查文件记录拿链接即可
BINARY_DOWNLOAD = re.compile(
    r"(/(download)(/|$)|attachment/download|/download/resource)",
    re.I,
)

# 硬删除 / 清理类（非逻辑删除）
HARD_DELETE = re.compile(
    r"(emptyTrash|deleteForever|deleteDraft|forceLogout|clearCache|"
    r"clean$|/clean$|deleteAllTestData|deleteTestData|"
    r"deleteReport|physical)",
    re.I,
)

# 非增改查的业务动作
DENY_ACTION = re.compile(
    r"(export|importData|importTemplate|/import|/copy|copyTemplate|"
    r"markRead|markAllRead|markReadAll|"
    r"/send$|/reply$|/forward$|/restore$|/organize|organizeMessages|"
    r"smartReply|smartAuth|completeTask|trashList|"
    r"refreshCache|ai-dev-url|dev-url|"
    r"changeTemplateStatus|"
    r"execute_2|executePost|executeGet|executeGetApp|executePostApp|"  # 由数据服务场景另行保留见下
    r"cancelTask|submitFollowup|subscribeTaskLogs|internalAsk|internalGet|internalExpire)",
    re.I,
)

# 认证 / 会话：必须保留（多端路由 / register / refresh 已在 DROP_EXACT_PATHS）
AUTH_KEEP = re.compile(
    r"^/(login|logout|getInfo|getRouters|captchaImage|captcha)(/|$)",
    re.I,
)

# 增
ALLOW_CREATE = re.compile(
    r"^(add|save|create|insert|upload|batchSave|saveDraft|addTemplate|saveSource|"
    r"saveOrUpdate|publish|submit)",
    re.I,
)

# 改（含状态变更等）
ALLOW_UPDATE = re.compile(
    r"^(edit|update|changeStatus|dataScope|resetPwd|updatePwd|updateByKey|"
    r"batchUpdate|moveFile|renameFile|editTemplate|star|markCustomized|"
    r"cancelAuthUser|cancelAuthUserAll|selectAuthUserAll|insertAuthRole|"
    r"changeOwner|changeManager|approve|reject|batchApprove|batchReject|"
    r"batchSubmit|rollback)",
    re.I,
)

# 逻辑删除
ALLOW_SOFT_DELETE = re.compile(
    r"^(remove|removeBatch|removeFile|removeTemplate|removeSource|"
    r"removeModelColumn|removeModelTable|trash$)",
    re.I,
)

# 附件/文件上传
ALLOW_UPLOAD = re.compile(r"(upload|/upload)", re.I)

# 低代码数据服务执行（查/写业务数据，MCP 核心）— 若用户只要增改查，execute 算「查/改」入口
# 按「查」保留 GET execute，按「改/增」保留 POST execute
ALLOW_DATA_SERVICE = re.compile(r"^/api/lc/data-service/", re.I)


def load(url: str):
    return json.loads(urllib.request.urlopen(url, timeout=180).read().decode("utf-8"))


def under_prefix(path: str, prefixes) -> bool:
    for pref in prefixes:
        if path == pref or path.startswith(pref + "/"):
            return True
    return False


def is_api_keep(path: str) -> bool:
    if not path.startswith("/api"):
        return True
    return under_prefix(path, API_KEEP_PREFIXES)


def keep_op(path: str, method: str, op: dict) -> bool:
    oid = op.get("operationId") or ""
    summary = op.get("summary") or ""
    blob = f"{path} {oid} {summary}"

    if path in DROP_EXACT_PATHS:
        return False
    if under_prefix(path, DROP_PREFIXES):
        return False
    if not is_api_keep(path):
        return False

    # /flow 白名单
    if path == "/flow" or path.startswith("/flow/"):
        return path in FLOW_KEEP_PATHS and method == "get"

    # /system/message 白名单
    if path == "/system/message" or path.startswith("/system/message/"):
        return path in MESSAGE_KEEP_PATHS and method == "get"

    # /system/user 额外丢弃
    if path in USER_DROP_PATHS:
        return False

    # /system/role 额外丢弃
    if path in ROLE_DROP_PATHS:
        return False

    # /lowCode/file 仅保留 upload
    if path == "/lowCode/file" or path.startswith("/lowCode/file/"):
        return "/upload" in path and method in ("post", "put")

    # 认证
    if AUTH_KEEP.search(path):
        return True

    # 二进制下载丢弃（下载只走查详情里的链接）
    if BINARY_DOWNLOAD.search(path) or BINARY_DOWNLOAD.search(oid):
        return False

    # 硬删除丢弃
    if HARD_DELETE.search(path) or HARD_DELETE.search(oid):
        return False

    # 上传保留
    if ALLOW_UPLOAD.search(path) or ALLOW_UPLOAD.search(oid):
        if method in ("post", "put"):
            return True

    # 明确拒绝的周边动作
    if DENY_ACTION.search(path) or DENY_ACTION.search(oid):
        # data-service execute 单独处理：当前 API_KEEP 已不含 data-service，这里无作用
        return False

    # 查
    if method == "get":
        return True

    # 逻辑删除
    if method == "delete":
        if ALLOW_SOFT_DELETE.search(oid) or ALLOW_SOFT_DELETE.search(summary):
            return True
        # 多数 DELETE + remove_* / {ids} 视为逻辑删除
        if "remove" in oid.lower() or re.search(r"/\{ids?\}", path, re.I):
            return True
        if oid.lower().startswith("delete") and "forever" not in oid.lower():
            # 保守：带 forever/clean 已在 HARD_DELETE；其余 DELETE 当逻辑删除保留
            return True
        return False

    if method == "post":
        if ALLOW_SOFT_DELETE.search(oid):  # e.g. trash
            return True
        if ALLOW_CREATE.search(oid) or ALLOW_CREATE.search(summary):
            return True
        # 集合根 POST 视为增：/system/user、/flow/xxx 等短路径
        segs = [s for s in path.split("/") if s]
        if len(segs) <= 3 and not re.search(
            r"(export|import|copy|send|reply|markRead)", path, re.I
        ):
            return True
        return False

    if method == "put":
        if ALLOW_UPDATE.search(oid) or ALLOW_UPDATE.search(summary):
            return True
        segs = [s for s in path.split("/") if s]
        if len(segs) <= 3:
            return True
        return False

    return False


def collect_refs(obj, acc):
    """收集对象树中的 #/components/schemas/* 引用名。"""
    if isinstance(obj, dict):
        ref = obj.get("$ref")
        if isinstance(ref, str) and ref.startswith("#/components/schemas/"):
            acc.add(ref.rsplit("/", 1)[-1])
        for v in obj.values():
            collect_refs(v, acc)
    elif isinstance(obj, list):
        for v in obj:
            collect_refs(v, acc)


def prune_unused_schemas(doc):
    """按 paths 可达 $ref 闭包清理 components.schemas，返回 (保留数, 删除数)。"""
    components = doc.get("components") or {}
    schemas = components.get("schemas")
    if not isinstance(schemas, dict) or not schemas:
        return 0, 0

    roots = set()
    collect_refs(doc.get("paths"), roots)

    keep = set()
    stack = list(roots)
    while stack:
        name = stack.pop()
        if name in keep:
            continue
        keep.add(name)
        sch = schemas.get(name)
        if sch is None:
            continue
        nested = set()
        collect_refs(sch, nested)
        for n in nested:
            if n not in keep:
                stack.append(n)

    before = len(schemas)
    components["schemas"] = {k: schemas[k] for k in sorted(keep) if k in schemas}
    doc["components"] = components
    after = len(components["schemas"])
    return after, before - after


def strip_schema_meta(obj):
    """去掉 title/description/format，减小 schema 体积。"""
    if isinstance(obj, dict):
        obj.pop("title", None)
        obj.pop("description", None)
        obj.pop("format", None)
        for v in obj.values():
            strip_schema_meta(v)
    elif isinstance(obj, list):
        for v in obj:
            strip_schema_meta(v)


def slim_operations(doc):
    """去掉 tags；响应只留 200 描述（平台统一 AjaxResult，MCP 不依赖响应 schema）。"""
    for _path, item in (doc.get("paths") or {}).items():
        for m, op in list(item.items()):
            if not isinstance(op, dict) or m.lower() not in METHODS:
                continue
            op.pop("tags", None)
            op["responses"] = {"200": {"description": "OK"}}


def dump_doc(doc):
    """紧凑写出，利于 MCP 上下文体积。"""
    OUT.write_text(
        json.dumps(doc, ensure_ascii=False, separators=(",", ":")) + "\n",
        encoding="utf-8",
    )


def count_ops(paths):
    n = 0
    for item in paths.values():
        for m, op in item.items():
            if m.lower() in METHODS and isinstance(op, dict):
                n += 1
    return n


def write_index(doc):
    """根据精简后的 openapi.json 重写 INDEX.md（含 tags 信息，从 operationId/path 重建）。"""
    index_path = OUT.parent / "INDEX.md"
    ops = []
    by_prefix = {}
    for path, item in (doc.get("paths") or {}).items():
        for m in METHODS:
            op = item.get(m)
            if not isinstance(op, dict):
                continue
            oid = op.get("operationId") or ""
            summary = op.get("summary") or oid
            ops.append((m.upper(), path, summary, oid))
            pref = "/" + (path.strip("/").split("/")[0] if path.strip("/") else "")
            by_prefix[pref] = by_prefix.get(pref, 0) + 1

    lines = [
        "# OpenAPI 接口索引",
        "",
        f"来源：`openapi.json`（paths={len(doc.get('paths') or {})}，operations={len(ops)}）",
        "",
        "## 按路径前缀汇总",
        "",
        "| 前缀 | 数量 |",
        "|---|---:|",
    ]
    for pref, cnt in sorted(by_prefix.items(), key=lambda x: (-x[1], x[0])):
        lines.append(f"| `{pref}` | {cnt} |")
    lines += ["", "## 明细", "", "| Method | Path | Summary |", "|---|---|---|"]
    for method, path, summary, _oid in sorted(ops, key=lambda x: (x[1], x[0])):
        lines.append(f"| {method} | `{path}` | {summary} |")
    lines.append("")
    index_path.write_text("\n".join(lines), encoding="utf-8")


def filter_paths(doc, tp_ops=None):
    """按 keep_op 过滤 paths，返回 (new_paths, kept, removed)。"""
    tp_ops = tp_ops or set()
    new_paths = {}
    kept = removed = 0
    for path, item in (doc.get("paths") or {}).items():
        kept_item = {}
        for m, op in item.items():
            ml = m.lower()
            if ml not in METHODS or not isinstance(op, dict):
                continue
            if (path, ml) in tp_ops:
                removed += 1
                continue
            if keep_op(path, ml, op):
                kept_item[m] = op
                kept += 1
            else:
                removed += 1
        if kept_item:
            new_paths[path] = kept_item
    return new_paths, kept, removed


def finalize_doc(doc):
    """结构瘦身 + schema 清理 + 写出 + 索引。"""
    slim_operations(doc)
    schemas = (doc.get("components") or {}).get("schemas") or {}
    strip_schema_meta(schemas)
    kept_s, removed_s = prune_unused_schemas(doc)
    dump_doc(doc)
    write_index(doc)
    return kept_s, removed_s


def compress_existing():
    """不连后端：对现有 openapi.json 再过滤周边接口并结构压缩。"""
    doc = json.loads(OUT.read_text(encoding="utf-8"))
    new_paths, kept, removed = filter_paths(doc)
    doc["paths"] = new_paths
    kept_s, removed_s = finalize_doc(doc)
    print(
        "ops kept",
        kept,
        "removed",
        removed,
        "paths",
        len(new_paths),
        "schemas kept",
        kept_s,
        "removed",
        removed_s,
        "bytes",
        OUT.stat().st_size,
    )


def prune_existing():
    """不连后端，仅对现有 openapi.json 清理未引用 schema。"""
    doc = json.loads(OUT.read_text(encoding="utf-8"))
    kept_s, removed_s = prune_unused_schemas(doc)
    dump_doc(doc)
    print("schemas kept", kept_s, "removed", removed_s, "bytes", OUT.stat().st_size)


def main():
    all_doc = load("http://localhost:8080/v3/api-docs/all")
    try:
        tp = load("http://localhost:8080/v3/api-docs/thirdparty")
        tp_ops = set()
        for path, item in tp.get("paths", {}).items():
            for m, op in item.items():
                if m.lower() in METHODS and isinstance(op, dict):
                    tp_ops.add((path, m.lower()))
    except Exception:
        tp_ops = set()

    new_paths, kept, removed = filter_paths(all_doc, tp_ops)
    all_doc["paths"] = new_paths
    all_doc["servers"] = [
        {"url": "http://localhost:8080", "description": "本地后端直接访问地址"},
        {"url": "http://localhost:81/dev-api", "description": "前端开发代理网关地址"},
    ]
    kept_s, removed_s = finalize_doc(all_doc)

    by = {}
    for path, item in new_paths.items():
        pref = "/" + (path.strip("/").split("/")[0] if path.strip("/") else "")
        for m in METHODS:
            if isinstance(item.get(m), dict):
                by[pref] = by.get(pref, 0) + 1
    print("kept", kept, "removed", removed, "paths", len(new_paths), "ops", count_ops(new_paths))
    print("schemas kept", kept_s, "removed", removed_s, "bytes", OUT.stat().st_size)
    for k, c in sorted(by.items(), key=lambda x: (-x[1], x[0])):
        print(f"{c:3}  {k}")

    samples = [
        "/login",
        "/getInfo",
        "/getRouters",
        "/system/user/{id}",
        "/system/file/upload",
        "/system/file/library/list",
        "/lowCode/data/{tableName}/{ids}",
        "/api/lc/flow/submit",
        "/getAdminRouters",
        "/system/app/list",
    ]
    print("---sample---")
    for s in samples:
        hit = s in new_paths
        methods = []
        if hit:
            methods = [m.upper() for m in METHODS if isinstance(new_paths[s].get(m), dict)]
        print(("Y" if hit else "N"), s, ",".join(methods))


if __name__ == "__main__":
    import sys

    if len(sys.argv) > 1 and sys.argv[1] in ("--prune-only", "prune"):
        prune_existing()
    elif len(sys.argv) > 1 and sys.argv[1] in ("--slim", "slim", "--compress"):
        compress_existing()
    else:
        main()
