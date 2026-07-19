package com.huidiandian.ai.service.lowcode.poc.templatecodegen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.huidiandian.ai.service.lowcode.helper.LowcodeSfcScriptContract;
import com.huidiandian.ai.service.lowcode.pipeline.VueArtifact;
import com.huidiandian.common.utils.StringUtils;

/**
 * 确定性 Vue SFC 骨架生成器（PoC，不接生产 W3）。同一输入字节级确定。
 */
public class DeterministicVueTemplateGenerator {

    public static final String MODEL_FILL = "__LC_MODEL_FILL:";
    private static final String ID_PAGE_HOOKS = "page_hooks";
    private static final String ID_ROW_ACTIONS = "row_actions";
    private static final String ID_QUERY_COLUMNS = "query_columns";
    private static final String ID_QUERY_EXTRA = "query_extra";
    private static final String ID_STATS_INTERACTION_TEMPLATE = "stats_interaction_template";
    private static final String ID_STATS_INTERACTION_SCRIPT = "stats_interaction_script";
    private static final String ID_STYLE_TUNING = "style_tuning";

    public TemplateCodegenResult generate(TemplateCodegenSpec spec) {
        long startNs = System.nanoTime();
        if (spec == null || spec.getPageKind() == null) {
            throw new IllegalArgumentException("TemplateCodegenSpec 不能为空");
        }
        String vueSource = switch (spec.getPageKind()) {
            case STANDARD_LIST, QUERY_LIST -> renderListPage(spec);
            case STATS_CARD -> renderStatsPage(spec);
        };
        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
        return TemplateCodegenResult.of(spec.getPageKind(), vueSource, elapsedMs);
    }

    private String renderListPage(TemplateCodegenSpec spec) {
        boolean withQuery = spec.getPageKind() == TemplatePageKind.QUERY_LIST;
        StringBuilder sb = new StringBuilder(1536);
        sb.append("<template>\n");
        sb.append("  <div class=\"").append(escapeHtmlAttr(spec.getPageRootClass())).append("\">\n");
        for (TemplateCodegenSpec.ListBlock block : spec.getListBlocks()) {
            appendListBlock(sb, block, withQuery);
        }
        if (spec.isQuerySemanticsMissing()) {
            sb.append("    ").append(htmlAnchor(ID_QUERY_COLUMNS,
                    "W1 无查询列语义；请用 PoC overlay.queryFields 提供 columnName/columnComment/componentType"))
                    .append('\n');
        }
        if (withQuery) {
            sb.append("    ").append(htmlAnchor(ID_QUERY_EXTRA, "非常规查询联动（禁止外挂查询栏）")).append('\n');
        }
        sb.append("    ").append(htmlAnchor(ID_ROW_ACTIONS, "非标准行级业务动作")).append('\n');
        sb.append("  </div>\n");
        sb.append("</template>\n");
        appendScript(sb, ID_PAGE_HOOKS, "页面级刷新/联动钩子");
        appendStyle(sb, spec.getPageRootClass());
        return sb.toString();
    }

    private String renderStatsPage(TemplateCodegenSpec spec) {
        StringBuilder sb = new StringBuilder(1536);
        sb.append("<template>\n");
        sb.append("  <div class=\"").append(escapeHtmlAttr(spec.getPageRootClass())).append("\">\n");
        for (TemplateCodegenSpec.StatsBlock block : spec.getStatsBlocks()) {
            appendStatsBlock(sb, block);
        }
        sb.append("    ").append(htmlAnchor(ID_STATS_INTERACTION_TEMPLATE, "指标卡点击下钻等交互")).append('\n');
        sb.append("  </div>\n");
        sb.append("</template>\n");
        appendScript(sb, ID_STATS_INTERACTION_SCRIPT, "统计页额外脚本（lc-stats 已内置拉数）");
        appendStyle(sb, spec.getPageRootClass());
        return sb.toString();
    }

