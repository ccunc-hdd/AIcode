package com.huidiandian.ai.service.agent.helper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.huidiandian.lowcode.helper.SuiteSqlHelper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 复现并锁定「无法解析 custom_sql」相关解析边界。
 */
class AgentSqlParseReproduceTest {

    @Test
    void parseNestedWhereNotExistsInCustomSqlWithOuterIdempotent() {
        String insert = ""
                + "INSERT INTO sys_lc_data_service (id, name, code, type, page_id, custom_sql, "
                + "req_params_json, res_params_json, status) SELECT "
                + "1, 'assign', 'api_kcfpgzt_assign', '2', 1, "
                + "'INSERT INTO lc_kskcfp (id, title, room_id) SELECT UUID_SHORT(), :userId, :roomId "
                + "WHERE NOT EXISTS (SELECT 1 FROM lc_kskcfp f WHERE f.room_id = :roomId)', "
                + "'[]', '[]', '0' "
                + "WHERE NOT EXISTS (SELECT 1 FROM sys_lc_data_service WHERE code = 'api_kcfpgzt_assign')";
        Map<String, String> cols = AgentSqlApplyHelper.parseDataServiceWriteValues(insert);
        assertNotNull(cols);
        assertEquals("'api_kcfpgzt_assign'", cols.get("code"));
        String customSql = AgentSqlApplyHelper.unquoteSqlLiteral(cols.get("custom_sql"));
        assertTrue(customSql.contains("WHERE NOT EXISTS"));
        assertTrue(customSql.contains("lc_kskcfp"));
    }

    /**
     * 真实失败形态：custom_sql 含 FIND_IN_SET / 嵌套括号 / ''0'' 转义，以及去重子查询（NOT EXISTS 或 NOT IN）。
     * Agent 误以为改成 NOT IN 即可绕过解析器；正确做法是引号感知截取，两种写法都应能解析。
     */
    @Test
    void parseAssignJoinLikeWithNestedNotExistsAndEscapedQuotes() {
        String insert = ""
                + "INSERT INTO sys_lc_data_service (\n"
                + "  id, name, code, type, page_id, custom_sql, req_params_json, res_params_json, status\n"
                + ") SELECT\n"
                + "  317975196424343552,\n"
                + "  '考场分配-加入',\n"
                + "  'api_kcfpgzt_assign_join',\n"
                + "  '2',\n"
                + "  317980000000000001,\n"
                + "  'INSERT INTO lc_kskcfp (id, title, room_id, del_flag, create_time)\n"
                + "   SELECT UUID_SHORT(), u.id, :room_id, ''0'', NOW()\n"
                + "   FROM sys_user u\n"
                + "   WHERE FIND_IN_SET(u.id, :user_ids)\n"
                + "     AND NOT EXISTS (\n"
                + "       SELECT 1 FROM lc_kskcfp f\n"
                + "       WHERE f.room_id = :room_id AND f.title = u.id AND f.del_flag = ''0''\n"
                + "     )',\n"
                + "  '[{\"name\":\"room_id\",\"type\":\"String\"},{\"name\":\"user_ids\",\"type\":\"String\"}]',\n"
                + "  '[]',\n"
                + "  '0'\n"
                + "WHERE NOT EXISTS (\n"
                + "  SELECT 1 FROM sys_lc_data_service WHERE code = 'api_kcfpgzt_assign_join'\n"
                + ")";
        Map<String, String> cols = AgentSqlApplyHelper.parseDataServiceWriteValues(insert);
        assertNotNull(cols, "嵌套 NOT EXISTS + ''0'' 转义必须能解析");
        assertEquals("'api_kcfpgzt_assign_join'", cols.get("code"));
        String customSql = AgentSqlApplyHelper.unquoteSqlLiteral(cols.get("custom_sql"));
        assertTrue(customSql.contains("FIND_IN_SET(u.id, :user_ids)"));
        assertTrue(customSql.contains("NOT EXISTS"));
        assertTrue(customSql.contains("del_flag = '0'"));
    }

    @Test
    void parseAssignJoinLikeWithNotInStillParses() {
        String insert = ""
                + "INSERT INTO sys_lc_data_service (id, code, custom_sql, type) SELECT "
                + "1, 'api_kcfpgzt_assign_join', "
                + "'INSERT INTO lc_kskcfp (id, title, room_id, del_flag) "
                + "SELECT UUID_SHORT(), u.id, :room_id, ''0'' FROM sys_user u "
                + "WHERE FIND_IN_SET(u.id, :user_ids) "
                + "AND u.id NOT IN (SELECT f.title FROM lc_kskcfp f WHERE f.room_id = :room_id AND f.del_flag = ''0'')', "
                + "'2' "
                + "WHERE NOT EXISTS (SELECT 1 FROM sys_lc_data_service WHERE code = 'api_kcfpgzt_assign_join')";
        Map<String, String> cols = AgentSqlApplyHelper.parseDataServiceWriteValues(insert);
        assertNotNull(cols);
        assertTrue(AgentSqlApplyHelper.unquoteSqlLiteral(cols.get("custom_sql")).contains("NOT IN"));
    }

