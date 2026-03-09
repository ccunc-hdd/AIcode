package com.huidiandian.lowcode.utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * AMIS 页面 Schema 模板类
 * <p>
 * 通用化重构版本：接收转换后的 Map 配置，不再依赖实体类定义。
 */
public class AmisSchemaTemplates {

        /** 支持远程数据源配置的组件类型 */
        public static final Set<String> REMOTE_DATA_COMPONENTS = Collections.unmodifiableSet(
                        new HashSet<>(Arrays.asList(
                                        "select", "nested-select", "chained-select", "checkboxes", "radios",
                                        "input-tree",
                                        "input-tag", "list-select", "button-group-select", "picker", "transfer",
                                        "transfer-picker", "tabs-transfer")));

        /** 支持日期格式化配置的组件类型 */
        public static final Set<String> DATE_FORMAT_COMPONENTS = Collections.unmodifiableSet(
                        new HashSet<>(Arrays.asList("input-date", "input-date-range")));

        /** 支持上传配置的组件类型 */
        public static final Set<String> UPLOAD_COMPONENTS = Collections.unmodifiableSet(
                        new HashSet<>(Arrays.asList("input-file", "input-image")));

        private AmisSchemaTemplates() {
                throw new IllegalStateException("Utility class");
        }

        // ─── 公开入口方法 ────────────────────────────────────────────────────────

        public static Map<String, Object> getListPageSchema(Object modelId, String categoryType,
                        List<Map<String, Object>> queryColumns, List<Map<String, Object>> columns) {
                return buildListPage(modelId, categoryType, queryColumns, columns).build();
        }

        public static Map<String, Object> getAddPageSchema(Object modelId, List<Map<String, Object>> columns) {
                return buildAddPage(modelId, columns).build();
        }

        public static Map<String, Object> getEditPageSchema(Object modelId, List<Map<String, Object>> columns) {
                return buildEditPage(modelId, columns).build();
        }

        public static Map<String, Object> getViewPageSchema(Object modelId, List<Map<String, Object>> columns) {
                return buildViewPage(modelId, columns).build();
        }

        public static Map<String, Object> getFormPageSchema(Object modelId, List<Map<String, Object>> columns) {
                return buildFormPage(modelId, columns).build();
        }

        // ─── 页面顶级包裹构建 ───────────────────────────────────────────────────

        private static AmisNode buildFormPage(Object modelId, List<Map<String, Object>> columns) {
                return node("page")
                                .set("id", id())
                                .set("title", "")
                                .set("regions", items("body"))
                                .set("body", buildForm(columns));
        }

        private static AmisNode buildListPage(Object modelId, String categoryType,
                        List<Map<String, Object>> queryColumns, List<Map<String, Object>> columns) {
                return node("page")
                                .set("id", id())
                                .set("title", "列表页")
                                .set("body", items(buildCrud2(modelId, queryColumns, columns)))
                                .set("aside", items(buildAsideTree(categoryType)))
                                .set("regions", items("body", "aside"))
                                .set("asideSticky", false)
                                .set("asidePosition", "left")
                                .set("asideResizor", true)
                                .set("asideMinWidth", 300)
                                .set("asideMaxWidth", 500)
                                .set("wrapperCustomStyle", node().set(".cxd-Page-aside", node().set("width", "300px")))
                                .set("pullRefresh", node().set("disabled", true))
                                .set("onEvent", node().set("init",
                                                node().set("weight", 0).set("actions", new ArrayList<>())))
                                .set("definitions", new HashMap<>());
        }

        private static AmisNode buildAddPage(Object modelId, List<Map<String, Object>> columns) {
                return node("page")
                                .set("id", id())
                                .set("title", "新增数据")
                                .set("body", items(buildAddForm(modelId, columns, false)))
                                .set("initApi", fullApi("", "get"));
        }

        private static AmisNode buildEditPage(Object modelId, List<Map<String, Object>> columns) {
                return node("page")
                                .set("id", id())
                                .set("title", "编辑数据")
                                .set("body", items(buildEditForm(modelId, columns, false)))
                                .set("initApi", fullApi("", "get"));
        }

        private static AmisNode buildViewPage(Object modelId, List<Map<String, Object>> columns) {
                return node("page")
                                .set("id", id())
                                .set("title", "查看数据")
                                .set("body", items(buildViewForm(modelId, columns)))
                                .set("initApi", fullApi("", "get"));
        }

