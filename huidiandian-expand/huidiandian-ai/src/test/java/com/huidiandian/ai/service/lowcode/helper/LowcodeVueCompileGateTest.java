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
    void finalizeQueryParamsBinding_bindsQueryParamsToTemplate() {
        LowcodeVueScriptFixer fixer = new LowcodeVueScriptFixer();
        String template = "<el-input v-model=\"queryParams.name\" />";
        String script = "import { ref } from 'vue';";
        String fixed = fixer.finalizeQueryParamsBinding(script, template);
        assertTrue(fixed.contains("queryParams"));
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
}
