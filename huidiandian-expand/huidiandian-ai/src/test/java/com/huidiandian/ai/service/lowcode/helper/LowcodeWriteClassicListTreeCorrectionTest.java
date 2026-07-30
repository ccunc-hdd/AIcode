package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.service.lowcode.pipeline.ValidationResult;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * classic_list 外置左树区确定性纠正：删 layoutZones/nativeBlocks 侧栏，落到 lc-list showTree。
 */
class LowcodeWriteClassicListTreeCorrectionTest {

    private final LowcodeAnalysisValidator validator = new LowcodeAnalysisValidator();
    private final StubComponentDocHelper componentDocHelper = new StubComponentDocHelper();
    private final StubPageFieldHelper pageFieldHelper = new StubPageFieldHelper();

    @BeforeEach
    void injectDependencies() throws Exception {
        inject(validator, "componentDocHelper", componentDocHelper);
        inject(validator, "pageFieldHelper", pageFieldHelper);
    }

    @Test
    void correctWriteClassicListExternalTreeZones_removesLeftTreeZoneAndEnablesShowTree() {
        String analysis = """
                <analysis>规划了外置左树</analysis>
                <mapping_json>
                {
                  "pageType": "classic_list",
                  "tableName": "lc_progress",
                  "layoutZones": [
                    {"slot": "left_tree", "label": "左侧组织树", "role": "nav"},
                    {"slot": "main_list", "label": "主列表"}
                  ],
                  "nativeBlocks": [
                    {"slot": "left_nav", "label": "导航树"}
                  ],
                  "components": [
                    {"slot": "main_list", "label": "列表", "component": "lc-list", "tableName": "lc_progress"}
                  ],
                  "services": []
                }
                </mapping_json>
                """;

        String corrected = validator.correctWriteClassicListExternalTreeZones(analysis);
        JSONObject mapping = validator.extractMappingJson(corrected);

        assertEquals(1, mapping.getJSONArray("layoutZones").size());
        assertEquals("main_list", mapping.getJSONArray("layoutZones").getJSONObject(0).getString("slot"));
        assertTrue(mapping.getJSONArray("nativeBlocks") == null
                || mapping.getJSONArray("nativeBlocks").isEmpty());

        JSONObject list = mapping.getJSONArray("components").getJSONObject(0);
        assertTrue(Boolean.TRUE.equals(list.getBoolean("showTree"))
                || isShowTreeInProps(list));

        ValidationResult validation = validator.validateWriteMapping(mapping, new SysLcPageSource(), null);
        assertTrue(validation.isValid(), validation.toRetryFeedback());
    }

    @Test
    void correctWriteClassicListExternalTreeZones_skipsNonClassicList() {
        String analysis = """
                <mapping_json>
                {
                  "pageType": "portal",
                  "layoutZones": [{"slot": "left_nav", "label": "模块导航"}],
                  "components": [],
                  "services": []
                }
                </mapping_json>
                """;

        String corrected = validator.correctWriteClassicListExternalTreeZones(analysis);
        JSONObject mapping = validator.extractMappingJson(corrected);
        assertEquals(1, mapping.getJSONArray("layoutZones").size());
        assertEquals("left_nav", mapping.getJSONArray("layoutZones").getJSONObject(0).getString("slot"));
    }

    @Test
    void correctWriteClassicListExternalTreeZones_noopWhenNoExternalTree() {
        String analysis = """
                <mapping_json>
                {
                  "pageType": "classic_list",
                  "layoutZones": [{"slot": "main_list", "label": "主列表"}],
                  "components": [
                    {"slot": "main_list", "component": "lc-list", "tableName": "lc_progress", "showTree": true}
                  ],
                  "services": []
                }
                </mapping_json>
                """;

        String corrected = validator.correctWriteClassicListExternalTreeZones(analysis);
        JSONObject mapping = validator.extractMappingJson(corrected);
        assertEquals(1, mapping.getJSONArray("layoutZones").size());
        assertTrue(mapping.getJSONArray("components").getJSONObject(0).getBooleanValue("showTree"));
    }

    @Test
    void correctWriteClassicListExternalTreeZones_stripsZoneTableMappingsForRemovedSlots() {
        String analysis = """
                <mapping_json>
                {
                  "pageType": "classic_list",
                  "layoutZones": [
                    {"slot": "left_tree", "label": "左树"},
                    {"slot": "main_list", "label": "主列表"}
                  ],
                  "zoneTableMappings": [
                    {"slot": "left_tree", "tableName": "sys_dept", "tableResolved": true},
                    {"slot": "main_list", "tableName": "lc_progress", "tableResolved": true}
                  ],
                  "components": [
                    {"slot": "main_list", "component": "lc-list", "tableName": "lc_progress"}
                  ],
                  "services": []
                }
                </mapping_json>
                """;

        String corrected = validator.correctWriteClassicListExternalTreeZones(analysis);
        JSONObject mapping = validator.extractMappingJson(corrected);
        JSONArray zones = mapping.getJSONArray("zoneTableMappings");
        assertEquals(1, zones.size());
        assertEquals("main_list", zones.getJSONObject(0).getString("slot"));
        assertFalse(hasSlot(mapping.getJSONArray("layoutZones"), "left_tree"));
    }

    private static boolean isShowTreeInProps(JSONObject list) {
        JSONObject props = list.getJSONObject("props");
        if (props == null) {
            return false;
        }
        return Boolean.TRUE.equals(props.getBoolean("showTree"))
                || Boolean.TRUE.equals(props.getBoolean("show-tree"));
    }

    private static boolean hasSlot(JSONArray array, String slot) {
        if (array == null) {
            return false;
        }
        for (int i = 0; i < array.size(); i++) {
            JSONObject item = array.getJSONObject(i);
            if (item != null && slot.equals(item.getString("slot"))) {
                return true;
            }
        }
        return false;
    }

    private static void inject(Object target, String fieldName, Object value) throws Exception {
        var field = LowcodeAnalysisValidator.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    /** 与 LowcodeWriteMappingValidatorTest 同构的最小 stub。 */
    static class StubComponentDocHelper extends LowcodeComponentDocHelper {
        @Override
        public java.util.Set<String> getWriteBuiltinComponents() {
            return java.util.Set.of(
                    "lc-list", "lc-form", "lc-stats", "lc-chart", "lc-button", "lc-button-link",
                    "lc-audit-record", "lc-todo-list", "lc-message-list", "lc-relate-form-list",
                    "lc-calendar", "lc-gantt");
        }
    }

    static class StubPageFieldHelper extends LowcodePageFieldHelper {
        @Override
        public java.util.Set<String> loadRegisteredTableNames(SysLcPageSource source,
                com.huidiandian.ai.domain.vo.AgentConvertReqVo vo) {
            return java.util.Set.of("lc_progress", "sys_dept");
        }
    }
}
