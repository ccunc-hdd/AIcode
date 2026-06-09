package com.huidiandian.ai.service.lowcode.helper;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.huidiandian.lowcode.domain.SysLcDataService;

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

    public String injectDetailPagePropsAndLoaders(String script) {
        return detailPageInjector.injectDetailPagePropsAndLoaders(script);
    }

    public String removeOrphanRecordIdWatch(String script) {
        return detailPageInjector.removeOrphanRecordIdWatch(script);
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
}
