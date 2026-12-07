package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.service.lowcode.pipeline.ValidationIssue;
import com.huidiandian.ai.service.lowcode.pipeline.ValidationResult;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 一键编写 W1 硬校验（表/组件/服务数量）单元测试。
 */
class LowcodeWriteMappingValidatorTest {

    private final LowcodeAnalysisValidator validator = new LowcodeAnalysisValidator();
    private final StubPageFieldHelper pageFieldHelper = new StubPageFieldHelper();
    private final StubComponentDocHelper componentDocHelper = new StubComponentDocHelper();

    @BeforeEach
    void injectDependencies() throws Exception {
        injectField(validator, "pageFieldHelper", pageFieldHelper);
        injectField(validator, "componentDocHelper", componentDocHelper);
    }

    @Test
    void validateWriteMapping_passesValidClassicList() {
        JSONObject mapping = JSON.parseObject("""
                {
                  "pageType": "classic_list",
                  "tableName": "lc_progress",
                  "components": [
                    {"slot": "main", "label": "列表", "component": "lc-list", "tableName": "lc_progress"}
                  ],
                  "services": []
                }
                """);
        SysLcPageSource source = new SysLcPageSource();
        ValidationResult result = validator.validateWriteMapping(mapping, source, null);
        assertTrue(result.isValid(), result.toRetryFeedback());
    }

    @Test
    void validateWriteMapping_rejectsUnknownTableAndComponent() {
        JSONObject mapping = JSON.parseObject("""
                {
                  "pageType": "classic_list",
                  "tableName": "lc_invented",
                  "components": [
                    {"slot": "main", "label": "列表", "component": "lc-magic", "tableName": "lc_invented"}
                  ],
                  "services": [{"serviceCode": "api_stats_1"}]
                }
                """);
        ValidationResult result = validator.validateWriteMapping(mapping, new SysLcPageSource(), null);
        assertFalse(result.isValid());
        assertTrue(hasErrorType(result, "TABLE_NOT_IN_WHITELIST"));
        assertTrue(hasErrorType(result, "INVALID_COMPONENT"));
        String feedback = result.toRetryFeedback();
        assertTrue(feedback.contains("TABLE_NOT_IN_WHITELIST"));
        assertTrue(feedback.contains("INVALID_COMPONENT"));
    }

    @Test
    void validateWriteMapping_rejectsTooManyServices() {
        JSONObject mapping = JSON.parseObject("""
                {
                  "pageType": "classic_list",
                  "components": [
                    {"slot": "main", "label": "列表", "component": "lc-list", "tableName": "lc_progress"}
                  ],
                  "services": [
                    {"serviceCode": "api_1"},
                    {"serviceCode": "api_2"},
                    {"serviceCode": "api_3"},
                    {"serviceCode": "api_4"},
                    {"serviceCode": "api_5"},
                    {"serviceCode": "api_6"},
                    {"serviceCode": "api_7"}
                  ]
                }
                """);
        ValidationResult result = validator.validateWriteMapping(mapping, new SysLcPageSource(), null);
        assertFalse(result.isValid());
        assertTrue(hasErrorType(result, "TOO_MANY_SERVICES"));
    }

    @Test
    void validateWriteMapping_rejectsUnknownParentKey() {
        pageFieldHelper.tableColumns = Set.of("id", "parent_id", "name");
        JSONObject mapping = JSON.parseObject("""
                {
                  "pageType": "master_detail",
                  "tableName": "lc_progress",
                  "components": [
                    {"slot": "main", "label": "主表", "component": "lc-form", "tableName": "lc_progress"}
                  ],
                  "subTables": [
                    {"tableName": "lc_progress", "parentKey": "fake_fk"}
                  ],
                  "services": []
                }
                """);
        ValidationResult result = validator.validateWriteMapping(mapping, new SysLcPageSource(), null);
        assertFalse(result.isValid());
        assertTrue(hasErrorType(result, "COLUMN_NOT_IN_WHITELIST"));
    }

