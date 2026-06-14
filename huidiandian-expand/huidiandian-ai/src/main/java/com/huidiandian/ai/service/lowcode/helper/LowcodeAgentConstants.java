package com.huidiandian.ai.service.lowcode.helper;

/**
 * 低代码 Agent 转换流程常量
 *
 * @author huidiandian
 */
public final class LowcodeAgentConstants {

    private LowcodeAgentConstants() {
    }

    /** 详情页功能类型 ID（data_detail），与 PromptVarsUtil 保持一致 */
    public static final Long DETAIL_PAGE_FUNCTION_TYPE_ID = 2243L;

    /** 门户页面功能类型 ID（portal） */
    public static final Long PORTAL_PAGE_FUNCTION_TYPE_ID = 2244L;

    /** 列表/数据管理页功能类型 ID（manage） */
    public static final Long MANAGE_PAGE_FUNCTION_TYPE_ID = 2245L;

    public static final String STEP11_PLACEHOLDER_A = "[此处粘贴阶段1.1生成的分析与映射结果]";
    public static final String STEP11_PLACEHOLDER_B = "[请在此处粘贴阶段1.1生成的分析与映射结果]";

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

    // ==================== 一键转换 Agent 专用提示词 ID（category=agent_conversion）====================
    // 与手动分步向导提示词（001～003、114、154、318622790901174272）相互独立，勿混用。

    /** 步骤 0d：API 优先生成动态 Vue */
    public static final String PROMPT_ID_AGENT_0D = "320000000000000010";

    /** 步骤 1.1：字段映射分析 */
    public static final String PROMPT_ID_AGENT_11 = "320000000000000011";

    /** 步骤 1.1b：表单字段绑定（sfc-generator 驱动） */
    public static final String PROMPT_ID_AGENT_11B = "320000000000000012";

    /** 步骤 1.2：SQL 设计与 Dry-run */
    public static final String PROMPT_ID_AGENT_12 = "320000000000000013";

    /** 步骤 1.3：数据服务 JSON */
    public static final String PROMPT_ID_AGENT_13 = "320000000000000014";

    /** 步骤 2.1：Vue 基础 Script */
    public static final String PROMPT_ID_AGENT_21 = "320000000000000015";

    /** 步骤 2.2：高级 Script 补全 */
    public static final String PROMPT_ID_AGENT_22 = "320000000000000016";

    /** 步骤 3：Template 重写 */
    public static final String PROMPT_ID_AGENT_3 = "320000000000000017";

    /** @deprecated 请使用 {@link #PROMPT_ID_AGENT_0D} */
    @Deprecated
    public static final String PROMPT_ID_STEP0D_API_DYNAMIC = PROMPT_ID_AGENT_0D;

    /** @deprecated 请使用 {@link #PROMPT_ID_AGENT_11B} */
    @Deprecated
    public static final String PROMPT_ID_FORM_BINDINGS = PROMPT_ID_AGENT_11B;
}
