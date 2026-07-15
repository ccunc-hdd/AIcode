package com.huidiandian.ai.service.lowcode.helper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import com.huidiandian.common.utils.StringUtils;

/**
 * 提示词模板统一加载器。
 * <p>
 * 支持 {@code ai.prompts.external-dir} 指向 JAR 外的 prompts 目录，优先读磁盘文件，
 * 测试服调优提示词时只需改外挂文件，无需重新打包发版；未配置或文件不存在时回退 classpath。
 * </p>
 */
@Component
public class PromptTemplateLoader {

    private static final Logger log = LoggerFactory.getLogger(PromptTemplateLoader.class);

    private static final String PROMPTS_PREFIX = "prompts/";
    private static final String PROMPTS_CLASSPATH_PATTERN = "classpath*:prompts/**/*.*";

    /** 外部 prompts 根目录（对应 classpath 中 prompts/） */
    @Value("${ai.prompts.external-dir:}")
    private String externalDir;

    /**
     * true：每次请求重新读盘（改完立刻生效，无需重启）；
     * false：按文件 mtime 缓存（文件变更后下次请求仍会刷新）。
     */
    @Value("${ai.prompts.hot-reload:false}")
    private boolean hotReload;

    private final ConcurrentHashMap<String, CacheEntry> cache = new ConcurrentHashMap<>();

    /**
     * 首次启动：外挂目录为空时从 JAR 拷贝内置提示词，便于测试服直接改文件。
     * 已存在的文件不覆盖，避免冲掉现场已调优内容。
     */
    @PostConstruct
    public void bootstrapExternalPrompts() {
        if (StringUtils.isEmpty(externalDir)) {
            log.info("ai.prompts.external-dir 未配置，提示词仅从 classpath/JAR 加载");
            return;
        }
        Path root = Paths.get(externalDir).normalize();
        try {
            Files.createDirectories(root);
            int copied = copyMissingFromClasspath(root);
            log.info("提示词外挂目录: {}（hot-reload={}，本次新拷贝 {} 个文件）",
                    root.toAbsolutePath(), hotReload, copied);
        } catch (IOException e) {
            log.warn("初始化提示词外挂目录失败，将回退 classpath: {}", root, e);
        }
    }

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
        Path externalFile = resolveExternalFile(classpathRelativePath);
        if (externalFile != null && Files.isRegularFile(externalFile)) {
            return loadFromFile(classpathRelativePath, externalFile);
        }
        return loadFromClasspath(classpathRelativePath);
    }

    private int copyMissingFromClasspath(Path root) throws IOException {
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        Resource[] resources = resolver.getResources(PROMPTS_CLASSPATH_PATTERN);
        int copied = 0;
        for (Resource resource : resources) {
            if (!resource.isReadable()) {
                continue;
            }
            String relative = extractRelativeUnderPrompts(resource);
            if (StringUtils.isEmpty(relative) || relative.endsWith("/")) {
                continue;
            }
            Path target = root.resolve(relative).normalize();
            if (!target.startsWith(root)) {
                continue;
            }
            if (Files.exists(target)) {
                continue;
            }
            Files.createDirectories(target.getParent());
            try (InputStream in = resource.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
                copied++;
                log.debug("Bootstrapped prompt file: {}", target);
            }
        }
        return copied;
    }

    /**
     * 从 Resource URL 中截取 prompts/ 之后的相对路径。
     */
    private static String extractRelativeUnderPrompts(Resource resource) throws IOException {
        String uri = resource.getURI().toString().replace('\\', '/');
        int jarIdx = uri.indexOf("!/prompts/");
        if (jarIdx >= 0) {
            return uri.substring(jarIdx + "!/prompts/".length());
        }
        int idx = uri.lastIndexOf("/prompts/");
        if (idx >= 0) {
            return uri.substring(idx + "/prompts/".length());
        }
        return resource.getFilename();
    }

    private Path resolveExternalFile(String classpathRelativePath) {
        if (StringUtils.isEmpty(externalDir)) {
            return null;
        }
        String relative = classpathRelativePath.startsWith(PROMPTS_PREFIX)
                ? classpathRelativePath.substring(PROMPTS_PREFIX.length())
                : classpathRelativePath;
        return Paths.get(externalDir).resolve(relative).normalize();
    }

    private String loadFromFile(String cacheKey, Path file) {
        try {
            long mtime = Files.getLastModifiedTime(file).toMillis();
            if (!hotReload) {
                CacheEntry cached = cache.get(cacheKey);
                if (cached != null && cached.lastModified == mtime) {
                    return cached.content;
                }
            }
            String content = Files.readString(file, StandardCharsets.UTF_8);
            if (!hotReload) {
                cache.put(cacheKey, new CacheEntry(content, mtime));
            }
            log.debug("Loaded prompt from external file: {}", file);
            return content;
        } catch (IOException e) {
            log.error("Failed to load prompt from external file: {}", file, e);
            return loadFromClasspath(cacheKey);
        }
    }

    private String loadFromClasspath(String classpathRelativePath) {
        if (!hotReload) {
            CacheEntry cached = cache.get(classpathRelativePath);
            if (cached != null) {
                return cached.content;
            }
        }
        try {
            ClassPathResource resource = new ClassPathResource(classpathRelativePath);
            try (InputStream is = resource.getInputStream()) {
                String content = new String(is.readAllBytes(), StandardCharsets.UTF_8);
                if (!hotReload) {
                    cache.put(classpathRelativePath, new CacheEntry(content, -1L));
                }
                return content;
            }
        } catch (IOException e) {
            log.error("Failed to load prompt template from classpath: {}", classpathRelativePath, e);
            return "";
        }
    }

    private static final class CacheEntry {
        private final String content;
        private final long lastModified;

        private CacheEntry(String content, long lastModified) {
            this.content = content;
            this.lastModified = lastModified;
        }
    }
}