        // ─── 核心组件构建 ────────────────────────────────────────────────────────

        private static AmisNode buildCrud2(Object modelId,
                        List<Map<String, Object>> queryColumns, List<Map<String, Object>> columns) {
                return node("crud2")
                                .set("id", "u:aecbd2dc0f02")
                                .set("mode", "table2")
                                .set("dsType", "api")
                                .set("syncLocation", true)
                                .set("selectable", true)
                                .set("multiple", true)
                                .set("primaryField", "id")
                                .set("loadType", "pagination")
                                .set("api", fullApi("/lowCode/data/" + modelId + "/list", "get"))
                                .set("filter", buildTableFilter(queryColumns))
                                .set("headerToolbar", buildTableHeaderToolbar(modelId, columns))
                                .set("footerToolbar", buildTableFooterToolbar())
                                .set("columns", buildTableColumns(modelId, columns))
                                .set("editorSetting",
                                                node().set("mock",
                                                                node().set("enable", false).set("maxDisplayRows", 5)))
                                .set("showHeader", true);
        }

        private static AmisNode buildTableFilter(List<Map<String, Object>> columns) {
                List<Object> filterItems = new ArrayList<>();
                if (columns != null) {
                        for (Map<String, Object> col : columns) {
                                // 默认所有传入的查询列构件都应该被渲染
                                filterItems.add(buildComponentFromSpec(col, false, true));
                        }
                }

                if (filterItems.isEmpty()) {
                        filterItems.add(node("input-text").set("placeholder", "搜索...").set("name", "keyword").set("id",
                                        id()));
                }

                return node("form")
                                .set("id", "u:dc88773f77b6")
                                .set("mode", "normal")
                                .set("title", "")
                                .set("columnCount", 3)
                                .set("feat", "Insert")
                                .set("behavior", items("SimpleQuery"))
                                .set("clearValueOnHidden", true)
                                .set("labelAlign", "left")
                                .set("body", filterItems)
                                .set("actions", items(
                                                node("reset").set("label", "重置").set("id", id()),
                                                node("submit").set("label", "查询").set("level", "primary")
                                                                .set("id", id())
                                                                .set("disabledOnAction", false)));
        }

        private static List<Object> buildTableHeaderToolbar(Object modelId,
                        List<Map<String, Object>> columns) {
                AmisNode leftSide = node("container")
                                .set("id", id())
                                .set("align", "left")
                                .set("behavior", items("Insert", "BulkEdit", "BulkDelete"))
                                .set("wrapperBody", false)
                                .set("style", node().set("flexGrow", 1).set("flex", "1 1 auto").set("display", "flex")
                                                .set("flexDirection", "row").set("justifyContent", "flex-start"))
                                .set("body", items(buildAddButton(modelId, columns),
                                                buildBulkDeleteButton(modelId)));

                return items(
                                node("flex")
                                                .set("id", id())
                                                .set("direction", "row")
                                                .set("justify", "flex-start")
                                                .set("alignItems", "stretch")
                                                .set("style", node().set("position", "static").set("flexWrap",
                                                                "nowrap"))
                                                .set("items", items(leftSide)));
        }

        private static List<Object> buildTableFooterToolbar() {
                AmisNode pagination = node("pagination")
                                .set("id", id())
                                .set("behavior", "Pagination")
                                .set("layout", items("total", "perPage", "pager"))
                                .set("perPage", 10)
                                .set("perPageAvailable", items(10, 20, 50, 100))
                                .set("align", "right");

                AmisNode container = node("container")
                                .set("id", id())
                                .set("align", "right")
                                .set("wrapperBody", false)
                                .set("style", node().set("flexGrow", 1).set("justifyContent", "flex-end").set("display",
                                                "flex"))
                                .set("body", items(pagination));

                return items(
                                node("flex")
                                                .set("id", id())
                                                .set("direction", "row")
                                                .set("justify", "flex-start")
                                                .set("style", node().set("position", "static"))
                                                .set("items", items(container)));
        }

