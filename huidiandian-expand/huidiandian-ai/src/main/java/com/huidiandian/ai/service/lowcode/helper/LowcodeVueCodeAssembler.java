package com.huidiandian.ai.service.lowcode.helper;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * Vue 代码合并与组装辅助类
 * @author huidiandian
 */
@Component
public class LowcodeVueCodeAssembler {

    @Autowired
    private LowcodeVueScriptFixer scriptFixer;
    @Autowired
    private LowcodeVueTemplateProcessor templateProcessor;
    @Autowired
    private LowcodeDataServiceHelper dataServiceHelper;
    @Autowired
    private LowcodeTabContextHelper tabContextHelper;

    @Autowired
    private LowcodePageLayoutCompiler pageLayoutCompiler;

    /**
     * 使用 pc-list.js 生成的标准列表页 SFC 合并（跳过 AI Template 与平台简化 CRUD 注入）。
     */
    public String assembleFromPcListSfc(LowcodeSfcListPageParts parts, String customScriptShell,
            String formPagePath, String jsonText, List<SysLcDataService> services, String step11Result,
            Map<String, String> fieldMapping, SysLcPageSource source) {
        if (parts == null || StringUtils.isEmpty(parts.getTemplate()) || StringUtils.isEmpty(parts.getScript())) {
            return null;
        }
        String template = parts.getTemplate();
        String script = parts.getScript();
        script = scriptFixer.patchPcListFormPath(script, formPagePath);
        script = scriptFixer.mergeCustomScriptIntoPcList(script, customScriptShell);
        script = scriptFixer.normalizeGeneratedScript(script, template, formPagePath, jsonText, services,
                step11Result, fieldMapping, source, null, true);
        script = scriptFixer.ensureWatchImport(script);
        script = scriptFixer.ensureFormModeBindings(script, template);
        script = LowcodeVueTextUtil.repairOrphanedScriptAfterCloseTag(script);
        script = scriptFixer.deduplicateConstDeclarations(script);
        script = scriptFixer.ensureFormModeBindings(script, template);
        script = scriptFixer.ensureWatchImport(script);
        script = LowcodeVueTextUtil.repairOrphanedCatchFragments(script);
        dataServiceHelper.reconcileServicesFromScript(services, script, null);
        dataServiceHelper.enrichServicesReqParams(services);
        template = templateProcessor.fixStaticOptionsInTemplate(template, script);
        script = scriptFixer.ensureUploadActionHelper(script, template);
        String style = StringUtils.isNotEmpty(parts.getStyle()) ? parts.getStyle()
                : LowcodeVueTextUtil.extractStyleBlock(source.getVueSource());
        return template + "\n\n" + script + "\n\n" + style;
    }

    public String assembleFinalVueCode(String step3Result, String step22Result, String originalVueSource,
            String formPagePath, String jsonText, List<SysLcDataService> services, String step11Result,
            String step12Result, Map<String, String> fieldMapping, SysLcPageSource source) {
        return assembleFinalVueCode(step3Result, step22Result, originalVueSource, formPagePath, jsonText, services,
                step11Result, step12Result, fieldMapping, source, null);
    }

