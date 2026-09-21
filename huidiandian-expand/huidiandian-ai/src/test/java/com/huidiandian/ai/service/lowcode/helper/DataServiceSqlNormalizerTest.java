package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.huidiandian.lowcode.helper.DataServiceSqlNormalizer;

/**
 * 回归：智能编写「不存在则插入」模板被 AI 压成粘连 SQL 后的语法修复。
 */
class DataServiceSqlNormalizerTest {

    @Test
    void normalize_fixesUserReportedInsertNotExistsGlitch() {
        String bad = "INSERT INTO lc_jcxxtbjd (id, createBy, createTime)SELECT ?, ?, NOW()FROM DUALWHERE NOT EXISTS ( SELECT FROM lc_jcxxtbjd WHERE createBy = ?);";

        String fixed = DataServiceSqlNormalizer.normalize(bad);

        assertFalse(fixed.matches("(?i).*\\)SELECT.*"));
        assertFalse(fixed.contains("NOW()FROM"));
        assertFalse(fixed.matches("(?i).*DUALWHERE.*"));
        assertFalse(fixed.matches("(?i)SELECT\\s+FROM"));
        assertTrue(fixed.matches("(?is).*\\)\\s+SELECT\\s+.*"));
        assertTrue(fixed.matches("(?is).*NOW\\(\\)\\s+FROM\\s+DUAL\\s+WHERE\\s+NOT\\s+EXISTS.*"));
        assertTrue(fixed.matches("(?is).*SELECT\\s+1\\s+FROM\\s+lc_jcxxtbjd.*"));
        assertTrue(fixed.contains(":id"));
        assertTrue(fixed.contains(":createBy"));
        assertFalse(fixed.contains("?"));
        assertEquals(
                "INSERT INTO lc_jcxxtbjd (id, createBy, createTime) SELECT :id, :createBy, NOW() FROM DUAL WHERE NOT EXISTS ( SELECT 1 FROM lc_jcxxtbjd WHERE createBy = :createBy);",
                fixed);
    }

    @Test
    void normalize_leavesValidNamedParamSqlUntouched() {
        String good = "INSERT INTO lc_jcxxtbjd (id, create_by, create_time)\n"
                + "SELECT :id, :createBy, NOW()\n"
                + "FROM DUAL\n"
                + "WHERE NOT EXISTS (\n"
                + "  SELECT 1 FROM lc_jcxxtbjd WHERE create_by = :createBy\n"
                + ");";

        assertEquals(good, DataServiceSqlNormalizer.normalize(good));
    }

    @Test
    void normalize_fixesNullGroupByGluedKeyword() {
        // 复现 api_chart_xc_status：WHERE 重建 trim 后 NULL 与 GROUP 粘连
        String bad = "SELECT xczt, COUNT(*) AS count FROM lc_xcgzjz "
                + "WHERE del_flag = '0' AND xczt IS NOT NULLGROUP BY xczt";
        String fixed = DataServiceSqlNormalizer.normalize(bad);
        assertTrue(fixed.contains("NULL GROUP BY"), "应拆开 NULLGROUP BY: " + fixed);
        assertFalse(fixed.contains("NULLGROUP"), fixed);
    }

    @Test
    void normalize_fixesPreparedCastAndIfNull() {
        String bad = "SELECT x.* FROM `lc_kcsq` x WHERE x.del_flag = '0' "
                + "AND CAST(r.relate_id AS CHAR) = CAST(:mainId AS CHAR) "
                + "AND (IFNULL(:title, '') = '' OR x.`title` LIKE CONCAT('%', :title, '%'))";
        String fixed = DataServiceSqlNormalizer.normalize(bad);
        assertTrue(fixed.contains("CAST(:mainId AS CHAR(64))"), fixed);
        assertFalse(fixed.matches("(?i).*CAST\\(:mainId AS CHAR\\).*"), fixed);
        assertTrue(fixed.contains("CASE WHEN :title IS NULL THEN '' ELSE :title END"), fixed);
        assertFalse(fixed.contains("IFNULL(:title"), fixed);
    }

    @Test
    void normalizeWhereParamAliases_doesNotRenameAcrossDelFlagClause() {
        // 工作门户业务阶段 SQL：t.del_flag 后紧跟可选 :title，旧逻辑会把 :title 误改成 :del_flag
        String sql = "SELECT t.* FROM `lc_kc` t WHERE t.del_flag = '0'"
                + " AND (:title IS NULL OR :title = '' OR t.`title` LIKE CONCAT('%', :title, '%'))"
                + " AND (:course_no IS NULL OR :course_no = '' OR t.`course_no` LIKE CONCAT('%', :course_no, '%'))";
        String fixed = DataServiceSqlNormalizer.normalizeWhereParamAliases(sql);
        assertTrue(fixed.contains(":title"), fixed);
        assertTrue(fixed.contains(":course_no"), fixed);
        assertFalse(fixed.contains(":del_flag"), fixed);
        assertEquals(sql, fixed);
    }

    @Test
    void normalizeWhereParamAliases_renamesCamelCaseAlias() {
        String sql = "SELECT t.* FROM `lc_kc` t WHERE t.create_time >= :createTime";
        String fixed = DataServiceSqlNormalizer.normalizeWhereParamAliases(sql);
        assertTrue(fixed.contains(":create_time"), fixed);
        assertFalse(fixed.contains(":createTime"), fixed);
    }

    @Test
    void normalizeWhereParamAliases_renamesStartDateSuffix() {
        String sql = "SELECT t.* FROM `lc_kc` t WHERE t.create_time >= :startDate";
        String fixed = DataServiceSqlNormalizer.normalizeWhereParamAliases(sql);
        assertTrue(fixed.contains(":create_time_start"), fixed);
        assertFalse(fixed.contains(":startDate"), fixed);
    }

    @Test
    void normalize_fixesNamedParamSpaces() {
        String bad = "INSERT INTO sys_lc_data_relation (main_table, main_id, field_name, relate_table, relate_id, sort_order) "
                + "VALUES ('lc_jcxxtbjd', : main_id, 'xccpjdcgqk_id', 'lc_xccpjdcgqk', : relate_id, 1)";
        String fixed = DataServiceSqlNormalizer.normalize(bad);
        assertTrue(fixed.contains(":main_id"), fixed);
        assertTrue(fixed.contains(":relate_id"), fixed);
        assertFalse(fixed.contains(": main_id"), fixed);
        assertFalse(fixed.contains(": relate_id"), fixed);
    }
}
