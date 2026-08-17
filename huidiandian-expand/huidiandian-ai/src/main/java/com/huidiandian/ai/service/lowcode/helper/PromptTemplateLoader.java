package com.huidiandian.ai.service.lowcode.helper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import com.huidiandian.common.utils.StringUtils;

/**
 * 提示词模板加载器：从 classpath（JAR 内 resources/prompts）读取并缓存。
 */
@Component
public class PromptTemplateLoader {

    private static final Logger log = LoggerFactory.getLogger(PromptTemplateLoader.class);

    private final ConcurrentHashMap<String, String> cache = new ConcurrentHashMap<>();

    /**
     * 加载提示词模板。
     *
     * @param classpathRelativePath 相对 classpath 的路径，如 {@code prompts/optimize/system-prompt.txt}
     * @return 文件内容；失败时返回空串
     */
    public String load(String classpathRelativePath) {
        if (StringUtils.isEmpty(classpathRelativePath)) {
            return "";
        }
        String cached = cache.get(classpathRelativePath);
        if (cached != null) {
            return cached;
        }
        try {
            ClassPathResource resource = new ClassPathResource(classpathRelativePath);
            try (InputStream is = resource.getInputStream()) {
                String content = new String(is.readAllBytes(), StandardCharsets.UTF_8);
                cache.put(classpathRelativePath, content);
                return content;
            }
        } catch (IOException e) {
            log.error("Failed to load prompt template from classpath: {}", classpathRelativePath, e);
            return "";
        }
    }
}