    public String assembleFinalVueCode(String step3Result, String step22Result, String originalVueSource,
            String formPagePath, String jsonText, List<SysLcDataService> services, String step11Result,
            String step12Result, Map<String, String> fieldMapping, SysLcPageSource source, String formBindingsResult) {
        String template = this.mergeTemplate(LowcodeVueTextUtil.cleanCodeBlock(step3Result), originalVueSource,
                fieldMapping);
        String modelTableName = source != null ? source.getModelTableName() : null;
        template = templateProcessor.normalizeGeneratedTemplate(template, originalVueSource, fieldMapping,
                step11Result, modelTableName);
        if (StringUtils.isNotEmpty(formBindingsResult) || needsLayoutInjection(template)) {
            template = pageLayoutCompiler.injectGeneratedLayout(template, formBindingsResult, source);
        }
        template = this.ensureDynamicRendererDialog(template, originalVueSource);
        template = fixDynamicRendererIdProp(template);
        String script = scriptFixer.normalizeGeneratedScript(LowcodeVueTextUtil.cleanCodeBlock(step22Result), originalVueSource, formPagePath,
                jsonText, services, step11Result, fieldMapping, source, formBindingsResult);
        script = scriptFixer.injectMissingTemplateBindings(script, template);
        script = LowcodeVueTextUtil.repairOrphanedScriptAfterCloseTag(script);
        script = scriptFixer.deduplicateConstDeclarations(script);
        script = scriptFixer.ensureFormModeBindings(script, template);
        script = scriptFixer.ensureWatchImport(script);
        script = LowcodeVueTextUtil.repairOrphanedCatchFragments(script);
        dataServiceHelper.reconcileServicesFromScript(services, script, step12Result);
        dataServiceHelper.enrichServicesReqParams(services);
        template = templateProcessor.fixStaticOptionsInTemplate(template, script);
        script = scriptFixer.ensureUploadActionHelper(script, template);
        String style = LowcodeVueTextUtil.extractStyleBlock(originalVueSource);
        return template + "\n\n" + script + "\n\n" + style;
    }

    /**
     * 第六步 Vue 代码静态校验（合并规范化后执行，编译前拦截常见数据结构与语法问题）
     */

    public String mergeTemplate(String aiTemplate, String originalSource, Map<String, String> fieldMapping) {
        if (StringUtils.isEmpty(originalSource)) {
            return aiTemplate;
        }
        return tabContextHelper.mergeMissingTabPanes(aiTemplate, originalSource, fieldMapping);
    }

    /**
     * 确保弹窗使用 dynamic-renderer 加载专属表单页，禁止残留静态 el-form
     */

    public String ensureDynamicRendererDialog(String template, String originalSource) {
        if (template.contains("dynamic-renderer")) {
            return fixDynamicRendererIdProp(template);
        }
        String originalTemplate = LowcodeVueTextUtil.extractVueBlock(originalSource, "template");
        if (StringUtils.isNotEmpty(originalTemplate) && originalTemplate.contains("dynamic-renderer")) {
            String origDialog = LowcodeVueTextUtil.extractFirstElDialog(originalTemplate);
            if (StringUtils.isNotEmpty(origDialog)) {
                String generated = template;
                if (generated.contains("<el-dialog")) {
                    return generated.replaceFirst("(?is)<el-dialog.*?</el-dialog>", Matcher.quoteReplacement(origDialog));
                }
                return generated + "\n" + origDialog;
            }
        }
        String standardDialog = ""
                + "<el-dialog v-model=\"dialogVisible\" width=\"90%\" top=\"5vh\" destroy-on-close :close-on-click-modal=\"false\">\n"
                + "  <div class=\"iframe-container\">\n"
                + "    <dynamic-renderer\n"
                + "      v-if=\"dialogVisible\"\n"
                + "      :path=\"getRoutePath(formPagePath)\"\n"
                + "      :mode=\"formModeVal\"\n"
                + "      :id=\"formId\"\n"
                + "      @success=\"handleFormSuccess\"\n"
                + "    />\n"
                + "  </div>\n"
                + "</el-dialog>";
        if (template.contains("<el-dialog")) {
            return template.replaceFirst("(?is)<el-dialog.*?</el-dialog>", Matcher.quoteReplacement(standardDialog));
        }
        return template + "\n" + standardDialog;
    }

    private static boolean needsLayoutInjection(String template) {
        if (StringUtils.isEmpty(template)) {
            return false;
        }
        return template.contains("SFC_FIELD:") || template.contains("SFC_DEFAULT_LIST")
                || template.contains("LC_DYNAMIC_START: table_");
    }

    /** dynamic-renderer 须使用 :id 传递主键，data-id 无法被识别为 props.id */
    private String fixDynamicRendererIdProp(String template) {
        if (StringUtils.isEmpty(template) || !template.contains("dynamic-renderer")) {
            return template;
        }
        return template.replace(":data-id=\"", ":id=\"")
                .replace(" data-id=\"", " :id=\"");
    }

}