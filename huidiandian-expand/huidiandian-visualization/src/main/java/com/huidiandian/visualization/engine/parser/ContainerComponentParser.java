package com.huidiandian.visualization.engine.parser;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.visualization.domain.vo.ModelFieldVO;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

/**
 * 容器类组件解析器（画布、标签页、卡片、折叠面板）
 *
 * @author huidiandian
 * @date 2026-11-20
 */
@Component
public class ContainerComponentParser implements IComponentParser {

    private static final List<String> SUPPORTED_TYPES = Arrays.asList("canvas", "tabs", "cards", "collapse");

    private final List<IComponentParser> parsers;

    public ContainerComponentParser(@Lazy List<IComponentParser> parsers) {
        this.parsers = parsers;
    }

    @Override
    public boolean supports(String displayType) {
        return displayType != null && SUPPORTED_TYPES.contains(displayType.toLowerCase());
    }

    @Override
    public String parseToHtml(JSONObject item, StringBuilder jsCode, JSONObject config, List<ModelFieldVO> columns) {
        String displayType = item.getString("displayType");
        if (StringUtils.isEmpty(displayType)) {
            return "";
        }
        return switch (displayType.toLowerCase()) {
            case "canvas" -> parseCanvas(item, jsCode, config, columns);
            case "tabs" -> parseTabs(item, jsCode, config, columns);
            case "cards" -> parseCards(item, jsCode, config, columns);
            case "collapse" -> parseCollapse(item, jsCode, config, columns);
            default -> "";
        };
    }

    private String getNormalizedId(JSONObject item, String prefix) {
        String rawId = item.getString("id");
        if (StringUtils.isEmpty(rawId)) {
            rawId = item.getString("i");
        }
        if (StringUtils.isEmpty(rawId)) {
            rawId = String.valueOf(System.currentTimeMillis() % 100000);
        }
        String clean = rawId.replaceAll("[^a-zA-Z0-9_]", "_");
        if (Character.isDigit(clean.charAt(0))) {
            clean = prefix + "_" + clean;
        }
        return clean;
    }

    private int resolveSpan(JSONObject item, int defaultSpan) {
        int span = item.getIntValue("span", 0);
        if (span <= 0) {
            int w = item.getIntValue("w", 0);
            if (w > 0 && w <= 24) {
                span = w;
            } else {
                span = defaultSpan;
            }
        }
        return span;
    }

    private String parseCanvas(JSONObject item, StringBuilder jsCode, JSONObject config, List<ModelFieldVO> columns) {
        StringBuilder sb = new StringBuilder();
        int span = resolveSpan(item, 24);
        int w = item.getIntValue("w", 24);
        sb.append("<el-col :span=\"").append(span).append("\" class=\"col-").append(w).append("\" style=\"margin-bottom: 15px;\">\n");
        sb.append("<div class=\"layout-canvas-container\" style=\"position:relative; width: 100%;\">\n");
        sb.append("  <el-row :gutter=\"15\">\n");
        JSONArray children = item.getJSONArray("children");
        if (children != null) {
            for (int i = 0; i < children.size(); i++) {
                sb.append(parseChild(children.getJSONObject(i), jsCode, config, columns));
            }
        }
        sb.append("  </el-row>\n");
        sb.append("</div>\n");
        sb.append("</el-col>\n");
        return sb.toString();
    }

    private String parseTabs(JSONObject item, StringBuilder jsCode, JSONObject config, List<ModelFieldVO> columns) {
        StringBuilder sb = new StringBuilder();
        String activeTab = item.getString("activeTab");
        if (StringUtils.isEmpty(activeTab)) {
            JSONArray tabs = item.getJSONArray("tabs");
            if (tabs != null && !tabs.isEmpty()) {
                activeTab = tabs.getJSONObject(0).getString("name");
            } else {
                activeTab = "tab1";
            }
        }
        String cleanId = getNormalizedId(item, "tab");
        String tabVar = "activeTab_" + cleanId;
        if (jsCode != null) {
            jsCode.append("const ").append(tabVar).append(" = ref('").append(activeTab).append("');\n");
        }
        int span = resolveSpan(item, 24);
        sb.append("<el-col :span=\"").append(span).append("\" style=\"margin-bottom: 15px;\">\n");
        sb.append("<el-tabs v-model=\"").append(tabVar).append("\" type=\"border-card\" class=\"layout-tabs\">\n");
        JSONArray tabs = item.getJSONArray("tabs");
        if (tabs != null) {
            for (int i = 0; i < tabs.size(); i++) {
                JSONObject tab = tabs.getJSONObject(i);
                String tabName = tab.getString("name");
                String tabLabel = tab.getString("label");
                sb.append("  <el-tab-pane label=\"").append(tabLabel).append("\" name=\"").append(tabName).append("\">\n");
                sb.append("    <el-row :gutter=\"15\">\n");
                JSONArray children = tab.getJSONArray("children");
                if (children != null) {
                    for (int j = 0; j < children.size(); j++) {
                        sb.append(parseChild(children.getJSONObject(j), jsCode, config, columns));
                    }
                }
                sb.append("    </el-row>\n");
                sb.append("  </el-tab-pane>\n");
            }
        }
        sb.append("</el-tabs>\n");
        sb.append("</el-col>\n");
        return sb.toString();
    }