    private void appendListBlock(StringBuilder sb, TemplateCodegenSpec.ListBlock block, boolean withQuery) {
        sb.append("    <!-- 业务区域：").append(escapeHtmlComment(block.getLabel())).append(" -->\n");
        sb.append("    <!-- LC_BLOCK: ").append(block.getSlot()).append(" -->\n");
        sb.append("    <lc-list\n");
        sb.append("      ref=\"lcListRef_").append(block.getSlot()).append("\"\n");
        sb.append("      table-name=\"").append(escapeHtmlAttr(block.getTableName())).append("\"\n");
        sb.append("      form-open-type=\"").append(escapeHtmlAttr(block.getFormOpenType())).append("\"\n");
        if (block.isShowTree()) {
            sb.append("      :show-tree=\"true\"\n");
            if (StringUtils.isNotEmpty(block.getTreeTableName())) {
                sb.append("      tree-table-name=\"").append(escapeHtmlAttr(block.getTreeTableName())).append("\"\n");
            }
            if (StringUtils.isNotEmpty(block.getTreeRelationField())) {
                sb.append("      tree-relation-field=\"")
                        .append(escapeHtmlAttr(block.getTreeRelationField())).append("\"\n");
            }
            if (StringUtils.isNotEmpty(block.getTreeTitle())) {
                sb.append("      tree-title=\"").append(escapeHtmlAttr(block.getTreeTitle())).append("\"\n");
            }
            sb.append("      :tree-props=\"{ 'label': 'label', 'children': 'children', 'value': 'id' }\"\n");
        }
        if (!block.getDefaultQueryParams().isEmpty()) {
            sb.append("      :default-query-params=\"")
                    .append(toJsObjectLiteral(block.getDefaultQueryParams())).append("\"\n");
        }
        if (withQuery && !block.getQueryColumns().isEmpty()) {
            sb.append("      :show-search=\"true\"\n");
            sb.append("      :custom-query-columns=\"")
                    .append(toQueryColumnsLiteral(block.getQueryColumns())).append("\"\n");
        }
        sb.append("    />\n");
        sb.append("    <!-- /LC_BLOCK -->\n");
    }

    private void appendStatsBlock(StringBuilder sb, TemplateCodegenSpec.StatsBlock block) {
        sb.append("    <!-- 业务区域：").append(escapeHtmlComment(block.getLabel())).append(" -->\n");
        sb.append("    <!-- LC_BLOCK: ").append(block.getSlot()).append(" -->\n");
        sb.append("    <lc-stats\n");
        sb.append("      service-code=\"").append(escapeHtmlAttr(block.getServiceCode())).append("\"\n");
        sb.append("      layout=\"grid\"\n");
        sb.append("      :cols=\"").append(block.getCols()).append("\"\n");
        sb.append("      :labels-map=\"").append(toJsObjectLiteral(block.getLabelsMap())).append("\"\n");
        sb.append("    />\n");
        sb.append("    <!-- /LC_BLOCK -->\n");
    }

    private void appendScript(StringBuilder sb, String anchorId, String reason) {
        sb.append("\n<script setup>\n");
        sb.append(LowcodeSfcScriptContract.CUSTOM_SCRIPT_START).append('\n');
        sb.append(scriptAnchor(anchorId, reason)).append('\n');
        sb.append(LowcodeSfcScriptContract.CUSTOM_SCRIPT_END).append('\n');
        sb.append("</script>\n");
    }

    private void appendStyle(StringBuilder sb, String pageRootClass) {
        sb.append("\n<style scoped>\n");
        sb.append('.').append(pageRootClass).append(" {\n");
        sb.append("  padding: 16px;\n");
        sb.append("  height: calc(100vh - 84px);\n");
        sb.append("}\n");
        sb.append(scriptAnchor(ID_STYLE_TUNING, "按 visualStyle 微调密度/间距")).append('\n');
        sb.append("</style>\n");
    }

    /**
     * 供双引号 HTML 属性内的 JS 对象字面量：key 一律单引号包裹并转义。
     */
    static String toJsObjectLiteral(Map<String, String> map) {
        StringBuilder sb = new StringBuilder();
        sb.append('{');
        boolean first = true;
        for (Map.Entry<String, String> entry : map.entrySet()) {
            if (!first) {
                sb.append(", ");
            }
            first = false;
            sb.append('\'').append(escapeJsSingleQuoted(entry.getKey())).append("': '")
                    .append(escapeJsSingleQuoted(entry.getValue())).append('\'');
        }
        sb.append('}');
        return sb.toString();
    }