    @Test
    void parseNestedWhereNotExistsWithoutOuterWhereNotExists() {
        // Agent 偶发只写 INSERT SELECT、漏掉外层 WHERE NOT EXISTS；custom_sql 内仍有 WHERE NOT EXISTS
        String insert = ""
                + "INSERT INTO sys_lc_data_service (id, code, custom_sql, type) SELECT "
                + "1, 'api_kcfpgzt_assign', "
                + "'INSERT INTO lc_kskcfp (id) SELECT UUID_SHORT() WHERE NOT EXISTS (SELECT 1 FROM lc_kskcfp f WHERE f.id=1)', "
                + "'2'";
        Map<String, String> cols = AgentSqlApplyHelper.parseDataServiceWriteValues(insert);
        assertNotNull(cols, "缺少外层 WHERE NOT EXISTS 时仍应能解析（引号感知）");
        assertEquals("'api_kcfpgzt_assign'", cols.get("code"));
        assertTrue(AgentSqlApplyHelper.unquoteSqlLiteral(cols.get("custom_sql"))
                .contains("WHERE NOT EXISTS"));
    }

    @Test
    void parseMultilineInsertSelectLikeSkillTemplate() {
        String insert = ""
                + "INSERT INTO sys_lc_data_service (\n"
                + "  id, name, code, type, page_id,\n"
                + "  custom_sql, req_params_json, res_params_json,\n"
                + "  status, is_cache, is_limit, del_flag, create_by, create_time, remark\n"
                + ") SELECT\n"
                + "  317975196424343552,\n"
                + "  '统计概览',\n"
                + "  'api_stats_xxx',\n"
                + "  '2',\n"
                + "  317980000000000001,\n"
                + "  'SELECT t.field_a, t.field_b\n"
                + "   FROM lc_xxx t\n"
                + "   WHERE t.del_flag = ''0''\n"
                + "     AND (IFNULL(:status, '''') = '''' OR t.status = :status)\n"
                + "   ORDER BY t.id DESC',\n"
                + "  '[{\"name\":\"status\",\"type\":\"String\",\"required\":false,\"description\":\"状态筛选，可空\"}]',\n"
                + "  '[]',\n"
                + "  '0', '0', '0', '0', 'admin', NOW(),\n"
                + "  '页面统计卡片数据'\n"
                + "WHERE NOT EXISTS (\n"
                + "  SELECT 1 FROM sys_lc_data_service WHERE code = 'api_stats_xxx'\n"
                + ")";
        Map<String, String> cols = AgentSqlApplyHelper.parseDataServiceWriteValues(insert);
        assertNotNull(cols);
        assertEquals("'api_stats_xxx'", cols.get("code"));
        assertTrue(AgentSqlApplyHelper.unquoteSqlLiteral(cols.get("custom_sql")).contains("field_a"));
    }

    @Test
    void parseUpdateWithWhereInsideCustomSql() {
        String update = ""
                + "UPDATE sys_lc_data_service SET name = 'n', "
                + "custom_sql = 'SELECT 1 WHERE x = ''a'' AND y = 1' WHERE code = 'api_x'";
        Map<String, String> cols = AgentSqlApplyHelper.parseDataServiceWriteValues(update);
        assertNotNull(cols);
        assertEquals("'api_x'", cols.get("code"));
        assertEquals("SELECT 1 WHERE x = 'a' AND y = 1",
                AgentSqlApplyHelper.unquoteSqlLiteral(cols.get("custom_sql")));
    }

    @Test
    void parseUpdateWithoutWhereFails() {
        String update = "UPDATE sys_lc_data_service SET custom_sql = 'SELECT 1'";
        assertNull(AgentSqlApplyHelper.parseDataServiceWriteValues(update));
    }

    @Test
    void parseRealPtglyFileIfPresent() throws Exception {
        Path p = Path.of("c:/data/ai-agent/workspaces/6f08d848-c375-4d72-8feb-b16c83ad3b2a/dataServiceSql/ptglygzmh_6107_0.sql");
        if (!Files.isRegularFile(p)) {
            return;
        }
        String sql = Files.readString(p);
        List<String> stmts = SuiteSqlHelper.splitSqlStatements(sql);
        int checked = 0;
        for (String stmt : stmts) {
            String body = AgentSqlApplyHelper.stripLeadingSqlNoise(stmt).toLowerCase();
            if (!body.contains("sys_lc_data_service")) {
                continue;
            }
            if (!(body.startsWith("insert") || body.startsWith("update"))) {
                continue;
            }
            checked++;
            Map<String, String> cols = AgentSqlApplyHelper.parseDataServiceWriteValues(stmt);
            assertNotNull(cols, "should parse: " + body.substring(0, Math.min(80, body.length())));
            if (body.startsWith("insert") || body.contains("custom_sql")) {
                assertTrue(cols.containsKey("custom_sql") || body.startsWith("update"));
            }
        }
        assertTrue(checked > 0);
    }
}
