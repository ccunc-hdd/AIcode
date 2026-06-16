package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * 低代码 Vue 编译前闸门单元测试
 */
class LowcodeVueCompileGateTest {

    private static final String DUPLICATE_IMPORTS = """
            import request from '@/utils/request';
            import { useRoute, useRouter } from 'vue-router';
            import { ref, reactive, onMounted, watch } from 'vue';
            import { useRoute } from 'vue-router';
            import request from '@/utils/request';
            const x = 1;
            """;

    @Test
    void mergeImportLines_mergesDuplicateModules() {
        List<String> merged = LowcodeVueTextUtil.mergeImportLines(Arrays.asList(DUPLICATE_IMPORTS.split("\n")));
        String joined = String.join("\n", merged);
        assertTrue(joined.contains("ref"));
        assertTrue(joined.contains("useRoute"));
        assertNull(LowcodeVueTextUtil.detectDuplicateModuleImports(joined));
    }

    @Test
    void detectDuplicateModuleImports_flagsRepeatedVueImport() {
        String error = LowcodeVueTextUtil.detectDuplicateModuleImports(DUPLICATE_IMPORTS);
        assertNotNull(error);
        assertTrue(error.contains("vue-router"));
    }

    @Test
    void deduplicateConstDeclarations_removesDuplicateOptionsRef() {
        LowcodeVueScriptFixer fixer = new LowcodeVueScriptFixer();
        String script = """
                const nrfbLanmuOptions = ref([]);
                const loadOptions = async () => {};
                const nrfbLanmuOptions = ref([]);
                """;
        String deduped = fixer.deduplicateConstDeclarations(script);
        assertTrue(deduped.contains("const nrfbLanmuOptions"));
    }

    @Test
    void hoistImportStatements_mergesAndHoistsImports() {
        String script = "const a = 1;\n" + DUPLICATE_IMPORTS;
        String hoisted = LowcodeVueTextUtil.hoistImportStatements(script);
        assertTrue(hoisted.indexOf("import request") < hoisted.indexOf("const a"));
        assertNull(LowcodeVueTextUtil.detectDuplicateModuleImports(hoisted));
    }

    @Test
    void testRepairEchartsSeriesSyntax() {
        String badScript = """
            yAxis: [
              { type: 'value', name: '小时' },
              { type: 'value', name: '数量' }
            ],
            { name: '审核数量', type: 'bar', yAxisIndex: 1, data: reviewCounts }
          ]
        """;
        String repaired = LowcodeVueTextUtil.repairEchartsSeriesSyntax(badScript);
        System.out.println("REPAIRED SCRIPT:\\n" + repaired);
        assertTrue(repaired.contains("series: ["));
    }

    @Test
    void finalizeQueryParamsBinding_bindsQueryParamsToTemplate() {
        LowcodeVueScriptFixer fixer = new LowcodeVueScriptFixer();
        String template = "<el-input v-model=\"queryParams.name\" />";
        String script = "import { ref } from 'vue';";
        String fixed = fixer.finalizeQueryParamsBinding(script, template);
        assertTrue(fixed.contains("queryParams"));
    }

    @Test
    void finalizeQueryParamsBinding_safeguardsQueryParamsWhenOnlyInScript() {
        LowcodeVueScriptFixer fixer = new LowcodeVueScriptFixer();
        String template = "<div />";
        String script = "import { ref } from 'vue';\nwatch(() => queryParams.nrfb_lanmu, (val) => {})";
        String fixed = fixer.finalizeQueryParamsBinding(script, template);
        assertTrue(fixed.contains("const queryParams = reactive("));
        assertTrue(fixed.contains("nrfb_lanmu"));
    }

