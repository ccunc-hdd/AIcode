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

/**
 * 多标签页（el-tabs）上下文解析与模板合并辅助类
 *
 * @author huidiandian
 */
@Component
public class LowcodeTabContextHelper {

    private static final Logger log = LoggerFactory.getLogger(LowcodeTabContextHelper.class);

    private static final Pattern TAB_PANE_PATTERN = Pattern.compile(
            "<el-tab-pane\\b([^>]*)>([\\s\\S]*?)</el-tab-pane>", Pattern.CASE_INSENSITIVE);

    private static final Pattern TAB_ATTR_NAME = Pattern.compile("\\bname=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern TAB_ATTR_LABEL = Pattern.compile("\\blabel=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);

    private static final Pattern LC_DYNAMIC_BLOCK = Pattern.compile(
            "<!--\\s*LC_DYNAMIC_START:\\s*([^\\s>]+)", Pattern.CASE_INSENSITIVE);

    @Autowired
    private LowcodeFieldMappingHelper fieldMappingHelper;

    /**
     * 返回原始 Vue 源码中 el-tab-pane 的实际数量（供 LowcodeAnalysisValidator 校验 tabCount 使用）。
     * 静态方法，避免与 FieldMappingHelper 形成 Spring 循环依赖。
     */
    public static int countTabPanes(String originalSource) {
        if (StringUtils.isEmpty(originalSource)) {
            return 0;
        }
        return extractTabPanes(extractTemplateContent(originalSource)).size();
    }

    /**
     * 从原始 Vue 源码提取多标签页转换提示，注入各步骤 Prompt
     */
    public String buildTabConversionHint(String originalSource) {
        String template = extractTemplateContent(originalSource);
        List<TabPaneInfo> panes = extractTabPanes(template);
        if (panes.size() <= 1) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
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
        return sb.toString();
    }

    /**
     * 步骤 2.2 专用：仅提示含图表/指标卡的 Tab 的 ECharts 初始化要求。
     */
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

    /**
     * 将 AI 遗漏的 el-tab-pane 从原始模板补回（应用字段映射）
     */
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

    private static final class TabPaneInfo {
        private String key;
        private String name;
        private String label;
        private String content;
        private String fullMarkup;
        private Set<String> dynamicBlocks = new LinkedHashSet<>();
    }
}
