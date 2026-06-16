package com.huidiandian.ai.service.lowcode.helper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.huidiandian.common.utils.StringUtils;

@Component
public class LowcodeTabContextHelper {

    private static final Logger log = LoggerFactory.getLogger(LowcodeTabContextHelper.class);

    private static final Pattern TAB_PANE_PATTERN = Pattern.compile(
            "<el-tab-pane\\b([^>]*)>([\\s\\S]*?)</el-tab-pane>", Pattern.CASE_INSENSITIVE);

    private static final Pattern TAB_ATTR_NAME = Pattern.compile("\\bname=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern TAB_ATTR_LABEL = Pattern.compile("\\blabel=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);

    private static final Pattern LC_DYNAMIC_BLOCK = Pattern.compile(
            "<!--\\s*LC_DYNAMIC_START:\\s*([^\\s>]+)", Pattern.CASE_INSENSITIVE);

    private static final Pattern ACTIVE_CLASS_PATTERN = Pattern.compile(
            ":class=\"\\s*\\{\\s*[^}]*active\\s*:\\s*([^}]+)\\s*\\}\\s*\"", Pattern.CASE_INSENSITIVE);

    private static final Pattern CLICK_HANDLER_PATTERN = Pattern.compile(
            "@click=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);

    private static final Pattern DIV_CLASS_PATTERN = Pattern.compile(
            "<div\\s+class=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);

    @Autowired
    private LowcodeFieldMappingHelper fieldMappingHelper;

    public static int countTabPanes(String originalSource) {
        if (StringUtils.isEmpty(originalSource)) {
            return 0;
        }
        String template = extractTemplateContent(originalSource);
        int elTabCount = extractTabPanes(template).size();
        int customTabCount = extractCustomTabCountStatic(template);
        return Math.max(elTabCount, customTabCount);
    }

    private static int extractCustomTabCountStatic(String template) {
        if (StringUtils.isEmpty(template)) {
            return 0;
        }
        List<CustomTabLayout> layouts = detectCustomTabLayouts(template);
        if (layouts.isEmpty()) {
            return 0;
        }
        int maxCount = 0;
        for (CustomTabLayout layout : layouts) {
            maxCount = Math.max(maxCount, layout.tabCount);
        }
        return maxCount;
    }

    public static boolean hasCustomTabLayout(String template) {
        if (StringUtils.isEmpty(template)) {
            return false;
        }
        return !detectCustomTabLayouts(template).isEmpty();
    }

    public static String getCustomTabLayoutClass(String template) {
        if (StringUtils.isEmpty(template)) {
            return null;
        }
        List<CustomTabLayout> layouts = detectCustomTabLayouts(template);
        if (layouts.isEmpty()) {
            return null;
        }
        return layouts.get(0).containerClass;
    }

    private static List<CustomTabLayout> detectCustomTabLayouts(String template) {
        List<CustomTabLayout> result = new ArrayList<>();
        
        if (template.toLowerCase().contains("<el-tabs")) {
            return result;
        }
        
        String lowerTemplate = template.toLowerCase();
        
        if (!lowerTemplate.contains(":class=") || !lowerTemplate.contains("@click=")) {
            return result;
        }
        
        Matcher activeClassMatcher = ACTIVE_CLASS_PATTERN.matcher(template);
        Map<String, Integer> activeVarCount = new LinkedHashMap<>();
        
        while (activeClassMatcher.find()) {
            String condition = activeClassMatcher.group(1).trim();
            String varName = extractVarNameFromCondition(condition);
            if (StringUtils.isNotEmpty(varName)) {
                activeVarCount.put(varName, activeVarCount.getOrDefault(varName, 0) + 1);
            }
        }
        
        for (Map.Entry<String, Integer> entry : activeVarCount.entrySet()) {
            if (entry.getValue() >= 2) {
                CustomTabLayout layout = findCustomTabContainer(template, entry.getKey());
                if (layout != null && layout.tabCount >= 2) {
                    result.add(layout);
                }
            }
        }
        
        return result;
    }

    private static String extractVarNameFromCondition(String condition) {
        Pattern varPattern = Pattern.compile("^([a-zA-Z_][a-zA-Z0-9_]*)\\s*===");
        Matcher matcher = varPattern.matcher(condition);
        if (matcher.find()) {
            return matcher.group(1);
        }
        
        Pattern bracketPattern = Pattern.compile("^\\(\\s*([a-zA-Z_][a-zA-Z0-9_]*)\\s*===");
        matcher = bracketPattern.matcher(condition);
        if (matcher.find()) {
            return matcher.group(1);
        }
        
        return null;
    }

    private static CustomTabLayout findCustomTabContainer(String template, String activeVarName) {
        String patternStr = ":class=\"\\s*\\{\\s*[^}]*active\\s*:\\s*\\(?\\s*" + 
                Pattern.quote(activeVarName) + "\\s*===";
        Pattern pattern = Pattern.compile(patternStr, Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(template);
        
        List<int[]> matchPositions = new ArrayList<>();
        while (matcher.find()) {
            matchPositions.add(new int[]{matcher.start(), matcher.end()});
        }
        
        if (matchPositions.size() < 2) {
            return null;
        }
        
        int firstMatchStart = matchPositions.get(0)[0];
        int lastMatchEnd = matchPositions.get(matchPositions.size() - 1)[1];
        
        String contextBefore = template.substring(Math.max(0, firstMatchStart - 200), firstMatchStart);
        String containerClass = extractContainerClass(contextBefore);
        
        if (StringUtils.isEmpty(containerClass)) {
            return null;
        }
        
        String defaultValue = extractFirstTabValue(template, activeVarName, firstMatchStart);
        
        return new CustomTabLayout(containerClass, matchPositions.size(), activeVarName, defaultValue);
    }
    
    private static String extractFirstTabValue(String template, String activeVarName, int firstMatchStart) {
        String patternStr = Pattern.quote(activeVarName) + "\\s*===[^'\"\\s]+['\"]([^'\"]+)['\"]";
        Pattern pattern = Pattern.compile(patternStr, Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(template);
        if (matcher.find(firstMatchStart)) {
            return matcher.group(1);
        }
        return "";
    }

    private static String extractContainerClass(String context) {
        String reversed = new StringBuilder(context).reverse().toString();
        Pattern reversedPattern = Pattern.compile("\"([^\"]+)\"\\s+ssalc\\s+\\:vid\\s+vid<");
        Matcher matcher = reversedPattern.matcher(reversed);
        
        if (matcher.find()) {
            String classStr = new StringBuilder(matcher.group(1)).reverse().toString();
            String[] classes = classStr.split("\\s+");
            for (String cls : classes) {
                if (cls.toLowerCase().contains("tab") || cls.toLowerCase().contains("nav") || 
                    cls.toLowerCase().contains("stage") || cls.toLowerCase().contains("menu")) {
                    return cls;
                }
            }
            if (classes.length > 0) {
                return classes[0];
            }
        }
        
        return null;
    }

    public String buildTabConversionHint(String originalSource) {
        String template = extractTemplateContent(originalSource);
        List<TabPaneInfo> panes = extractTabPanes(template);
        List<CustomTabLayout> customLayouts = detectCustomTabLayouts(template);
        
        if (panes.size() <= 1 && customLayouts.isEmpty()) {
            return "";
        }
        
        StringBuilder sb = new StringBuilder();
        
        if (!customLayouts.isEmpty()) {
            CustomTabLayout layout = customLayouts.get(0);
            sb.append("\n\n## 【平台注入：自定义标签切换布局转换清单 - CRITICAL】\n");
            sb.append("静态页面包含 ").append(layout.tabCount)
                    .append(" 个使用自定义标签切换项（外层容器 class=\"").append(layout.containerClass).append("\"），")
                    .append("**必须原样保留原始标签切换结构**（包括 ").append(layout.containerClass).append(" 及其内部子项），")
                    .append("仅将内部内容替换为低代码组件：\n");
            
            List<CustomTabItemInfo> items = extractCustomTabItems(template, customLayouts);
            for (int i = 0; i < items.size(); i++) {
                CustomTabItemInfo tab = items.get(i);
                sb.append(i + 1).append(". 标签「").append(tab.label).append("」(value=\"")
                        .append(tab.value).append("\")：").append(tab.contentDesc).append("\n");
            }
            
            sb.append("\n**强制要求**：\n");
            sb.append("- 步骤 3：原样保留原始标签切换结构（包括 ").append(layout.containerClass).append(" 及其内部子项），禁止替换为 el-tabs；\n");
            sb.append("- 在每个标签对应的内容区域插入低代码组件（lc-list、lc-form、lc-stats 等）；\n");
            sb.append("- 步骤 2.2（Script）：必须声明切换变量并提供默认值：`const ").append(layout.activeVarName)
                    .append(" = ref('").append(layout.defaultValue).append("');`，");
            sb.append("并提供切换方法：`const switchStage = (stage) => { ").append(layout.activeVarName)
                    .append(".value = stage; };`（方法名可根据模板中的 @click 绑定调整）；\n");
            
            // 提取并追加原始自定义标签切换 HTML 片段作为附录
            String rawTabHtml = extractRawCustomTabHtml(template, layout.containerClass);
            if (StringUtils.isNotEmpty(rawTabHtml)) {
                sb.append("\n--- 附录 E：原始自定义标签切换 HTML（必须原样复制）---\n```html\n");
                sb.append(rawTabHtml);
                sb.append("\n```\n");
                sb.append("**注意**：上述 HTML 代码必须原样保留到输出中，禁止修改 class 名称或添加额外嵌套层！\n");
            }
        }
        
        if (panes.size() > 1) {
            sb.append("\n\n## 【平台注入：多标签页转换清单 - CRITICAL】\n");
            sb.append("静态页面包含 ").append(panes.size())
                    .append(" 个 el-tab-pane，**每一个标签页都必须完整转换**，禁止只转换第一个标签页或保留 Mock 硬编码数据：\n");
            for (int i = 0; i < panes.size(); i++) {
                TabPaneInfo pane = panes.get(i);
                sb.append(i + 1).append(". 标签「").append(pane.label).append("」(name=\"")
                        .append(pane.name).append("\")：").append(describeTabContent(pane)).append("\n");
            }
            sb.append("\n**强制要求**：\n");
            sb.append("- 步骤 1.1：在「页面数据区块与 Mock 扫描」「接口方案规划清单」中为**每个标签页**单独列出数据区块；\n");
            sb.append("- 步骤 2.1/2.2：为每个标签页编写独立数据加载方法（如子表 getItemList、审批记录 loadAuditLogs、图表 initXxxChart），"
                    + "禁止 `const xxx = ref([{...}])` 硬编码 Mock；\n");
            sb.append("- 步骤 3：输出**全部** el-tab-pane，结构与附录 C 一致，绑定 Script 中对应 ref/方法；\n");
            sb.append("- Tab 内 ECharts 须在 `watch(activeTab)` 切换到对应 name 且 `nextTick` 后再初始化。\n");
        }
        
        return sb.toString();
    }

    private List<CustomTabItemInfo> extractCustomTabItems(String template, List<CustomTabLayout> layouts) {
        List<CustomTabItemInfo> items = new ArrayList<>();
        if (layouts.isEmpty()) {
            return items;
        }
        
        String containerClass = layouts.get(0).containerClass;
        Pattern containerPattern = Pattern.compile(
                "<div\\s+class=\"[^\"]*" + Pattern.quote(containerClass) + "[^\"]*\"([^>]*)>([\\s\\S]*?)</div>", 
                Pattern.CASE_INSENSITIVE);
        
        Matcher containerMatcher = containerPattern.matcher(template);
        if (containerMatcher.find()) {
            String innerContent = containerMatcher.group(2);
            Pattern itemPattern = Pattern.compile(
                    "<div\\s+([^>]*)>([\\s\\S]*?)</div>", Pattern.CASE_INSENSITIVE);
            
            Matcher itemMatcher = itemPattern.matcher(innerContent);
            while (itemMatcher.find()) {
                String attrs = itemMatcher.group(1);
                String inner = itemMatcher.group(2);
                
                if (!attrs.contains(":class=") || !attrs.contains("active")) {
                    continue;
                }
                
                String value = extractTabValueFromAttrs(attrs);
                String label = extractLabelFromInner(inner);
                
                if (StringUtils.isEmpty(label) && StringUtils.isEmpty(value)) {
                    continue;
                }
                
                CustomTabItemInfo info = new CustomTabItemInfo();
                info.value = value;
                info.label = label;
                info.contentDesc = describeCustomTabContent(inner);
                items.add(info);
            }
        }
        
        return items;
    }

    /**
     * 提取原始自定义标签切换容器的完整 HTML 代码
     * 包括外层容器 div 及其内部所有 tab-item
     */
    private String extractRawCustomTabHtml(String template, String containerClass) {
        if (StringUtils.isEmpty(template) || StringUtils.isEmpty(containerClass)) {
            return "";
        }
        
        // 找到容器 div 的开始位置
        String openPattern = "<div\\s+class=\"[^\"]*" + Pattern.quote(containerClass) + "[^\"]*\"";
        Pattern openRegex = Pattern.compile(openPattern, Pattern.CASE_INSENSITIVE);
        Matcher openMatcher = openRegex.matcher(template);
        
        if (!openMatcher.find()) {
            return "";
        }
        
        int startPos = openMatcher.start();
        int openTagEnd = openMatcher.end();
        
        // 找开始标签的闭合 >
        int contentStart = template.indexOf('>', openTagEnd - 1) + 1;
        if (contentStart <= openTagEnd) {
            return "";
        }
        
        // 使用栈来匹配 div 的闭合标签
        int depth = 1;
        int pos = contentStart;
        
        while (depth > 0 && pos < template.length()) {
            // 检查是否是闭合标签
            if (template.regionMatches(true, pos, "</div>", 0, 6)) {
                depth--;
                if (depth == 0) {
                    return template.substring(startPos, pos);
                }
                pos += 6;
            }
            // 检查是否是开始标签（跳过自闭合的情况）
            else if (template.regionMatches(true, pos, "<div", 0, 4)) {
                int nextChar = pos + 4;
                while (nextChar < template.length() && Character.isWhitespace(template.charAt(nextChar))) {
                    nextChar++;
                }
                if (nextChar < template.length() && template.charAt(nextChar) != '/') {
                    depth++;
                }
                pos++;
            }
            else {
                pos++;
            }
        }
        
        return template.substring(startPos, pos);
    }

    private String extractTabValueFromAttrs(String attrs) {
        Matcher valueMatcher = TAB_VALUE_PATTERN.matcher(attrs);
        if (valueMatcher.find()) {
            return valueMatcher.group(1);
        }
        
        Pattern generalValuePattern = Pattern.compile("active\\s*:\\s*[^=]+===[^'\"\\s]+['\"]([^'\"]+)['\"]");
        Matcher matcher = generalValuePattern.matcher(attrs);
        if (matcher.find()) {
            return matcher.group(1);
        }
        
        return "";
    }

    private String extractLabelFromInner(String inner) {
        Matcher spanMatcher = Pattern.compile("<span>([^<]*)</span>", Pattern.CASE_INSENSITIVE).matcher(inner);
        if (spanMatcher.find()) {
            return spanMatcher.group(1).trim();
        }
        
        Pattern textPattern = Pattern.compile(">(\\s*[^\s<>]+\\s*)</", Pattern.CASE_INSENSITIVE);
        Matcher matcher = textPattern.matcher(inner);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        
        return "";
    }

    private static final Pattern TAB_VALUE_PATTERN = Pattern.compile(
            "[a-zA-Z_][a-zA-Z0-9_]*\\s*===\\s*['\"]([^'\"]+)['\"]", Pattern.CASE_INSENSITIVE);
    
    private String describeCustomTabContent(String content) {
        if (StringUtils.isEmpty(content)) {
            return "自定义内容区";
        }
        List<String> parts = new ArrayList<>();
        String lower = content.toLowerCase();
        if (lower.contains("<el-form")) {
            parts.add("表单");
        }
        if (lower.contains("<el-table")) {
            parts.add("表格");
        }
        if (lower.contains("echarts") || lower.contains("chart")) {
            parts.add("图表");
        }
        if (lower.contains("el-icon-data-analysis")) {
            parts.add("统计分析");
        }
        if (parts.isEmpty()) {
            parts.add("自定义内容区");
        }
        return String.join(" + ", parts);
    }

    public String buildChartTabHint(String originalSource) {
        String template = extractTemplateContent(originalSource);
        List<TabPaneInfo> panes = extractTabPanes(template);
        if (panes.isEmpty()) {
            return "";
        }
        List<TabPaneInfo> chartPanes = new ArrayList<>();
        for (TabPaneInfo pane : panes) {
            String desc = describeTabContent(pane).toLowerCase();
            String contentLower = pane.content != null ? pane.content.toLowerCase() : "";
            if (desc.contains("图表") || desc.contains("echarts") || contentLower.contains("echarts")
                    || contentLower.contains("chart") || contentLower.contains("指标")) {
                chartPanes.add(pane);
            }
        }
        if (chartPanes.isEmpty() && !template.toLowerCase().contains("echarts")
                && !template.toLowerCase().contains("chart")) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("\n\n## 【步骤 2.2 · 图表 Tab 提示】\n");
        if (!chartPanes.isEmpty()) {
            for (TabPaneInfo pane : chartPanes) {
                sb.append("- Tab「").append(pane.label).append("」(name=\"").append(pane.name)
                        .append("\")：编写 init 方法，在 activeTab 切换到该 name 且 nextTick 后初始化 ECharts。\n");
            }
        } else {
            sb.append("- 附录 C 含图表容器，请编写 initXxxChart + resize/dispose，禁止新建 getList/Options 加载。\n");
        }
        return sb.toString();
    }

    public String mergeMissingTabPanes(String aiTemplate, String originalSource, Map<String, String> fieldMapping) {
        if (StringUtils.isEmpty(aiTemplate) || StringUtils.isEmpty(originalSource)) {
            return aiTemplate;
        }
        String origTemplate = extractTemplateContent(originalSource);
        List<TabPaneInfo> origPanes = extractTabPanes(origTemplate);
        if (origPanes.size() <= 1) {
            return aiTemplate;
        }
        Map<String, TabPaneInfo> aiPaneMap = toPaneMap(extractTabPanes(extractTemplateContent(aiTemplate)));
        List<TabPaneInfo> missingPanes = new ArrayList<>();
        for (TabPaneInfo orig : origPanes) {
            boolean found = aiPaneMap.containsKey(orig.key)
                    || (StringUtils.isNotEmpty(orig.name) && aiPaneMap.containsKey("name:" + orig.name))
                    || (StringUtils.isNotEmpty(orig.label) && aiPaneMap.containsKey("label:" + orig.label));
            if (!found) {
                missingPanes.add(orig);
            }
        }
        if (missingPanes.isEmpty()) {
            return aiTemplate;
        }
        String result = aiTemplate;
        if (!result.toLowerCase().contains("<el-tabs")) {
            log.warn("AI 模板缺少 el-tabs，无法合并 {} 个遗漏标签页", missingPanes.size());
            return aiTemplate;
        }
        for (TabPaneInfo missing : missingPanes) {
            java.util.Set<String> missingVmodels = extractVmodels(missing.content);
            if (!missingVmodels.isEmpty()) {
                boolean alreadyBound = false;
                for (String vmodel : missingVmodels) {
                    if (aiTemplate.contains(vmodel)) {
                        alreadyBound = true;
                        break;
                    }
                }
                if (alreadyBound) {
                    log.info("跳过标签页合回: {} (name={})，因为其中的表单绑定已在 AI 生成的模板中存在，避免重复绑定", missing.label, missing.name);
                    continue;
                }
            }
            String restored = fieldMappingHelper.applyFieldMapping(missing.fullMarkup, fieldMapping);
            result = result.replaceFirst("(?is)(</el-tabs>)", Matcher.quoteReplacement(restored + "\n$1"));
            log.info("已从原始模板补回遗漏标签页: {} (name={})", missing.label, missing.name);
        }
        return result;
    }

    private static String extractTemplateContent(String source) {
        if (StringUtils.isEmpty(source)) {
            return "";
        }
        String template = LowcodeVueTextUtil.extractVueBlock(source, "template");
        return StringUtils.isNotEmpty(template) ? template : source;
    }

    private static List<TabPaneInfo> extractTabPanes(String template) {
        List<TabPaneInfo> panes = new ArrayList<>();
        if (StringUtils.isEmpty(template) || !template.toLowerCase().contains("<el-tab-pane")) {
            return panes;
        }
        Matcher matcher = TAB_PANE_PATTERN.matcher(template);
        while (matcher.find()) {
            String attrs = matcher.group(1);
            String inner = matcher.group(2);
            String name = extractAttr(TAB_ATTR_NAME, attrs);
            String label = extractAttr(TAB_ATTR_LABEL, attrs);
            if (StringUtils.isEmpty(name) && StringUtils.isEmpty(label)) {
                name = "tab_" + panes.size();
                label = name;
            }
            TabPaneInfo info = new TabPaneInfo();
            info.name = StringUtils.isNotEmpty(name) ? name : label;
            info.label = StringUtils.isNotEmpty(label) ? label : name;
            info.key = normalizeTabKey(info.name, info.label);
            info.content = inner;
            info.fullMarkup = matcher.group(0);
            info.dynamicBlocks = extractDynamicBlocks(inner);
            panes.add(info);
        }
        return panes;
    }

    private Map<String, TabPaneInfo> toPaneMap(List<TabPaneInfo> panes) {
        Map<String, TabPaneInfo> map = new LinkedHashMap<>();
        for (TabPaneInfo pane : panes) {
            map.put(pane.key, pane);
            if (StringUtils.isNotEmpty(pane.name)) {
                map.put("name:" + pane.name, map.get("name:" + pane.name) != null ? map.get("name:" + pane.name) : pane);
            }
            if (StringUtils.isNotEmpty(pane.label)) {
                map.put("label:" + pane.label, map.get("label:" + pane.label) != null ? map.get("label:" + pane.label) : pane);
            }
        }
        return map;
    }

    private static String extractAttr(Pattern pattern, String attrs) {
        Matcher m = pattern.matcher(attrs);
        return m.find() ? m.group(1) : "";
    }

    private static String normalizeTabKey(String name, String label) {
        if (StringUtils.isNotEmpty(name)) {
            return "name:" + name;
        }
        return "label:" + label;
    }

    private static Set<String> extractDynamicBlocks(String content) {
        Set<String> blocks = new LinkedHashSet<>();
        Matcher m = LC_DYNAMIC_BLOCK.matcher(content);
        while (m.find()) {
            blocks.add(m.group(1));
        }
        return blocks;
    }

    private String describeTabContent(TabPaneInfo pane) {
        if (!pane.dynamicBlocks.isEmpty()) {
            return "数据区块 " + String.join(", ", pane.dynamicBlocks);
        }
        List<String> parts = new ArrayList<>();
        String lower = pane.content.toLowerCase();
        if (lower.contains("<el-form")) {
            parts.add("表单");
        }
        if (lower.contains("<el-table")) {
            parts.add("表格");
        }
        if (lower.contains("<el-timeline")) {
            parts.add("时间线/审批记录");
        }
        if (lower.contains("echarts") || lower.contains("chart")) {
            parts.add("图表");
        }
        if (parts.isEmpty()) {
            parts.add("自定义内容区");
        }
        return String.join(" + ", parts);
    }

    private static java.util.Set<String> extractVmodels(String content) {
        java.util.Set<String> vmodels = new java.util.HashSet<>();
        if (StringUtils.isEmpty(content)) {
            return vmodels;
        }
        Matcher matcher = Pattern.compile("v-model=\"([^\"]+)\"").matcher(content);
        while (matcher.find()) {
            vmodels.add(matcher.group(0));
        }
        return vmodels;
    }

    private static final class CustomTabLayout {
        String containerClass;
        int tabCount;
        String activeVarName;
        String defaultValue;
        
        CustomTabLayout(String containerClass, int tabCount, String activeVarName, String defaultValue) {
            this.containerClass = containerClass;
            this.tabCount = tabCount;
            this.activeVarName = activeVarName;
            this.defaultValue = defaultValue;
        }
    }

    private static final class CustomTabItemInfo {
        private String value;
        private String label;
        private String contentDesc;
    }

    private static final class TabPaneInfo {
        private String key;
        private String name;
        private String label;
        private String content;
        private String fullMarkup;
        private Set<String> dynamicBlocks = new LinkedHashSet<>();
    }
}
