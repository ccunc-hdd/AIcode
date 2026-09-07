package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * 基于 LowcodeSqlHelper 真实错误串的 error_type 分类测试。
 */
class AiSqlGenErrorTypeClassifierTest {

    @Test
    void classify_noneOnEmptyOrSuccess() {
        assertEquals(AiSqlGenErrorTypeClassifier.NONE, AiSqlGenErrorTypeClassifier.classify(null));
        assertEquals(AiSqlGenErrorTypeClassifier.NONE, AiSqlGenErrorTypeClassifier.classify(""));
        assertEquals(AiSqlGenErrorTypeClassifier.NONE,
                AiSqlGenErrorTypeClassifier.classify(LowcodeAgentConstants.SQL_VALIDATE_SUCCESS));
    }

    @Test
    void classify_columnNotExistFromPlatformAndMysql() {
        assertEquals(AiSqlGenErrorTypeClassifier.COLUMN_NOT_EXIST,
                AiSqlGenErrorTypeClassifier.classify(
                        "物理列校验失败：表 lc_progress 不存在以下列：fake_col。请对照附录 B 处理"));
        assertEquals(AiSqlGenErrorTypeClassifier.COLUMN_NOT_EXIST,
                AiSqlGenErrorTypeClassifier.classify(
                        "Unknown column 'create_by' in 'field list'\n【修正提示】表或列不存在"));
        assertEquals(AiSqlGenErrorTypeClassifier.COLUMN_NOT_EXIST,
                AiSqlGenErrorTypeClassifier.classify(
                        "表 lc_order 不存在以下列：status_x"));
    }

    @Test
    void classify_tableNotExistFromPlatformAndMysql() {
        assertEquals(AiSqlGenErrorTypeClassifier.TABLE_NOT_EXIST,
                AiSqlGenErrorTypeClassifier.classify(
                        "物理表校验失败：以下表名不在低代码模型注册表中：lc_person。【修正提示】请严格使用附录 B"));
        assertEquals(AiSqlGenErrorTypeClassifier.TABLE_NOT_EXIST,
                AiSqlGenErrorTypeClassifier.classify(
                        "Table 'huidiandian.lc_fake' doesn't exist"));
    }

    @Test
    void classify_syntaxAndTimeoutAndUnknown() {
        assertEquals(AiSqlGenErrorTypeClassifier.SYNTAX,
                AiSqlGenErrorTypeClassifier.classify(
                        "SQL 语法错误：左括号未闭合（缺失 2 个右括号），SQL 可能在末尾被 Token 截断。"));
        assertEquals(AiSqlGenErrorTypeClassifier.SYNTAX,
                AiSqlGenErrorTypeClassifier.classify(
                        "参数占位符格式错误：SQL 中检测到 MyBatis 风格的 #{} 占位符"));
        assertEquals(AiSqlGenErrorTypeClassifier.SYNTAX,
                AiSqlGenErrorTypeClassifier.classify(
                        "安全拦截：数据服务只允许 SELECT 查询、INSERT 条件写入或带 WHERE 的 UPDATE，检测到非允许操作: DELETE"));
        assertEquals(AiSqlGenErrorTypeClassifier.SYNTAX,
                AiSqlGenErrorTypeClassifier.classify(
                        "You have an error in your SQL syntax; check the manual"));
        assertEquals(AiSqlGenErrorTypeClassifier.TIMEOUT,
                AiSqlGenErrorTypeClassifier.classify("Statement timeout after 30s"));
        assertEquals(AiSqlGenErrorTypeClassifier.TIMEOUT,
                AiSqlGenErrorTypeClassifier.classify("查询超时，请缩小范围"));
        assertEquals(AiSqlGenErrorTypeClassifier.UNKNOWN,
                AiSqlGenErrorTypeClassifier.classify("磁盘空间不足"));
    }
}
