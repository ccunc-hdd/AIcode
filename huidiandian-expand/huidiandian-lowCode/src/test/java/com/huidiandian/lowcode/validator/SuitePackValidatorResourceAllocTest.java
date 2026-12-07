package com.huidiandian.lowcode.validator;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;

import org.junit.jupiter.api.Test;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcModelTable;

/**
 * 回归：资源分配表不是模型表，其数据服务 SQL 必须靠随包分发的表清单放行，否则打包被误拦。
 */
class SuitePackValidatorResourceAllocTest {

    @Test
    void validatePackScope_rejectsAllocTableReferencedByDataServiceSql() {
        SuitePackValidator validator = new SuitePackValidator();

        ServiceException ex = assertThrows(ServiceException.class, () -> validator.validatePackScope(
                "demo",
                Collections.emptyList(),
                Collections.singletonList(modelTable("lc_kcxx")),
                new ArrayList<>(),
                Collections.singletonList(allocStatService()),
                Collections.emptyList()));

        assertTrue(ex.getMessage().contains("lc_kcxx_alloc"), ex.getMessage());
    }

    @Test
    void validatePackScope_acceptsAllocTableDeclaredAsPackOwnedTable() {
        SuitePackValidator validator = new SuitePackValidator();

        assertDoesNotThrow(() -> validator.validatePackScope(
                "demo",
                Collections.emptyList(),
                Collections.singletonList(modelTable("lc_kcxx")),
                new ArrayList<>(),
                Collections.singletonList(allocStatService()),
                Collections.singletonList("lc_kcxx_alloc")));
    }

    private SysLcModelTable modelTable(String tableName) {
        SysLcModelTable table = new SysLcModelTable();
        table.setTableName(tableName);
        return table;
    }

    private SysLcDataService allocStatService() {
        SysLcDataService service = new SysLcDataService();
        service.setName("课程分配工作台配置-分配数量统计");
        service.setCode("api_ra_365693207935324160_stat");
        service.setCustomSql("SELECT COUNT(*) FROM `lc_kcxx_alloc` WHERE del_flag = '0'");
        return service;
    }
}
