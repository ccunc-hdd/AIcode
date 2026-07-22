package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.vo.SysLcModelColumnSimpleVo;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;

/**
 * 页面优化数据服务上下文：自动识别 getLcData、注入关系字段与现有 SQL。
 */
class PageOptimizeDataServiceContextHelperTest {

    private final PageOptimizeDataServiceContextHelper helper = new PageOptimizeDataServiceContextHelper();

    private SysLcDataService formalNavTree;

    @BeforeEach
    void setUp() throws Exception {
        formalNavTree = new SysLcDataService();
        formalNavTree.setCode("api_native_nav_tree");
        formalNavTree.setName("导航树汇总");
        formalNavTree.setCustomSql(
                "SELECT t.reportyear AS reportyear, t.infotype AS infotype, t.category_id AS status FROM lc_jcxxtbjd t");
        formalNavTree.setResParamsJson(
                "[{\"name\":\"reportyear\"},{\"name\":\"infotype\"},{\"name\":\"status\"}]");

        inject("sysLcDataServiceService", formalServiceProxy());
        inject("unpackMetadataHelper", unpackStub());
    }

    @Test
    void extractGetLcDataCodes_fromVueSource() {
        String vue = "const res = await getLcData('api_native_nav_tree', params)\n"
                + "await getLcData(\"api_other_list_001\")\n";
        Set<String> codes = helper.extractGetLcDataCodes(vue);
        assertTrue(codes.contains("api_native_nav_tree"));
        assertTrue(codes.contains("api_other_list_001"));
        assertEquals(2, codes.size());
    }

    @Test
    void collectServiceCodes_mergesSelectedRequirementAndVue() {
        Set<String> codes = helper.collectServiceCodes(
                List.of(Map.of("code", "api_selected_001")),
                "请修改数据服务[api_req_002]",
                "getLcData('api_native_nav_tree')");
        assertTrue(codes.contains("api_selected_001"));
        assertTrue(codes.contains("api_req_002"));
        assertTrue(codes.contains("api_native_nav_tree"));
    }

    @Test
    void buildContext_injectsExistingSqlRelateFieldsAndPageDescription() {
        SysLcPageSource page = new SysLcPageSource();
        page.setModelTableName("lc_jcxxtbjd");
        page.setPageDescription("按报送类型生成未开始/进行中/已完成三态汇总");

        String ctx = helper.buildContext(
                page,
                "await getLcData('api_native_nav_tree')",
                Collections.emptyList(),
                "优化导航树状态口径");

        assertTrue(ctx.contains("api_native_nav_tree"));
        assertTrue(ctx.contains("category_id AS status"));
        assertTrue(ctx.contains("lc_jcxxtbjd"));
        assertTrue(ctx.contains("input-relate") || ctx.contains("关联子模块"));
        assertTrue(ctx.contains("jcsj_module") || ctx.contains("relate"));
        assertTrue(ctx.contains("未开始/进行中/已完成"));
        assertTrue(ctx.contains("sys_category_tree"));
        assertTrue(ctx.contains("远程数据源") || ctx.contains("远程分类树") || ctx.contains("级联/下拉/单选"));
        assertTrue(ctx.contains("lc_jcxxtbjd_infotype") || ctx.contains("category_type"));
        assertFalse(ctx.contains("必须手工输入"));
    }

    @Test
    void buildContext_textOptionsField_mustNotJoinCategoryTree() throws Exception {
        inject("unpackMetadataHelper", unpackStubWithTextOptions());

        SysLcPageSource page = new SysLcPageSource();
        page.setModelTableName("lc_jcxxtbjd");
        page.setPageDescription("列表");

        String ctx = helper.buildContext(page, "", Collections.emptyList(), "改展示");
        assertTrue(ctx.contains("文本选项"));
        assertTrue(ctx.contains("性别[sex]"));
        assertTrue(ctx.contains("1:男,0:女"));
        assertTrue(ctx.contains("禁止 JOIN sys_category_tree"));
        assertTrue(ctx.contains("远程数据源") && ctx.contains("infotype"));
        assertFalse(ctx.contains("性别[sex]（radio，远程数据源）"));
        assertFalse(ctx.contains("ct.id = t.sex"));
    }

