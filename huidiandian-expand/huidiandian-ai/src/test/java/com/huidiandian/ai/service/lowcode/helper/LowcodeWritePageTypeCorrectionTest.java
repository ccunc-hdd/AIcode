package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 一键编写 W1 pageType 元数据纠正测试。
 */
class LowcodeWritePageTypeCorrectionTest {

    private final LowcodeAnalysisValidator validator = new LowcodeAnalysisValidator();
    private final LowcodePageContextHelper pageContextHelper = new LowcodePageContextHelper();

    @BeforeEach
    void injectDependencies() throws Exception {
        var field = LowcodeAnalysisValidator.class.getDeclaredField("pageContextHelper");
        field.setAccessible(true);
        field.set(validator, pageContextHelper);
    }

    @Test
    void correctWritePageTypeFromMetadata_detailPageShouldNotBecomePortal() {
        SysLcPageSource source = new SysLcPageSource();
        source.setPageFunctionType(LowcodeAgentConstants.DETAIL_PAGE_FUNCTION_TYPE_ID);

        String analysis = """
                <analysis>误判为工作台</analysis>
                <mapping_json>
                {"pageType":"portal","layoutShell":"tabs","components":[],"services":[]}
                </mapping_json>
                """;

        String corrected = validator.correctWritePageTypeFromMetadata(analysis, source);
        assertEquals("standalone_form", validator.extractMappingJson(corrected).getString("pageType"));
    }

    @Test
    void correctWritePageTypeFromMetadata_managePageKeepsClassicList() {
        SysLcPageSource source = new SysLcPageSource();
        source.setPageFunctionType(LowcodeAgentConstants.MANAGE_PAGE_FUNCTION_TYPE_ID);

        String analysis = """
                <analysis>误判为表单</analysis>
                <mapping_json>
                {"pageType":"standalone_form","layoutShell":"single","components":[],"services":[]}
                </mapping_json>
                """;

        String corrected = validator.correctWritePageTypeFromMetadata(analysis, source);
        assertEquals("classic_list", validator.extractMappingJson(corrected).getString("pageType"));
    }

    @Test
    void correctWritePageTypeFromMetadata_skipsWhenFunctionTypeMissing() {
        SysLcPageSource source = new SysLcPageSource();
        String analysis = """
                <mapping_json>
                {"pageType":"portal","layoutShell":"tabs","components":[],"services":[]}
                </mapping_json>
                """;

        String corrected = validator.correctWritePageTypeFromMetadata(analysis, source);
        assertEquals("portal", validator.extractMappingJson(corrected).getString("pageType"));
    }

    @Test
    void correctWritePageTypeFromMetadata_businessRoleShouldStayPortal() {
        SysLcPageSource source = new SysLcPageSource();
        source.setPageFunctionType(LowcodeAgentConstants.BUSINESS_ROLE_PAGE_FUNCTION_TYPE_ID);

        String analysis = """
                <mapping_json>
                {"pageType":"standalone_form","layoutShell":"single","components":[],"services":[]}
                </mapping_json>
                """;

        String corrected = validator.correctWritePageTypeFromMetadata(analysis, source);
        assertEquals("portal", validator.extractMappingJson(corrected).getString("pageType"));
    }

    @Test
    void correctWritePageTypeFromMetadata_detailPageShouldNotBecomeMasterDetail() {
        SysLcPageSource source = new SysLcPageSource();
        source.setPageFunctionType(LowcodeAgentConstants.DETAIL_PAGE_FUNCTION_TYPE_ID);
        source.setPageDescription("报送详情页，展示主表字段并支持编辑保存。");

        String analysis = """
                <analysis>误判为主从工作台</analysis>
                <mapping_json>
                {"pageType":"master_detail","layoutShell":"split","components":[{"component":"lc-form","tableName":"lc_progress"},{"component":"lc-relate-form-list","tableName":"lc_progress"}],"nativeBlocks":[{"slot":"header_info","label":"上方信息栏","serviceCode":"api_native_header_info"}],"services":[]}
                </mapping_json>
                """;

        String corrected = validator.correctWritePageTypeFromMetadata(analysis, source);
        var mapping = validator.extractMappingJson(corrected);
        assertEquals("standalone_form", mapping.getString("pageType"));
        assertEquals(1, mapping.getJSONArray("components").size());
        assertEquals("lc-form", mapping.getJSONArray("components").getJSONObject(0).getString("component"));
        assertTrue(mapping.getJSONArray("nativeBlocks") == null
                || mapping.getJSONArray("nativeBlocks").isEmpty());
    }

    @Test
    void correctWritePageTypeFromMetadata_keepsRelateWhenDescriptionExplicit() {
        SysLcPageSource source = new SysLcPageSource();
        source.setPageFunctionType(LowcodeAgentConstants.DETAIL_PAGE_FUNCTION_TYPE_ID);
        source.setPageDescription("详情页下方用页签展示关联子表与子模块数据。");

        String analysis = """
                <mapping_json>
                {"pageType":"master_detail","components":[{"component":"lc-form"},{"component":"lc-relate-form-list"}],"services":[]}
                </mapping_json>
                """;

        String corrected = validator.correctWritePageTypeFromMetadata(analysis, source);
        var mapping = validator.extractMappingJson(corrected);
        assertEquals("standalone_form", mapping.getString("pageType"));
        assertEquals(2, mapping.getJSONArray("components").size());
    }

    @Test
    void normalizeWritePageType_mapsPortalWorkbenchAlias() {
        assertEquals("portal", LowcodeAnalysisValidator.normalizeWritePageType("portal_workbench"));
    }

    @Test
    void pageFunctionTypeUtil_resolveTypeIdMatchesNodeValue() {
        List<com.huidiandian.system.domain.SysCategoryTree> types = List.of(
                category(2239L, 0L, "page_func_root"),
                category(2240L, 2239L, com.huidiandian.lowcode.constant.LowCodeConstants.PAGE_FUNC_NODE_BUSINESS_ROLE),
                category(2243L, 2239L, com.huidiandian.lowcode.constant.LowCodeConstants.PAGE_FUNC_NODE_DATA_DETAIL));

        Long detailId = com.huidiandian.lowcode.util.PageFunctionTypeUtil.resolveTypeId(types,
                com.huidiandian.lowcode.constant.LowCodeConstants.PAGE_FUNC_NODE_DATA_DETAIL,
                com.huidiandian.lowcode.constant.LowCodeConstants.PAGE_FUNC_ID_DATA_DETAIL);

        assertEquals(2243L, detailId);
    }

    @Test
    void pageFunctionTypeUtil_mapsAllDictionaryTypes() {
        assertEquals("portal", com.huidiandian.lowcode.util.PageFunctionTypeUtil
                .resolveWritePageType(com.huidiandian.lowcode.constant.LowCodeConstants.PAGE_FUNC_ID_BUSINESS_ROLE));
        assertEquals("standalone_form", com.huidiandian.lowcode.util.PageFunctionTypeUtil
                .resolveWritePageType(com.huidiandian.lowcode.constant.LowCodeConstants.PAGE_FUNC_ID_FLOW_AUDIT));
    }

    private static com.huidiandian.system.domain.SysCategoryTree category(Long id, Long parentId, String nodeValue) {
        com.huidiandian.system.domain.SysCategoryTree tree = new com.huidiandian.system.domain.SysCategoryTree();
        tree.setId(id);
        tree.setParentId(parentId);
        tree.setNodeValue(nodeValue);
        return tree;
    }
}
