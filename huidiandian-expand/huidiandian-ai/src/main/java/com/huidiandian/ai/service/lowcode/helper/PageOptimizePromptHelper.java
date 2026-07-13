package com.huidiandian.ai.service.lowcode.helper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * 页面优化提示词模板加载器。
 * 从 classpath 外部文件读取提示词模板，避免在 Java 代码中硬编码大段文本。
 *
 * @author huidiandian
 */
@Component
public class PageOptimizePromptHelper {

    private static final Logger log = LoggerFactory.getLogger(PageOptimizePromptHelper.class);

    private static final String SYSTEM_PROMPT_PATH = "prompts/optimize/system-prompt.txt";
    private static final String USER_PROMPT_PATH = "prompts/optimize/user-prompt.txt";
    private static final String DATA_SOURCES_PATH = "prompts/optimize/data-sources.txt";

    /** 缓存已加载的静态模板内容，避免每次请求都读文件 */
    private volatile String cachedSystemPrompt;
    private volatile String cachedUserPrompt;
    private volatile String cachedDataSources;

    /**
     * 获取系统提示词（纯静态文本）
     */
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
     * 获取前端数据源使用说明（纯静态文本）
     */
    public String getDataSourcesSection() {
        if (cachedDataSources == null) {
            synchronized (this) {
                if (cachedDataSources == null) {
                    cachedDataSources = loadResource(DATA_SOURCES_PATH);
                }
            }
        }
        return cachedDataSources;
    }

    public String buildUserPrompt(String requirement, String detailTemplates,
                                   String componentDocs, String sourceCode) {
        return buildUserPrompt(requirement, detailTemplates, componentDocs, sourceCode, "");
    }

    /**
     * 组装用户提示词：加载模板并替换动态占位符。
     *
     * @param requirement         用户输入的修改需求
     * @param detailTemplates     已渲染的详情页路由列表
     * @param componentDocs       组件规范文档
     * @param sourceCode          待优化的页面源码
     * @param dataServiceContext  用户选择集成的关联数据服务说明
     * @return 组装完成的用户提示词
     */
    public String buildUserPrompt(String requirement, String detailTemplates,
                                   String componentDocs, String sourceCode,
                                   String dataServiceContext) {
        String template = getCachedUserPrompt();
        return template
                .replace("{requirement}", requirement)
                .replace("{detail_templates}", detailTemplates)
                .replace("{component_docs}", componentDocs)
                .replace("{data_sources}", getDataSourcesSection())
                .replace("{data_service_context}", dataServiceContext != null ? dataServiceContext : "")
                .replace("{source_code}", sourceCode);
    }

    /**
     * 从 classpath 加载文本资源
     */
    private String loadResource(String path) {
        try {
            ClassPathResource resource = new ClassPathResource(path);
            try (InputStream is = resource.getInputStream()) {
                return new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            log.error("Failed to load prompt template: {}", path, e);
            return "";
        }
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
}