    @Test
    void validateWriteMapping_allowsEmptyTableNameOnButton() {
        JSONObject mapping = JSON.parseObject("""
                {
                  "pageType": "classic_list",
                  "tableName": "lc_progress",
                  "components": [
                    {"slot": "main", "label": "列表", "component": "lc-list", "tableName": "lc_progress"},
                    {"slot": "actions", "label": "新增", "component": "lc-button"}
                  ],
                  "services": []
                }
                """);
        ValidationResult result = validator.validateWriteMapping(mapping, new SysLcPageSource(), null);
        assertTrue(result.isValid(), result.toRetryFeedback());
    }

    @Test
    void validateWriteMapping_rejectsStandaloneFormWithoutLcForm() {
        JSONObject mapping = JSON.parseObject("""
                {
                  "pageType": "standalone_form",
                  "tableName": "lc_progress",
                  "components": [
                    {"slot": "modules", "label": "关联模块", "component": "lc-relate-form-list", "tableName": "lc_progress"}
                  ],
                  "nativeBlocks": [
                    {"slot": "header_info", "label": "上方信息栏", "serviceCode": "api_native_header_info"}
                  ],
                  "services": []
                }
                """);
        ValidationResult result = validator.validateWriteMapping(mapping, new SysLcPageSource(), null);
        assertFalse(result.isValid());
        assertTrue(hasErrorType(result, "MISSING_LC_FORM"));
        assertTrue(hasErrorType(result, "INVALID_NATIVE_BLOCK"));
    }

    @Test
    void validateWriteMapping_acceptsStandaloneFormWithLcForm() {
        JSONObject mapping = JSON.parseObject("""
                {
                  "pageType": "standalone_form",
                  "tableName": "lc_progress",
                  "components": [
                    {"slot": "main", "label": "主表单", "component": "lc-form", "tableName": "lc_progress"}
                  ],
                  "services": []
                }
                """);
        ValidationResult result = validator.validateWriteMapping(mapping, new SysLcPageSource(), null);
        assertTrue(result.isValid(), result.toRetryFeedback());
    }

    @Test
    void validateWriteMapping_rejectsStandaloneFormRelateWithoutExplicitDemand() {
        JSONObject mapping = JSON.parseObject("""
                {
                  "pageType": "standalone_form",
                  "tableName": "lc_progress",
                  "components": [
                    {"slot": "main", "label": "主表单", "component": "lc-form", "tableName": "lc_progress"},
                    {"slot": "modules", "label": "关联模块", "component": "lc-relate-form-list", "tableName": "lc_progress"}
                  ],
                  "services": []
                }
                """);
        SysLcPageSource source = new SysLcPageSource();
        source.setPageDescription("报送详情页，展示主表字段并支持编辑保存。");
        ValidationResult result = validator.validateWriteMapping(mapping, source, null);
        assertFalse(result.isValid());
        assertTrue(hasErrorType(result, "UNEXPECTED_RELATE_FORM_LIST"));
    }

    @Test
    void validateWriteMapping_rejectsStandaloneFormRelateWithVagueRelateModuleWording() {
        JSONObject mapping = JSON.parseObject("""
                {
                  "pageType": "standalone_form",
                  "tableName": "lc_progress",
                  "components": [
                    {"slot": "main", "label": "主表单", "component": "lc-form", "tableName": "lc_progress"},
                    {"slot": "modules", "label": "关联模块页签", "component": "lc-relate-form-list", "tableName": "lc_progress"}
                  ],
                  "services": []
                }
                """);
        SysLcPageSource source = new SysLcPageSource();
        source.setPageDescription("信息报送进度详情页，展示主表字段，可查看关联模块信息并编辑保存。");
        ValidationResult result = validator.validateWriteMapping(mapping, source, null);
        assertFalse(result.isValid());
        assertTrue(hasErrorType(result, "UNEXPECTED_RELATE_FORM_LIST"));
    }

