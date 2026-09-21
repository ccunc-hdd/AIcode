package com.huidiandian.lowcode.service.impl.helper;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.alibaba.fastjson2.JSONArray;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcWorkPortalBizStage;
import com.huidiandian.lowcode.service.ISysLcModelService;

/**
 * 业务阶段列表 SQL：静态条件与动态查询参数必须写入 customSql。
 */
@ExtendWith(MockitoExtension.class)
class WorkPortalRelateHelperBizStageSqlTest {

    @Mock
    private ISysLcModelService modelService;

    @InjectMocks
    private WorkPortalRelateHelper relateHelper;

    private SysLcModelTable mainModel;

    @BeforeEach
    void setUp() {
        mainModel = new SysLcModelTable();
        mainModel.setId(1L);
        mainModel.setTableName("lc_demo");
        mainModel.setModuleName("演示");
    }

    @Test
    void buildBizStageSql_appendsMainQueryCondition() {
        SysLcWorkPortalBizStage stage = new SysLcWorkPortalBizStage();
        stage.setShowMainQuery("0");
        stage.setMainQueryCondition("t.status = '1'");

        String sql = relateHelper.buildBizStageSql(mainModel, stage, new JSONArray());

        assertTrue(sql.contains("FROM `lc_demo` t WHERE t.del_flag = '0'"), sql);
        assertTrue(sql.contains("AND (t.status = '1')"), sql);
        assertFalse(sql.contains(":status"), sql);
    }

    @Test
    void buildBizStageSql_appendsOptionalQueryParams_whenShowMainQueryEnabled() {
        SysLcModelColumn title = new SysLcModelColumn();
        title.setColumnName("title");
        title.setIsQuery(1);
        title.setComponentType("input");

        SysLcModelColumn status = new SysLcModelColumn();
        status.setColumnName("status");
        status.setIsQuery(1);
        status.setComponentType("select");

        when(modelService.selectModelColumnList(1L)).thenReturn(List.of(title, status));

        SysLcWorkPortalBizStage stage = new SysLcWorkPortalBizStage();
        stage.setShowMainQuery("1");
        stage.setMainQueryCondition("t.category_id = 10");

        String sql = relateHelper.buildBizStageSql(mainModel, stage, new JSONArray());

        assertTrue(sql.contains("AND (t.category_id = 10)"), sql);
        assertTrue(sql.contains("t.`title` LIKE CONCAT('%', :title, '%')"), sql);
        assertTrue(sql.contains("t.`status` = :status"), sql);
    }

    @Test
    void buildBizStageReqParams_includesQueryFields() {
        SysLcModelColumn title = new SysLcModelColumn();
        title.setColumnName("title");
        title.setColumnComment("标题");
        title.setIsQuery(1);
        when(modelService.selectModelColumnList(1L)).thenReturn(List.of(title));

        String json = relateHelper.buildBizStageReqParams(mainModel);

        assertTrue(json.contains("\"name\":\"title\""), json);
    }
}
