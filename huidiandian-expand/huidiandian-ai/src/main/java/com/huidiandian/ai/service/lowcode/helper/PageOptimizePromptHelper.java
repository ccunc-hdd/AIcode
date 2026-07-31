package com.huidiandian.ai.service.lowcode.helper;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;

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
    private static final String SYSTEM_PROMPT_FULL_PATH = "prompts/optimize/system-prompt-full.txt";
    private static final String USER_PROMPT_PATH = "prompts/optimize/user-prompt.txt";
    private static final String USER_PROMPT_FULL_PATH = "prompts/optimize/user-prompt-full.txt";
    private static final String DATA_SOURCES_PATH = "prompts/optimize/data-sources.txt";
    private static final String EXPAND_SYSTEM_PATH = "prompts/optimize/requirement-expand-system.txt";
    private static final String EXPAND_USER_PATH = "prompts/optimize/requirement-expand-user.txt";

    private static final Pattern BLOCK_ID = Pattern.compile(
            "<!--\\s*(?:LC_DYNAMIC_START|LC_BLOCK|NATIVE_BLOCK|BLOCK)\\s*:\\s*([\\w_-]+)\\s*-->",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern SECTION_COMMENT = Pattern.compile("<!--\\s*([^<>\\n]{2,40})\\s*-->");
    /** 解包左树点击：对象绑定 lc_lclist_N.handleTreeNodeClick 或历史扁平 lc_lclist_N_handleTreeNodeClick */
    private static final Pattern UNPACKED_TREE_CLICK = Pattern.compile(
            "(lc_lclist_\\d+)([._])handleTreeNodeClick");
    private static final Pattern CUSTOM_NODE_CLICK = Pattern.compile("@node-click\\s*=\\s*\"([\\w]+)\"");
    private static final Pattern PROP_DEFAULT = Pattern.compile(
            "const\\s+([\\w]+)\\s*=\\s*ref\\(\\s*['\"]([^'\"]+)['\"]\\s*\\)");
    private static final Pattern QUERY_PARAMS_BINDING = Pattern.compile(
            "(lc_lclist_\\d+)([._])queryParams");
    private static final Pattern TREE_RELATION_IN_OPTS = Pattern.compile(
            "\\btreeRelationField\\s*:\\s*['\"]([^'\"]+)['\"]");
    private static final Pattern STYLE_SCOPED = Pattern.compile("<style[^>]*\\bscoped\\b[^>]*>",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern EL_TREE_IN_TEMPLATE = Pattern.compile("<el-tree\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern CSS_RULE_BLOCK = Pattern.compile(
            "\\.(zone-\\w+|tree-\\w+|type-\\w+|nav-\\w+|lc-tree-\\w+|tree-\\w+)\\s*\\{");
    private static final Pattern DEEP_EXISTS = Pattern.compile(
            ":deep\\(\\s*\\.el-tree-node__content\\s*\\)");

    @Autowired
    private PromptTemplateLoader promptTemplateLoader;

    /**
     * 获取系统提示词（纯静态文本）
     */
    public String getSystemPrompt() {
        return promptTemplateLoader.load(SYSTEM_PROMPT_PATH);
    }

    /**
     * 整页输出模式系统提示词
     */
    public String getFullPageSystemPrompt() {
        return promptTemplateLoader.load(SYSTEM_PROMPT_FULL_PATH);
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
        return buildUserPrompt(requirement, componentDocs, sourceCode, dataServiceContext, errorContext, "");
    }

    /**
     * 组装用户提示词：替换业务动态段，保留 PromptVarsUtil 占位符供后续 replaceAll。
     * 页面已解包，{@code componentDocs} 传空即可（模板不再依赖组件文档）。
     *
     * @param requirement         用户输入或扩写后的修改需求
     * @param componentDocs       兼容旧调用，解包场景传空
     * @param sourceCode          待优化的页面源码
     * @param dataServiceContext  用户选择集成的关联数据服务说明
     * @param errorContext        用户粘贴的编译/运行时报错（可选）
     * @param pageIdentityContext 页面身份（名称/编码/类型等，不含长业务描述）
     * @return 组装完成的用户提示词（仍可能含 {target_node_*} / {target_module_*}）
     */
    public String buildUserPrompt(String requirement, String componentDocs, String sourceCode,
            String dataServiceContext, String errorContext, String pageIdentityContext) {
        String template = promptTemplateLoader.load(USER_PROMPT_PATH);
        String styleContext = buildStyleContext(sourceCode);
        String clickBindingContext = PageOptimizeClickBindingHelper.buildContext(sourceCode);
        String prompt = template
                .replace("{requirement}", requirement != null ? requirement : "")
                .replace("{component_docs}", componentDocs != null ? componentDocs : "")
                .replace("{data_sources}", getDataSourcesSection())
                .replace("{data_service_context}", dataServiceContext != null ? dataServiceContext : "")
                .replace("{style_context}", StringUtils.isNotEmpty(styleContext) ? styleContext : "")
                .replace("{click_binding_context}",
                        StringUtils.isNotEmpty(clickBindingContext) ? clickBindingContext : "")
                .replace("{page_identity_context}",
                        StringUtils.isNotEmpty(pageIdentityContext) ? pageIdentityContext : "（无页面元数据）")
                .replace("{source_code}", sourceCode != null ? sourceCode : "");
        return appendErrorContext(prompt, errorContext);
    }

    /**
     * 整页输出模式用户提示词（要求返回完整 .vue）。
     */
    public String buildFullPageUserPrompt(String requirement, String componentDocs, String sourceCode,
            String dataServiceContext, String errorContext, String pageIdentityContext) {
        String template = promptTemplateLoader.load(USER_PROMPT_FULL_PATH);
        String styleContext = buildStyleContext(sourceCode);
        String clickBindingContext = PageOptimizeClickBindingHelper.buildContext(sourceCode);
        String prompt = template
                .replace("{requirement}", requirement != null ? requirement : "")
                .replace("{component_docs}", componentDocs != null ? componentDocs : "")
                .replace("{data_sources}", getDataSourcesSection())
                .replace("{data_service_context}", dataServiceContext != null ? dataServiceContext : "")
                .replace("{style_context}", StringUtils.isNotEmpty(styleContext) ? styleContext : "")
                .replace("{click_binding_context}",
                        StringUtils.isNotEmpty(clickBindingContext) ? clickBindingContext : "")
                .replace("{page_identity_context}",
                        StringUtils.isNotEmpty(pageIdentityContext) ? pageIdentityContext : "（无页面元数据）")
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
        return buildExpandUserPrompt(requirement, pageOutline, fieldNames, "", "");
    }

    public String buildExpandUserPrompt(String requirement, String pageOutline, String fieldNames,
            String errorContext) {
        return buildExpandUserPrompt(requirement, pageOutline, fieldNames, errorContext, "");
    }

    public String buildExpandUserPrompt(String requirement, String pageOutline, String fieldNames,
            String errorContext, String pageIdentityContext) {
        return buildExpandUserPrompt(requirement, pageOutline, fieldNames, errorContext, pageIdentityContext, "");
    }

    public String buildExpandUserPrompt(String requirement, String pageOutline, String fieldNames,
            String errorContext, String pageIdentityContext, String sourceCode) {
        String template = promptTemplateLoader.load(EXPAND_USER_PATH);
        String styleContext = buildStyleContext(sourceCode);
        String clickBindingContext = PageOptimizeClickBindingHelper.buildContext(sourceCode);
        String prompt = template
                .replace("{requirement}", requirement != null ? requirement : "")
                .replace("{page_outline}", StringUtils.isNotEmpty(pageOutline) ? pageOutline : "（未识别到区块大纲）")
                .replace("{field_names}", StringUtils.isNotEmpty(fieldNames)
                        ? fieldNames
                        : "{target_node_modules_columns_columnNames}")
                .replace("{style_context}", StringUtils.isNotEmpty(styleContext) ? styleContext : "")
                .replace("{click_binding_context}",
                        StringUtils.isNotEmpty(clickBindingContext) ? clickBindingContext : "")
                .replace("{page_identity_context}",
                        StringUtils.isNotEmpty(pageIdentityContext) ? pageIdentityContext : "（无页面元数据）");
        return appendErrorContext(prompt, errorContext);
    }

    /**
     * 页面身份短上下文：名称/编码/类型/模型，不含 pageDescription（描述已在数据服务 2.6 节）。
     */
    public String buildPageIdentityContext(SysLcPageSource page) {
        if (page == null) {
            return "（无页面元数据）";
        }
        StringBuilder sb = new StringBuilder();
        appendIdentityLine(sb, "页面名称", page.getPageName());
        appendIdentityLine(sb, "页面编码", page.getPageCode());
        appendIdentityLine(sb, "页面类型", page.getPageType());
        if (page.getPageCategory() != null) {
            sb.append("- pageCategory: ").append(page.getPageCategory()).append('\n');
        }
        if (page.getModelId() != null) {
            sb.append("- modelId: ").append(page.getModelId()).append('\n');
        }
        appendIdentityLine(sb, "主表 modelTableName", page.getModelTableName());
        if (page.getId() != null) {
            sb.append("- 页面模板 ID: ").append(page.getId()).append('\n');
        }
        String text = sb.toString().trim();
        return StringUtils.isNotEmpty(text) ? text : "（无页面元数据）";
    }

    private static void appendIdentityLine(StringBuilder sb, String label, String value) {
        if (StringUtils.isNotEmpty(value)) {
            sb.append("- ").append(label).append(": ").append(value).append('\n');
        }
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

    /**
     * 从 Vue 源码提取左树/导航树点击联动上下文，供页面优化时约束 AI 保留 queryParams 传参。
     * 同时识别对象绑定（{@code lc_lclist_N.handleTreeNodeClick}）与历史扁平前缀。
     */
    public String buildTreeClickContext(String vueSource) {
        if (StringUtils.isEmpty(vueSource)) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        Set<String> seenInstances = new LinkedHashSet<>();
        Matcher unpackedMatcher = UNPACKED_TREE_CLICK.matcher(vueSource);
        while (unpackedMatcher.find()) {
            String instance = unpackedMatcher.group(1);
            boolean objectStyle = ".".equals(unpackedMatcher.group(2));
            if (!seenInstances.add(instance)) {
                continue;
            }
            String member = listMember(instance, objectStyle);
            String treeRelationField = extractTreeRelationField(vueSource, instance, objectStyle);
            sb.append("- **解包列表左树** 实例 `").append(instance).append("`（")
                    .append(objectStyle ? "对象绑定" : "历史扁平前缀").append("）\n");
            sb.append("  - 点击处理器：`").append(member).append("handleTreeNodeClick(nodeData)`\n");
            if (objectStyle) {
                sb.append("  - 关联查询字段：opts.`treeRelationField`（默认 `")
                        .append(treeRelationField).append("`）\n");
                sb.append("  - 必写传参：`").append(member).append("queryParams['")
                        .append(treeRelationField).append("'] = selectedVal`\n");
            } else {
                sb.append("  - 关联查询字段：`").append(member).append("prop_treeRelationField`（默认 `")
                        .append(treeRelationField).append("`）\n");
                sb.append("  - 必写传参：`").append(member).append("queryParams[")
                        .append(member).append("prop_treeRelationField.value] = selectedVal`\n");
            }
            sb.append("    （selectedVal 取 nodeData.id 或 treeProps 指定键，禁止传 label）\n");
            sb.append("  - 刷新列表：调用 `").append(member).append("handleQuery()`\n");
        }
        Set<String> seenHandlers = new LinkedHashSet<>();
        Matcher customMatcher = CUSTOM_NODE_CLICK.matcher(vueSource);
        while (customMatcher.find()) {
            String handler = customMatcher.group(1);
            if (handler.contains("handleTreeNodeClick") || !seenHandlers.add(handler)) {
                continue;
            }
            if (vueSource.contains("const " + handler)) {
                sb.append("- **自定义导航树** 点击处理器：`").append(handler).append("(nodeData)`\n");
                sb.append("  - 修改点击效果时须保留/补全：将节点 id 写入对应 queryParams/defaultQueryParams，并触发列表刷新\n");
                sb.append("  - 禁止用 nodeData.label 作为列表过滤参数\n");
            }
        }
        if (vueSource.contains("ref=\"lcListRef\"") && vueSource.contains("lc_lclist_")) {
            Matcher prefixMatcher = QUERY_PARAMS_BINDING.matcher(vueSource);
            if (prefixMatcher.find()) {
                String instance = prefixMatcher.group(1);
                boolean objectStyle = ".".equals(prefixMatcher.group(2));
                String member = listMember(instance, objectStyle);
                sb.append("- **解包列表 ref 说明（CRITICAL）**：`ref=\"lcListRef\"` 绑定 div 容器，**不是**组件实例\n");
                sb.append("  - ❌ 禁止：`lcListRef.value.").append(member).append("queryParams` / `listInstance.")
                        .append(member).append("handleQuery()`\n");
                sb.append("  - ✅ 正确：直接写 `").append(member).append("queryParams.xxx = val` 或 `defaultQueryParams.value = {...}`\n");
                sb.append("  - ✅ 刷新：直接调用 `").append(member).append("handleQuery()`"
                        + "（defaultQueryParams 变化时列表 watch 也会刷新；空串 queryParams 不覆盖 default）\n");
            }
        }
        if (sb.length() == 0) {
            return buildResetNavContext(vueSource);
        }
        return "### 2.6 左树点击联动说明（修改左树点击/样式时必保留）\n"
                + "以下是当前页面已识别的左树/导航树点击处理器，修改视觉或交互时**必须**保留 queryParams 传参与列表刷新：\n\n"
                + sb + "\n"
                + buildResetNavContext(vueSource);
    }

    private static String listMember(String instance, boolean objectStyle) {
        return objectStyle ? instance + "." : instance + "_";
    }

    private String extractTreeRelationField(String vueSource, String instance, boolean objectStyle) {
        if (objectStyle) {
            Matcher runtime = Pattern.compile(
                    "const\\s+" + Pattern.quote(instance)
                            + "\\s*=\\s*createLcListRuntime\\s*\\([\\s\\S]{0,1500}?")
                    .matcher(vueSource);
            if (runtime.find()) {
                int from = runtime.start();
                int to = Math.min(vueSource.length(), from + 1500);
                Matcher field = TREE_RELATION_IN_OPTS.matcher(vueSource.substring(from, to));
                if (field.find()) {
                    return field.group(1);
                }
            }
            return "categoryId";
        }
        return extractPropDefaultValue(vueSource, instance + "_prop_treeRelationField", "categoryId");
    }

    /**
     * 从 Vue 源码提取样式结构上下文，供页面优化时约束 AI 正确使用 :deep() 穿透。
     * 输出包含：是否 scoped、关键树 class、el-tree 自定义插槽、现有 :deep() 情况。
     */
    public String buildStyleContext(String vueSource) {
        if (StringUtils.isEmpty(vueSource)) {
            return "";
        }
        StringBuilder sb = new StringBuilder();

        // 1. 检测是否有 <style scoped>
        boolean hasScoped = STYLE_SCOPED.matcher(vueSource).find();
        if (!hasScoped) {
            return "";
        }
        sb.append("### 页面样式结构（修改 CSS 时的强制参考）\n");
        sb.append("- <style scoped>: **是**\n");
        sb.append("- **所有 Element Plus / 组件库内部类名（`.el-*`）必须用 :deep() 穿透，否则预览无效果**\n");
        sb.append("- ✅ `.zone-xxx :deep(.el-tree-node__content) { … }`\n");
        sb.append("- ❌ `.zone-xxx .el-tree-node__content { … }`（scoped 下不生效）\n");
        sb.append("- **样式类需求优先**：用一个 SEARCH/REPLACE **整段替换** `<style scoped>…</style>`"
                + "（或整段追加规则），避免碎补丁漏改 / 选择器写错\n");

        // 2. 检测 el-tree 使用情况
        Matcher treeMatcher = EL_TREE_IN_TEMPLATE.matcher(vueSource);
        boolean hasElTree = treeMatcher.find();
        if (hasElTree) {
            sb.append("- 页面使用了 **el-tree** 组件\n");
            // 检测是否有自定义模板插槽（有则说明节点内容非纯文本，需要 height: auto）
            // 用简单的启发式：在 el-tree 附近找 <template #default
            int treeStart = treeMatcher.start();
            String afterTree = vueSource.substring(treeStart, Math.min(treeStart + 2000, vueSource.length()));
            boolean hasCustomSlot = afterTree.contains("<template #default")
                    || afterTree.contains("<template #");
            if (hasCustomSlot) {
                sb.append("- el-tree 使用了**自定义节点模板**（非纯文本），必须设置 :deep(.el-tree-node__content) { height: auto }\n");
            }
        }

        // 3. 提取关键树相关 CSS class 定义
        Matcher cssMatcher = CSS_RULE_BLOCK.matcher(vueSource);
        Set<String> treeClasses = new LinkedHashSet<>();
        while (cssMatcher.find()) {
            treeClasses.add(cssMatcher.group(1));
        }
        if (!treeClasses.isEmpty()) {
            sb.append("- 已定义的树相关 CSS class：`");
            sb.append(String.join("`、`", treeClasses));
            sb.append("`\n");
        }

        // 4. 检查是否已有 :deep(.el-tree-node__content)，避免重复建议
        boolean hasDeepTreeContent = DEEP_EXISTS.matcher(vueSource).find();
        if (hasDeepTreeContent) {
            sb.append("- **注意**：源码中已存在 :deep(.el-tree-node__content) 样式\n");
        } else if (hasElTree) {
            sb.append("- **注意**：源码中**尚未**配置 :deep(.el-tree-node__content)，如用户要求调整树节点间距，须新增\n");
        }

        // 5. 高频组件内部类提示
        sb.append("- **高频内部类**：`.el-tree-node__content` / `__children`、`.el-table__cell`、"
                + "`.el-card__body`、`.el-tabs__item`、`.el-form-item__label` — 一律 :deep()\n");
        if (hasElTree) {
            sb.append("- **el-tree 默认值**：.el-tree-node__content height: 26px，子节点缩进 padding-left: 18px\n");
        }

        return sb.toString();
    }

    /**
     * 识别「外层导航树写 defaultQueryParams 但 reset 未清」的已知缺陷，注入修复提示。
     */
    public String buildResetNavContext(String vueSource) {
        if (!PageOptimizeResetCorrector.hasNavTreeDefaultQueryParamsPattern(vueSource)) {
            return "";
        }
        if (!PageOptimizeResetCorrector.hasResetWithoutDefaultClear(vueSource)) {
            return "";
        }
        return "### 2.6.1 重置缺陷（当前源码已识别 — CRITICAL）\n"
                + "外层导航树通过可变的 `defaultQueryParams`（`const defaultQueryParams = ref({})`）过滤列表，"
                + "但 `lc_lclist_N.resetQuery`（或历史扁平 `lc_lclist_N_resetQuery`）**未**清空 defaultQueryParams。\n"
                + "用户点「重置」后列表仍会带节点过滤。修复须：\n"
                + "1. 在 resetQuery 路径追加 `defaultQueryParams.value = {}`（对象绑定页可包一层页面级 reset，先清再调 `lc_lclist_N.resetQuery()`）\n"
                + "2. 外层 el-tree 加 `ref=\"navTreeRef\"`，重置时 `navTreeRef.value?.setCurrentKey(null)`\n"
                + "禁止改动或清空关联列表过滤条件（历史 `lc_lclist_N_prop_defaultQueryParams` / opts.defaultQueryParams；关闭弹窗后 getList 依赖它）。\n\n";
    }

    private String extractPropDefaultValue(String vueSource, String propName, String fallback) {
        Matcher matcher = PROP_DEFAULT.matcher(vueSource);
        while (matcher.find()) {
            if (propName.equals(matcher.group(1))) {
                return matcher.group(2);
            }
        }
        return fallback;
    }
}
