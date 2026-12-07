package com.huidiandian.ai.service.lowcode.helper;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 一键转换平台注入 Script 的标准命名契约（与 sfc-generator / 模板绑定一致）。
 */
public final class LowcodeSfcScriptContract {

    public static final String PLATFORM_CRUD_START = "/* __LC_PLATFORM_CRUD_START__ */";
    public static final String PLATFORM_CRUD_END = "/* __LC_PLATFORM_CRUD_END__ */";

    /** AI 业务差异逻辑区（仅图表/统计数据服务；标准 CRUD 名在块内也会被平台剥离） */
    public static final String CUSTOM_SCRIPT_START = "/* __LC_CUSTOM_START__ */";
    public static final String CUSTOM_SCRIPT_END = "/* __LC_CUSTOM_END__ */";

    public static final List<String> CLASSIC_LIST_METHODS = Collections.unmodifiableList(Arrays.asList(
            "getList", "handleQuery", "resetQuery", "handleSelectionChange",
            "handleAdd", "handleUpdate", "handleView", "handleCopy", "handleDelete", "handleBatchDelete",
            "openDialog", "handleFormSuccess", "handleDialogClose", "getRoutePath"));

    public static final List<String> CLASSIC_LIST_VARS = Collections.unmodifiableList(Arrays.asList(
            "dataList", "total", "loading", "queryParams", "selectedRows", "dialogVisible", "formId", "formModeVal"));

    public static final List<String> STANDALONE_FORM_METHODS = Collections.unmodifiableList(Arrays.asList(
            "getDetail", "submitForm", "getLabel", "getUploadAction"));

    public static final List<String> STANDALONE_FORM_VARS = Collections.unmodifiableList(Arrays.asList(
            "form", "rules", "formMode", "isReadOnly", "recordId", "formRef"));

    public static final List<String> MASTER_DETAIL_METHODS = Collections.unmodifiableList(Arrays.asList(
            "getList", "getDetail", "submitForm", "handleAdd", "handleRowClick", "handleNodeClick"));

    public static final List<String> MASTER_DETAIL_VARS = Collections.unmodifiableList(Arrays.asList(
            "form", "rules", "selectedRow", "dataList", "total", "loading", "queryParams"));

    public static final Set<String> NON_STANDARD_HANDLER_ALIASES = Collections.unmodifiableSet(new LinkedHashSet<>(
            Arrays.asList("onSubmit", "loadDetail", "handleSubmit", "openForm", "handleFormDialog")));

    /** 空 CUSTOM 壳：步骤 2.1 不再调 AI，由平台注入 sfc-generator 标准 Script */
    public static String emptyCustomShell() {
        return CUSTOM_SCRIPT_START + "\n" + CUSTOM_SCRIPT_END;
    }

    private LowcodeSfcScriptContract() {
    }

    public static List<String> requiredMethodsForPageType(String pageType) {
        if ("classic_list".equals(pageType)) {
            return CLASSIC_LIST_METHODS;
        }
        if ("master_detail".equals(pageType)) {
            return MASTER_DETAIL_METHODS;
        }
        return STANDALONE_FORM_METHODS;
    }

    public static List<String> requiredVarsForPageType(String pageType) {
        if ("classic_list".equals(pageType)) {
            return CLASSIC_LIST_VARS;
        }
        if ("master_detail".equals(pageType)) {
            return MASTER_DETAIL_VARS;
        }
        return STANDALONE_FORM_VARS;
    }
}
