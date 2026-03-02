package com.huidiandian.lowcode.utils;

import java.util.Map;
import java.util.UUID;
import java.util.List;

/**
 * AMIS 页面 Schema 模板类
 */
public class AmisSchemaTemplates {

    public static final Map<String, Object> ADD_FORM_SCHEMA_MAP = Map.ofEntries(
            Map.entry("type", "form"),
            Map.entry("id", generateAmisId()),
            Map.entry("title", "表单"),
            Map.entry("mode", "flex"),
            Map.entry("labelAlign", "top"),
            Map.entry("dsType", "api"),
            Map.entry("feat", "Insert"),
            Map.entry("body", List.of(
                    Map.of(
                            "name", "title",
                            "label", "标题",
                            "row", 0,
                            "type", "input-text",
                            "id", generateAmisId()),
                    Map.ofEntries(
                            Map.entry("name", "category_id"),
                            Map.entry("label", "类别"),
                            Map.entry("row", 1),
                            Map.entry("type", "nested-select"),
                            Map.entry("onlyChildren", true),
                            Map.entry("id", generateAmisId()),
                            Map.entry("searchable", false),
                            Map.entry("onlyLeaf", false),
                            Map.entry("multiple", false),
                            Map.entry("source", Map.of(
                                    "url", "url",
                                    "method", "get",
                                    "requestAdaptor", "",
                                    "adaptor", "",
                                    "messages", Map.of())),
                            Map.entry("labelField", "node_name"),
                            Map.entry("valueField", "node_value")),
                    Map.ofEntries(
                            Map.entry("name", "attachment"),
                            Map.entry("label", "附件"),
                            Map.entry("row", 2),
                            Map.entry("type", "input-file"),
                            Map.entry("autoUpload", true),
                            Map.entry("proxy", true),
                            Map.entry("uploadType", "fileReceptor"),
                            Map.entry("id", generateAmisId()),
                            Map.entry("btnLabel", "文件上传"),
                            Map.entry("multiple", false),
                            Map.entry("useChunk", false),
                            Map.entry("accept", ""),
                            Map.entry("drag", false),
                            Map.entry("receiver", Map.of(
                                    "url", "url",
                                    "method", "post",
                                    "requestAdaptor", "",
                                    "adaptor", "",
                                    "messages", Map.of()))),
                    Map.of(
                            "name", "summary",
                            "label", "摘要",
                            "row", 3,
                            "type", "textarea",
                            "id", generateAmisId()))),
            Map.entry("actions", List.of(
                    Map.of(
                            "type", "button",
                            "label", "取消",
                            "onEvent", Map.of(
                                    "click", Map.of(
                                            "actions", List.of(
                                                    Map.of(
                                                            "actionType", "cancel",
                                                            "componentId", generateAmisId())))),
                            "level", "default",
                            "id", generateAmisId()),
                    Map.of(
                            "type", "button",
                            "label", "重置",
                            "onEvent", Map.of(
                                    "click", Map.of(
                                            "actions", List.of(
                                                    Map.of(
                                                            "actionType", "reset",
                                                            "componentId", generateAmisId())))),
                            "level", "default",
                            "id", generateAmisId()),
                    Map.of(
                            "type", "button",
                            "label", "提交",
                            "onEvent", Map.of(
                                    "click", Map.of(
                                            "actions", List.of(
                                                    Map.of(
                                                            "actionType", "submit",
                                                            "componentId", generateAmisId())))),
                            "level", "primary",
                            "id", generateAmisId()))),
            Map.entry("resetAfterSubmit", true),
            Map.entry("api", Map.of(
                    "url", "http://",
                    "method", "get")));
    public static final Map<String, Object> EDIT_FORM_SCHEMA_MAP = Map.of(
            "type", "page",
            "title", "修改页",
            "body", List.of(
                    Map.ofEntries(
                            Map.entry("id", generateAmisId()),
                            Map.entry("type", "form"),
                            Map.entry("title", "表单"),
                            Map.entry("mode", "flex"),
                            Map.entry("labelAlign", "top"),
                            Map.entry("dsType", "api"),
                            Map.entry("feat", "Edit"),
                            Map.entry("body", List.of(
                                    Map.of(
                                            "name", "title",
                                            "label", "标题",
                                            "row", 0,
                                            "type", "input-text",
                                            "id", generateAmisId()),
                                    Map.ofEntries(
                                            Map.entry("name", "categoryId"),
                                            Map.entry("label", "类别"),
                                            Map.entry("row", 1),
                                            Map.entry("type", "nested-select"),
                                            Map.entry("onlyChildren", true),
                                            Map.entry("id", generateAmisId()),
                                            Map.entry("searchable", false),
                                            Map.entry("onlyLeaf", false),
                                            Map.entry("multiple", false),
                                            Map.entry("source", Map.of(
                                                    "url", "url",
                                                    "method", "get",
                                                    "requestAdaptor", "",
                                                    "adaptor", "",
                                                    "messages", Map.of())),
                                            Map.entry("labelField", "node_name"),
                                            Map.entry("valueField", "node_value")),
                                    Map.ofEntries(
                                            Map.entry("name", "attachment"),
                                            Map.entry("label", "附件"),
                                            Map.entry("row", 2),
                                            Map.entry("type", "input-file"),
                                            Map.entry("autoUpload", true),
                                            Map.entry("proxy", true),
                                            Map.entry("uploadType", "fileReceptor"),
                                            Map.entry("id", generateAmisId()),
                                            Map.entry("btnLabel", "文件上传"),
                                            Map.entry("multiple", false),
                                            Map.entry("useChunk", false),
                                            Map.entry("accept", ""),
                                            Map.entry("drag", false),
                                            Map.entry("receiver", Map.of(
                                                    "url", "url",
                                                    "method", "post",
                                                    "requestAdaptor", "",
                                                    "adaptor", "",
                                                    "messages", Map.of()))),
                                    Map.of(
                                            "name", "summary",
                                            "label", "摘要",
                                            "row", 3,
                                            "type", "textarea",
                                            "id", generateAmisId()))),
                            Map.entry("actions", List.of(
                                    Map.of(
                                            "type", "button",
                                            "label", "提交",
                                            "onEvent", Map.of(
                                                    "click", Map.of(
                                                            "actions", List.of(
                                                                    Map.of(
                                                                            "actionType", "submit",
                                                                            "componentId", generateAmisId())))),
                                            "level", "primary",
                                            "id", generateAmisId()))),
                            Map.entry("resetAfterSubmit", true),
                            Map.entry("initApi", "http://"),
                            Map.entry("api", Map.of(
                                    "url", "http://",
                                    "method", "get")),
                            Map.entry("submitOnChange", false))),
            "id", generateAmisId(),
            "asideResizor", false,
            "pullRefresh", Map.of(
                    "disabled", true),
            "aside", List.of(),
            "onEvent", Map.of(
                    "init", Map.of(
                            "weight", 0,
                            "actions", List.of())),
            "regions", List.of(
                    "body"));
    public static final Map<String, Object> VIEW_FORM_SCHEMA_MAP = Map.of(
            "type", "page",
            "title", "查看页",
            "body", List.of(
                    Map.ofEntries(
                            Map.entry("id", generateAmisId()),
                            Map.entry("type", "form"),
                            Map.entry("title", "表单"),
                            Map.entry("mode", "flex"),
                            Map.entry("labelAlign", "top"),
                            Map.entry("dsType", "api"),
                            Map.entry("feat", "View"),
                            Map.entry("body", List.of(
                                    Map.of(
                                            "name", "title",
                                            "label", "标题",
                                            "row", 0,
                                            "type", "input-text",
                                            "id", generateAmisId()),
                                    Map.ofEntries(
                                            Map.entry("name", "categoryId"),
                                            Map.entry("label", "类别"),
                                            Map.entry("row", 1),
                                            Map.entry("type", "nested-select"),
                                            Map.entry("onlyChildren", true),
                                            Map.entry("id", generateAmisId()),
                                            Map.entry("searchable", false),
                                            Map.entry("onlyLeaf", false),
                                            Map.entry("multiple", false),
                                            Map.entry("source", Map.of(
                                                    "url", "url",
                                                    "method", "get",
                                                    "requestAdaptor", "",
                                                    "adaptor", "",
                                                    "messages", Map.of())),
                                            Map.entry("labelField", "node_name"),
                                            Map.entry("valueField", "node_value")),
                                    Map.ofEntries(
                                            Map.entry("name", "attachment"),
                                            Map.entry("label", "附件"),
                                            Map.entry("row", 2),
                                            Map.entry("type", "input-file"),
                                            Map.entry("autoUpload", true),
                                            Map.entry("proxy", true),
                                            Map.entry("uploadType", "fileReceptor"),
                                            Map.entry("id", generateAmisId()),
                                            Map.entry("btnLabel", "文件上传"),
                                            Map.entry("multiple", false),
                                            Map.entry("useChunk", false),
                                            Map.entry("accept", ""),
                                            Map.entry("drag", false),
                                            Map.entry("receiver", Map.of(
                                                    "url", "url",
                                                    "method", "post",
                                                    "requestAdaptor", "",
                                                    "adaptor", "",
                                                    "messages", Map.of()))),
                                    Map.of(
                                            "name", "summary",
                                            "label", "摘要",
                                            "row", 3,
                                            "type", "textarea",
                                            "id", generateAmisId()))),
                            Map.entry("actions", List.of()),
                            Map.entry("resetAfterSubmit", true),
                            Map.entry("initApi", Map.of(
                                    "method", "post",
                                    "url", "http://",
                                    "requestAdaptor", "",
                                    "adaptor", "",
                                    "messages", Map.of())),
                            Map.entry("submitOnChange", false),
                            Map.entry("static", true))),
            "id", generateAmisId(),
            "asideResizor", false,
            "pullRefresh", Map.of(
                    "disabled", true),
            "aside", List.of(),
            "onEvent", Map.of(
                    "init", Map.of(
                            "weight", 0,
                            "actions", List.of())),
            "regions", List.of(
                    "body"));
    public static final Map<String, Object> LIST_PAGE_SCHEMA_MAP = Map.ofEntries(
            Map.entry("type", "page"),
            Map.entry("title", "列表页"),
            Map.entry("body", List.of(
                    Map.ofEntries(
                            Map.entry("id", generateAmisId()),
                            Map.entry("type", "crud2"),
                            Map.entry("mode", "table2"),
                            Map.entry("dsType", "api"),
                            Map.entry("syncLocation", true),
                            Map.entry("selectable", true),
                            Map.entry("multiple", true),
                            Map.entry("primaryField", "id"),
                            Map.entry("loadType", "pagination"),
                            Map.entry("api", Map.of(
                                    "url", "/lowCode/data/4/list",
                                    "method", "get",
                                    "requestAdaptor", "",
                                    "adaptor", "",
                                    "messages", Map.of())),
                            Map.entry("filter", Map.ofEntries(
                                    Map.entry("type", "form"),
                                    Map.entry("title", "条件查询"),
                                    Map.entry("mode", "inline"),
                                    Map.entry("columnCount", 3),
                                    Map.entry("clearValueOnHidden", true),
                                    Map.entry("behavior", List.of()),
                                    Map.entry("body", List.of(
                                            Map.of(
                                                    "type", "input-text",
                                                    "label", "标题",
                                                    "name", "title",
                                                    "id", generateAmisId()))),
                                    Map.entry("actions", List.of(
                                            Map.of(
                                                    "type", "reset",
                                                    "label", "重置",
                                                    "id", generateAmisId()),
                                            Map.of(
                                                    "type", "submit",
                                                    "label", "查询",
                                                    "level", "primary",
                                                    "id", generateAmisId(),
                                                    "disabledOnAction", false))),
                                    Map.entry("id", generateAmisId()),
                                    Map.entry("feat", "Insert"),
                                    Map.entry("visible", true))),
                            Map.entry("headerToolbar", List.of(
                                    Map.of(
                                            "type", "flex",
                                            "direction", "row",
                                            "justify", "flex-start",
                                            "alignItems", "stretch",
                                            "style", Map.of(
                                                    "position", "static"),
                                            "items", List.of(
                                                    Map.of(
                                                            "type", "container",
                                                            "align", "left",
                                                            "behavior", List.of(
                                                                    "Insert",
                                                                    "BulkEdit",
                                                                    "BulkDelete"),
                                                            "body", List.of(
                                                                    Map.of(
                                                                            "type", "button",
                                                                            "label", "新增",
                                                                            "level", "primary",
                                                                            "className", "m-r-xs",
                                                                            "behavior", "Insert",
                                                                            "visibleOn",
                                                                            "${_lc_permissions.canAdd == 1}",
                                                                            "onEvent", Map.of(
                                                                                    "click", Map.of(
                                                                                            "actions", List.of(
                                                                                                    Map.of(
                                                                                                            "actionType",
                                                                                                            "dialog",
                                                                                                            "dialog",
                                                                                                            Map.ofEntries(
                                                                                                                    Map.entry(
                                                                                                                            "type",
                                                                                                                            "dialog"),
                                                                                                                    Map.entry(
                                                                                                                            "title",
                                                                                                                            "新增数据"),
                                                                                                                    Map.entry(
                                                                                                                            "body",
                                                                                                                            List.of(
                                                                                                                                    Map.ofEntries(
                                                                                                                                            Map.entry(
                                                                                                                                                    "id",
                                                                                                                                                    generateAmisId()),
                                                                                                                                            Map.entry(
                                                                                                                                                    "type",
                                                                                                                                                    "form"),
                                                                                                                                            Map.entry(
                                                                                                                                                    "title",
                                                                                                                                                    "新增数据"),
                                                                                                                                            Map.entry(
                                                                                                                                                    "mode",
                                                                                                                                                    "flex"),
                                                                                                                                            Map.entry(
                                                                                                                                                    "labelAlign",
                                                                                                                                                    "top"),
                                                                                                                                            Map.entry(
                                                                                                                                                    "dsType",
                                                                                                                                                    "api"),
                                                                                                                                            Map.entry(
                                                                                                                                                    "feat",
                                                                                                                                                    "Insert"),
                                                                                                                                            Map.entry(
                                                                                                                                                    "body",
                                                                                                                                                    List.of(
                                                                                                                                                            Map.of(
                                                                                                                                                                    "type",
                                                                                                                                                                    "input-text",
                                                                                                                                                                    "label",
                                                                                                                                                                    "标题",
                                                                                                                                                                    "name",
                                                                                                                                                                    "title",
                                                                                                                                                                    "row",
                                                                                                                                                                    0,
                                                                                                                                                                    "id",
                                                                                                                                                                    generateAmisId()),
                                                                                                                                                            Map.ofEntries(
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "type",
                                                                                                                                                                            "input-file"),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "label",
                                                                                                                                                                            "附件"),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "autoUpload",
                                                                                                                                                                            true),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "proxy",
                                                                                                                                                                            true),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "uploadType",
                                                                                                                                                                            "fileReceptor"),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "name",
                                                                                                                                                                            "attachment"),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "row",
                                                                                                                                                                            1),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "id",
                                                                                                                                                                            generateAmisId()),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "btnLabel",
                                                                                                                                                                            "文件上传"),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "multiple",
                                                                                                                                                                            false),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "useChunk",
                                                                                                                                                                            false),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "accept",
                                                                                                                                                                            ""),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "drag",
                                                                                                                                                                            false),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "colSize",
                                                                                                                                                                            "1")),
                                                                                                                                                            Map.ofEntries(
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "type",
                                                                                                                                                                            "nested-select"),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "label",
                                                                                                                                                                            "类别"),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "name",
                                                                                                                                                                            "category_id"),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "onlyChildren",
                                                                                                                                                                            true),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "row",
                                                                                                                                                                            2),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "id",
                                                                                                                                                                            generateAmisId()),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "searchable",
                                                                                                                                                                            false),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "onlyLeaf",
                                                                                                                                                                            false),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "multiple",
                                                                                                                                                                            false),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "source",
                                                                                                                                                                            Map.of(
                                                                                                                                                                                    "url",
                                                                                                                                                                                    "/system/categoryTree/tree?categoryType=module_type",
                                                                                                                                                                                    "method",
                                                                                                                                                                                    "get",
                                                                                                                                                                                    "requestAdaptor",
                                                                                                                                                                                    "",
                                                                                                                                                                                    "adaptor",
                                                                                                                                                                                    "",
                                                                                                                                                                                    "messages",
                                                                                                                                                                                    Map.of())),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "labelField",
                                                                                                                                                                            "name"),
                                                                                                                                                                    Map.entry(
                                                                                                                                                                            "valueField",
                                                                                                                                                                            "id")),
                                                                                                                                                            Map.of(
                                                                                                                                                                    "type",
                                                                                                                                                                    "textarea",
                                                                                                                                                                    "label",
                                                                                                                                                                    "摘要",
                                                                                                                                                                    "name",
                                                                                                                                                                    "summary",
                                                                                                                                                                    "row",
                                                                                                                                                                    3,
                                                                                                                                                                    "id",
                                                                                                                                                                    generateAmisId(),
                                                                                                                                                                    "minRows",
                                                                                                                                                                    3,
                                                                                                                                                                    "maxRows",
                                                                                                                                                                    20,
                                                                                                                                                                    "colSize",
                                                                                                                                                                    "1"))),
                                                                                                                                            Map.entry(
                                                                                                                                                    "resetAfterSubmit",
                                                                                                                                                    true),
                                                                                                                                            Map.entry(
                                                                                                                                                    "actions",
                                                                                                                                                    List.of(
                                                                                                                                                            Map.of(
                                                                                                                                                                    "type",
                                                                                                                                                                    "button",
                                                                                                                                                                    "actionType",
                                                                                                                                                                    "cancel",
                                                                                                                                                                    "label",
                                                                                                                                                                    "取消"),
                                                                                                                                                            Map.of(
                                                                                                                                                                    "type",
                                                                                                                                                                    "button",
                                                                                                                                                                    "actionType",
                                                                                                                                                                    "submit",
                                                                                                                                                                    "label",
                                                                                                                                                                    "提交",
                                                                                                                                                                    "level",
                                                                                                                                                                    "primary"))),
                                                                                                                                            Map.entry(
                                                                                                                                                    "onEvent",
                                                                                                                                                    Map.of(
                                                                                                                                                            "submitSucc",
                                                                                                                                                            Map.of(
                                                                                                                                                                    "actions",
                                                                                                                                                                    List.of(
                                                                                                                                                                            Map.of(
                                                                                                                                                                                    "actionType",
                                                                                                                                                                                    "search",
                                                                                                                                                                                    "groupType",
                                                                                                                                                                                    "component",
                                                                                                                                                                                    "componentId",
                                                                                                                                                                                    "u:aecbd2dc0f02"))))),
                                                                                                                                            Map.entry(
                                                                                                                                                    "api",
                                                                                                                                                    Map.of(
                                                                                                                                                            "url",
                                                                                                                                                            "/lowCode/data/4",
                                                                                                                                                            "method",
                                                                                                                                                            "post"))))),
                                                                                                                    Map.entry(
                                                                                                                            "size",
                                                                                                                            "md"),
                                                                                                                    Map.entry(
                                                                                                                            "actions",
                                                                                                                            List.of(
                                                                                                                                    Map.of(
                                                                                                                                            "type",
                                                                                                                                            "button",
                                                                                                                                            "actionType",
                                                                                                                                            "cancel",
                                                                                                                                            "label",
                                                                                                                                            "取消",
                                                                                                                                            "id",
                                                                                                                                            generateAmisId()),
                                                                                                                                    Map.of(
                                                                                                                                            "type",
                                                                                                                                            "button",
                                                                                                                                            "actionType",
                                                                                                                                            "submit",
                                                                                                                                            "label",
                                                                                                                                            "提交",
                                                                                                                                            "level",
                                                                                                                                            "primary",
                                                                                                                                            "id",
                                                                                                                                            generateAmisId(),
                                                                                                                                            "disabledOnAction",
                                                                                                                                            false,
                                                                                                                                            "onEvent",
                                                                                                                                            Map.of(
                                                                                                                                                    "click",
                                                                                                                                                    Map.of(
                                                                                                                                                            "weight",
                                                                                                                                                            0,
                                                                                                                                                            "actions",
                                                                                                                                                            List.of(
                                                                                                                                                                    Map.of(
                                                                                                                                                                            "ignoreError",
                                                                                                                                                                            false,
                                                                                                                                                                            "outputVar",
                                                                                                                                                                            "submitResult",
                                                                                                                                                                            "actionType",
                                                                                                                                                                            "submit",
                                                                                                                                                                            "componentId",
                                                                                                                                                                            "u:d4ce6b41d075",
                                                                                                                                                                            "args",
                                                                                                                                                                            Map.of()))))))),
                                                                                                                    Map.entry(
                                                                                                                            "actionType",
                                                                                                                            "dialog"),
                                                                                                                    Map.entry(
                                                                                                                            "id",
                                                                                                                            generateAmisId()),
                                                                                                                    Map.entry(
                                                                                                                            "showCloseButton",
                                                                                                                            true),
                                                                                                                    Map.entry(
                                                                                                                            "closeOnOutside",
                                                                                                                            false),
                                                                                                                    Map.entry(
                                                                                                                            "closeOnEsc",
                                                                                                                            false),
                                                                                                                    Map.entry(
                                                                                                                            "showErrorMsg",
                                                                                                                            true),
                                                                                                                    Map.entry(
                                                                                                                            "showLoading",
                                                                                                                            true),
                                                                                                                    Map.entry(
                                                                                                                            "draggable",
                                                                                                                            false),
                                                                                                                    Map.entry(
                                                                                                                            "withDefaultData",
                                                                                                                            false),
                                                                                                                    Map.entry(
                                                                                                                            "dataMapSwitch",
                                                                                                                            false)))))),
                                                                            "id", generateAmisId(),
                                                                            "disabledOnAction", false),
                                                                    Map.ofEntries(
                                                                            Map.entry("type", "button"),
                                                                            Map.entry("label", "批量删除"),
                                                                            Map.entry("behavior", "BulkDelete"),
                                                                            Map.entry("level", "danger"),
                                                                            Map.entry("className", "m-r-xs"),
                                                                            Map.entry("visibleOn",
                                                                                    "${_lc_permissions.canDelete == 1}"),
                                                                            Map.entry("confirmText",
                                                                                    "确认要批量删除数据「${JOIN(ARRAYMAP(selectedItems, item => item.id), ',')}」"),
                                                                            Map.entry("disabledOn",
                                                                                    "${selectedItems != null && selectedItems.length < 1}"),
                                                                            Map.entry("onEvent", Map.of(
                                                                                    "click", Map.of(
                                                                                            "actions", List.of(
                                                                                                    Map.of(
                                                                                                            "actionType",
                                                                                                            "ajax",
                                                                                                            "outputVar",
                                                                                                            "responseResult",
                                                                                                            "options",
                                                                                                            Map.of(),
                                                                                                            "api",
                                                                                                            Map.of(
                                                                                                                    "url",
                                                                                                                    "/lowCode/data/4/${ids}",
                                                                                                                    "method",
                                                                                                                    "delete",
                                                                                                                    "requestAdaptor",
                                                                                                                    "",
                                                                                                                    "adaptor",
                                                                                                                    "",
                                                                                                                    "messages",
                                                                                                                    Map.of())),
                                                                                                    Map.of(
                                                                                                            "actionType",
                                                                                                            "search",
                                                                                                            "groupType",
                                                                                                            "component",
                                                                                                            "componentId",
                                                                                                            "u:aecbd2dc0f02"))))),
                                                                            Map.entry("id", generateAmisId()),
                                                                            Map.entry("disabledOnAction", false))),
                                                            "wrapperBody", false,
                                                            "style", Map.of(
                                                                    "flexGrow", 1,
                                                                    "flex", "1 1 auto",
                                                                    "position", "static",
                                                                    "display", "flex",
                                                                    "flexDirection", "row",
                                                                    "flexWrap", "nowrap",
                                                                    "alignItems", "stretch",
                                                                    "justifyContent", "flex-start"),
                                                            "id", generateAmisId(),
                                                            "isFixedHeight", false),
                                                    Map.of(
                                                            "type", "container",
                                                            "align", "right",
                                                            "behavior", List.of(
                                                                    "FuzzyQuery"),
                                                            "body", List.of(),
                                                            "wrapperBody", false,
                                                            "style", Map.of(
                                                                    "flexGrow", 1,
                                                                    "flex", "1 1 auto",
                                                                    "position", "static",
                                                                    "display", "flex",
                                                                    "flexDirection", "row",
                                                                    "flexWrap", "nowrap",
                                                                    "alignItems", "stretch",
                                                                    "justifyContent", "flex-end"),
                                                            "id", generateAmisId(),
                                                            "isFixedHeight", false)),
                                            "id", generateAmisId()))),
                            Map.entry("footerToolbar", List.of(
                                    Map.of(
                                            "type", "flex",
                                            "direction", "row",
                                            "justify", "flex-start",
                                            "alignItems", "stretch",
                                            "style", Map.of(
                                                    "position", "static"),
                                            "items", List.of(
                                                    Map.of(
                                                            "type", "container",
                                                            "align", "left",
                                                            "body", List.of(),
                                                            "wrapperBody", false,
                                                            "style", Map.of(
                                                                    "flexGrow", 1,
                                                                    "flex", "1 1 auto",
                                                                    "position", "static",
                                                                    "display", "flex",
                                                                    "flexDirection", "row",
                                                                    "flexWrap", "nowrap",
                                                                    "alignItems", "stretch",
                                                                    "justifyContent", "flex-start"),
                                                            "id", generateAmisId(),
                                                            "isFixedHeight", false),
                                                    Map.of(
                                                            "type", "container",
                                                            "align", "right",
                                                            "body", List.of(
                                                                    Map.of(
                                                                            "type", "pagination",
                                                                            "behavior", "Pagination",
                                                                            "layout", List.of(
                                                                                    "total",
                                                                                    "perPage",
                                                                                    "pager"),
                                                                            "perPage", 10,
                                                                            "perPageAvailable", List.of(
                                                                                    10,
                                                                                    20,
                                                                                    50,
                                                                                    100),
                                                                            "align", "right",
                                                                            "id", generateAmisId())),
                                                            "wrapperBody", false,
                                                            "style", Map.of(
                                                                    "flexGrow", 1,
                                                                    "flex", "1 1 auto",
                                                                    "position", "static",
                                                                    "display", "flex",
                                                                    "flexDirection", "row",
                                                                    "flexWrap", "nowrap",
                                                                    "alignItems", "stretch",
                                                                    "justifyContent", "flex-end"),
                                                            "id", generateAmisId(),
                                                            "isFixedHeight", false)),
                                            "id", generateAmisId()))),
                            Map.entry("columns", List.of(
                                    Map.of(
                                            "type", "input-text",
                                            "label", "标题",
                                            "name", "title",
                                            "title", "标题",
                                            "id", generateAmisId(),
                                            "placeholder", "-",
                                            "static", true),
                                    Map.ofEntries(
                                            Map.entry("type", "nested-select"),
                                            Map.entry("label", "类别"),
                                            Map.entry("name", "category_id"),
                                            Map.entry("onlyChildren", true),
                                            Map.entry("title", "类别"),
                                            Map.entry("id", generateAmisId()),
                                            Map.entry("placeholder", "-"),
                                            Map.entry("searchable", false),
                                            Map.entry("onlyLeaf", false),
                                            Map.entry("multiple", false),
                                            Map.entry("static", true),
                                            Map.entry("source", Map.of(
                                                    "url", "/system/categoryTree/tree?categoryType=module_type",
                                                    "method", "get",
                                                    "requestAdaptor", "",
                                                    "adaptor", "",
                                                    "messages", Map.of())),
                                            Map.entry("labelField", "name"),
                                            Map.entry("valueField", "id")),
                                    Map.of(
                                            "type", "textarea",
                                            "label", "摘要",
                                            "name", "summary",
                                            "title", "摘要",
                                            "id", generateAmisId(),
                                            "placeholder", "-",
                                            "minRows", 3,
                                            "maxRows", 20,
                                            "static", true),
                                    Map.of(
                                            "type", "operation",
                                            "title", "操作",
                                            "buttons", List.of(
                                                    Map.of(
                                                            "type", "button",
                                                            "label", "查看",
                                                            "level", "link",
                                                            "behavior", "View",
                                                            "onEvent", Map.of(
                                                                    "click", Map.of(
                                                                            "actions", List.of(
                                                                                    Map.of(
                                                                                            "actionType", "dialog",
                                                                                            "dialog", Map.ofEntries(
                                                                                                    Map.entry("type",
                                                                                                            "dialog"),
                                                                                                    Map.entry("title",
                                                                                                            "查看数据"),
                                                                                                    Map.entry("body",
                                                                                                            List.of(
                                                                                                                    Map.ofEntries(
                                                                                                                            Map.entry(
                                                                                                                                    "id",
                                                                                                                                    generateAmisId()),
                                                                                                                            Map.entry(
                                                                                                                                    "type",
                                                                                                                                    "form"),
                                                                                                                            Map.entry(
                                                                                                                                    "title",
                                                                                                                                    "查看数据"),
                                                                                                                            Map.entry(
                                                                                                                                    "mode",
                                                                                                                                    "flex"),
                                                                                                                            Map.entry(
                                                                                                                                    "labelAlign",
                                                                                                                                    "top"),
                                                                                                                            Map.entry(
                                                                                                                                    "dsType",
                                                                                                                                    "api"),
                                                                                                                            Map.entry(
                                                                                                                                    "feat",
                                                                                                                                    "View"),
                                                                                                                            Map.entry(
                                                                                                                                    "body",
                                                                                                                                    List.of()),
                                                                                                                            Map.entry(
                                                                                                                                    "static",
                                                                                                                                    true),
                                                                                                                            Map.entry(
                                                                                                                                    "actions",
                                                                                                                                    List.of(
                                                                                                                                            Map.of(
                                                                                                                                                    "type",
                                                                                                                                                    "button",
                                                                                                                                                    "actionType",
                                                                                                                                                    "cancel",
                                                                                                                                                    "label",
                                                                                                                                                    "关闭"))),
                                                                                                                            Map.entry(
                                                                                                                                    "onEvent",
                                                                                                                                    Map.of(
                                                                                                                                            "submitSucc",
                                                                                                                                            Map.of(
                                                                                                                                                    "actions",
                                                                                                                                                    List.of(
                                                                                                                                                            Map.of(
                                                                                                                                                                    "actionType",
                                                                                                                                                                    "search",
                                                                                                                                                                    "groupType",
                                                                                                                                                                    "component",
                                                                                                                                                                    "componentId",
                                                                                                                                                                    "u:aecbd2dc0f02")))))),
                                                                                                                    Map.of(
                                                                                                                            "type",
                                                                                                                            "input-text",
                                                                                                                            "label",
                                                                                                                            "标题",
                                                                                                                            "name",
                                                                                                                            "title",
                                                                                                                            "id",
                                                                                                                            generateAmisId(),
                                                                                                                            "static",
                                                                                                                            true),
                                                                                                                    Map.ofEntries(
                                                                                                                            Map.entry(
                                                                                                                                    "type",
                                                                                                                                    "input-file"),
                                                                                                                            Map.entry(
                                                                                                                                    "label",
                                                                                                                                    "附件"),
                                                                                                                            Map.entry(
                                                                                                                                    "autoUpload",
                                                                                                                                    true),
                                                                                                                            Map.entry(
                                                                                                                                    "proxy",
                                                                                                                                    true),
                                                                                                                            Map.entry(
                                                                                                                                    "uploadType",
                                                                                                                                    "fileReceptor"),
                                                                                                                            Map.entry(
                                                                                                                                    "name",
                                                                                                                                    "attachment"),
                                                                                                                            Map.entry(
                                                                                                                                    "id",
                                                                                                                                    generateAmisId()),
                                                                                                                            Map.entry(
                                                                                                                                    "btnLabel",
                                                                                                                                    "文件上传"),
                                                                                                                            Map.entry(
                                                                                                                                    "multiple",
                                                                                                                                    false),
                                                                                                                            Map.entry(
                                                                                                                                    "useChunk",
                                                                                                                                    false),
                                                                                                                            Map.entry(
                                                                                                                                    "accept",
                                                                                                                                    ""),
                                                                                                                            Map.entry(
                                                                                                                                    "drag",
                                                                                                                                    false),
                                                                                                                            Map.entry(
                                                                                                                                    "disabled",
                                                                                                                                    true)),
                                                                                                                    Map.ofEntries(
                                                                                                                            Map.entry(
                                                                                                                                    "type",
                                                                                                                                    "nested-select"),
                                                                                                                            Map.entry(
                                                                                                                                    "label",
                                                                                                                                    "类别"),
                                                                                                                            Map.entry(
                                                                                                                                    "name",
                                                                                                                                    "category_id"),
                                                                                                                            Map.entry(
                                                                                                                                    "onlyChildren",
                                                                                                                                    true),
                                                                                                                            Map.entry(
                                                                                                                                    "id",
                                                                                                                                    generateAmisId()),
                                                                                                                            Map.entry(
                                                                                                                                    "searchable",
                                                                                                                                    false),
                                                                                                                            Map.entry(
                                                                                                                                    "onlyLeaf",
                                                                                                                                    false),
                                                                                                                            Map.entry(
                                                                                                                                    "multiple",
                                                                                                                                    false),
                                                                                                                            Map.entry(
                                                                                                                                    "source",
                                                                                                                                    Map.of(
                                                                                                                                            "url",
                                                                                                                                            "/system/categoryTree/tree?categoryType=module_type",
                                                                                                                                            "method",
                                                                                                                                            "get",
                                                                                                                                            "requestAdaptor",
                                                                                                                                            "",
                                                                                                                                            "adaptor",
                                                                                                                                            "",
                                                                                                                                            "messages",
                                                                                                                                            Map.of())),
                                                                                                                            Map.entry(
                                                                                                                                    "labelField",
                                                                                                                                    "name"),
                                                                                                                            Map.entry(
                                                                                                                                    "valueField",
                                                                                                                                    "id"),
                                                                                                                            Map.entry(
                                                                                                                                    "static",
                                                                                                                                    true)),
                                                                                                                    Map.of(
                                                                                                                            "type",
                                                                                                                            "textarea",
                                                                                                                            "label",
                                                                                                                            "摘要",
                                                                                                                            "name",
                                                                                                                            "summary",
                                                                                                                            "id",
                                                                                                                            generateAmisId(),
                                                                                                                            "minRows",
                                                                                                                            3,
                                                                                                                            "maxRows",
                                                                                                                            20,
                                                                                                                            "static",
                                                                                                                            true))),
                                                                                                    Map.entry("size",
                                                                                                            "md"),
                                                                                                    Map.entry("actions",
                                                                                                            List.of(
                                                                                                                    Map.of(
                                                                                                                            "type",
                                                                                                                            "button",
                                                                                                                            "actionType",
                                                                                                                            "cancel",
                                                                                                                            "label",
                                                                                                                            "关闭",
                                                                                                                            "id",
                                                                                                                            generateAmisId()))),
                                                                                                    Map.entry(
                                                                                                            "actionType",
                                                                                                            "dialog"),
                                                                                                    Map.entry("id",
                                                                                                            generateAmisId()),
                                                                                                    Map.entry(
                                                                                                            "showCloseButton",
                                                                                                            true),
                                                                                                    Map.entry(
                                                                                                            "closeOnOutside",
                                                                                                            false),
                                                                                                    Map.entry(
                                                                                                            "closeOnEsc",
                                                                                                            false),
                                                                                                    Map.entry(
                                                                                                            "showErrorMsg",
                                                                                                            true),
                                                                                                    Map.entry(
                                                                                                            "showLoading",
                                                                                                            true),
                                                                                                    Map.entry(
                                                                                                            "draggable",
                                                                                                            false)))))),
                                                            "id", generateAmisId(),
                                                            "disabledOnAction", false),
                                                    Map.of(
                                                            "type", "button",
                                                            "label", "编辑",
                                                            "level", "link",
                                                            "behavior", "Edit",
                                                            "visibleOn", "${_lc_permissions.canEdit == 1}",
                                                            "onEvent", Map.of(
                                                                    "click", Map.of(
                                                                            "actions", List.of(
                                                                                    Map.of(
                                                                                            "actionType", "dialog",
                                                                                            "dialog", Map.ofEntries(
                                                                                                    Map.entry("type",
                                                                                                            "dialog"),
                                                                                                    Map.entry("title",
                                                                                                            "编辑数据"),
                                                                                                    Map.entry("body",
                                                                                                            List.of(
                                                                                                                    Map.ofEntries(
                                                                                                                            Map.entry(
                                                                                                                                    "id",
                                                                                                                                    generateAmisId()),
                                                                                                                            Map.entry(
                                                                                                                                    "type",
                                                                                                                                    "form"),
                                                                                                                            Map.entry(
                                                                                                                                    "title",
                                                                                                                                    "表单"),
                                                                                                                            Map.entry(
                                                                                                                                    "mode",
                                                                                                                                    "flex"),
                                                                                                                            Map.entry(
                                                                                                                                    "labelAlign",
                                                                                                                                    "top"),
                                                                                                                            Map.entry(
                                                                                                                                    "dsType",
                                                                                                                                    "api"),
                                                                                                                            Map.entry(
                                                                                                                                    "feat",
                                                                                                                                    "Edit"),
                                                                                                                            Map.entry(
                                                                                                                                    "body",
                                                                                                                                    List.of(
                                                                                                                                            Map.of(
                                                                                                                                                    "name",
                                                                                                                                                    "title",
                                                                                                                                                    "label",
                                                                                                                                                    "标题",
                                                                                                                                                    "row",
                                                                                                                                                    0,
                                                                                                                                                    "type",
                                                                                                                                                    "input-text",
                                                                                                                                                    "id",
                                                                                                                                                    generateAmisId()),
                                                                                                                                            Map.of(
                                                                                                                                                    "name",
                                                                                                                                                    "attachement",
                                                                                                                                                    "label",
                                                                                                                                                    "附件",
                                                                                                                                                    "row",
                                                                                                                                                    1,
                                                                                                                                                    "type",
                                                                                                                                                    "input-file",
                                                                                                                                                    "id",
                                                                                                                                                    generateAmisId()),
                                                                                                                                            Map.ofEntries(
                                                                                                                                                    Map.entry(
                                                                                                                                                            "type",
                                                                                                                                                            "nested-select"),
                                                                                                                                                    Map.entry(
                                                                                                                                                            "label",
                                                                                                                                                            "类别"),
                                                                                                                                                    Map.entry(
                                                                                                                                                            "name",
                                                                                                                                                            "category_id"),
                                                                                                                                                    Map.entry(
                                                                                                                                                            "onlyChildren",
                                                                                                                                                            true),
                                                                                                                                                    Map.entry(
                                                                                                                                                            "row",
                                                                                                                                                            2),
                                                                                                                                                    Map.entry(
                                                                                                                                                            "id",
                                                                                                                                                            generateAmisId()),
                                                                                                                                                    Map.entry(
                                                                                                                                                            "searchable",
                                                                                                                                                            false),
                                                                                                                                                    Map.entry(
                                                                                                                                                            "onlyLeaf",
                                                                                                                                                            false),
                                                                                                                                                    Map.entry(
                                                                                                                                                            "multiple",
                                                                                                                                                            false),
                                                                                                                                                    Map.entry(
                                                                                                                                                            "source",
                                                                                                                                                            Map.of(
                                                                                                                                                                    "url",
                                                                                                                                                                    "/system/categoryTree/tree?categoryType=module_type",
                                                                                                                                                                    "method",
                                                                                                                                                                    "get")),
                                                                                                                                                    Map.entry(
                                                                                                                                                            "labelField",
                                                                                                                                                            "name"),
                                                                                                                                                    Map.entry(
                                                                                                                                                            "valueField",
                                                                                                                                                            "id")),
                                                                                                                                            Map.of(
                                                                                                                                                    "name",
                                                                                                                                                    "summary",
                                                                                                                                                    "label",
                                                                                                                                                    "摘要",
                                                                                                                                                    "row",
                                                                                                                                                    3,
                                                                                                                                                    "type",
                                                                                                                                                    "textarea",
                                                                                                                                                    "id",
                                                                                                                                                    generateAmisId(),
                                                                                                                                                    "minRows",
                                                                                                                                                    3,
                                                                                                                                                    "maxRows",
                                                                                                                                                    20))),
                                                                                                                            Map.entry(
                                                                                                                                    "resetAfterSubmit",
                                                                                                                                    true),
                                                                                                                            Map.entry(
                                                                                                                                    "actions",
                                                                                                                                    List.of(
                                                                                                                                            Map.of(
                                                                                                                                                    "type",
                                                                                                                                                    "button",
                                                                                                                                                    "label",
                                                                                                                                                    "取消",
                                                                                                                                                    "onEvent",
                                                                                                                                                    Map.of(
                                                                                                                                                            "click",
                                                                                                                                                            Map.of(
                                                                                                                                                                    "actions",
                                                                                                                                                                    List.of(
                                                                                                                                                                            Map.of(
                                                                                                                                                                                    "actionType",
                                                                                                                                                                                    "cancel",
                                                                                                                                                                                    "componentId",
                                                                                                                                                                                    "u:75b071f222b5")))),
                                                                                                                                                    "level",
                                                                                                                                                    "default"),
                                                                                                                                            Map.of(
                                                                                                                                                    "type",
                                                                                                                                                    "button",
                                                                                                                                                    "label",
                                                                                                                                                    "提交",
                                                                                                                                                    "onEvent",
                                                                                                                                                    Map.of(
                                                                                                                                                            "click",
                                                                                                                                                            Map.of(
                                                                                                                                                                    "actions",
                                                                                                                                                                    List.of(
                                                                                                                                                                            Map.of(
                                                                                                                                                                                    "actionType",
                                                                                                                                                                                    "submit",
                                                                                                                                                                                    "componentId",
                                                                                                                                                                                    "u:75b071f222b5")))),
                                                                                                                                                    "level",
                                                                                                                                                    "primary"))),
                                                                                                                            Map.entry(
                                                                                                                                    "onEvent",
                                                                                                                                    Map.of(
                                                                                                                                            "submitSucc",
                                                                                                                                            Map.of(
                                                                                                                                                    "actions",
                                                                                                                                                    List.of(
                                                                                                                                                            Map.of(
                                                                                                                                                                    "actionType",
                                                                                                                                                                    "search",
                                                                                                                                                                    "groupType",
                                                                                                                                                                    "component",
                                                                                                                                                                    "componentId",
                                                                                                                                                                    "u:aecbd2dc0f02"))))),
                                                                                                                            Map.entry(
                                                                                                                                    "api",
                                                                                                                                    Map.of(
                                                                                                                                            "url",
                                                                                                                                            "/lowCode/data/4/${id}",
                                                                                                                                            "method",
                                                                                                                                            "put",
                                                                                                                                            "requestAdaptor",
                                                                                                                                            "",
                                                                                                                                            "adaptor",
                                                                                                                                            "",
                                                                                                                                            "messages",
                                                                                                                                            Map.of())),
                                                                                                                            Map.entry(
                                                                                                                                    "initApi",
                                                                                                                                    Map.of(
                                                                                                                                            "url",
                                                                                                                                            "/lowCode/data/4/${id}",
                                                                                                                                            "method",
                                                                                                                                            "get"))))),
                                                                                                    Map.entry("size",
                                                                                                            "md"),
                                                                                                    Map.entry("actions",
                                                                                                            List.of(
                                                                                                                    Map.of(
                                                                                                                            "type",
                                                                                                                            "button",
                                                                                                                            "actionType",
                                                                                                                            "cancel",
                                                                                                                            "label",
                                                                                                                            "取消",
                                                                                                                            "id",
                                                                                                                            generateAmisId()),
                                                                                                                    Map.of(
                                                                                                                            "type",
                                                                                                                            "button",
                                                                                                                            "actionType",
                                                                                                                            "submit",
                                                                                                                            "label",
                                                                                                                            "提交",
                                                                                                                            "level",
                                                                                                                            "primary",
                                                                                                                            "id",
                                                                                                                            generateAmisId(),
                                                                                                                            "disabledOnAction",
                                                                                                                            false,
                                                                                                                            "onEvent",
                                                                                                                            Map.of(
                                                                                                                                    "click",
                                                                                                                                    Map.of(
                                                                                                                                            "weight",
                                                                                                                                            0,
                                                                                                                                            "actions",
                                                                                                                                            List.of(
                                                                                                                                                    Map.of(
                                                                                                                                                            "ignoreError",
                                                                                                                                                            false,
                                                                                                                                                            "outputVar",
                                                                                                                                                            "submitResult",
                                                                                                                                                            "actionType",
                                                                                                                                                            "submit",
                                                                                                                                                            "componentId",
                                                                                                                                                            "u:75b071f222b5",
                                                                                                                                                            "args",
                                                                                                                                                            Map.of()))))))),
                                                                                                    Map.entry(
                                                                                                            "actionType",
                                                                                                            "dialog"),
                                                                                                    Map.entry("id",
                                                                                                            generateAmisId()),
                                                                                                    Map.entry(
                                                                                                            "showCloseButton",
                                                                                                            true),
                                                                                                    Map.entry(
                                                                                                            "closeOnOutside",
                                                                                                            false),
                                                                                                    Map.entry(
                                                                                                            "closeOnEsc",
                                                                                                            false),
                                                                                                    Map.entry(
                                                                                                            "showErrorMsg",
                                                                                                            true),
                                                                                                    Map.entry(
                                                                                                            "showLoading",
                                                                                                            true),
                                                                                                    Map.entry(
                                                                                                            "draggable",
                                                                                                            false)))))),
                                                            "id", generateAmisId(),
                                                            "disabledOnAction", false),
                                                    Map.ofEntries(
                                                            Map.entry("type", "button"),
                                                            Map.entry("label", "删除"),
                                                            Map.entry("behavior", "Delete"),
                                                            Map.entry("className", "m-r-xs text-danger"),
                                                            Map.entry("level", "link"),
                                                            Map.entry("visibleOn", "${_lc_permissions.canDelete == 1}"),
                                                            Map.entry("confirmText", "确认要删除数据"),
                                                            Map.entry("onEvent", Map.of(
                                                                    "click", Map.of(
                                                                            "actions", List.of(
                                                                                    Map.of(
                                                                                            "actionType", "ajax",
                                                                                            "outputVar",
                                                                                            "responseResult",
                                                                                            "options", Map.of(),
                                                                                            "api", Map.of(
                                                                                                    "url",
                                                                                                    "lowCode/data/4/${id}",
                                                                                                    "method", "delete",
                                                                                                    "requestAdaptor",
                                                                                                    "",
                                                                                                    "adaptor", "",
                                                                                                    "messages",
                                                                                                    Map.of())),
                                                                                    Map.of(
                                                                                            "actionType", "search",
                                                                                            "groupType", "component",
                                                                                            "componentId",
                                                                                            "u:aecbd2dc0f02"))))),
                                                            Map.entry("id", generateAmisId()),
                                                            Map.entry("disabledOnAction", false))),
                                            "id", generateAmisId()))),
                            Map.entry("editorSetting", Map.of(
                                    "mock", Map.of(
                                            "enable", false,
                                            "maxDisplayRows", 5))),
                            Map.entry("showHeader", true)))),
            Map.entry("id", generateAmisId()),
            Map.entry("asideResizor", false),
            Map.entry("pullRefresh", Map.of(
                    "disabled", true)),
            Map.entry("aside", List.of()),
            Map.entry("onEvent", Map.of(
                    "init", Map.of(
                            "weight", 0,
                            "actions", List.of()))),
            Map.entry("regions", List.of(
                    "body")),
            Map.entry("initApi", Map.of(
                    "url", "",
                    "method", "get",
                    "requestAdaptor", "",
                    "adaptor", "",
                    "messages", Map.of())),
            Map.entry("definitions", Map.of()));

    /**
     * 生成随机的 AMIS 组件 ID (每次在 JVM 启动初始化常量时生成，或者如果要动态可以改为非常量)
     */
    public static String generateAmisId() {
        return "u:" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}