        private static List<Object> buildTableColumns(Object modelId,
                        List<Map<String, Object>> columns) {
                List<Object> tableColumns = new ArrayList<>();
                if (columns != null) {
                        for (Map<String, Object> col : columns) {
                                tableColumns.add(buildComponentFromSpec(col, true, true));
                        }
                }

                if (tableColumns.isEmpty()) {
                        tableColumns.add(buildStaticColumn("input-text", "标题", "title", id()));
                }

                tableColumns.add(buildOperationColumn(modelId, columns));
                return tableColumns;
        }

        /**
         * 从转换后的 Map 配置构建组件
         */
        private static AmisNode buildComponentFromSpec(Map<String, Object> spec, boolean isStatic, boolean isQuery) {
                String type = (String) spec.getOrDefault("type", "input-text");
                AmisNode comp = node(type);

                // 复制所有属性到组件中
                for (Map.Entry<String, Object> entry : spec.entrySet()) {
                        if (!entry.getKey().startsWith("_")) { // 过滤内部控制字段
                                comp.set(entry.getKey(), entry.getValue());
                        }
                }

                if (!spec.containsKey("id")) {
                        comp.set("id", id());
                }

                if (isStatic) {
                        comp.set("static", true).set("placeholder", "-").set("disabled", true);
                } else if (isQuery) {
                        comp.set("placeholder", spec.get("label")).set("label", "");
                        comp.remove("required");

                        if (DATE_FORMAT_COMPONENTS.contains(type)) {
                                comp.set("type", "input-date-range");
                                comp.set("startPlaceholder", spec.get("label") + "开始时间").set("endPlaceholder",
                                                spec.get("label") + "结束时间");
                        } else if (!REMOTE_DATA_COMPONENTS.contains(type)) {
                                comp.set("type", "input-text");
                        }
                }
                if (isStatic && isQuery && UPLOAD_COMPONENTS.contains(type)) {
                        comp.set("type", "each").set("items", items(
                                        node("link").set("href", "${item.url}").set("body", "${item.name}").set("blank",
                                                        true)));
                }
                return comp;
        }

        private static AmisNode buildAsideTree(String categoryType) {
                return node("input-tree")
                                .set("id", "u:0e7e6996079c")
                                .set("name", "tree")
                                .set("label", false)
                                .set("source", "/system/categoryTree/tree?categoryType=" + categoryType)
                                .set("labelField", "name")
                                .set("valueField", "id")
                                .set("multiple", false)
                                .set("hideRoot", true)
                                .set("showIcon", true)
                                .set("initiallyOpen", true)
                                .set("clearable", false)
                                .set("nodeBehavior", items("check"))
                                .set("onEvent", node().set("itemClick", node().set("actions", items(
                                                node().set("actionType", "setValue")
                                                                .set("componentId", "u:dc88773f77b6")
                                                                .set("args", node().set("value", node().set(
                                                                                "category_id",
                                                                                "${event.data.item.id}"))),
                                                node().set("actionType", "submit").set("componentId", "u:dc88773f77b6")
                                                                .set("outputVar", "submitResult")))))
                                .set("wrapperCustomStyle",
                                                node().set("root", node().set("height", "100%"))
                                                                .set(".cxd-TreeControl", node()
                                                                                .set("height", "100% !important")
                                                                                .set("--Tree-max-height", "\"100%\"")));
        }

        // ─── 具体操作按钮及其弹窗构建 ────────────────────────────────────────────────

        private static AmisNode buildAddButton(Object modelId,
                        List<Map<String, Object>> columns) {
                return node("button")
                                .set("id", id())
                                .set("label", "新增")
                                .set("level", "primary")
                                .set("className", "m-r-xs")
                                .set("behavior", "Insert")
                                .set("onEvent", node().set("click", node().set("actions", items(
                                                node().set("actionType", "dialog").set("dialog",
                                                                buildAddDialog(modelId, columns))))));
        }

        private static AmisNode buildAddDialog(Object modelId,
                        List<Map<String, Object>> columns) {
                AmisNode form = buildAddForm(modelId, columns, true);
                return node("dialog")
                                .set("id", id())
                                .set("title", "新增数据")
                                .set("size", "md")
                                .set("body", items(form))
                                .set("showCloseButton", true)
                                .set("closeOnOutside", false)
                                .set("draggable", false);
        }

