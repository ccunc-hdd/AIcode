package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

/**
 * 契约：pending/rejected 不得入选；检索 SQL 必须要求 review_status=accepted。
 */
class GoldenSqlReviewGateTest {

    @Test
    void mapperSql_requiresAcceptedAndExactBindings() throws Exception {
        InputStream in = Thread.currentThread().getContextClassLoader()
                .getResourceAsStream("mapper/lowcode/AiSqlGenLogMapper.xml");
        assertNotNull(in, "AiSqlGenLogMapper.xml 应在测试 classpath 上");
        String content = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(content.contains("review_status = 'accepted'"));
        assertTrue(content.contains("final_pass = 1"));
        assertTrue(content.contains("retry_count &lt;= 1"));
        assertTrue(content.contains("table_name = #{tableName}"));
        assertTrue(content.contains("db_dialect = #{dbDialect}"));
        assertTrue(content.contains("schema_fingerprint = #{schemaFingerprint}"));
        assertFalse(content.contains("review_status = 'pending'"));
    }
}
