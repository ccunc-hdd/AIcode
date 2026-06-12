package com.huidiandian.ai.service.lowcode.helper;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * Vue Script 自动注入门面类，委托各专职 Injector 处理
 *
 * @author huidiandian
 */
@Component
public class LowcodeVueScriptInjector {

    @Autowired
    private LowcodeVueDetailPageInjector detailPageInjector;

    @Autowired
    private LowcodeVueTreeLoaderInjector treeLoaderInjector;

    @Autowired
    private LowcodeVueFormDialogInjector formDialogInjector;

    @Autowired
    private LowcodeVueDataMappingInjector dataMappingInjector;

    @Autowired
    private LowcodeVueCrudScriptInjector crudScriptInjector;

    public String injectDetailPagePropsAndLoaders(String script) {
        return detailPageInjector.injectDetailPagePropsAndLoaders(script);
    }

    public String removeOrphanRecordIdWatch(String script) {
        return detailPageInjector.removeOrphanRecordIdWatch(script);
    }

    public String normalizeRecordIdWatch(String script) {
        return detailPageInjector.normalizeRecordIdWatch(script);
    }

    public String ensureWatchImport(String script) {
        return detailPageInjector.ensureWatchImport(script);
    }

    public String injectCurrentUserAutoFill(String script) {
        return detailPageInjector.injectCurrentUserAutoFill(script);
    }

    public String injectCurrentUserAutoFill(String script, String originalSource) {
        return detailPageInjector.injectCurrentUserAutoFill(script, originalSource);
    }

    public String injectCategoryTreeLoaders(String script, String originalSource, Map<String, String> fieldMapping) {
        return treeLoaderInjector.injectCategoryTreeLoaders(script, originalSource, fieldMapping);
    }

    public String injectDeptTreeLoaders(String script, String originalSource) {
        return treeLoaderInjector.injectDeptTreeLoaders(script, originalSource);
    }

    public String ensureFlattenTreeHelper(String script) {
        return treeLoaderInjector.ensureFlattenTreeHelper(script);
    }

    public String injectFormPagePathAndDialog(String script, String formPagePath) {
        return formDialogInjector.injectFormPagePathAndDialog(script, formPagePath);
    }

    public String injectListDataServiceCode(String script, String jsonConfig, List<SysLcDataService> services) {
        return formDialogInjector.injectListDataServiceCode(script, jsonConfig, services);
    }

    public String injectOptionsVariableAliases(String script, String originalSource, Map<String, String> fieldMapping) {
        return dataMappingInjector.injectOptionsVariableAliases(script, originalSource, fieldMapping);
    }

    public String injectDataRowFieldMapping(String script, Map<String, String> fieldMapping,
            List<SysLcDataService> services) {
        return dataMappingInjector.injectDataRowFieldMapping(script, fieldMapping, services);
    }

    public String injectStandardCrud(String script, SysLcPageSource source, String originalSource,
            String formBindingsResult) {
        return crudScriptInjector.injectStandardCrud(script, source, originalSource, formBindingsResult);
    }

    public String injectStandardCrud(String script, SysLcPageSource source, String originalSource,
            String formBindingsResult, String step11Result) {
        return crudScriptInjector.injectStandardCrud(script, source, originalSource, formBindingsResult, step11Result);
    }

    public String ensureDetailPageCrud(String script, SysLcPageSource source, String originalSource,
            String step11Result, String formBindingsResult) {
        return crudScriptInjector.ensureDetailPageCrud(script, source, originalSource, step11Result, formBindingsResult);
    }

    public String ensureSubTableCrud(String script, SysLcPageSource source, String originalSource,
            String step11Result, String resolvedLayoutJson) {
        return crudScriptInjector.ensureSubTableCrud(script, source, originalSource, step11Result, resolvedLayoutJson);
    }

    public String stripPlatformOwnedDefinitions(String script, String pageType) {
        return crudScriptInjector.stripPlatformOwnedDefinitions(script, pageType);
    }

    public java.util.List<String> validateStandardCrudContract(String script, SysLcPageSource source,
            String originalSource) {
        return crudScriptInjector.validateStandardContract(script, source, originalSource);
    }
}
