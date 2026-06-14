package com.huidiandian.ai.service.lowcode.helper;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * Vue 代码合并与组装辅助类（基于 LcList/LcForm 高阶组件简化版）
 * 
 * @author huidiandian
 */
@Component
public class LowcodeVueCodeAssembler {

    @Autowired
    private LowcodeVueScriptFixer scriptFixer;
    
    @Autowired
    private LowcodeDataServiceHelper dataServiceHelper;
    
    @Autowired
    private LowcodeFieldMappingHelper fieldMappingHelper;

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
     * 合并高阶组件的 Template、极简 Script 与 Style
     */
    public String assembleFinalVueCode(String step3Result, String step22Result, String originalVueSource,
            String formPagePath, String jsonText, List<SysLcDataService> services, String step11Result,
            String step12Result, Map<String, String> fieldMapping, SysLcPageSource source, String formBindingsResult,
            String[] resolvedLayoutOut) {
        String template = LowcodeVueTextUtil.extractVueBlock(step3Result, "template");
        if (StringUtils.isEmpty(template)) {
            template = LowcodeVueTextUtil.cleanCodeBlock(step3Result);
        }
        
        if (resolvedLayoutOut != null && resolvedLayoutOut.length > 0) {
            resolvedLayoutOut[0] = formBindingsResult;
        }

        String rawScript = LowcodeVueTextUtil.cleanCodeBlock(step22Result);
        if (StringUtils.isNotEmpty(rawScript) && rawScript.contains("<script")) {
            rawScript = LowcodeVueTextUtil.extractVueBlock(rawScript, "script");
        }

        // 高阶组件模式下，AI 直接产出 <lc-list> 或 <lc-form>，无需再做细粒度 element-plus 标签编译注入
        String script = scriptFixer.normalizeGeneratedScript(rawScript, template, originalVueSource, formPagePath,
                jsonText, services, step11Result, fieldMapping, source, formBindingsResult);
        
        script = LowcodeVueTextUtil.repairOrphanedScriptAfterCloseTag(script);
        script = deduplicateAndFinalizeQueryParams(script, template);
        script = LowcodeVueTextUtil.repairOrphanedCatchFragments(script);
        
        dataServiceHelper.reconcileServicesFromScript(services, script, step12Result);
        dataServiceHelper.enrichServicesReqParams(services);
        
        script = scriptFixer.finalizeQueryParamsBinding(script, template);
        String style = LowcodeVueTextUtil.extractStyleBlock(originalVueSource);
        
        return assembleVueFromParts(template, script, style);
    }

    /**
     * 最后一轮 Script 绑定与规范化清洗
     */
    public String finalizeBindings(String vueCode, SysLcPageSource source, String originalVueSource,
            String step11Result) {
        return finalizeBindings(vueCode, source, originalVueSource, step11Result, null, null, null);
    }

    public String finalizeBindings(String vueCode, SysLcPageSource source, String originalVueSource,
            String step11Result, String resolvedLayoutJson) {
        return finalizeBindings(vueCode, source, originalVueSource, step11Result, resolvedLayoutJson, null, null);
    }

    public String finalizeBindings(String vueCode, SysLcPageSource source, String originalVueSource,
            String step11Result, String resolvedLayoutJson, List<SysLcDataService> services,
            com.huidiandian.ai.domain.vo.AgentConvertReqVo vo) {
        if (StringUtils.isEmpty(vueCode)) {
            return vueCode;
        }
        String template = LowcodeVueTextUtil.extractVueBlock(vueCode, "template");
        String script = LowcodeVueTextUtil.extractVueBlock(vueCode, "script");
        if (StringUtils.isEmpty(script)) {
            return vueCode;
        }

        // 去除所有老模式下的微观 Script 强行注入（如子表 CRUD、详情 Loaders、DeptTree 注入等），皆由组件内部内置实现
        script = deduplicateAndFinalizeQueryParams(script, template);
        script = scriptFixer.ensureWatchImport(script);
        script = LowcodeVueTextUtil.hoistImportStatements(script);
        script = LowcodeVueTextUtil.hoistRouteAndRouterSetup(script);
        script = LowcodeVueTextUtil.hoistLateConstDeclarationsBeforeFirstUse(script);
        script = deduplicateAndFinalizeQueryParams(script, template);
        script = LowcodeVueTextUtil.repairOrphanedCatchFragments(script);
        script = deduplicateAndFinalizeQueryParams(script, template);
        script = LowcodeVueTextUtil.hoistRouteAndRouterSetup(script);
        script = LowcodeVueTextUtil.hoistLateConstDeclarationsBeforeFirstUse(script);
        script = scriptFixer.finalizeQueryParamsBinding(script, template);
        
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
        script = deduplicateAndFinalizeQueryParams(script, template);
        script = LowcodeVueTextUtil.hoistImportStatements(script);
        script = LowcodeVueTextUtil.hoistRouteAndRouterSetup(script);
        script = LowcodeVueTextUtil.hoistLateConstDeclarationsBeforeFirstUse(script);
        script = LowcodeVueTextUtil.repairOrphanedCatchFragments(script);
        script = LowcodeVueTextUtil.sanitizeFormReactiveMergeSyntax(script);
        script = scriptFixer.finalizeQueryParamsBinding(script, template);
        
        String style = LowcodeVueTextUtil.extractStyleBlock(vueCode);
        return assembleVueFromParts(template, script, style);
    }

    private String deduplicateAndFinalizeQueryParams(String script, String template) {
        script = scriptFixer.deduplicateConstDeclarations(script);
        return scriptFixer.finalizeQueryParamsBinding(script, template);
    }

    private String assembleVueFromParts(String template, String script, String style) {
        String finalTemplate = "<template>\n" + template + "\n</template>";
        String finalScript = "<script setup>\n" + script + "\n</script>";
        return finalTemplate + "\n\n" + finalScript + (StringUtils.isNotEmpty(style) ? "\n\n" + style : "");
    }
}