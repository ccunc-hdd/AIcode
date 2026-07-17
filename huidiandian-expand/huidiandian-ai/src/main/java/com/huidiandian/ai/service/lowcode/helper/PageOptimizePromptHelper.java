package com.huidiandian.ai.service.lowcode.helper;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.huidiandian.common.utils.StringUtils;

/**
 * 页面优化提示词模板加载器。
 * 从 prompts 资源读取提示词模板，避免在 Java 代码中硬编码大段文本。
 * 表名/字段等动态元数据占位符交给 {@link com.huidiandian.ai.util.PromptVarsUtil#replaceAll} 渲染。
 *
 * @author huidiandian
 */
@Component
public class PageOptimizePromptHelper {

    private static final String SYSTEM_PROMPT_PATH = "prompts/optimize/system-prompt.txt";
    private static final String USER_PROMPT_PATH = "prompts/optimize/user-prompt.txt";
    private static final String DATA_SOURCES_PATH = "prompts/optimize/data-sources.txt";
    private static final String EXPAND_SYSTEM_PATH = "prompts/optimize/requirement-expand-system.txt";
    private static final String EXPAND_USER_PATH = "prompts/optimize/requirement-expand-user.txt";

    private static final Pattern BLOCK_ID = Pattern.compile(
            "<!--\\s*(?:LC_DYNAMIC_START|LC_BLOCK|NATIVE_BLOCK|BLOCK)\\s*:\\s*([\\w_-]+)\\s*-->",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern SECTION_COMMENT = Pattern.compile("<!--\\s*([^<>\\n]{2,40})\\s*-->");

    @Autowired
    private PromptTemplateLoader promptTemplateLoader;

    /**
     * 获取系统提示词（纯静态文本）
     */
    public String getSystemPrompt() {
        return promptTemplateLoader.load(SYSTEM_PROMPT_PATH);
    }

    /**
     * 获取需求扩写阶段系统提示词
     */
    public String getExpandSystemPrompt() {
        return promptTemplateLoader.load(EXPAND_SYSTEM_PATH);
    }

    /**
     * 获取前端数据源使用说明（纯静态文本）
     */
    public String getDataSourcesSection() {
        return promptTemplateLoader.load(DATA_SOURCES_PATH);
    }

    public String buildUserPrompt(String requirement, String componentDocs, String sourceCode) {
        return buildUserPrompt(requirement, componentDocs, sourceCode, "", "");
    }

    public String buildUserPrompt(String requirement, String componentDocs, String sourceCode,
            String dataServiceContext) {
        return buildUserPrompt(requirement, componentDocs, sourceCode, dataServiceContext, "");
    }

    /**
     * 组装用户提示词：替换业务动态段，保留 PromptVarsUtil 占位符供后续 replaceAll。
     * 页面已解包，{@code componentDocs} 传空即可（模板不再依赖组件文档）。
     *
     * @param requirement        用户输入或扩写后的修改需求
     * @param componentDocs      兼容旧调用，解包场景传空
     * @param sourceCode         待优化的页面源码
     * @param dataServiceContext 用户选择集成的关联数据服务说明
     * @param errorContext       用户粘贴的编译/运行时报错（可选）
     * @return 组装完成的用户提示词（仍可能含 {target_node_*} / {target_module_*}）
     */
    public String buildUserPrompt(String requirement, String componentDocs, String sourceCode,
            String dataServiceContext, String errorContext) {
        String template = promptTemplateLoader.load(USER_PROMPT_PATH);
        String prompt = template
                .replace("{requirement}", requirement != null ? requirement : "")
                .replace("{component_docs}", componentDocs != null ? componentDocs : "")
                .replace("{data_sources}", getDataSourcesSection())
                .replace("{data_service_context}", dataServiceContext != null ? dataServiceContext : "")
                .replace("{source_code}", sourceCode != null ? sourceCode : "");
        return appendErrorContext(prompt, errorContext);
    }

    /**
     * 组装需求扩写用户提示词。
     *
     * @param requirement 用户原始修改需求
     * @param pageOutline 页面区块大纲
     * @param fieldNames  字段对照（可为 PromptVarsUtil 占位符或已渲染文本）
     */
    public String buildExpandUserPrompt(String requirement, String pageOutline, String fieldNames) {
        return buildExpandUserPrompt(requirement, pageOutline, fieldNames, "");
    }

    public String buildExpandUserPrompt(String requirement, String pageOutline, String fieldNames,
            String errorContext) {
        String template = promptTemplateLoader.load(EXPAND_USER_PATH);
        String prompt = template
                .replace("{requirement}", requirement != null ? requirement : "")
                .replace("{page_outline}", StringUtils.isNotEmpty(pageOutline) ? pageOutline : "（未识别到区块大纲）")
                .replace("{field_names}", StringUtils.isNotEmpty(fieldNames)
                        ? fieldNames
                        : "{target_node_modules_columns_columnNames}");
        return appendErrorContext(prompt, errorContext);
    }

    private static String appendErrorContext(String prompt, String errorContext) {
        if (StringUtils.isEmpty(errorContext)) {
            return prompt;
        }
        return prompt + "\n\n### 用户粘贴的报错原文（优先采信）\n"
                + "以下为用户提供的编译错误、控制台报错或异常现象，扩写与补丁时必须优先对齐，禁止忽略：\n"
                + "-------报错原文开始-------\n"
                + errorContext.trim()
                + "\n-------报错原文结束-------\n";
    }

    /**
     * 从 Vue 源码提取区块/区域大纲，供需求扩写定位。
     */
    public String buildPageOutline(String vueSource) {
        if (StringUtils.isEmpty(vueSource)) {
            return "（页面源码为空）";
        }
        Set<String> lines = new LinkedHashSet<>();
        Matcher blockMatcher = BLOCK_ID.matcher(vueSource);
        while (blockMatcher.find()) {
            lines.add("- 区块标记: " + blockMatcher.group(1));
        }
        Matcher sectionMatcher = SECTION_COMMENT.matcher(vueSource);
        while (sectionMatcher.find()) {
            String comment = sectionMatcher.group(1).trim();
            if (comment.startsWith("/") || comment.startsWith("#")
                    || comment.regionMatches(true, 0, "LC_", 0, 3)
                    || comment.regionMatches(true, 0, "NATIVE_", 0, 7)
                    || comment.regionMatches(true, 0, "BLOCK", 0, 5)
                    || comment.regionMatches(true, 0, "解包自", 0, 3)
                    || comment.length() < 2) {
                continue;
            }
            if (comment.contains("区") || comment.contains("栏") || comment.contains("面板")
                    || comment.contains("区域") || comment.contains("上方") || comment.contains("下方")
                    || comment.contains("左侧") || comment.contains("右侧")) {
                lines.add("- 区域注释: " + comment);
            }
        }
        if (lines.isEmpty()) {
            return "（未识别到 LC_BLOCK / 区域注释；请依据需求正文中的粘贴代码定位）";
        }
        StringBuilder sb = new StringBuilder();
        int i = 0;
        for (String line : lines) {
            sb.append(line).append('\n');
            if (++i >= 40) {
                sb.append("- （其余区块已省略）\n");
                break;
            }
        }
        return sb.toString().trim();
    }
}
