package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * 低代码 Vue 编译前闸门金样例：import 合并、recordId watch 规范化与静态结构检测。
 */
class LowcodeVueCompileGateTest {

    private static final String MALFORMED_RECORD_ID_WATCH = """
            const getDetail = async () => {};
            watch(() => [recordId.value, formMode.value], ([newId, newMode]) => {
              if (typeof isReadonly !== 'undefined') isReadonly.value = newMode === 'view';
              if (newId && !['add', 'relate'].includes(newMode)) {
                if (typeof isNew !== 'undefined') isNew.value = false;
              }
              if (typeof getDetail === 'function') getDetail();
              else if (typeof loadDetail === 'function') loadDetail();
              }
            }, { immediate: true });
            /* __LC_PLATFORM_CRUD_END__ */
            """;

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
        assertEquals(1, countLinesContaining(joined, "from 'vue'"));
        assertEquals(1, countLinesContaining(joined, "from 'vue-router'"));
        assertEquals(1, countLinesContaining(joined, "from '@/utils/request'"));
        assertTrue(joined.contains("ref"));
        assertTrue(joined.contains("useRoute"));
        assertNull(LowcodeVueTextUtil.detectDuplicateModuleImports(joined));
    }

    @Test
    void detectDuplicateModuleImports_flagsRepeatedVueImport() {
        String error = LowcodeVueTextUtil.detectDuplicateModuleImports(DUPLICATE_IMPORTS);
        assertNotNull(error);
        assertTrue(error.contains("vue"));
    }

    @Test
    void detectRecordIdWatchStructureIssues_flagsMalformedWatch() {
        String error = LowcodeVueTextUtil.detectRecordIdWatchStructureIssues(MALFORMED_RECORD_ID_WATCH);
        assertNotNull(error, () -> "畸形 recordId watch 应被静态校验拦截");
    }

    @Test
    void normalizeRecordIdWatch_repairsMalformedWatch() {
        LowcodeVueDetailPageInjector injector = new LowcodeVueDetailPageInjector();
        String normalized = injector.normalizeRecordIdWatch(MALFORMED_RECORD_ID_WATCH);
        assertEquals(1, LowcodeVueTextUtil.countRecordIdWatchBlocks(normalized));
        assertNull(LowcodeVueTextUtil.detectRecordIdWatchStructureIssues(normalized));
        assertTrue(normalized.indexOf("getDetail()") < normalized.indexOf("/* __LC_PLATFORM_CRUD_END__ */"));
    }

    @Test
    void deduplicateConstDeclarations_removesDuplicateOptionsRef() {
        LowcodeVueScriptFixer fixer = new LowcodeVueScriptFixer();
        String script = """
                /* __LC_PLATFORM_CRUD_START__ */
                const nrfbLanmuOptions = ref([]);
                const loadOptions = async () => {};
                /* __LC_PLATFORM_CRUD_END__ */
                const nrfbLanmuOptions = ref([]);
                """;
        String deduped = fixer.deduplicateConstDeclarations(script);
        assertEquals(1, countLinesContaining(deduped, "const nrfbLanmuOptions"));
    }

    @Test
    void hoistImportStatements_mergesAndHoistsImports() {
        String script = "const a = 1;\n" + DUPLICATE_IMPORTS;
        String hoisted = LowcodeVueTextUtil.hoistImportStatements(script);
        assertTrue(hoisted.indexOf("import request") < hoisted.indexOf("const a"));
        assertNull(LowcodeVueTextUtil.detectDuplicateModuleImports(hoisted));
    }

    @Test
    void injectMissingTemplateBindings_embeddedListFixesQueryParamsAndHandlers() {
        LowcodeVueScriptFixer fixer = new LowcodeVueScriptFixer();
        LowcodeVueScriptBindingValidator validator = new LowcodeVueScriptBindingValidator();
        String template = """
                <el-table v-loading="loading" :data="dataList" @selection-change="handleSelectionChange">
                  <template #default="scope">
                    <el-button @click="handleView(scope.row)">查看</el-button>
                    <el-button @click="handleUpdate(scope.row)">修改</el-button>
                    <el-button @click="handleDelete(scope.row)">删除</el-button>
                  </template>
                </el-table>
                <pagination :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />
                """;
        String script = """
                import { ref } from 'vue';
                import request from '@/utils/request';
                const tableName = ref('lc_nrfb');
                const noop = queryParams.value;
                const getDetail = async () => {};
                """;
        String fixed = fixer.injectMissingTemplateBindings(script, template);
        String vue = "<template>\n" + template + "\n</template>\n\n<script setup>\n" + fixed + "\n</script>";
        assertTrue(fixed.contains("const queryParams = reactive"));
        assertTrue(fixed.contains("const handleSelectionChange"));
        assertTrue(fixed.contains("const getList = async"));
        assertTrue(!fixed.contains("const getList = ref"));
        assertNull(validator.validate(vue), () -> validator.validate(vue));
    }

    @Test
    void targetVueScript_normalizesToSingleValidWatch() throws Exception {
        Path targetVue = Paths.get("../../doc/target.vue").normalize().toAbsolutePath();
        if (!Files.isRegularFile(targetVue)) {
            return;
        }
        String vue = Files.readString(targetVue, StandardCharsets.UTF_8);
        String script = LowcodeVueTextUtil.extractVueBlock(vue, "script");
        assertNotNull(script);
        assertTrue(script.contains("getDetail"));

        LowcodeVueDetailPageInjector injector = new LowcodeVueDetailPageInjector();
        String normalized = injector.normalizeRecordIdWatch(script);
        normalized = LowcodeVueTextUtil.hoistImportStatements(normalized);

        assertEquals(1, LowcodeVueTextUtil.countRecordIdWatchBlocks(normalized));
        assertNull(LowcodeVueTextUtil.detectRecordIdWatchStructureIssues(normalized));
        assertNull(LowcodeVueTextUtil.detectDuplicateModuleImports(normalized));
    }

    private static int countLinesContaining(String text, String needle) {
        int count = 0;
        for (String line : text.split("\n")) {
            if (line.contains(needle)) {
                count++;
            }
        }
        return count;
    }
}