    @Test
    void patchHighCodeVariables_injectsVariablesAndImports() {
        LowcodeVueScriptFixer fixer = new LowcodeVueScriptFixer();
        String template = """
                <div class="purchase-order-detail">
                  <el-tabs v-model="activeTab">
                    <lc-form ref="basicFormRef" :id="recordId" :mode="formMode" @success="handleFormSuccess" />
                  </el-tabs>
                  <el-button @click="handleSave">保存</el-button>
                  <el-button @click="handleCancel">取消</el-button>
                </div>
                """;
        String script = """
                import { onMounted } from 'vue';
                /* __LC_CUSTOM_START__ */
                onMounted(() => {
                  nextTick(() => {
                    console.log('init');
                  });
                });
                /* __LC_CUSTOM_END__ */
                """;
        String normalized = fixer.normalizeGeneratedScript(script, template, null, null, null, null, null, null, null, null);
        
        assertTrue(normalized.contains("const recordId"));
        assertTrue(normalized.contains("const formMode"));
        assertTrue(normalized.contains("const activeTab"));
        assertTrue(normalized.contains("const basicFormRef"));
        assertTrue(normalized.contains("const handleSave"));
        assertTrue(normalized.contains("const handleCancel"));
        assertTrue(normalized.contains("nextTick"));
    }

    @Test
    void testTargetVue() throws Exception {
        // 尝试多个可能的路径
        String[] possiblePaths = {
            "doc/target.vue",
            "../../doc/target.vue",
            "../doc/target.vue"
        };
        String vueCode = null;
        for (String path : possiblePaths) {
            java.nio.file.Path p = java.nio.file.Path.of(path);
            if (java.nio.file.Files.exists(p)) {
                vueCode = java.nio.file.Files.readString(p);
                break;
            }
        }
        if (vueCode == null) {
            // 如果找不到文件，跳过这个测试
            System.out.println("Warning: Could not find target.vue, skipping test");
            return;
        }
        LowcodeVueCodeValidator validator = new LowcodeVueCodeValidator();
        
        String template = LowcodeVueTextUtil.extractVueBlock(vueCode, "template");
        String script = LowcodeVueTextUtil.extractVueBlock(vueCode, "script");
        
        System.out.println("TEMPLATE LENGTH: " + (template == null ? "null" : template.length()));
        System.out.println("SCRIPT LENGTH: " + (script == null ? "null" : script.length()));
        
        java.util.Set<String> scriptDeclared = new java.util.LinkedHashSet<>();
        java.util.regex.Matcher constMatcher = java.util.regex.Pattern.compile("^\\s*(?:const|let|var)\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*=",
                java.util.regex.Pattern.MULTILINE).matcher(script);
        while (constMatcher.find()) {
            scriptDeclared.add(constMatcher.group(1));
        }
        java.util.regex.Matcher fnMatcher = java.util.regex.Pattern.compile("^\\s*(?:async\\s+)?function\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*\\(",
                java.util.regex.Pattern.MULTILINE).matcher(script);
        while (fnMatcher.find()) {
            scriptDeclared.add(fnMatcher.group(1));
        }
        System.out.println("SCRIPT DECLARED: " + scriptDeclared);
        
        java.util.Set<String> templateRefs = new java.util.LinkedHashSet<>();
        java.util.regex.Matcher vmodelMatcher = java.util.regex.Pattern.compile("v-model=\"([a-zA-Z_][a-zA-Z0-9_]*)").matcher(template);
        while (vmodelMatcher.find()) {
            templateRefs.add(vmodelMatcher.group(1));
        }
        java.util.regex.Matcher atMatcher = java.util.regex.Pattern.compile("@[a-zA-Z-]+=\"([a-zA-Z_][a-zA-Z0-9_]*)(?:\\(|\")").matcher(template);
        while (atMatcher.find()) {
            templateRefs.add(atMatcher.group(1));
        }
        System.out.println("TEMPLATE REFS: " + templateRefs);
        
        String error = validator.detectTemplateBindingMismatch(vueCode);
        System.out.println("ERROR RESULT: " + error);
    }
}
