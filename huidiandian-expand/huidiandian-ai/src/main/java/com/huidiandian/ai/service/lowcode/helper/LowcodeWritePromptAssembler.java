package com.huidiandian.ai.service.lowcode.helper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;

/**
 * 一键编写提示词动态拼接：按 pageType 注入布局模块，不依赖已有 Vue 源码。
 */
@Component
public class LowcodeWritePromptAssembler {

    private static final Logger log = LoggerFactory.getLogger(LowcodeWritePromptAssembler.class);

    private static final String LAYOUT_MODULE_PLACEHOLDER = "{write_layout_module}";
    private static final String PAGE_TYPE_LABEL_PLACEHOLDER = "{page_type_label}";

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
            case "master_detail" -> "主从联动页（lc-list custom + lc-form 联动）";
            case "portal" -> "门户/工作台页（多 Tab 组合 stats/chart/list）";
            default -> "独立表单页（lc-form + 可选子表 lc-list）";
        };
    }

    private String loadLayoutModule(String pageType) {
        String fileName = switch (pageType) {
            case "master_detail" -> "layout_module_master_detail.text";
            case "standalone_form" -> "layout_module_standalone_form.text";
            case "portal" -> "layout_module_portal.text";
            default -> "layout_module_classic_list.text";
        };
        ClassPathResource resource = new ClassPathResource("prompts/write/" + fileName);
        if (!resource.exists()) {
            log.warn("布局模块不存在: {}", fileName);
            return "";
        }
        try (InputStream in = resource.getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.warn("读取布局模块失败: {}", fileName, e);
            return "";
        }
    }
}
