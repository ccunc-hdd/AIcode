package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.huidiandian.lowcode.domain.SysLcModelTable;

class LowcodePortalTableResolverTest {

    private final LowcodePortalTableResolver resolver = new LowcodePortalTableResolver();

    @Test
    void resolveRegisteredTableName_mapsPartyMemberToRyxx() {
        SysLcModelTable ryxx = table("lc_ryxx", "人员信息");
        SysLcModelTable rdsq = table("lc_rdsqgl", "入党申请管理");
        String resolved = resolver.resolveRegisteredTableName("lc_party_member", "人员信息卡片列表",
                List.of(ryxx, rdsq));
        assertEquals("lc_ryxx", resolved);
    }

    @Test
    void resolveRegisteredTableName_mapsApplicationToRdsq() {
        SysLcModelTable ryxx = table("lc_ryxx", "人员信息");
        SysLcModelTable rdsq = table("lc_rdsqgl", "入党申请管理");
        String resolved = resolver.resolveRegisteredTableName("lc_application", "入党申请卡片列表",
                List.of(ryxx, rdsq));
        assertEquals("lc_rdsqgl", resolved);
    }

    @Test
    void resolveRegisteredTableName_keepsExactMatch() {
        SysLcModelTable ryxx = table("lc_ryxx", "人员信息");
        assertEquals("lc_ryxx", resolver.resolveRegisteredTableName("lc_ryxx", null, List.of(ryxx)));
    }

    private SysLcModelTable table(String tableName, String comment) {
        SysLcModelTable table = new SysLcModelTable();
        table.setTableName(tableName);
        table.setTableComment(comment);
        assertNotNull(table.getTableName());
        return table;
    }
}