    private String parseCards(JSONObject item, StringBuilder jsCode, JSONObject config, List<ModelFieldVO> columns) {
        StringBuilder sb = new StringBuilder();
        JSONObject props = item.getJSONObject("props");
        String header = props != null ? props.getString("header") : (item.getString("nameDisplay") != null ? item.getString("nameDisplay") : "卡片");
        int span = resolveSpan(item, 12);
        int w = item.getIntValue("w", 12);
        sb.append("<el-col :span=\"").append(span).append("\" class=\"col-").append(w).append("\" style=\"margin-bottom: 15px;\">\n");
        sb.append("<el-card class=\"layout-card\" shadow=\"hover\">\n");
        if (StringUtils.isNotEmpty(header)) {
            sb.append("  <template #header><div class=\"card-header\" style=\"font-weight: 600;\"><span>").append(header).append("</span></div></template>\n");
        }
        sb.append("  <el-row :gutter=\"15\">\n");
        JSONArray children = item.getJSONArray("children");
        if (children != null) {
            for (int i = 0; i < children.size(); i++) {
                sb.append(parseChild(children.getJSONObject(i), jsCode, config, columns));
            }
        }
        sb.append("  </el-row>\n");
        sb.append("</el-card>\n");
        sb.append("</el-col>\n");
        return sb.toString();
    }

    private String parseCollapse(JSONObject item, StringBuilder jsCode, JSONObject config, List<ModelFieldVO> columns) {
        StringBuilder sb = new StringBuilder();
        String cleanId = getNormalizedId(item, "collapse");
        String collapseVar = "activeCollapse_" + cleanId;
        if (jsCode != null) {
            jsCode.append("const ").append(collapseVar).append(" = ref(['1']);\n");
        }
        JSONObject props = item.getJSONObject("props");
        String title = props != null && props.getString("title") != null ? props.getString("title") : (item.getString("nameDisplay") != null ? item.getString("nameDisplay") : "折叠面板");
        int span = resolveSpan(item, 24);
        sb.append("<el-col :span=\"").append(span).append("\" style=\"margin-bottom: 15px;\">\n");
        sb.append("<el-collapse v-model=\"").append(collapseVar).append("\">\n");
        sb.append("  <el-collapse-item title=\"").append(title).append("\" name=\"1\">\n");
        sb.append("    <el-row :gutter=\"15\">\n");
        JSONArray children = item.getJSONArray("children");
        if (children != null) {
            for (int i = 0; i < children.size(); i++) {
                sb.append(parseChild(children.getJSONObject(i), jsCode, config, columns));
            }
        }
        sb.append("    </el-row>\n");
        sb.append("  </el-collapse-item>\n");
        sb.append("</el-collapse>\n");
        sb.append("</el-col>\n");
        return sb.toString();
    }

    private String parseChild(JSONObject child, StringBuilder jsCode, JSONObject config, List<ModelFieldVO> columns) {
        if (child == null) {
            return "";
        }
        String childDisplayType = child.getString("displayType");
        if (this.supports(childDisplayType)) {
            return this.parseToHtml(child, jsCode, config, columns);
        }
        for (IComponentParser parser : parsers) {
            if (parser.supports(childDisplayType)) {
                return parser.parseToHtml(child, jsCode, config, columns);
            }
        }
        return "<!-- 未识别的子组件: " + childDisplayType + " -->\n";
    }
}
