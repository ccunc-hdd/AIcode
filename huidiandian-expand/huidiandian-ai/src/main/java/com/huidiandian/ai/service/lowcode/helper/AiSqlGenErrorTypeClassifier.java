package com.huidiandian.ai.service.lowcode.helper;

import com.huidiandian.common.utils.StringUtils;

/**
 * 将 validateSql / EXPLAIN 真实错误串归类为 ai_sql_gen_log.error_type。
 * <p>
 * 分类依据来自 {@link LowcodeSqlHelper#validateSql} 返回文案与 MySQL 原始报错。
 */
public final class AiSqlGenErrorTypeClassifier {

    public static final String NONE = "none";
    public static final String COLUMN_NOT_EXIST = "column_not_exist";
    public static final String TABLE_NOT_EXIST = "table_not_exist";
    public static final String SYNTAX = "syntax";
    public static final String TIMEOUT = "timeout";
    public static final String UNKNOWN = "unknown";

    private AiSqlGenErrorTypeClassifier() {
    }

    /**
     * @param errorMsg validateSql 返回或校验摘要；成功/空 → none
     * @return 稳定枚举字符串
     */
    public static String classify(String errorMsg) {
        if (StringUtils.isEmpty(errorMsg)
                || LowcodeAgentConstants.SQL_VALIDATE_SUCCESS.equals(errorMsg.trim())) {
            return NONE;
        }
        String msg = errorMsg;

        // 列不存在：平台前置物理列校验 + MySQL Unknown column
        if (containsIgnoreCase(msg, "Unknown column")
                || msg.contains("物理列校验失败")
                || msg.contains("不存在以下列")) {
            return COLUMN_NOT_EXIST;
        }

        // 表不存在：平台前置物理表校验 + MySQL Table doesn't exist
        if (msg.contains("物理表校验失败")
                || msg.contains("表名不在低代码模型")
                || (containsIgnoreCase(msg, "Table ") && containsIgnoreCase(msg, "doesn't exist"))
                || (containsIgnoreCase(msg, "Table ") && msg.contains("不存在"))) {
            return TABLE_NOT_EXIST;
        }

        // 通用 doesn't exist：优先判列（已处理），余下按表
        if (containsIgnoreCase(msg, "doesn't exist") || msg.contains("不存在")) {
            return TABLE_NOT_EXIST;
        }

        if (containsIgnoreCase(msg, "timeout")
                || containsIgnoreCase(msg, "timed out")
                || msg.contains("超时")) {
            return TIMEOUT;
        }

        if (msg.contains("SQL 语法错误")
                || msg.contains("时间函数语法错误")
                || msg.contains("参数占位符格式错误")
                || msg.contains("安全拦截")
                || containsIgnoreCase(msg, "You have an error in your SQL syntax")
                || containsIgnoreCase(msg, "syntax error")) {
            return SYNTAX;
        }

        return UNKNOWN;
    }

    private static boolean containsIgnoreCase(String text, String needle) {
        if (text == null || needle == null) {
            return false;
        }
        return text.toLowerCase().contains(needle.toLowerCase());
    }
}