        private static AmisNode buildBulkDeleteButton(Object modelId) {
                return node("button")
                                .set("id", id())
                                .set("label", "批量删除")
                                .set("level", "danger")
                                .set("behavior", "BulkDelete")
                                .set("confirmText", "确认要批量删除数据「${JOIN(ARRAYMAP(selectedItems, item => item.id), ',')}」")
                                .set("disabledOn", "${selectedItems != null && selectedItems.length < 1}")
                                .set("onEvent", node().set("click", node().set("actions", items(
                                                node().set("actionType", "ajax").set("api",
                                                                fullApi("/lowCode/data/" + modelId + "/${ids}",
                                                                                "delete")),
                                                node().set("actionType", "search").set("groupType", "component")
                                                                .set("componentId", "u:aecbd2dc0f02")))));
        }

        private static AmisNode buildOperationColumn(Object modelId,
                        List<Map<String, Object>> columns) {
                return node("operation")
                                .set("title", "操作")
                                .set("id", id())
                                .set("buttons", items(
                                                buildViewDialogButton(modelId, columns),
                                                buildEditDialogButton(modelId, columns),
                                                buildStartFlowButton(modelId),
                                                buildSingleDeleteButton(modelId)));
        }

        private static AmisNode buildStartFlowButton(Object modelId) {
                return node("button")
                                .set("label", "发起流程")
                                .set("level", "link")
                                .set("behavior", "Ajax")
                                .set("id", id())
                                .set("className", "m-r-xs text-primary")
                                .set("confirmText", "确认要为当前数据发起流程吗？")
                                .set("onEvent", node().set("click", node().set("actions", items(
                                                node().set("actionType", "ajax").set("api",
                                                                node().set("method", "post")
                                                                                .set("url", "/api/lc/flow/start")
                                                                                .set("data", node().set("modelId",
                                                                                                modelId).set("recordId",
                                                                                                                "${id}"))),
                                                node().set("actionType", "search").set("groupType", "component")
                                                                .set("componentId", "u:aecbd2dc0f02")))));
        }

        private static AmisNode buildViewDialogButton(Object modelId,
                        List<Map<String, Object>> columns) {
                AmisNode form = buildViewForm(modelId, columns);
                return node("button")
                                .set("label", "查看").set("level", "link").set("behavior", "View")
                                .set("id", id())
                                .set("onEvent", node().set("click", node().set("actions", items(
                                                node().set("actionType", "dialog").set("dialog",
                                                                node("dialog").set("id", id())
                                                                                .set("title", "查看数据").set("size", "md")
                                                                                .set("body", items(form)))))));
        }

        private static AmisNode buildEditDialogButton(Object modelId,
                        List<Map<String, Object>> columns) {
                AmisNode form = buildEditForm(modelId, columns, true);
                return node("button")
                                .set("label", "编辑").set("level", "link").set("behavior", "Edit")
                                .set("id", id())
                                .set("onEvent", node().set("click", node().set("actions", items(
                                                node().set("actionType", "dialog").set("dialog",
                                                                node("dialog").set("id", id())
                                                                                .set("title", "编辑数据").set("size", "md")
                                                                                .set("body", items(form)))))));
        }

        private static AmisNode buildSingleDeleteButton(Object modelId) {
                return node("button")
                                .set("label", "删除").set("level", "link").set("behavior", "Delete")
                                .set("id", id())
                                .set("className", "m-r-xs text-danger")
                                .set("confirmText", "确认要删除数据预")
                                .set("onEvent", node().set("click", node().set("actions", items(
                                                node().set("actionType", "ajax").set("api",
                                                                fullApi("/lowCode/data/" + modelId + "/${id}",
                                                                                "delete")),
                                                node().set("actionType", "search").set("groupType", "component")
                                                                .set("componentId", "u:aecbd2dc0f02")))));
        }

        // ─── 表单构建逻辑 ────────────────────────────────────────────────────────

        private static List<Object> buildForm(List<Map<String, Object>> columns) {
                return buildFormBody(columns, "edit");
        }

        private static AmisNode buildAddForm(Object modelId, List<Map<String, Object>> columns, boolean isSearch) {
                return node("form")
                                .set("id", id())
                                .set("mode", "flex")
                                .set("title", "")
                                .set("labelAlign", "top")
                                .set("dsType", "api")
                                .set("feat", "Insert")
                                .set("api", fullApi("/lowCode/data/" + modelId, "post"))
                                .set("body", buildFormBody(columns, "insert"))
                                .set("actions", buildFormActions(false))
                                .set("resetAfterSubmit", true)
                                .set("onEvent", buildFormSubmitSuccEvent(isSearch));
        }

