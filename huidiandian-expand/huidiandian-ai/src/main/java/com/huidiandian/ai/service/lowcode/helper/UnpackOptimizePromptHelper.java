package com.huidiandian.ai.service.lowcode.helper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * W4 解包后 AI 优化提示词模板加载器。
 */
@Component
public class UnpackOptimizePromptHelper {

    private static final String SYSTEM_PROMPT_PATH = "prompts/unpack-optimize/system-prompt.txt";
    private static final String USER_PROMPT_PATH = "prompts/unpack-optimize/user-prompt.txt";

    @Autowired
    private PageOptimizePromptHelper pageOptimizePromptHelper;

    @Autowired
    private PromptTemplateLoader promptTemplateLoader;

    public String getSystemPrompt() {
        return promptTemplateLoader.load(SYSTEM_PROMPT_PATH);
    }

    /**
     * 组装 W4 用户提示词。
     *
     * @param requirement      W1 页面编排需求
     * @param detailTemplates  详情页路由列表
     * @param fieldMapping     字段映射 JSON 文本
     * @param modelColumns     业务表字段元数据摘要
     * @param unpackContext    解包元信息（实例前缀、TODO 清单等）
     * @param lcListSlotContext LcList 插槽上下文（可为空）
     * @param sourceCode       解包后的页面源码
     */
    public String buildUserPrompt(String requirement, String detailTemplates,
            String fieldMapping, String modelColumns, String unpackContext,
            String lcListSlotContext, String sourceCode) {
        String template = promptTemplateLoader.load(USER_PROMPT_PATH);
        return template
                .replace("{requirement}", nullToEmpty(requirement))
                .replace("{detail_templates}", nullToEmpty(detailTemplates))
                .replace("{field_mapping}", nullToEmpty(fieldMapping))
                .replace("{model_columns}", nullToEmpty(modelColumns))
                .replace("{unpack_context}", nullToEmpty(unpackContext))
                .replace("{lc_list_slot_context}", nullToEmpty(lcListSlotContext))
                .replace("{data_sources}", pageOptimizePromptHelper.getDataSourcesSection())
                .replace("{source_code}", nullToEmpty(sourceCode));
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