    static String toQueryColumnsLiteral(List<TemplateCodegenSpec.QueryCol> fields) {
        StringBuilder sb = new StringBuilder();
        sb.append('[');
        for (int i = 0; i < fields.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            TemplateCodegenSpec.QueryCol f = fields.get(i);
            sb.append("{ 'columnName': '").append(escapeJsSingleQuoted(f.getColumnName()))
                    .append("', 'columnComment': '").append(escapeJsSingleQuoted(f.getColumnComment()))
                    .append("', 'componentType': '").append(escapeJsSingleQuoted(f.getComponentType()))
                    .append("' }");
        }
        sb.append(']');
        return sb.toString();
    }

    static String escapeJsSingleQuoted(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '\\' -> sb.append("\\\\");
                case '\'' -> sb.append("\\'");
                // 双引号 HTML 属性内：\" 仍会被 HTML 解析截断，须编为 \\u0022
                case '"' -> sb.append("\\u0022");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\u2028' -> sb.append("\\u2028");
                case '\u2029' -> sb.append("\\u2029");
                case '<' -> {
                    // 打断 </script> 与属性边界注入
                    sb.append("\\u003c");
                }
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    static String escapeHtmlAttr(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;")
                .replace("<", "&lt;");
    }

    /** HTML 注释不得含连续 {@code --}，否则提前闭合。 */
    static String escapeHtmlComment(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("--", " - ").replace('>', '\uFF1E').replace('<', '\uFF1C');
    }

    static String htmlAnchor(String id, String reason) {
        return "<!-- " + MODEL_FILL + " " + id + " - " + escapeHtmlComment(reason) + " -->";
    }

    static String scriptAnchor(String id, String reason) {
        return "/* " + MODEL_FILL + " " + id + " - " + reason.replace("*/", "* /") + " */";
    }

    static int countModelFill(String source) {
        if (source == null || source.isEmpty()) {
            return 0;
        }
        int count = 0;
        int from = 0;
        while (true) {
            int idx = source.indexOf(MODEL_FILL, from);
            if (idx < 0) {
                break;
            }
            count++;
            from = idx + MODEL_FILL.length();
        }
        return count;
    }

    /** LC_BLOCK 开闭是否成对且可栈式匹配。 */
    static boolean isLcBlockBalanced(String source) {
        if (source == null) {
            return true;
        }
        int open = 0;
        int from = 0;
        while (from < source.length()) {
            int openIdx = source.indexOf("<!-- LC_BLOCK:", from);
            int closeIdx = source.indexOf("<!-- /LC_BLOCK -->", from);
            if (openIdx < 0 && closeIdx < 0) {
                break;
            }
            if (openIdx >= 0 && (closeIdx < 0 || openIdx < closeIdx)) {
                open++;
                from = openIdx + 14;
            } else {
                open--;
                if (open < 0) {
                    return false;
                }
                from = closeIdx + 18;
            }
        }
        return open == 0;
    }

    /** 行多重集对称距离（客观可算，不作「无关改动行数」结论）。 */
    public static int lineMultisetDistance(String a, String b) {
        Map<String, Integer> left = lineMultiset(a);
        Map<String, Integer> right = lineMultiset(b);
        int diff = 0;
        for (Map.Entry<String, Integer> e : left.entrySet()) {
            diff += Math.abs(e.getValue() - right.getOrDefault(e.getKey(), 0));
        }
        for (Map.Entry<String, Integer> e : right.entrySet()) {
            if (!left.containsKey(e.getKey())) {
                diff += e.getValue();
            }
        }
        return diff;
    }

    private static Map<String, Integer> lineMultiset(String text) {
        Map<String, Integer> map = new HashMap<>();
        if (text == null || text.isEmpty()) {
            return map;
        }
        for (String line : text.split("\n", -1)) {
            map.merge(line, 1, Integer::sum);
        }
        return map;
    }

    public static List<String> collectAnchorIds(String source) {
        List<String> ids = new ArrayList<>();
        int from = 0;
        while (true) {
            int idx = source.indexOf(MODEL_FILL, from);
            if (idx < 0) {
                break;
            }
            int idStart = idx + MODEL_FILL.length();
            while (idStart < source.length() && Character.isWhitespace(source.charAt(idStart))) {
                idStart++;
            }
            int idEnd = idStart;
            while (idEnd < source.length()) {
                char c = source.charAt(idEnd);
                if (c == ' ' || c == '-' || c == '*' || c == '\n') {
                    break;
                }
                idEnd++;
            }
            if (idEnd > idStart) {
                ids.add(source.substring(idStart, idEnd));
            }
            from = idx + MODEL_FILL.length();
        }
        return ids;
    }
}
