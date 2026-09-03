package com.huidiandian.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * 需求理解拆分字段白名单快照。
 */
class RequirementWhitelistSnapshotHelperTest {

    @Test
    void stripAndExtractSnapshot() {
        String human = "页面：demo\n相关数据表：lc_kc";
        String full = human + "\n\n" + RequirementWhitelistSnapshotHelper.SNAPSHOT_BEGIN
                + "\ntables:\n- lc_kc columns: id\n"
                + RequirementWhitelistSnapshotHelper.SNAPSHOT_END;
        assertEquals(human, RequirementWhitelistSnapshotHelper.stripSnapshot(full));
        assertTrue(RequirementWhitelistSnapshotHelper.hasSnapshot(full));
        assertTrue(RequirementWhitelistSnapshotHelper.extractSnapshot(full).contains("tables:"));
    }

    @Test
    void parseTablesFromPromptExtractsDataTablesAndRoutes() {
        String prompt = """
                相关数据表：lc_kc、lc_pxb
                页面链接说明：课程管理→/dynamic/lc_kc/list
                相关数据表：sys_message、sys_message_recipient
                """;
        var tables = RequirementWhitelistSnapshotHelper.parseTablesFromPrompt(prompt);
        assertTrue(tables.contains("lc_kc"));
        assertTrue(tables.contains("lc_pxb"));
        assertTrue(tables.contains("sys_message"));
        assertTrue(tables.contains("sys_message_recipient"));
    }

    @Test
    void parseTablesFromPromptIgnoresFormAndListSegments() {
        var tables = RequirementWhitelistSnapshotHelper.parseTablesFromPrompt(
                "→/dynamic/lc_kc/form；→/dynamic/lc_kc/list");
        assertTrue(tables.contains("lc_kc"));
        assertEquals(1, tables.size());
    }

    @Test
    void isValidTableNameRejectsInvalidTokens() {
        assertTrue(RequirementWhitelistSnapshotHelper.isValidTableName("lc_kc"));
        assertFalse(RequirementWhitelistSnapshotHelper.isValidTableName("无"));
        assertFalse(RequirementWhitelistSnapshotHelper.isValidTableName("Lc_Kc"));
    }
}
