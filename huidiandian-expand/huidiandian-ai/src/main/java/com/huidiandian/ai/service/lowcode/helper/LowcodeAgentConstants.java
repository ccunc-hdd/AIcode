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

    /** LLM 自纠错最大重试次数 */
    public static final int MAX_RETRY = 3;

    /** 步骤 0d：API 优先生成动态 Vue 页面 Prompt ID */
    public static final String PROMPT_ID_STEP0D_API_DYNAMIC = "320000000000000004";
}