        private static AmisNode buildEditForm(Object modelId, List<Map<String, Object>> columns, boolean isSearch) {
                return node("form")
                                .set("id", id())
                                .set("mode", "flex")
                                .set("title", "")
                                .set("labelAlign", "top")
                                .set("dsType", "api")
                                .set("feat", "Edit")
                                .set("initApi", fullApi("/lowCode/data/" + modelId + "/${id}", "get"))
                                .set("api", fullApi("/lowCode/data/" + modelId + "/${id}", "put"))
                                .set("body", buildFormBody(columns, "edit"))
                                .set("actions", buildFormActions(false))
                                .set("onEvent", buildFormSubmitSuccEvent(isSearch));
        }

        private static AmisNode buildViewForm(Object modelId, List<Map<String, Object>> columns) {
                return node("form")
                                .set("id", id())
                                .set("mode", "flex")
                                .set("title", "")
                                .set("labelAlign", "top")
                                .set("dsType", "api")
                                .set("feat", "View")
                                .set("static", true)
                                .set("initApi", fullApi("/lowCode/data/" + modelId + "/${id}", "get"))
                                .set("body", buildFormBody(columns, "detail"))
                                .set("actions", buildFormActions(true));
        }

        private static List<Object> buildFormBody(List<Map<String, Object>> columns, String feat) {
                List<Object> body = new ArrayList<>();
                if (columns != null) {
                        for (Map<String, Object> col : columns) {
                                body.add(buildComponentFromSpec(col, "detail".equals(feat), false));
                        }
                }

                if (body.isEmpty()) {
                        body.add(node("input-text").set("label", "标题").set("name", "title").set("id", id()));
                }

                return body;
        }

        private static List<Object> buildFormActions(boolean isStatic) {
                return items(
                                node("button").set("actionType", "cancel").set("label", isStatic ? "关闭" : "取消"),
                                node("button").set("actionType", "submit").set("label", "提交").set("level", "primary")
                                                .set("visible", !isStatic));
        }

        private static AmisNode buildFormSubmitSuccEvent(boolean isSearch) {
                AmisNode node = node();
                if (isSearch) {
                        node.set("actionType", "search").set("groupType", "component")
                                        .set("componentId", "u:aecbd2dc0f02");
                }
                return node().set("submitSucc", node().set("actions", items(node)));
        }

        // ─── 工具与内部类 ────────────────────────────────────────────────────────

        private static AmisNode buildStaticColumn(String type, String label, String name, String id) {
                return node(type).set("label", label).set("name", name).set("id", id).set("static", true)
                                .set("placeholder", label).set("source", "").set("labelField", "")
                                .set("valueField", "");
        }

        private static AmisNode node(String type) {
                return new AmisNode(type);
        }

        private static AmisNode node() {
                return new AmisNode();
        }

        public static String id() {
                return "u:" + UUID.randomUUID().toString().substring(0, 12).replace("-", "");
        }

        private static List<Object> items(Object... items) {
                List<Object> list = new ArrayList<>();
                for (Object item : items) {
                        if (item instanceof AmisNode) {
                                list.add(((AmisNode) item).build());
                        } else {
                                list.add(item);
                        }
                }
                return list;
        }

        public static String fullApi(String url, String method) {
                return method.toLowerCase() + ":" + url;
        }

        private static class AmisNode {
                private final Map<String, Object> data = new HashMap<>();

                public AmisNode() {
                }

                public AmisNode(String type) {
                        data.put("type", type);
                }

                public AmisNode set(String key, Object value) {
                        if (value instanceof AmisNode) {
                                data.put(key, ((AmisNode) value).build());
                        } else if (value instanceof List) {
                                List<Object> processedList = new ArrayList<>();
                                for (Object o : (List<?>) value) {
                                        if (o instanceof AmisNode) {
                                                processedList.add(((AmisNode) o).build());
                                        } else {
                                                processedList.add(o);
                                        }
                                }
                                data.put(key, processedList);
                        } else {
                                data.put(key, value);
                        }
                        return this;
                }

                public AmisNode remove(String key) {
                        data.remove(key);
                        return this;
                }

                public Map<String, Object> build() {
                        return data;
                }
        }
}