    private LowcodeUnpackMetadataHelper unpackStubWithTextOptions() {
        return new LowcodeUnpackMetadataHelper() {
            @Override
            public String resolveMainTableName(String modelTableName, String vueSource) {
                return modelTableName;
            }

            @Override
            public JSONObject buildTableMetadata(String mainTableName) {
                JSONObject meta = new JSONObject();
                JSONObject columns = new JSONObject();
                SysLcModelColumnSimpleVo sex = col("sex", "性别");
                sex.setComponentType("radio");
                sex.setOptionType("text");
                sex.setOptions("1:男,0:女");
                SysLcModelColumnSimpleVo remote = col("infotype", "报送类型");
                remote.setComponentType("select");
                remote.setOptionType("remote");
                columns.put(mainTableName, List.of(sex, remote));
                meta.put("columns", columns);
                meta.put("relateFields", new JSONArray());
                meta.put("mainTableName", mainTableName);
                return meta;
            }
        };
    }

    private void inject(String fieldName, Object value) throws Exception {
        Field field = PageOptimizeDataServiceContextHelper.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(helper, value);
    }

    private ISysLcDataServiceService formalServiceProxy() {
        return (ISysLcDataServiceService) Proxy.newProxyInstance(
                ISysLcDataServiceService.class.getClassLoader(),
                new Class<?>[] {ISysLcDataServiceService.class},
                (proxy, method, args) -> {
                    if ("selectSysLcDataServiceByCode".equals(method.getName())) {
                        String code = (String) args[0];
                        if (formalNavTree != null && code.equals(formalNavTree.getCode())) {
                            return formalNavTree;
                        }
                        return null;
                    }
                    return defaultReturn(method.getReturnType());
                });
    }

    private LowcodeUnpackMetadataHelper unpackStub() {
        return new LowcodeUnpackMetadataHelper() {
            @Override
            public String resolveMainTableName(String modelTableName, String vueSource) {
                return modelTableName;
            }

            @Override
            public JSONObject buildTableMetadata(String mainTableName) {
                JSONObject meta = new JSONObject();
                JSONObject columns = new JSONObject();
                SysLcModelColumnSimpleVo year = col("reportyear", "报送年份");
                SysLcModelColumnSimpleVo info = col("infotype", "报送类型");
                info.setComponentType("select");
                SysLcModelColumnSimpleVo relate = col("jcsj_module", "基础数据模块");
                relate.setRelate("lc_jcsj");
                relate.setIsDetail(1);
                relate.setComponentType("input-relate");
                columns.put(mainTableName, List.of(year, info, relate));
                meta.put("columns", columns);
                JSONArray relateFields = new JSONArray();
                JSONObject rf = new JSONObject();
                rf.put("columnName", "jcsj_module");
                rf.put("columnComment", "基础数据模块");
                rf.put("relate", "lc_jcsj");
                rf.put("selectLimit", 1);
                relateFields.add(rf);
                meta.put("relateFields", relateFields);
                meta.put("mainTableName", mainTableName);
                return meta;
            }
        };
    }

    private static SysLcModelColumnSimpleVo col(String name, String comment) {
        SysLcModelColumnSimpleVo vo = new SysLcModelColumnSimpleVo();
        vo.setColumnName(name);
        vo.setColumnComment(comment);
        return vo;
    }

    private static Object defaultReturn(Class<?> rt) {
        if (rt == boolean.class) {
            return false;
        }
        if (rt == int.class) {
            return 0;
        }
        if (rt == long.class) {
            return 0L;
        }
        if (List.class.isAssignableFrom(rt)) {
            return Collections.emptyList();
        }
        return null;
    }
}
