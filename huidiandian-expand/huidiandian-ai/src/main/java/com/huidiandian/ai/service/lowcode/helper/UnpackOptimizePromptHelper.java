package com.huidiandian.ai.service.lowcode.helper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * W4 解包后 AI 优化提示词模板加载器。
 */
@Component
public class UnpackOptimizePromptHelper {

    private static final Logger log = LoggerFactory.getLogger(UnpackOptimizePromptHelper.class);

    private static final String SYSTEM_PROMPT_PATH = "prompts/unpack-optimize/system-prompt.txt";
    private static final String USER_PROMPT_PATH = "prompts/unpack-optimize/user-prompt.txt";

    @Autowired
    private PageOptimizePromptHelper pageOptimizePromptHelper;

    private volatile String cachedSystemPrompt;
    private volatile String cachedUserPrompt;

    public String getSystemPrompt() {
        if (cachedSystemPrompt == null) {
            synchronized (this) {
                if (cachedSystemPrompt == null) {
                    cachedSystemPrompt = loadResource(SYSTEM_PROMPT_PATH);
                }
            }
        }
        return cachedSystemPrompt;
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
        String template = getCachedUserPrompt();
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

    private String getCachedUserPrompt() {
        if (cachedUserPrompt == null) {
            synchronized (this) {
                if (cachedUserPrompt == null) {
                    cachedUserPrompt = loadResource(USER_PROMPT_PATH);
                }
            }
        }
        return cachedUserPrompt;
    }

    private String loadResource(String path) {
        try {
            ClassPathResource resource = new ClassPathResource(path);
            try (InputStream is = resource.getInputStream()) {
                return new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            log.error("Failed to load unpack-optimize prompt template: {}", path, e);
            return "";
        }
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
