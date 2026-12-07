package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;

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
  void detectUnterminatedStringLiterals_flagsMultilineSingleQuote() {
    String script = """
        function finishDemo() {
          ElMessageBox.alert(
            '本次 AI 托管操作已完成：
        · 快捷入口 6 项
        · AI 按钮 7 个',
            '提示'
          )
        }
        """;
    String error = LowcodeVueTextUtil.detectUnterminatedStringLiterals(script);
    assertNotNull(error);
    assertTrue(error.contains("未闭合"));
  }

  @Test
  void detectUnterminatedStringLiterals_allowsTemplateLiteralMultiline() {
    String script = """
        ElMessageBox.alert(
          `本次 AI 托管操作已完成：
        · 快捷入口 6 项`,
          '提示'
        )
        """;
    assertNull(LowcodeVueTextUtil.detectUnterminatedStringLiterals(script));
  }

  @Test
  void repairMultilineStringLiterals_fixesCrossLineSingleQuote() {
    String script = """
        setTimeout(() => {
          const replies = {
            workbench: '推理过程：分析当前用户
        返回内容：课程审核提醒5条',
          };
        }, 1000);
        """;
    String repaired = LowcodeVueTextUtil.repairMultilineStringLiterals(script);
    assertNull(LowcodeVueTextUtil.detectUnterminatedStringLiterals(repaired));
    assertTrue(repaired.contains("\\n"), () -> "repaired=" + repaired);
  }

  @Test
  void repairMultilineStringLiterals_preservesTemplateLiteralMultiline() {
    String script = """
        const msg = `第一行
        第二行`;
        const ok = '单行';
        """;
    String repaired = LowcodeVueTextUtil.repairMultilineStringLiterals(script);
    assertEquals(script, repaired);
    assertNull(LowcodeVueTextUtil.detectUnterminatedStringLiterals(repaired));
  }

  @Test
  void repairVueSourceMultilineStringLiterals_rewritesScriptBlockOnly() {
    String vue = """
        <template><div/></template>
        <script setup>
        const text = '第一行
        第二行';
        </script>
        """;
    String repaired = LowcodeVueTextUtil.repairVueSourceMultilineStringLiterals(vue);
    assertTrue(repaired.contains("<template>"));
    assertNull(LowcodeVueTextUtil.detectUnterminatedStringLiterals(
        LowcodeVueTextUtil.extractVueBlock(repaired, "script")));
    assertTrue(repaired.contains("\\n"), () -> "repaired=" + repaired);
  }

  @Test
  void repairBrokenNewlineRegexLiterals_rewritesCrLfSlashPair() {
    String broken = "const lines = text.split(/" + "\r?\n" + "/).map(s => s)";
    // 上面 Java 字符串 "\r?\n" 是 CR + '?' + LF
    String repaired = LowcodeVueTextUtil.repairBrokenNewlineRegexLiterals(broken);
    assertTrue(repaired.contains("/\\u000d?\\u000a/"), () -> repaired);
    assertFalse(repaired.contains("/\r"), () -> repaired);
  }

  @Test
  void repairBrokenNewlineRegexLiterals_coversBareLfCrLfAndCrOnly() {
    String broken = "const lines = text.replace(/" + "\r" + "/g, '').split(/" + "\n" + "/)"
        + "\nconst crlf = raw.split(/" + "\r\n" + "/)";
    String repaired = LowcodeVueTextUtil.repairBrokenNewlineRegexLiterals(broken);

    assertTrue(repaired.contains("replace(/\\u000d/g, '')"), () -> repaired);
    assertTrue(repaired.contains("split(/\\u000a/)"), () -> repaired);
    assertTrue(repaired.contains("split(/\\u000d\\u000a/)"), () -> repaired);
    // 语句间的真实换行属于正常排版，不得被改写
    assertTrue(repaired.contains("/\\u000a/)\nconst crlf"), () -> repaired);
  }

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
    assertEquals(1, countOccurrences(deduped, "const nrfbLanmuOptions"));
    assertTrue(deduped.contains("const loadOptions"));
  }

  @Test
  void deduplicateConstDeclarations_keepsSameNameLocalsInsideFunctions() {
    // getList / handleExport 各有一份 listRequestParams，不能当顶层重复声明删掉
    String script = ""
        + "const lc_lclist_1_getList = async () => {\n"
        + "  try {\n"
        + "    const listRequestParams = { ...lc_lclist_1_queryParams };\n"
        + "    await request({ params: listRequestParams });\n"
        + "  } catch (e) {}\n"
        + "};\n"
        + "const lc_lclist_1_handleExport = () => {\n"
        + "  const listRequestParams = { ...lc_lclist_1_queryParams };\n"
        + "  download('/x', listRequestParams);\n"
        + "};\n";
    String deduped = LowcodeVueTextUtil.deduplicateConstDeclarations(script);
    assertEquals(2, countOccurrences(deduped, "const listRequestParams"));
    assertTrue(deduped.contains("params: listRequestParams"));
    assertTrue(deduped.contains("download('/x', listRequestParams)"));
  }

  @Test
  void deduplicateConstDeclarations_removesDuplicateReactiveQueryFilters() {
    String script = """
        const queryFilters = reactive({
          oldYear: ''
        });
        const treeProps = {
          children: 'children'
        };
        const queryFilters = reactive({
          reportyear: '',
          infotype: ''
        });
        """;
    String deduped = LowcodeVueTextUtil.deduplicateConstDeclarations(script);
    assertEquals(1, countOccurrences(deduped, "const queryFilters"));
    assertTrue(deduped.contains("reportyear"));
    assertFalse(deduped.contains("oldYear"));
    assertTrue(deduped.contains("const treeProps"));
  }

  @Test
  void deduplicateConstDeclarations_removesDuplicateTopLevelMapLiteral() {
    // W3 常见：多处 dict/状态映射都叫 const map = {...}，顶层重复会触发 Vite Identifier already declared
    String script = """
        const map = { normal: '普通', important: '重要' };
        const loadData = async () => {};
        const map = { draft: '草稿', published: '已发布' };
        """;
    String deduped = LowcodeVueTextUtil.deduplicateConstDeclarations(script);
    assertEquals(1, countOccurrences(deduped, "const map"));
    assertTrue(deduped.contains("draft"));
    assertFalse(deduped.contains("normal"));
    assertTrue(deduped.contains("const loadData"));
  }

  @Test
  void detectDuplicateConstDeclarations_ignoresSameNameLocalsInDifferentFunctions() {
    LowcodeVueCodeValidator validator = new LowcodeVueCodeValidator();
    String vue = """
        <template><div /></template>
        <script setup>
        const fnA = () => {
          const map = { a: 1 };
          return map;
        };
        const fnB = () => {
          const map = { b: 2 };
          return map;
        };
        </script>
        """;
    // 函数内同名局部变量合法，不应因顶层重复门禁误杀
    assertEquals(LowcodeAgentConstants.VUE_VALIDATE_SUCCESS,
        validator.validateGeneratedVue(vue, null, null, null, null));
  }

  @Test
  void normalizeGeneratedScript_dedupesTopLevelDuplicateMap() {
    LowcodeVueScriptFixer fixer = new LowcodeVueScriptFixer();
    String script = """
        const map = { normal: '普通' };
        const map = { draft: '草稿' };
        """;
    String normalized = fixer.normalizeGeneratedScript(script, "<div/>", null, null, null, null, null, null, null, null);
    assertEquals(1, countOccurrences(normalized, "const map"));
    assertTrue(normalized.contains("draft"));
  }

  @Test
  void extractVueBlock_template_ignoresNestedSlotAndTrailingDuplicateClosings() {
    // 复现 Vite Invalid end tag：插槽 </template> + AI 尾部重复闭合被 lastIndexOf 吞进内文
    String vue = """
        <template>
        <div class="page">
          <lc-list table-name="lc_demo">
            <template #card="{ row }">
              <el-card>{{ row.title }}</el-card>
            </template>
          </lc-list>
        </div>
        </template>
              </lc-list>
            </div>
          </div>
        </template>

        <script setup>
        const x = 1;
        </script>
        """;
    String template = LowcodeVueTextUtil.extractVueBlock(vue, "template");
    assertTrue(template.contains("<template #card"));
    assertTrue(template.contains("</lc-list>"));
    // 内文只保留插槽的一处 </template>，不含被吞进的根闭合
    assertEquals(1, countOccurrences(template.toLowerCase(), "</template>"));

    String rebuilt = "<template>\n" + template + "\n</template>\n\n<script setup>\nconst x = 1;\n</script>\n";
    assertEquals(2, countOccurrences(rebuilt.toLowerCase(), "</template>"));
    int rootClose = rebuilt.toLowerCase().indexOf("</template>",
        rebuilt.toLowerCase().indexOf("</template>") + 1);
    String afterRootClose = rebuilt.substring(rootClose + "</template>".length());
    assertFalse(afterRootClose.contains("</lc-list>"));
    assertFalse(afterRootClose.contains("</div>"));
  }

  private static int countOccurrences(String text, String sub) {
    int count = 0;
    int idx = 0;
    while ((idx = text.indexOf(sub, idx)) >= 0) {
      count++;
      idx += sub.length();
    }
    return count;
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
  void finalizeQueryParamsBinding_reinjectsMissingSearchParams() {
    LowcodeVueScriptFixer fixer = new LowcodeVueScriptFixer();
    String template = "<el-form :model=\"searchParams\"><el-input v-model=\"searchParams.keyword\" /></el-form>";
    // 模拟页面优化 SEARCH/REPLACE 删掉了 const searchParams，但模板/脚本仍引用
    String script = ""
        + "import { reactive, watch } from 'vue';\n"
        + "watch(() => searchParams.keyword, () => {});\n"
        + "const load = () => request({ params: searchParams });\n";
    String fixed = fixer.finalizeQueryParamsBinding(script, template);
    assertTrue(fixed.contains("const searchParams = reactive("));
    assertTrue(fixed.contains("keyword"));
    assertTrue(fixed.indexOf("const searchParams = reactive(") < fixed.indexOf("watch(() => searchParams"));
  }

  @Test
  void repairMissingGetListSearchParams_restoresUnpackedLocalDecl() {
    String script = ""
        + "const lc_lclist_1_queryParams = reactive({ pageNum: 1, pageSize: 10 });\n"
        + "const lc_lclist_1_getList = async () => {\n"
        + "  lc_lclist_1_loading.value = true;\n"
        + "  try {\n"
        + "    if (lc_lclist_1_prop_tableName.value) {\n"
        + "      await request({ params: searchParams });\n"
        + "    }\n"
        + "  } catch (e) {\n"
        + "    console.error('获取列表数据失败:', e);\n"
        + "  }\n"
        + "};\n";
    String fixed = LowcodeVueTextUtil.repairMissingGetListSearchParams(script);
    assertTrue(fixed.contains("const searchParams = {"));
    assertTrue(fixed.contains("...lc_lclist_1_prop_defaultQueryParams.value"));
    assertTrue(fixed.contains("Object.entries(lc_lclist_1_queryParams)"));
    assertTrue(fixed.indexOf("const searchParams") < fixed.indexOf("params: searchParams"));
  }

  @Test
  void repairGetListEmptyQueryOverride_filtersEmptyQueryParamsAfterDefault() {
    String script = ""
        + "const lc_lclist_1_getList = async () => {\n"
        + "  await request({\n"
        + "    params: {\n"
        + "      ...lc_lclist_1_prop_defaultQueryParams.value,\n"
        + "      ...lc_lclist_1_queryParams\n"
        + "    }\n"
        + "  });\n"
        + "};\n"
        + "download('/x', {\n"
        + "  ...(lc_lclist_1_prop_defaultQueryParams.value || {}),\n"
        + "  ...lc_lclist_1_queryParams\n"
        + "});\n";
    String fixed = LowcodeVueTextUtil.repairGetListEmptyQueryOverride(script);
    assertTrue(fixed.contains("Object.entries(lc_lclist_1_queryParams)"));
    assertTrue(fixed.contains("v !== ''"));
    assertFalse(fixed.contains("...lc_lclist_1_queryParams\n"));
    assertTrue(fixed.contains("...lc_lclist_1_prop_defaultQueryParams.value"));
  }

  @Test
  void repairGetListEmptyQueryOverride_idempotentWhenAlreadyFiltered() {
    String script = ""
        + "params: {\n"
        + "  ...lc_lclist_1_prop_defaultQueryParams.value,\n"
        + "  ...Object.fromEntries(Object.entries(lc_lclist_1_queryParams)"
        + ".filter(([, v]) => v !== '' && v != null && v !== undefined))\n"
        + "}\n";
    String fixed = LowcodeVueTextUtil.repairGetListEmptyQueryOverride(script);
    assertEquals(script, fixed);
  }

  @Test
  void repairMissingGetListSearchParams_injectsDefaultQueryParams_whenSearchParamsConstExistsButMissingMerge() {
    String script = ""
        + "const lc_lclist_1_queryParams = reactive({ pageNum: 1, pageSize: 10 });\n"
        + "const lc_lclist_1_getList = async () => {\n"
        + "  try {\n"
        + "    const searchParams = { ...lc_lclist_1_queryParams };\n"
        + "    await request({ params: searchParams });\n"
        + "  } catch (e) {}\n"
        + "};\n";
    String fixed = LowcodeVueTextUtil.repairMissingGetListSearchParams(script);
    assertTrue(fixed.contains("...lc_lclist_1_prop_defaultQueryParams.value"));
    assertTrue(fixed.contains("Object.entries(lc_lclist_1_queryParams)"));
    assertTrue(fixed.indexOf("const searchParams") < fixed.indexOf("params: searchParams"));
  }

  @Test
  void repairMissingGetListSearchParams_injectsDefaultQueryParams_whenListRequestParamsConstExistsButMissingMerge() {
    String script = ""
        + "const lc_lclist_1_queryParams = reactive({ pageNum: 1, pageSize: 10 });\n"
        + "const lc_lclist_1_getList = async () => {\n"
        + "  try {\n"
        + "    const listRequestParams = { ...lc_lclist_1_queryParams };\n"
        + "    await request({ params: listRequestParams });\n"
        + "  } catch (e) {}\n"
        + "};\n";
    String fixed = LowcodeVueTextUtil.repairMissingGetListSearchParams(script);
    assertTrue(fixed.contains("...lc_lclist_1_prop_defaultQueryParams.value"));
    assertTrue(fixed.contains("Object.entries(lc_lclist_1_queryParams)"));
    assertTrue(fixed.indexOf("const listRequestParams") < fixed.indexOf("params: listRequestParams"));
  }

  @Test
  void repairMissingGetListSearchParams_restoresListRequestParams() {
    String script = ""
        + "const lc_lclist_1_getList = async () => {\n"
        + "  try {\n"
        + "    await request({ params: listRequestParams });\n"
        + "  } catch (e) {}\n"
        + "};\n";
    String fixed = LowcodeVueTextUtil.repairMissingGetListSearchParams(script);
    assertTrue(fixed.contains("const listRequestParams = {"));
    assertTrue(fixed.indexOf("const listRequestParams") < fixed.indexOf("params: listRequestParams"));
  }

  @Test
  void repairUnpackedTreeClickHandlers_restoresMissingQueryParamsAssignment() {
    String script = ""
        + "const lc_lclist_1_queryParams = reactive({ pageNum: 1, pageSize: 10 });\n"
        + "const lc_lclist_1_prop_treeRelationField = ref('infotype');\n"
        + "const lc_lclist_1_prop_treeProps = ref({ label: 'label', children: 'children', value: 'id' });\n"
        + "const lc_lclist_1_handleTreeNodeClick = (nodeData) => {\n"
        + "  if (!nodeData) return;\n"
        + "  // AI 只改了样式，误删传参\n"
        + "  lc_lclist_1_handleQuery();\n"
        + "};\n";
    String fixed = LowcodeVueTextUtil.repairUnpackedTreeClickHandlers(script);
    assertTrue(fixed.contains("lc_lclist_1_queryParams[lc_lclist_1_prop_treeRelationField.value] = selectedVal"));
    assertTrue(fixed.contains("nodeData.id ?? nodeData.value"));
  }

  @Test
  void repairUnpackedLcListRefAccess_rewritesRefInstanceAccess() {
    String script = ""
        + "const handleNavNodeClick = data => {\n"
        + "  if (lcListRef.value) {\n"
        + "    const listInstance = lcListRef.value;\n"
        + "    if (listInstance.lc_lclist_1_queryParams && typeof listInstance.lc_lclist_1_handleQuery === 'function') {\n"
        + "      listInstance.lc_lclist_1_queryParams.reportyear = year;\n"
        + "      listInstance.lc_lclist_1_queryParams.infotype = infotype;\n"
        + "      listInstance.lc_lclist_1_handleQuery();\n"
        + "    }\n"
        + "  }\n"
        + "};\n";
    String fixed = LowcodeVueTextUtil.repairUnpackedLcListRefAccess(script);
    assertTrue(fixed.contains("lc_lclist_1_queryParams.reportyear = year"));
    assertTrue(fixed.contains("lc_lclist_1_handleQuery();"));
    assertFalse(fixed.contains("listInstance.lc_lclist_1_queryParams"));
    assertFalse(fixed.contains("lcListRef.value.lc_lclist_1"));
  }

  @Test
  void repairUnpackedLcListRefAccess_rewritesDirectRefCall() {
    String script = ""
        + "if (lcListRef.value && lcListRef.value.lc_lclist_1_handleQuery) {\n"
        + "  lcListRef.value.lc_lclist_1_handleQuery();\n"
        + "}\n";
    String fixed = LowcodeVueTextUtil.repairUnpackedLcListRefAccess(script);
    assertTrue(fixed.contains("lc_lclist_1_handleQuery();"));
    assertFalse(fixed.contains("lcListRef.value.lc_lclist_1_handleQuery"));
  }

  @Test
  void repairUnpackedTreeClickHandlers_keepsExistingQueryParamsAssignment() {
    String script = ""
        + "const lc_lclist_1_handleTreeNodeClick = (nodeData) => {\n"
        + "  lc_lclist_1_queryParams[lc_lclist_1_prop_treeRelationField.value] = nodeData.id;\n"
        + "  lc_lclist_1_handleQuery();\n"
        + "};\n";
    String fixed = LowcodeVueTextUtil.repairUnpackedTreeClickHandlers(script);
    assertTrue(fixed.contains("nodeData.id"));
    assertFalse(fixed.contains("selectedVal"));
  }

  @Test
  void hasTopLevelConstBinding_ignoresGetListLocalSearchParams() {
    String script = ""
        + "const lc_lclist_1_getList = async () => {\n"
        + "  try {\n"
        + "    const searchParams = { ...lc_lclist_1_queryParams };\n"
        + "    return searchParams;\n"
        + "  } catch (e) {}\n"
        + "};\n";
    assertFalse(LowcodeVueTextUtil.hasTopLevelConstBinding(script, "searchParams"));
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
    String normalized = fixer.normalizeGeneratedScript(script, template, null, null, null, null, null, null, null,
        null);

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
    java.util.regex.Matcher constMatcher = java.util.regex.Pattern
        .compile("^\\s*(?:const|let|var)\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*=",
            java.util.regex.Pattern.MULTILINE)
        .matcher(script);
    while (constMatcher.find()) {
      scriptDeclared.add(constMatcher.group(1));
    }
    java.util.regex.Matcher fnMatcher = java.util.regex.Pattern
        .compile("^\\s*(?:async\\s+)?function\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*\\(",
            java.util.regex.Pattern.MULTILINE)
        .matcher(script);
    while (fnMatcher.find()) {
      scriptDeclared.add(fnMatcher.group(1));
    }
    System.out.println("SCRIPT DECLARED: " + scriptDeclared);

    java.util.Set<String> templateRefs = new java.util.LinkedHashSet<>();
    java.util.regex.Matcher vmodelMatcher = java.util.regex.Pattern.compile("v-model=\"([a-zA-Z_][a-zA-Z0-9_]*)")
        .matcher(template);
    while (vmodelMatcher.find()) {
      templateRefs.add(vmodelMatcher.group(1));
    }
    java.util.regex.Matcher atMatcher = java.util.regex.Pattern
        .compile("@[a-zA-Z-]+=\"([a-zA-Z_][a-zA-Z0-9_]*)(?:\\(|\")").matcher(template);
    while (atMatcher.find()) {
      templateRefs.add(atMatcher.group(1));
    }
    System.out.println("TEMPLATE REFS: " + templateRefs);

    String error = validator.detectTemplateBindingMismatch(vueCode);
    System.out.println("ERROR RESULT: " + error);
  }

  @Test
  void testVueCodeValidator_LcList_Attrs() {
    LowcodeVueCodeValidator validator = new LowcodeVueCodeValidator();

    // 1. 标准短横线，应该校验通过
    String vue1 = """
        <template>
          <lc-list table-name="lc_test" />
        </template>
        <script setup>
        </script>
        """;
    assertEquals(LowcodeAgentConstants.VUE_VALIDATE_SUCCESS,
        validator.validateGeneratedVue(vue1, null, null, null, null));

    // 2. 驼峰，应该校验通过
    String vue2 = """
        <template>
          <lc-list :tableName="lc_test" />
        </template>
        <script setup>
        </script>
        """;
    assertEquals(LowcodeAgentConstants.VUE_VALIDATE_SUCCESS,
        validator.validateGeneratedVue(vue2, null, null, null, null));

    // 3. 自定义 SQL serviceCode，应该校验通过
    String vue3 = """
        <template>
          <lc-list serviceCode="api_test" />
        </template>
        <script setup>
        </script>
        """;
    assertEquals(LowcodeAgentConstants.VUE_VALIDATE_SUCCESS,
        validator.validateGeneratedVue(vue3, null, null, null, null));

    // 4. 都没有，应该校验失败，且报错包含 attrs
    String vue4 = """
        <template>
          <lc-list ref="myList" view-type="card" />
        </template>
        <script setup>
        </script>
        """;
    String err = validator.validateGeneratedVue(vue4, null, null, null, null);
    assertTrue(err.contains("检测到 LcList 组件，必须配置 service-code 或 table-name 属性"));
    assertTrue(err.contains("ref=\"myList\" view-type=\"card\""));
  }

  @Test
  void testVueCodeValidator_LcList_ArrowFunctionRef() {
    LowcodeVueCodeValidator validator = new LowcodeVueCodeValidator();

    // 5. 箭头函数 :ref 中包含 > 字符（=>），table-name 在 ref 之后，校验应通过
    String vue5 = """
        <template>
          <lc-list :ref="(el) => { lcListRef = el }" table-name="lc_test" />
        </template>
        <script setup>
        </script>
        """;
    assertEquals(LowcodeAgentConstants.VUE_VALIDATE_SUCCESS,
        validator.validateGeneratedVue(vue5, null, null, null, null));

    // 6. 箭头函数 :ref + 动态 :table-name，校验应通过
    String vue6 = """
        <template>
          <lc-list :ref="(el) => { lcListRef = el }" :table-name="tableName" />
        </template>
        <script setup>
        const tableName = 'lc_test';
        </script>
        """;
    assertEquals(LowcodeAgentConstants.VUE_VALIDATE_SUCCESS,
        validator.validateGeneratedVue(vue6, null, null, null, null));

    // 7. 箭头函数 :ref + service-code，校验应通过
    String vue7 = """
        <template>
          <lc-list :ref="(el) => { lcListRef = el }" service-code="api_test" />
        </template>
        <script setup>
        </script>
        """;
    assertEquals(LowcodeAgentConstants.VUE_VALIDATE_SUCCESS,
        validator.validateGeneratedVue(vue7, null, null, null, null));

    // 8. 箭头函数 :ref 且两者都缺失，校验应失败
    String vue8 = """
        <template>
          <lc-list :ref="(el) => { lcListRef = el }" view-type="card" />
        </template>
        <script setup>
        </script>
        """;
    String err8 = validator.validateGeneratedVue(vue8, null, null, null, null);
    assertTrue(err8.contains("检测到 LcList 组件，必须配置 service-code 或 table-name 属性"));
  }

  @Test
  void testVueCodeValidator_rejectsRedundantQueryFormOutsideLcList() {
    LowcodeVueCodeValidator validator = new LowcodeVueCodeValidator();
    String badVue = """
        <template>
          <div>
            <el-form :model="queryParams" :inline="true">
              <el-form-item label="名称">
                <el-input v-model="queryParams.name" />
              </el-form-item>
              <el-button type="primary" @click="handleQuery">搜索</el-button>
            </el-form>
            <lc-list table-name="lc_test" />
          </div>
        </template>
        <script setup>
        const queryParams = reactive({ name: '' });
        const handleQuery = () => {};
        </script>
        """;
    String err = validator.validateGeneratedVue(badVue, null, null, null, null);
    assertTrue(err.contains("多余查询区"));

    String okVue = """
        <template>
          <div>
            <lc-list table-name="lc_test" :default-query-params="{ status: '1' }" />
          </div>
        </template>
        <script setup>
        </script>
        """;
    assertEquals(LowcodeAgentConstants.VUE_VALIDATE_SUCCESS,
        validator.validateGeneratedVue(okVue, null, null, null, null));
  }

  @Test
  void testVueCodeValidator_rejectsAltNamedQueryFormOutsideLcList() {
    LowcodeVueCodeValidator validator = new LowcodeVueCodeValidator();
    String badVue = """
        <template>
          <div>
            <el-form :model="searchForm" :inline="true">
              <el-form-item label="名称">
                <el-input v-model="searchForm.name" />
              </el-form-item>
              <el-button type="primary" @click="handleQuery">查询</el-button>
            </el-form>
            <lc-list table-name="lc_test" />
          </div>
        </template>
        <script setup>
        const searchForm = reactive({ name: '' });
        const handleQuery = () => {};
        </script>
        """;
    String err = validator.validateGeneratedVue(badVue, null, null, null, null);
    assertTrue(err.contains("多余查询区"), err);
  }

  @Test
  void testVueCodeValidator_rejectsShowSearchFalseWithExternalQuery() {
    LowcodeVueCodeValidator validator = new LowcodeVueCodeValidator();
    String badVue = """
        <template>
          <div>
            <el-form :model="filterForm" :inline="true">
              <el-form-item label="状态">
                <el-select v-model="filterForm.status" />
              </el-form-item>
              <el-button type="primary" @click="handleQuery">搜索</el-button>
            </el-form>
            <lc-list table-name="lc_test" :show-search="false" />
          </div>
        </template>
        <script setup>
        const filterForm = reactive({ status: '' });
        const handleQuery = () => {};
        </script>
        """;
    String err = validator.validateGeneratedVue(badVue, null, null, null, null);
    assertTrue(err.contains("多余查询区") || err.contains("show-search"), err);
  }

  @Test
  void testVueCodeValidator_rejectsShowSearchFalseAlone() {
    LowcodeVueCodeValidator validator = new LowcodeVueCodeValidator();
    String badVue = """
        <template>
          <div>
            <lc-list table-name="lc_test" show-search="false" />
          </div>
        </template>
        <script setup>
        </script>
        """;
    String err = validator.validateGeneratedVue(badVue, null, null, null, null);
    assertTrue(err.contains("show-search"), err);
  }

  @Test
  void stripLcListShowSearchFalse_removesForbiddenAttrThenValidatorPasses() {
    LowcodeVueCodeValidator validator = new LowcodeVueCodeValidator();
    LowcodeVueScriptFixer fixer = new LowcodeVueScriptFixer();
    String template = """
          <div class="page">
            <lc-list
              table-name="lc_test"
              :show-search="false"
              :default-query-params="{ status: '1' }"
            />
            <lc-list table-name="lc_other" show-search="false" showSearch="false" />
          </div>
        """;
    String fixed = fixer.normalizeTemplateFormBindings(template, null);
    assertFalse(fixed.contains("show-search"), fixed);
    assertFalse(fixed.contains("showSearch"), fixed);
    assertTrue(fixed.contains(":default-query-params"), fixed);

    String vue = "<template>\n" + fixed + "\n</template>\n<script setup>\n</script>\n";
    assertEquals(LowcodeAgentConstants.VUE_VALIDATE_SUCCESS,
        validator.validateGeneratedVue(vue, null, null, null, null));
  }

  @Test
  void stripRedundantPageQueryForm_removesExternalFormThenValidatorPasses() {
    LowcodeVueCodeValidator validator = new LowcodeVueCodeValidator();
    LowcodeVueScriptFixer fixer = new LowcodeVueScriptFixer();
    String template = """
          <div class="page">
            <el-form :model="queryParams" :inline="true">
              <el-form-item label="名称">
                <el-input v-model="queryParams.name" />
              </el-form-item>
              <el-button type="primary" @click="handleQuery">搜索</el-button>
            </el-form>
            <lc-list table-name="lc_test" />
          </div>
        """;
    String fixed = fixer.normalizeTemplateFormBindings(template, null);
    assertFalse(fixed.contains("<el-form"), fixed);
    assertFalse(fixed.contains("queryParams"), fixed);
    assertTrue(fixed.contains("<lc-list"), fixed);
    String vue = "<template>\n" + fixed + "\n</template>\n<script setup>\n</script>\n";
    assertEquals(LowcodeAgentConstants.VUE_VALIDATE_SUCCESS,
        validator.validateGeneratedVue(vue, null, null, null, null));
  }

  @Test
  void stripRedundantPageQueryForm_preservesLcListInnerSlots() {
    String template = """
          <div>
            <el-form :model="searchForm" :inline="true">
              <el-input v-model="searchForm.keyword" />
            </el-form>
            <lc-list table-name="lc_test">
              <template #toolbar>
                <el-button>导出</el-button>
              </template>
            </lc-list>
          </div>
        """;
    String fixed = LowcodeVueTextUtil.stripRedundantPageLevelQueryFormsOutsideLcList(template);
    assertFalse(fixed.contains("searchForm"), fixed);
    assertTrue(fixed.contains("#toolbar"), fixed);
    assertTrue(fixed.contains("导出"), fixed);
  }

  @Test
  void stripLcListInnerSlots_convertsSlottedListToSelfClosing() {
    String template = """
          <div>
            <lc-list
              table-name="lc_demo"
              view-type="card"
            >
              <template #card="{ row }">
                <el-card>{{ row.title }}</el-card>
              </template>
            </lc-list>
          </div>
        """;
    String fixed = LowcodeVueTextUtil.stripLcListInnerSlots(template);
    assertFalse(fixed.contains("#card"), fixed);
    assertFalse(fixed.contains("</lc-list>"), fixed);
    assertTrue(fixed.contains("<lc-list"), fixed);
    assertTrue(fixed.contains("table-name=\"lc_demo\""), fixed);
    assertTrue(fixed.matches("(?s).*<lc-list\\b[^>]*/>.*"), fixed);
  }

  @Test
  void normalizeTemplateFormBindings_stripsLcListSlots() {
    LowcodeVueScriptFixer fixer = new LowcodeVueScriptFixer();
    String template = """
          <lc-list table-name="lc_test">
            <template #toolbar><el-button>导出</el-button></template>
          </lc-list>
        """;
    String fixed = fixer.normalizeTemplateFormBindings(template, null);
    assertFalse(fixed.contains("#toolbar"), fixed);
    assertTrue(fixed.contains("<lc-list"), fixed);
    assertTrue(fixed.contains("/>"), fixed);
  }

  @Test
  void normalizeTemplateFormBindings_normalizesFormAttributes() {
    LowcodeVueScriptFixer fixer = new LowcodeVueScriptFixer();
    String template = """
        <template>
          <div>
            <lc-form table-name="lc_test" :id="props.id" mode="add" />
            <lc-form table-name="lc_test2" id="props.id" :mode="props.mode"></lc-form>
          </div>
        </template>
        """;

    SysLcPageSource source = new SysLcPageSource();
    source.setPageType("standalone_form");

    String normalized = fixer.normalizeTemplateFormBindings(template, source);
    assertTrue(normalized.contains(":id=\"recordId\""));
    assertTrue(normalized.contains(":mode=\"formMode\""));
    // 验证自闭合标签替换后没有产生畸形的双斜线
    assertTrue(!normalized.contains("/ />"));
    assertTrue(normalized.contains("<lc-form table-name=\"lc_test\" :id=\"recordId\" :mode=\"formMode\" />"));

    // 验证主从页
    source.setPageType("master_detail");
    String normalizedMd = fixer.normalizeTemplateFormBindings(template, source);
    assertTrue(normalizedMd.contains(":id=\"activeId\""));
    assertTrue(normalizedMd.contains(":mode=\"activeMode\""));
    assertTrue(!normalizedMd.contains("/ />"));
    assertTrue(normalizedMd.contains("<lc-form table-name=\"lc_test\" :id=\"activeId\" :mode=\"activeMode\" />"));
  }

  @Test
  void patchHighCodeVariables_stripsDuplicateRecordIdDeclarations() {
    LowcodeVueScriptFixer fixer = new LowcodeVueScriptFixer();
    String template = """
        <template>
          <lc-form table-name="lc_test" :id="recordId" :mode="formMode" />
        </template>
        """;
    String script = """
        import { computed } from 'vue';
        const recordId = computed(() => route.query.id || '');
        const formMode = computed(() => {
          let m = (props.mode || route.query.mode || '').toString().toLowerCase().trim();
          if (['edit', 'update', 'modify'].includes(m)) return 'update';
          if (['add', 'create', 'new'].includes(m)) return 'add';
          if (['view', 'detail', 'read'].includes(m)) return 'view';
          return recordId.value ? 'update' : 'add';
        });
        /* __LC_CUSTOM_START__ */
        console.log(recordId.value);
        /* __LC_CUSTOM_END__ */
        """;

    SysLcPageSource source = new SysLcPageSource();
    source.setPageType("standalone_form");

    String normalized = fixer.normalizeGeneratedScript(script, template, null, null, null, null, null, null, source,
        null);

    // 应该包含我们注入的、更兼容的 recordId / formMode 定义，而不是原来被剥离的定义
    assertTrue(
        normalized.contains("const recordId = computed(() => props.id || route.query.id || route.params.id || '')"));
    assertTrue(normalized.contains("const formMode = computed(() => {"));
    assertTrue(normalized.contains("let m = (props.mode || route.query.mode"));
    // 多行 formMode 必须整块剥离并换成平台注入版，不能残留 AI 原版 return 'update'
    assertFalse(normalized.contains("return recordId.value ? 'update' : 'add'"));
    assertTrue(normalized.contains("return recordId.value ? 'view' : 'add'"));
    assertEquals(1, countOccurrences(normalized, "const formMode = computed"));
  }

  @Test
  void patchHighCodeVariables_autoImportsAndDeclaresMissingRouteAndRouter() {
    LowcodeVueScriptFixer fixer = new LowcodeVueScriptFixer();
    String template = """
        <template>
          <div>
            <el-button @click="goBack">返回</el-button>
          </div>
        </template>
        """;
    // AI 在代码里用了 route 和 router，但是没有任何声明，也没有任何 vue-router 导入
    String script = """
        const goBack = () => {
          console.log(route.query.id);
          router.push('/list');
        };
        """;
    String normalized = fixer.normalizeGeneratedScript(script, template, null, null, null, null, null, null, null,
        null);

    // 应该自动导入 useRoute, useRouter，并且注入对应的变量定义
    assertTrue(normalized.contains("const route = useRoute()"));
    assertTrue(normalized.contains("const router = useRouter()"));
    assertTrue(normalized.contains("useRoute"));
    assertTrue(normalized.contains("useRouter"));
    assertTrue(normalized.contains("from 'vue-router'"));
  }

  @Test
  void patchHighCodeVariables_correctsImportsForSystemInjectedApis() {
    LowcodeVueScriptFixer fixer = new LowcodeVueScriptFixer();
    // 模板中使用了 lc-form，触发系统注入 recordId (使用 computed) 以及 emit / props / watch /
    // nextTick
    String template = """
        <template>
          <lc-form ref="formRef" :id="recordId" :mode="formMode" />
        </template>
        """;
    // 原始 script 里没有任何 vue 的 computed / ref / watch 导入，只有最简单的 setup
    String script = """
        console.log("hello");
        """;
    String normalized = fixer.normalizeGeneratedScript(script, template, null, null, null, null, null, null, null,
        null);

    // 系统应该注入了 computed, ref, watch
    assertTrue(normalized.contains("computed("));
    assertTrue(normalized.contains("ref("));
    // 应该成功在头部导入了 vue 和 vue-router 相关的包
    assertTrue(normalized.contains("ref"));
    assertTrue(normalized.contains("computed"));
    assertTrue(normalized.contains("from 'vue'"));
    assertTrue(normalized.contains("useRoute"));
    assertTrue(normalized.contains("useRouter"));
    assertTrue(normalized.contains("from 'vue-router'"));
  }

  @Test
  void testHoistRouteAndRouterSetup_correctsTdzSequence() {
    String script = """
        import { ref } from 'vue';
        const goBack = () => {
          console.log(route.query.id);
        };
        const route = useRoute();
        """;
    String hoisted = LowcodeVueTextUtil.hoistRouteAndRouterSetup(script);
    // 验证 const route = useRoute(); 声明已被提升到 goBack 之前
    assertTrue(hoisted.contains("const route = useRoute();"));
    assertTrue(hoisted.indexOf("const route = useRoute();") < hoisted.indexOf("const goBack"));
  }

  @Test
  void testValidateGeneratedVue_customServiceValidation() {
    LowcodeVueCodeValidator validator = new LowcodeVueCodeValidator();

    SysLcDataService s1 = new SysLcDataService();
    s1.setCode("api_stats_allowed");

    List<SysLcDataService> services = java.util.List.of(s1);

    // 1. 引用的服务在白名单中，校验应通过
    String okVue = """
        <template>
          <lc-stats service-code="api_stats_allowed" />
        </template>
        <script setup>
        import { getLcData } from '@/api/lc/dataService';
        const load = async () => {
          await getLcData('api_stats_allowed');
        };
        </script>
        """;
    String okResult = validator.validateGeneratedVue(okVue, services, null, null, null);
    assertEquals(LowcodeAgentConstants.VUE_VALIDATE_SUCCESS, okResult);

    // 2. 引用的服务不在白名单中，校验应报错
    String badVue = """
        <template>
          <lc-stats service-code="api_native_operation_log" />
        </template>
        <script setup>
        </script>
        """;
    String badResult = validator.validateGeneratedVue(badVue, services, null, null, null);
    assertTrue(badResult.contains("未在当前规划的数据服务列表中注册"));

    // 3. 脚本中引用的服务不在白名单中，校验应报错
    String badVue2 = """
        <template>
          <div>test</div>
        </template>
        <script setup>
        import { getLcData } from '@/api/lc/dataService';
        const load = async () => {
          await getLcData('api_native_operation_log');
        };
        </script>
        """;
    String badResult2 = validator.validateGeneratedVue(badVue2, services, null, null, null);
    assertTrue(badResult2.contains("未在当前规划的数据服务列表中注册"));
  }

  @Test
  void testDetectRouteUseBeforeDeclaration_ignoresComments() {
    // 在 const route = useRoute() 之前存在注释里带有 route.member 引用，不应报错
    String script = """
        import { ref } from 'vue';
        // 这是一个关于 route.query 的注释说明，不应该引起 TDZ 报错
        const a = ref(1);
        const route = useRoute();
        console.log(route.query.id);
        """;
    String err = LowcodeVueTextUtil.detectRouteUseBeforeDeclaration(script);
    assertNull(err);
  }

  @Test
  void testIndexAfterImportAndRouteSetup_skipsVariantRouteDeclarations() {
    // 即使声明中包含空格、注释、多换行，依然能够成功匹配并将提升变量插入到其后，从而保持正确的 TDZ 顺序
    String script = """
        import { ref } from 'vue';

        const route = useRoute( ); // 这是获取路由的行
        const router = useRouter();

        // 以下是需要提升的
        const recordId = computed(() => route.query.id);
        """;

    // 模拟 LowcodeWriteVueBuildService 规范化逻辑：
    // 在 finalizeQueryParamsBinding 里会调用 ensureQueryParamsBindingClosure 并在
    // indexAfterImportAndRouteSetup(script) 处插入提升的变量
    String normalized = LowcodeVueTextUtil.finalizeQueryParamsBinding(script,
        "<template><div v-model=\"queryParams.test\" /></template>");

    // 校验 recordId 等包含 route 成员引用的变量是否依然保持在 route 声明的下方
    String err = LowcodeVueTextUtil.detectRouteUseBeforeDeclaration(normalized);
    assertNull(err);
  }

  @Test
  void testHoistRouteAndRouterSetup_withInjectedVariablesAtTop() {
    // 模拟系统将 inject 的 recordId 拼在整个 script 最顶部的情况
    String script = """
        const recordId = computed(() => route.query.id || '');
        import { ref } from 'vue';
        const route = useRoute();
        """;

    String hoisted = LowcodeVueTextUtil.hoistRouteAndRouterSetup(script);

    // 检验经规范提升后，是否符合 TDZ 顺序，不报 route before initialization 错误
    String err = LowcodeVueTextUtil.detectRouteUseBeforeDeclaration(hoisted);
    assertNull(err);

    // 同时检验原本被夹在逻辑代码后面的 import 确实被提升到了最顶部
    assertTrue(hoisted.startsWith("import"));
  }

  @Test
  void testCleanOrphanTopLevelModeReturn_removesMalformedSetupReturn() {
    LowcodeVueScriptFixer fixer = new LowcodeVueScriptFixer();
    String script = """
        import { ref } from 'vue';
        const emit = defineEmits(['success', 'cancel']);
        const m = (props.mode || route.query.mode || route.params.mode || '').toString().toLowerCase().trim();
        if (['edit', 'update', 'modify'].includes(m)) return 'update';
        if (['add', 'create', 'new'].includes(m)) return 'add';
        if (['view', 'detail', 'read'].includes(m)) return 'view';

        const queryParams = reactive({
          pageNum: 1
        });
        """;
    String normalized = fixer.normalizeGeneratedScript(script, "<div />", null, null, null, null, null, null, null,
        null);

    // 应该被全部清理掉
    assertTrue(!normalized.contains("return 'update'"));
    assertTrue(!normalized.contains("return 'add'"));
    assertTrue(!normalized.contains("return 'view'"));
    assertTrue(!normalized.contains("const m = (props.mode"));
    // 应该保留其他不相关的变量
    assertTrue(normalized.contains("const queryParams = reactive"));
  }

  @Test
  void testCleanOrphanTopLevelModeReturn_removesMalformedSetupReturnWithLet() {
    LowcodeVueScriptFixer fixer = new LowcodeVueScriptFixer();
    // 模拟 AI 生成 let 声明 + 顶层 return 的场景（与用户报错一致）
    String script = """
        import { ref, computed } from 'vue';
        const currentReportId = computed(() => route.query.reportId || route.params.reportId || '');
        let m = (props.mode || route.query.mode || route.params.mode || '').toString().toLowerCase().trim();
        if (['edit', 'update', 'modify'].includes(m)) return 'update';
        if (['add', 'create', 'new'].includes(m)) return 'add';
        if (['view', 'detail', 'read'].includes(m)) return 'view';

        const queryParams = reactive({
          pageNum: 1
        });
        """;
    String normalized = fixer.normalizeGeneratedScript(script, "<div />", null, null, null, null, null, null, null,
        null);

    // 应该被全部清理掉
    assertTrue(!normalized.contains("return 'update'"));
    assertTrue(!normalized.contains("return 'add'"));
    assertTrue(!normalized.contains("return 'view'"));
    assertTrue(!normalized.contains("let m = (props.mode"));
    // 应该保留其他不相关的变量
    assertTrue(normalized.contains("const queryParams = reactive"));
    assertTrue(normalized.contains("const currentReportId"));
    assertTrue(normalized.contains("route.query.id") || normalized.contains("route.params.id"));
    assertTrue(!normalized.contains("route.query.reportId"));
    assertTrue(!normalized.contains("route.params.reportId"));
  }

  @Test
  void normalizeMainTableRouteIdContract_rewritesInventedQueryKeys() {
    String script = """
        const currentReportId = computed(() => route.query.reportId || route.params.reportId || '');
        const link = '/dynamic/lc_x/form?reportId=1&mode=view';
        router.push({ path: '/dynamic/lc_x/form', query: { reportId: row.id, mode: 'view' } });
        const keep = route.query.instanceId;
        """;
    String fixed = LowcodeVueScriptFixer.normalizeMainTableRouteIdContract(script);
    assertTrue(fixed.contains("route.query.id"));
    assertTrue(fixed.contains("route.params.id"));
    assertTrue(!fixed.contains("route.query.reportId"));
    assertTrue(fixed.contains("?id=1&mode=view"));
    assertTrue(fixed.contains("query: { id: row.id"));
    assertTrue(fixed.contains("route.query.instanceId"), "工作流 instanceId 应保留");
  }

  @Test
  void normalizeTemplateFormBindings_rewritesFormPathInventedId() {
    LowcodeVueScriptFixer fixer = new LowcodeVueScriptFixer();
    String template = """
        <lc-list form-path="/dynamic/lc_demo/form?reportId=:id&mode=view" />
        <lc-button-link link="/dynamic/lc_demo/form?bizId=123" />
        """;
    String fixed = fixer.normalizeTemplateFormBindings(template, null);
    assertTrue(fixed.contains("?id=:id&mode=view") || fixed.contains("?id="));
    assertTrue(!fixed.contains("reportId"));
    assertTrue(fixed.contains("?id=123") || fixed.contains("link=\"/dynamic/lc_demo/form?id=123\""));
  }

  @Test
  void repairOrphanFormReactiveOpenings_removesOrphanLinesEvenWithoutReactive() {
    String script = """
        import { ref } from 'vue';

          id: '',
          name: '',
          remarks: ''

        const x = ref(1);
        """;
    String repaired = LowcodeVueTextUtil.repairOrphanFormReactiveOpenings(script);
    assertTrue(!repaired.contains("id:"));
    assertTrue(!repaired.contains("name:"));
    assertTrue(!repaired.contains("remarks:"));
    assertTrue(repaired.contains("const x = ref(1);"));
  }

  @Test
  void repairOrphanPlainObject_withShorthandPropsBeforeConst() {
    // 回归：未闭合对象 + 简写属性 status,/order, 后接顶层 const → Vite Unexpected keyword 'const'
    String script = """
        import { ref } from 'vue';
        const treeNode = {
          id: 1,
          label: '节点',
          status,
          order,
        const computeClickable = (nodes) => {
          const now = new Date();
          return nodes;
        };
        const x = ref(1);
        """;
    String repaired = LowcodeVueTextUtil.repairOrphanFormReactiveOpenings(script);
    assertTrue(!repaired.contains("treeNode"));
    assertTrue(!repaired.contains("status,"));
    assertTrue(!repaired.contains("order,"));
    assertTrue(repaired.contains("const computeClickable = (nodes) => {"));
    assertTrue(repaired.contains("const x = ref(1);"));
    assertNull(LowcodeVueTextUtil.detectInvalidConstInsideReactiveObjects(repaired));
    assertNull(LowcodeVueTextUtil.detectOrphanObjectPropertyLines(repaired));
  }

  @Test
  void repairOrphanShorthandPropertyLines_withoutOpening() {
    String script = """
        import { ref } from 'vue';
          status,
          order,
        const computeClickable = (nodes) => {
          const now = new Date();
          return nodes;
        };
        """;
    String repaired = LowcodeVueTextUtil.repairOrphanFormReactiveOpenings(script);
    assertTrue(!repaired.contains("status,"));
    assertTrue(!repaired.contains("order,"));
    assertTrue(repaired.contains("const computeClickable = (nodes) => {"));
    assertNull(LowcodeVueTextUtil.detectOrphanObjectPropertyLines(repaired));
  }

  @Test
  void repairOrphanShorthandPropertyLines_retainsArrayLiterals() {
    String script = """
        const fields = [
          status,
          order,
        ];
        const x = 1;
        """;
    String repaired = LowcodeVueTextUtil.repairOrphanFormReactiveOpenings(script);
    assertTrue(repaired.contains("status,"));
    assertTrue(repaired.contains("order,"));
    assertTrue(repaired.contains("const fields = ["));
  }

  @Test
  void repairOrphanObjectPropertyLines_retainsNormalCodeWithoutEmptyLine() {
    String script = """
        import { ref } from 'vue';
          id: '',
          name: ''
        const x = ref(1);
        """;
    String repaired = LowcodeVueTextUtil.repairOrphanFormReactiveOpenings(script);
    assertTrue(!repaired.contains("id:"));
    assertTrue(!repaired.contains("name:"));
    assertTrue(repaired.contains("const x = ref(1);"));
  }

  @Test
  void repairOrphanObjectPropertyLines_removesOrphanLinesEvenUnderFlowBlocks() {
    String script = """
        if (form.type === 'edit') {
          id: '',
          name: ''
        }
        const x = ref(1);
        """;
    String repaired = LowcodeVueTextUtil.repairOrphanFormReactiveOpenings(script);
    assertTrue(!repaired.contains("id:"));
    assertTrue(!repaired.contains("name:"));
    assertTrue(repaired.contains("const x = ref(1);"));
    assertTrue(repaired.contains("if (form.type === 'edit')"));
  }

  @Test
  void repairOrphanObjectPropertyLines_retainsArrowImplicitReturnObjectInMap() {
    // 回归：=> ({ 被误判为箭头函数块后，会删光属性只剩 })) / }));，Vite 报 Missing semicolon
    String script = """
        const treeData = ref([]);
        const years = [2024, 2025];
        const months = [1, 2];
        treeData.value = years.map(year => ({
          label: year + '年',
          value: year,
          children: months.map(month => ({
            label: month + '月',
            value: month
          }))
        }));
        """;
    String repaired = LowcodeVueTextUtil.repairOrphanFormReactiveOpenings(script);
    assertTrue(repaired.contains("label: year + '年'"));
    assertTrue(repaired.contains("children: months.map(month => ({"));
    assertTrue(repaired.contains("label: month + '月'"));
    assertNull(LowcodeVueTextUtil.detectOrphanObjectPropertyLines(repaired));
  }

  @Test
  void repairDuplicateObjectPropertyLines_removesDuplicateLabel() {
    String script = """
        const navItems = [
          {
            key: 'zyjcxx',
            label: '资源基础信息'
            label: '资源采购计划'
          }, {
            key: 'xtgzjh',
            label: '系统改造计划'
          }
        ];
        """;

    String repaired = LowcodeVueTextUtil.repairDuplicateObjectPropertyLines(script);
    assertFalse(repaired.contains("资源基础信息"));
    assertTrue(repaired.contains("资源采购计划"));
    assertTrue(repaired.contains("key: 'xtgzjh'"));
  }

  @Test
  void repairDuplicateObjectPropertyLines_keepsSameKeyInDifferentObjects() {
    String script = """
        const items = [
          { key: 'a', label: 'A' },
          { key: 'b', label: 'B' }
        ];
        """;

    String repaired = LowcodeVueTextUtil.repairDuplicateObjectPropertyLines(script);
    assertEquals(script.trim(), repaired.trim());
  }

  @Test
  void repairScriptTdzOrder_hoistsMergedQueryParamsObjectAssign() {
    String script = """
        import { watch } from 'vue';

        watch(() => mergedQueryParams.reportyear, () => {
          loadNav();
        });

        const queryFilters = reactive({ reportyear: '' });
        const mergedQueryParams = Object.assign({}, queryFilters, { pageNum: 1 });

        function loadNav() {}
        """;

    assertNotNull(LowcodeVueTextUtil.detectConstUseBeforeDeclaration(script));
    String repaired = LowcodeVueTextUtil.repairScriptTdzOrder(script);
    assertNull(LowcodeVueTextUtil.detectConstUseBeforeDeclaration(repaired),
        () -> "still tdz: " + LowcodeVueTextUtil.detectConstUseBeforeDeclaration(repaired)
            + "\n---\n" + repaired);
    assertTrue(repaired.indexOf("const mergedQueryParams") < repaired.indexOf("watch("));
  }

  @Test
  void repairScriptTdzOrder_hoistsMergedQueryParamsSpreadObject() {
    String script = """
        import { reactive } from 'vue';

        const list = getLcData('api_x', mergedQueryParams);

        const queryFilters = reactive({ reportyear: '' });
        const mergedQueryParams = {
          ...queryFilters,
          pageNum: 1
        };
        """;

    assertNotNull(LowcodeVueTextUtil.detectConstUseBeforeDeclaration(script));
    String repaired = LowcodeVueTextUtil.repairScriptTdzOrder(script);
    assertNull(LowcodeVueTextUtil.detectConstUseBeforeDeclaration(repaired));
    assertTrue(repaired.indexOf("const mergedQueryParams") < repaired.indexOf("getLcData"));
  }

  @Test
  void repairScriptTdzOrder_hoistsPlainObjectQueryFilters() {
    String script = """
        import { ref, watch } from 'vue';
        const route = useRoute();

        watch(() => queryFilters.reportyear, () => {
          loadNavTree();
        });

        const queryFilters = {
          reportyear: '',
          infotype: ''
        };

        function loadNavTree() {}
        """;

    assertNotNull(LowcodeVueTextUtil.detectConstUseBeforeDeclaration(script));
    String repaired = LowcodeVueTextUtil.repairScriptTdzOrder(script);
    assertNull(LowcodeVueTextUtil.detectConstUseBeforeDeclaration(repaired));
    assertTrue(repaired.indexOf("const queryFilters = {") < repaired.indexOf("watch("));
  }

  @Test
  void repairScriptTdzOrder_hoistsShallowRefBeforeUse() {
    String script = """
        import { shallowRef, watch } from 'vue';

        watch(queryFilters, () => {});

        const queryFilters = shallowRef({
          reportyear: ''
        });
        """;

    assertNotNull(LowcodeVueTextUtil.detectConstUseBeforeDeclaration(script));
    String repaired = LowcodeVueTextUtil.repairScriptTdzOrder(script);
    assertNull(LowcodeVueTextUtil.detectConstUseBeforeDeclaration(repaired));
    assertTrue(repaired.indexOf("const queryFilters = shallowRef") < repaired.indexOf("watch(queryFilters"));
  }

  @Test
  void testHoistLateConstDeclarations_tdzWithMultipleAndMultilineDecls() {
    // 模拟包含多行 computed（如 activeId）和单行 ref/computed，并在定义之前引用的 script
    String script = """
        import { ref } from 'vue';
        const route = useRoute();

        // 前置引用
        watch(activeId, (val) => {
          console.log(val);
        });

        watch(otherVar, (val) => {
          console.log(val);
        });

        // 多行 computed 声明
        const activeId = computed(() => {
          return route.query.id || '';
        });

        // 单行 ref 声明
        const otherVar = ref('test');
        """;

    // 提升前检测应该报错，因为 activeId 位于 watch 之后
    String originalError = LowcodeVueTextUtil.detectConstUseBeforeDeclaration(script);
    assertNotNull(originalError);
    assertTrue(originalError.contains("activeId"));

    // 执行提升
    String hoisted = LowcodeVueTextUtil.hoistLateConstDeclarationsBeforeFirstUse(script);

    // 提升后检测应该无错误
    String errorAfterHoist = LowcodeVueTextUtil.detectConstUseBeforeDeclaration(hoisted);
    assertNull(errorAfterHoist);

    // 且两个被提升的声明应该位于 watch 之前
    assertTrue(hoisted.indexOf("const activeId = computed") < hoisted.indexOf("watch(activeId"));
    assertTrue(hoisted.indexOf("const otherVar = ref") < hoisted.indexOf("watch(otherVar"));
  }

  @Test
  void testHoistLateConstDeclarations_hoistsArrowFunctions() {
    String script = """
        import { ref } from 'vue';
        const columns = ref([
          { text: '快速创建', click: handleQuickCreate }
        ]);
        const handleQuickCreate = () => {
          console.log('quick create');
        };
        """;

    // 提升前检测应该报错
    String originalError = LowcodeVueTextUtil.detectConstUseBeforeDeclaration(script);
    assertNotNull(originalError);
    assertTrue(originalError.contains("handleQuickCreate"));

    // 执行提升
    String hoisted = LowcodeVueTextUtil.hoistLateConstDeclarationsBeforeFirstUse(script);

    // 提升后检测应该无错误
    String errorAfterHoist = LowcodeVueTextUtil.detectConstUseBeforeDeclaration(hoisted);
    assertNull(errorAfterHoist);

    // 验证 handleQuickCreate 已经被移到 columns 之前
    assertTrue(hoisted.indexOf("const handleQuickCreate = () =>") < hoisted.indexOf("const columns = ref"));
  }

  @Test
  void testHoistPropsAndEmits_correctsTdzSequence() {
    String script = """
        import { ref, computed } from 'vue';

        const activeId = computed(() => props.id || '');

        const props = defineProps({
          id: [String, Number],
          mode: { type: String, default: 'add' }
        });

        const emit = defineEmits(['success', 'cancel']);

        const route = useRoute();
        """;

    String hoisted = LowcodeVueTextUtil.hoistPropsAndEmits(script);

    // 验证 props 声明被提升到了 activeId 之前
    assertTrue(hoisted.contains("const props = defineProps"));
    assertTrue(hoisted.indexOf("const props = defineProps") < hoisted.indexOf("const activeId = computed"));
    // 验证 emit 声明同样被提升到了 activeId 之前
    assertTrue(hoisted.contains("const emit = defineEmits"));
    assertTrue(hoisted.indexOf("const emit = defineEmits") < hoisted.indexOf("const activeId = computed"));

    // 验证最后的 import 依然在最前面
    assertTrue(hoisted.indexOf("import { ref, computed }") < hoisted.indexOf("const props = defineProps"));
  }

  @Test
  void testHoistLateConstDeclarations_withPropsAndRouteHoisted() {
    String script = """
        import { ref, computed } from 'vue';
        import { useRoute } from 'vue-router';

        // 模拟 activeId 在声明前使用，并引用了 props 和 route.query
        watch(activeId, (val) => {});

        const activeId = computed(() => props.id || route.query.id || '');

        const props = defineProps({
          id: [String, Number]
        });

        const route = useRoute();
        """;

    // 模拟 LowcodeWriteVueBuildService 中的提升流程
    String hoistedRoute = LowcodeVueTextUtil.hoistRouteAndRouterSetup(script);
    String hoistedProps = LowcodeVueTextUtil.hoistPropsAndEmits(hoistedRoute);
    String hoistedAll = LowcodeVueTextUtil.hoistLateConstDeclarationsBeforeFirstUse(hoistedProps);

    // 校验是否会触发 detectRouteUseBeforeDeclaration 错误
    String err = LowcodeVueTextUtil.detectRouteUseBeforeDeclaration(hoistedAll);
    assertNull(err);

    // 验证被提升的 activeId 在 route 和 props 声明的后面，而不是在它们的前面触发 TDZ
    assertTrue(hoistedAll.indexOf("const route = useRoute()") < hoistedAll.indexOf("const activeId = computed"));
    assertTrue(hoistedAll.indexOf("const props = defineProps") < hoistedAll.indexOf("const activeId = computed"));
  }

  @Test
  void hoistUnpackedPropsBeforeBody_fixesLcListPropTdz() {
    String script = """
        import { computed, ref, watch } from 'vue';
        const route = useRoute();

        watch(() => lc_lclist_1_prop_showSearch.value, () => {});
        const lc_lclist_1_listColumns = ref([]);

        const lc_lclist_1_prop_showSearch = computed(() => true);
        const lc_lclist_1_prop_tableName = computed(() => 'lc_demo');
        """;

    String originalError = LowcodeVueTextUtil.detectConstUseBeforeDeclaration(script);
    assertNotNull(originalError);
    assertTrue(originalError.contains("lc_lclist_1_prop_showSearch"));

    String hoisted = LowcodeVueTextUtil.normalizeOptimizeScript(script);
    assertNull(LowcodeVueTextUtil.detectConstUseBeforeDeclaration(hoisted));
    assertTrue(hoisted.indexOf("const lc_lclist_1_prop_showSearch = computed") < hoisted.indexOf("watch("));
  }

  @Test
  void repairScriptTdzOrder_doesNotHangOnCircularConstDependency() {
    String script = """
        import { ref, watch } from 'vue';
        watch(() => b.value, () => {});
        const b = ref(a);
        const a = ref(1);
        """;
    long start = System.nanoTime();
    String repaired = LowcodeVueTextUtil.repairScriptTdzOrder(script);
    long ms = (System.nanoTime() - start) / 1_000_000;
    assertTrue(ms < 2000, "circular TDZ repair should finish quickly, took " + ms + "ms");
    assertNotNull(repaired);
  }

  @Test
  void normalizeOptimizeScript_onlyTouchesScriptBlockInSfc() {
    String vue = """
        <template>
          <div v-if="lc_lclist_1_prop_showSearch">x</div>
        </template>
        <script setup>
        import { computed, watch } from 'vue';
        watch(() => lc_lclist_1_prop_showSearch.value, () => {});
        const lc_lclist_1_prop_showSearch = computed(() => true);
        </script>
        """;

    String normalized = LowcodeVueTextUtil.replaceVueBlockInner(vue, "script",
            LowcodeVueTextUtil.normalizeOptimizeScript(
                    LowcodeVueTextUtil.extractVueBlock(vue, "script")));
    String script = LowcodeVueTextUtil.extractVueBlock(normalized, "script");
    assertNull(LowcodeVueTextUtil.detectConstUseBeforeDeclaration(script));
    assertTrue(normalized.contains("<template>"));
    assertTrue(script.indexOf("const lc_lclist_1_prop_showSearch = computed") < script.indexOf("watch("));
  }

  @Test
  void detectConstUseBeforeDeclaration_ignoresFunctionScopedLabels() {
    String script = """
        const getDefaultToolLabel = (type) => {
          const labels = { 'add': '新增' }
          return labels[type] || type
        }
        const getDefaultLabel = (type) => {
          const labels = { 'view': '查看' }
          return labels[type] || type
        }
        """;

    assertNull(LowcodeVueTextUtil.detectConstUseBeforeDeclaration(script));
  }

  @Test
  void detectConstUseBeforeDeclaration_ignoresUseInsideOtherArrowFunctionBody() {
    String script = """
        const openForm = (mode, row = {}) => {
          const path = lc_lclist_1_resolveFormPath(mode, row)
        }
        const lc_lclist_1_resolveFormPath = (mode, row = {}) => { return '' }
        """;

    assertNull(LowcodeVueTextUtil.detectConstUseBeforeDeclaration(script));
  }

  @Test
  void repairStatementIntrudingObjectLiterals_closesObjectBeforeFetchData() {
    // 复现 Vite: Unexpected token, expected "," —— 对象字面量未闭合就写入语句
    String script = """
        const onTreeClick = (node) => {
          if (lcListRef.value) {
            lcListRef.value.queryParams = {
              ...lcListRef.value.queryParams,
            lcListRef.value.fetchData();
          }
        };
        """;

    assertNotNull(LowcodeVueTextUtil.detectStatementIntrudingObjectLiterals(script));

    String repaired = LowcodeVueTextUtil.repairStatementIntrudingObjectLiterals(script);
    assertNull(LowcodeVueTextUtil.detectStatementIntrudingObjectLiterals(repaired));
    assertTrue(repaired.contains("...lcListRef.value.queryParams,"));
    assertTrue(repaired.contains("lcListRef.value.fetchData();"));
    // 对象必须在 fetchData 之前闭合；外层 if 的 } 必须保留
    int closeIdx = repaired.indexOf("};");
    int fetchIdx = repaired.indexOf("lcListRef.value.fetchData();");
    assertTrue(closeIdx >= 0 && fetchIdx > closeIdx);
    assertTrue(repaired.contains("if (lcListRef.value)"));
    // 修复后 if 块仍有闭合
    long closeBraceCount = repaired.chars().filter(c -> c == '}').count();
    long openBraceCount = repaired.chars().filter(c -> c == '{').count();
    assertEquals(openBraceCount, closeBraceCount);
  }

  @Test
  void repairStatementIntrudingObjectLiterals_keepsValidObjectAssign() {
    String script = """
        const onTreeClick = (node) => {
          lcListRef.value.queryParams = {
            ...lcListRef.value.queryParams,
            orgId: node.id
          };
          lcListRef.value.fetchData();
        };
        """;

    assertNull(LowcodeVueTextUtil.detectStatementIntrudingObjectLiterals(script));
    assertEquals(script.trim(), LowcodeVueTextUtil.repairStatementIntrudingObjectLiterals(script).trim());
  }

  @Test
  void repairTruncatedClosingsBeforeTopLevelDecl_fixesChartGenerateOptionCut() {
    // 复现：饼图 return { tooltip } 被 SEARCH/REPLACE 截断，留下多余 }, 再接顶层 const
    String script = """
        const lc_lcchart_2_generateOption = data => {
          const pieData = data.map(item => ({ name: item.n, value: item.v }));
          if (lc_lcchart_2_prop_chartType.value === 'pie') {
            return {
              tooltip: {
                trigger: 'item',
                formatter: '{b}: {c} ({d}%)'
              },
              },
                },
                },
        const lc_lcmessagelist_1_loading = ref(false);
        """;

    String repaired = LowcodeVueTextUtil.repairTruncatedClosingsBeforeTopLevelDecl(script);
    assertTrue(repaired.contains("series: [{ type: 'pie'"), repaired);
    assertTrue(repaired.contains("const lc_lcmessagelist_1_loading"), repaired);
    long open = repaired.chars().filter(c -> c == '{').count();
    long close = repaired.chars().filter(c -> c == '}').count();
    assertEquals(open, close, repaired);
    // 必须先闭合 tooltip，再写 series；否则 Vite: Unexpected token, expected ","
    assertTrue(repaired.matches("(?s).*formatter:\\s*'\\{b\\}: \\{c\\} \\(\\{d\\}%\\)'\\s*\\},\\s*series:.*"),
        repaired);
    assertFalse(repaired.matches("(?s).*formatter:[^\\n]*\\n\\s*series:.*"), repaired);
  }

  @Test
  void repairUnclosedTooltipBeforeSeries_closesTooltipObject() {
    // 复现用户报错：tooltip 未闭合就把 series 写成下一属性 → expected ","
    String script = """
        const generateOption = data => {
          const pieData = data.map(item => ({ name: item.n, value: item.v }));
          if (chartType.value === 'pie') {
            return {
              tooltip: {
                trigger: 'item',
                formatter: '{b}: {c} ({d}%)'
              series: [{ type: 'pie', radius: ['45%', '70%'], data: pieData }]
            };
          }
        };
        """;

    String repaired = LowcodeVueTextUtil.repairUnclosedTooltipBeforeSeries(script);
    assertTrue(repaired.matches("(?s).*formatter:\\s*'\\{b\\}: \\{c\\} \\(\\{d\\}%\\)'\\s*\\},\\s*series:.*"),
        repaired);
    assertFalse(repaired.matches("(?s).*formatter:[^\\n]*\\n\\s*series:.*"), repaired);
  }

  @Test
  void repairTruncatedClosingsBeforeTopLevelDecl_keepsValidNestedObject() {
    String script = """
        const opts = {
          a: {
            b: 1
          },
        };
        const next = ref(false);
        """;
    assertEquals(script.trim(), LowcodeVueTextUtil.repairTruncatedClosingsBeforeTopLevelDecl(script).trim());
  }
}
