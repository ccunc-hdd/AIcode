package com.huidiandian.ai.service.lowcode.helper;

/**
 * 低代码 Agent 转换流程常量
 *
 * @author huidiandian
 */
public final class LowcodeAgentConstants {

    private LowcodeAgentConstants() {
    }

    /** 详情页功能类型 ID（data_detail） */
    public static final Long DETAIL_PAGE_FUNCTION_TYPE_ID = com.huidiandian.lowcode.constant.LowCodeConstants.PAGE_FUNC_ID_DATA_DETAIL;

    /** 门户页面功能类型 ID（portal） */
    public static final Long PORTAL_PAGE_FUNCTION_TYPE_ID = com.huidiandian.lowcode.constant.LowCodeConstants.PAGE_FUNC_ID_PORTAL;

    /** 列表/数据管理页功能类型 ID（manage） */
    public static final Long MANAGE_PAGE_FUNCTION_TYPE_ID = com.huidiandian.lowcode.constant.LowCodeConstants.PAGE_FUNC_ID_MANAGE;

    /** 业务角色功能类型 ID（business_role，工作台类） */
    public static final Long BUSINESS_ROLE_PAGE_FUNCTION_TYPE_ID = com.huidiandian.lowcode.constant.LowCodeConstants.PAGE_FUNC_ID_BUSINESS_ROLE;

    /** 数据可视化功能类型 ID（data_visualization，工作台类） */
    public static final Long DATA_VISUALIZATION_PAGE_FUNCTION_TYPE_ID = com.huidiandian.lowcode.constant.LowCodeConstants.PAGE_FUNC_ID_DATA_VISUALIZATION;

    /** 流程审批功能类型 ID（flow_audit，表单/详情类） */
    public static final Long FLOW_AUDIT_PAGE_FUNCTION_TYPE_ID = com.huidiandian.lowcode.constant.LowCodeConstants.PAGE_FUNC_ID_FLOW_AUDIT;

    /** 数据服务列表数组提取表达式（兼容 res.data 直接为数组、分页对象、rows 三种形态） */
    public static final String DATA_SERVICE_ROWS_EXPR =
            "Array.isArray(res.data) ? res.data : (res.rows || (res.data && (res.data.records || res.data.list)) || [])";

    /** 数据服务总条数提取表达式 */
    public static final String DATA_SERVICE_TOTAL_EXPR =
            "res.total || (Array.isArray(res.data) ? res.data.length : 0) || (res.data && res.data.total) || 0";

    public static final String SQL_VALIDATE_SUCCESS = "SUCCESS";
    public static final String VUE_VALIDATE_SUCCESS = "SUCCESS";

    /**
     * LLM 自纠错最大重试次数（默认值，运行时以 {@code huidiandian.agent.llm.max-retry} 为准）
     *
     * @deprecated 请注入 {@link com.huidiandian.ai.service.lowcode.LowcodeAgentRetryPolicy}
     */
    @Deprecated
    public static final int MAX_RETRY = 5;

    /** 提交 AI 页面修复时 Vue 源码最大字符数（超出则截断并标注） */
    public static final int VUE_REPAIR_MAX_SOURCE_CHARS = 120_000;

    /** 数据服务 JSON 兜底生成提示词。规则化 SQL 解析失败时使用。 */
    public static final String PROMPT_ID_DATA_SERVICE_JSON = "320000000000000014";

    // ==================== 一键编写 Agent 专用提示词 ID（category=agent_write）====================
    // 与编写代码（129/115）相互独立。

    /** 步骤 W1：页面编排（不依赖已有 Vue 源码） */
    public static final String PROMPT_ID_WRITE_W1 = "320000000000000020";

    /** 步骤 W2：统计/图表 SQL（仅 api_stats_* / api_chart_*） */
    public static final String PROMPT_ID_WRITE_W2 = "320000000000000021";

    /** 步骤 W3：Vue 组件原生编写（布局壳 + lc-* 组合） */
    public static final String PROMPT_ID_WRITE_W3 = "320000000000000022";

    public static final String WRITE_W1_PLACEHOLDER = "[请在此处粘贴步骤W1编排方案]";

    // ==================== 静态转动态 convert 错误码（SSE / HTTP）====================

    public static final String CODE_DUPLICATE_SESSION = "DUPLICATE_SESSION";
    public static final String CODE_TOO_MANY_PENDING = "TOO_MANY_PENDING";
    public static final String CODE_CONFIRM_TIMEOUT = "CONFIRM_TIMEOUT";
    public static final String CODE_SESSION_NOT_FOUND = "SESSION_NOT_FOUND";
    public static final String CODE_MISSING_MAPPING = "MISSING_MAPPING";
    public static final String CODE_INVALID_SOURCE_DECISION = "INVALID_SOURCE_DECISION";
    public static final String CODE_MODE_PIPELINE_MISMATCH = "MODE_PIPELINE_MISMATCH";
    public static final String CODE_CONFIRM_ALREADY_SUBMITTED = "CONFIRM_ALREADY_SUBMITTED";
    public static final String CODE_SQL_VALIDATE_FAILED = "SQL_VALIDATE_FAILED";
    public static final String CODE_VUE_BUILD_FAILED = "VUE_BUILD_FAILED";
    public static final String CODE_VERSION_CONFLICT = "VERSION_CONFLICT";
    public static final String CODE_COMMIT_FAILED = "COMMIT_FAILED";

    /** 流水线类型：一键编写 */
    public static final String PIPELINE_TYPE_WRITE = "write";

    /** 流水线类型：静态转动态 */
    public static final String PIPELINE_TYPE_CONVERT = "convert";
}
