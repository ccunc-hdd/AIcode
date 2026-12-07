package com.huidiandian.ai.service.lowcode.helper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;

/**
 * 一键编写提示词动态拼接：按 pageType 注入组件约束模块（非视觉模板），不依赖已有 Vue 源码。
 */
@Component
public class LowcodeWritePromptAssembler {

    private static final Logger log = LoggerFactory.getLogger(LowcodeWritePromptAssembler.class);

    private static final String LAYOUT_MODULE_PLACEHOLDER = "{write_layout_module}";
    private static final String PAGE_TYPE_LABEL_PLACEHOLDER = "{page_type_label}";

    @Autowired
    private PromptTemplateLoader promptTemplateLoader;

    /**
     * 为 W3 提示词注入布局模块与页面类型说明。
     */
    public String assembleVuePrompt(String basePrompt, JSONObject mappingJson, String defaultTableName) {
        if (StringUtils.isEmpty(basePrompt)) {
            return basePrompt;
        }
        String pageType = mappingJson != null ? mappingJson.getString("pageType") : null;
        pageType = LowcodeAnalysisValidator.normalizeWritePageType(pageType);
        if (StringUtils.isEmpty(pageType)) {
            pageType = "classic_list";
        }
        String layoutModule = loadLayoutModule(pageType);
        
        // 替换 layoutModule 中的 {target_module_tableName}，避免 LLM 在表名为空时输出 table-name=""
        String tableName = mappingJson != null ? mappingJson.getString("tableName") : null;
        if (StringUtils.isEmpty(tableName)) {
            tableName = defaultTableName;
        }
        if (StringUtils.isEmpty(tableName)) {
            tableName = "lc_xxx";
        }
        layoutModule = layoutModule.replace("{target_module_tableName}", tableName);

        String pageTypeLabel = resolvePageTypeLabel(pageType);
        return basePrompt
                .replace(LAYOUT_MODULE_PLACEHOLDER, layoutModule)
                .replace(PAGE_TYPE_LABEL_PLACEHOLDER, pageTypeLabel);
    }

    public String resolvePageTypeLabel(String pageType) {
        return switch (pageType) {
            case "classic_list" -> "经典列表页（单 lc-list，dialog 弹窗表单）";
            case "master_detail" -> "主从联动页（lc-list custom + lc-form 联动；非独立详情）";
            case "portal" -> "门户/工作台页（多 Tab 组合 stats/chart/list）";
            default -> "独立表单/详情页（必须 lc-form + recordId；默认不放关联子表 Tab，非工作台壳）";
        };
    }

    private String loadLayoutModule(String pageType) {
        String fileName = switch (pageType) {
            case "master_detail" -> "layout_module_master_detail.text";
            case "standalone_form" -> "layout_module_standalone_form.text";
            case "portal" -> "layout_module_portal.text";
            default -> "layout_module_classic_list.text";
        };
        String content = promptTemplateLoader.load("prompts/write/" + fileName);
        if (StringUtils.isEmpty(content)) {
            log.warn("布局模块不存在或为空: {}", fileName);
        }
        return content;
    }
}
