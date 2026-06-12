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

    @Autowired
    private LowcodeVueScriptInjector scriptInjector;

    @Autowired
    private LowcodePageContextHelper pageContextHelper;

    @Autowired
    private LowcodeFieldMappingHelper fieldMappingHelper;

    /**
     * 使用 pc-list-agent.js 生成的标准列表页 SFC 合并（跳过 AI Template 与平台简化 CRUD 注入）。
     */
    public String assembleFromPcListSfc(LowcodeSfcListPageParts parts, String customScriptShell,
            String formPagePath, String jsonText, List<SysLcDataService> services, String step11Result,
            Map<String, String> fieldMapping, SysLcPageSource source) {
        if (parts == null || StringUtils.isEmpty(parts.getTemplate()) || StringUtils.isEmpty(parts.getScript())) {
            return null;
        }
        String template = parts.getTemplate();
        String script = parts.getScript();
        String originalVueSource = source != null ? source.getVueSource() : null;
        script = scriptFixer.patchPcListFormPath(script, formPagePath);
        script = scriptFixer.mergeCustomScriptIntoPcList(script, customScriptShell, source, originalVueSource);
        script = scriptFixer.normalizeGeneratedScript(script, template, originalVueSource, formPagePath, jsonText, services,
                step11Result, fieldMapping, source, null, true);
        script = scriptFixer.injectMissingTemplateBindings(script, template, source, originalVueSource, step11Result);
        script = LowcodeVueTextUtil.repairOrphanedScriptAfterCloseTag(script);
        script = scriptFixer.deduplicateConstDeclarations(script);
        script = scriptFixer.ensurePreCompileBindings(script, template, source, originalVueSource, step11Result);
        script = scriptFixer.injectMissingTemplateBindings(script, template, source, originalVueSource, step11Result);
        script = scriptFixer.deduplicateConstDeclarations(script);
        script = scriptFixer.ensureWatchImport(script);
        script = LowcodeVueTextUtil.repairOrphanedCatchFragments(script);
        script = LowcodeVueTextUtil.hoistImportStatements(script);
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
        return assembleFinalVueCode(step3Result, step22Result, originalVueSource, formPagePath, jsonText, services,
                step11Result, step12Result, fieldMapping, source, formBindingsResult, null);
    }

    /**
     * @param resolvedLayoutOut 若非 null，写入布局注入后解析的 page-layout JSON
     */
    public String assembleFinalVueCode(String step3Result, String step22Result, String originalVueSource,
            String formPagePath, String jsonText, List<SysLcDataService> services, String step11Result,
            String step12Result, Map<String, String> fieldMapping, SysLcPageSource source, String formBindingsResult,
            String[] resolvedLayoutOut) {
        String template = this.mergeTemplate(LowcodeVueTextUtil.cleanCodeBlock(step3Result), originalVueSource,
                fieldMapping);
        template = templateProcessor.restoreListPlaceholdersFromOriginal(template, originalVueSource);
        String modelTableName = source != null ? source.getModelTableName() : null;
        template = templateProcessor.normalizeGeneratedTemplate(template, originalVueSource, fieldMapping,
                step11Result, modelTableName);
        String resolvedLayoutJson = formBindingsResult;
        if (StringUtils.isNotEmpty(formBindingsResult) || needsLayoutInjection(template)) {
            LowcodePageLayoutInjectResult layoutInject = pageLayoutCompiler.injectGeneratedLayoutWithResult(template,
                    formBindingsResult, source);
            template = layoutInject.getTemplate();
            if (StringUtils.isNotEmpty(layoutInject.getResolvedLayoutJson())) {
                resolvedLayoutJson = layoutInject.getResolvedLayoutJson();
            }
        }
        if (resolvedLayoutOut != null && resolvedLayoutOut.length > 0) {
            resolvedLayoutOut[0] = resolvedLayoutJson;
        }
        if (template.contains("<el-form-item")) {
            template = templateProcessor.fixFormFieldBindings(template, originalVueSource);
            template = templateProcessor.deduplicateFormFieldBindings(template);
        }
        template = this.ensureDynamicRendererDialog(template, originalVueSource);
        template = fixDynamicRendererIdProp(template);
        String script = scriptFixer.normalizeGeneratedScript(LowcodeVueTextUtil.cleanCodeBlock(step22Result), template, originalVueSource, formPagePath,
                jsonText, services, step11Result, fieldMapping, source, resolvedLayoutJson);
        template = templateProcessor.ensureSubTableDetailDialogBindings(template, script);
        if (template.contains("<el-form-item")) {
            template = templateProcessor.fixFormFieldBindings(template, originalVueSource);
            template = templateProcessor.deduplicateFormFieldBindings(template);
        }
        script = scriptFixer.injectMissingTemplateBindings(script, template, source, originalVueSource, step11Result);
        script = LowcodeVueTextUtil.repairOrphanedScriptAfterCloseTag(script);
        script = scriptFixer.deduplicateConstDeclarations(script);
        script = scriptFixer.ensurePreCompileBindings(script, template, source, originalVueSource, step11Result);
        script = scriptFixer.injectMissingTemplateBindings(script, template, source, originalVueSource, step11Result);
        script = scriptFixer.deduplicateConstDeclarations(script);
        script = LowcodeVueTextUtil.repairOrphanedCatchFragments(script);
        script = scriptInjector.injectCategoryTreeLoaders(script, template, fieldMapping);
        dataServiceHelper.reconcileServicesFromScript(services, script, step12Result);
        dataServiceHelper.enrichServicesReqParams(services);
        template = templateProcessor.fixStaticOptionsInTemplate(template, script);
        script = scriptFixer.ensureUploadActionHelper(script, template);
        script = scriptFixer.deduplicateConstDeclarations(script);
        String style = LowcodeVueTextUtil.extractStyleBlock(originalVueSource);
        return template + "\n\n" + script + "\n\n" + style;
    }

    /**
     * 步骤 7 校验前最后一轮 Script 绑定修补（layout 注入、模板处理器追加 formMode 等在此之后才能对齐）。
     */
    public String finalizeBindings(String vueCode, SysLcPageSource source, String originalVueSource,
            String step11Result) {
        return finalizeBindings(vueCode, source, originalVueSource, step11Result, null);
    }

    public String finalizeBindings(String vueCode, SysLcPageSource source, String originalVueSource,
            String step11Result, String resolvedLayoutJson) {
        if (StringUtils.isEmpty(vueCode)) {
            return vueCode;
        }
        String template = LowcodeVueTextUtil.extractVueBlock(vueCode, "template");
        String script = LowcodeVueTextUtil.extractVueBlock(vueCode, "script");
        if (StringUtils.isEmpty(script)) {
            return vueCode;
        }
        template = templateProcessor.ensureSubTableDetailDialogBindings(template, script);
        if (template.contains("<el-form-item")) {
            template = templateProcessor.fixFormFieldBindings(template, originalVueSource);
            template = templateProcessor.deduplicateFormFieldBindings(template);
        }
        script = scriptFixer.injectMissingTemplateBindings(script, template, source, originalVueSource, step11Result);
        script = scriptFixer.deduplicateConstDeclarations(script);
        script = scriptFixer.ensurePreCompileBindings(script, template, source, originalVueSource, step11Result);
        script = scriptFixer.injectMissingTemplateBindings(script, template, source, originalVueSource, step11Result);
        script = scriptFixer.deduplicateConstDeclarations(script);
        script = scriptInjector.ensureSubTableCrud(script, source, originalVueSource, step11Result, resolvedLayoutJson);
        script = scriptInjector.ensureDetailPageCrud(script, source, originalVueSource, step11Result, resolvedLayoutJson);
        if (source != null && "standalone_form".equals(
                pageContextHelper.resolvePageTypeCode(source, originalVueSource))) {
            script = scriptInjector.injectDetailPagePropsAndLoaders(script);
        }
        script = scriptFixer.ensureWatchImport(script);
        script = LowcodeVueTextUtil.hoistImportStatements(script);
        Map<String, String> fieldMapping = StringUtils.isNotEmpty(step11Result)
                ? fieldMappingHelper.parseFieldMapping(step11Result) : null;
        script = scriptInjector.injectCategoryTreeLoaders(script, originalVueSource, fieldMapping);
        script = scriptFixer.deduplicateConstDeclarations(script);
        script = LowcodeVueTextUtil.repairOrphanedCatchFragments(script);
        script = scriptInjector.normalizeRecordIdWatch(script);
        script = scriptFixer.ensureUploadActionHelper(script, template);
        String style = LowcodeVueTextUtil.extractStyleBlock(vueCode);
        return assembleVueFromParts(template, script, style);
    }

    /**
     * 静态校验前最后一轮 Script 清理：合并重复 const / import，避免平台多层注入后仍残留重复声明。
     */
    public String finalSanitizeScript(String vueCode) {
        return finalSanitizeScript(vueCode, null, null, null);
    }

    public String finalSanitizeScript(String vueCode, SysLcPageSource source, String originalVueSource,
            String step11Result) {
        if (StringUtils.isEmpty(vueCode)) {
            return vueCode;
        }
        String template = LowcodeVueTextUtil.extractVueBlock(vueCode, "template");
        String script = LowcodeVueTextUtil.extractVueBlock(vueCode, "script");
        if (StringUtils.isEmpty(script)) {
            return vueCode;
        }
        script = scriptFixer.deduplicateConstDeclarations(script);
        script = scriptFixer.injectMissingTemplateBindings(script, template, source, originalVueSource, step11Result);
        script = scriptFixer.deduplicateConstDeclarations(script);
        script = LowcodeVueTextUtil.hoistImportStatements(script);
        script = LowcodeVueTextUtil.repairOrphanedCatchFragments(script);
        String style = LowcodeVueTextUtil.extractStyleBlock(vueCode);
        return assembleVueFromParts(template, script, style);
    }

    private String assembleVueFromParts(String template, String script, String style) {
        String finalTemplate = "<template>\n" + template + "\n</template>";
        String finalScript = "<script setup>\n" + script + "\n</script>";
        return finalTemplate + "\n\n" + finalScript + (StringUtils.isNotEmpty(style) ? "\n\n" + style : "");
    }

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

    private boolean needsLayoutInjection(String template) {
        if (StringUtils.isEmpty(template)) {
            return false;
        }
        return pageLayoutCompiler.hasSfcPlaceholders(template)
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