    @Test
    void validateWriteMapping_allowsStandaloneFormRelateWhenDescriptionExplicit() {
        JSONObject mapping = JSON.parseObject("""
                {
                  "pageType": "standalone_form",
                  "tableName": "lc_progress",
                  "components": [
                    {"slot": "main", "label": "主表单", "component": "lc-form", "tableName": "lc_progress"},
                    {"slot": "modules", "label": "关联模块", "component": "lc-relate-form-list", "tableName": "lc_progress"}
                  ],
                  "services": []
                }
                """);
        SysLcPageSource source = new SysLcPageSource();
        source.setPageDescription("详情页下方用页签展示关联子表与子模块数据。");
        ValidationResult result = validator.validateWriteMapping(mapping, source, null);
        assertTrue(result.isValid(), result.toRetryFeedback());
    }

    @Test
    void validateWriteMapping_allowsMasterDetailRelateWithoutDetailKeywords() {
        JSONObject mapping = JSON.parseObject("""
                {
                  "pageType": "master_detail",
                  "tableName": "lc_progress",
                  "components": [
                    {"slot": "main", "label": "列表", "component": "lc-list", "tableName": "lc_progress"},
                    {"slot": "modules", "label": "关联模块", "component": "lc-relate-form-list", "tableName": "lc_progress"}
                  ],
                  "services": []
                }
                """);
        SysLcPageSource source = new SysLcPageSource();
        source.setPageDescription("主从工作台，左侧列表右侧编辑。");
        ValidationResult result = validator.validateWriteMapping(mapping, source, null);
        assertTrue(result.isValid(), result.toRetryFeedback());
    }

    @Test
    void validationResult_toRetryFeedback_limitsToTen() {
        ValidationResult result = ValidationResult.ok();
        for (int i = 0; i < 12; i++) {
            result.addError(ValidationIssue.of("INVALID_COMPONENT", "components[" + i + "].component",
                    "only lc-*", "fix related fields only"));
        }
        String feedback = result.toRetryFeedback();
        assertTrue(feedback.contains("另有 2 条错误已省略"));
        assertEquals(12, result.getErrors().size());
    }

    @Test
    void validationResult_toUserSummary_includesIssueDetails() {
        ValidationResult result = ValidationResult.ok();
        result.addError(ValidationIssue.of("UNEXPECTED_RELATE_FORM_LIST", "components",
                "standalone_form 默认不规划 lc-relate-form-list", "删除 lc-relate-form-list"));
        result.addError(ValidationIssue.of("TABLE_NOT_IN_WHITELIST", "tableName",
                "表名须在白名单", "改用附录 B 表名"));
        String summary = result.toUserSummary("W1 硬校验未通过", 3);
        assertTrue(summary.startsWith("W1 硬校验未通过"));
        assertTrue(summary.contains("[UNEXPECTED_RELATE_FORM_LIST]"));
        assertTrue(summary.contains("standalone_form 默认不规划 lc-relate-form-list"));
        assertTrue(summary.contains("[TABLE_NOT_IN_WHITELIST]"));
    }

    private static boolean hasErrorType(ValidationResult result, String errorType) {
        return result.getErrors().stream().anyMatch(e -> errorType.equals(e.getErrorType()));
    }

    private static void injectField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static class StubPageFieldHelper extends LowcodePageFieldHelper {
        private Set<String> tableColumns = Collections.emptySet();

        @Override
        public Set<String> loadRegisteredTableNames(SysLcPageSource source,
                com.huidiandian.ai.domain.vo.AgentConvertReqVo vo) {
            return new LinkedHashSet<>(List.of("lc_progress", "lc_report", "sys_dept"));
        }

        @Override
        public Set<String> loadTableColumnsByName(String tableName) {
            return tableColumns;
        }
    }

    private static class StubComponentDocHelper extends LowcodeComponentDocHelper {
        @Override
        public Set<String> getWriteBuiltinComponents() {
            return new LinkedHashSet<>(List.of(
                    "lc-list", "lc-form", "lc-stats", "lc-chart",
                    "lc-button", "lc-button-link",
                    "lc-audit-record", "lc-todo-list", "lc-message-list",
                    "lc-relate-form-list",
                    "lc-calendar", "lc-gantt", "city-select"));
        }
    }
}
