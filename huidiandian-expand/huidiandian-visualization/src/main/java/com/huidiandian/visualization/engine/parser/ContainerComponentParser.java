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

    private String parseCanvas(JSONObject item, StringBuilder jsCode, JSONObject config, List<ModelFieldVO> columns) {
        StringBuilder sb = new StringBuilder();
        int w = item.getIntValue("w", 24);
        sb.append("<div class=\"layout-canvas-container col-").append(w).append("\" style=\"position:relative;\">\n");
        JSONArray children = item.getJSONArray("children");
        if (children != null) {
            for (int i = 0; i < children.size(); i++) {
                sb.append(parseChild(children.getJSONObject(i), jsCode, config, columns));
            }
        }
        sb.append("</div>\n");
        return sb.toString();
    }

    private String parseTabs(JSONObject item, StringBuilder jsCode, JSONObject config, List<ModelFieldVO> columns) {
        StringBuilder sb = new StringBuilder();
        String activeTab = item.getString("activeTab");
        if (StringUtils.isEmpty(activeTab)) {
            activeTab = "tab1";
        }
        sb.append("<el-tabs v-model=\"activeTab_").append(item.getString("i")).append("\" type=\"border-card\">\n");
        JSONArray tabs = item.getJSONArray("tabs");
        if (tabs != null) {
            for (int i = 0; i < tabs.size(); i++) {
                JSONObject tab = tabs.getJSONObject(i);
                String tabName = tab.getString("name");
                String tabLabel = tab.getString("label");
                sb.append("  <el-tab-pane label=\"").append(tabLabel).append("\" name=\"").append(tabName).append("\">\n");
                JSONArray children = tab.getJSONArray("children");
                if (children != null) {
                    for (int j = 0; j < children.size(); j++) {
                        sb.append(parseChild(children.getJSONObject(j), jsCode, config, columns));
                    }
                }
                sb.append("  </el-tab-pane>\n");
            }
        }
        sb.append("</el-tabs>\n");
        return sb.toString();
    }

    private String parseCards(JSONObject item, StringBuilder jsCode, JSONObject config, List<ModelFieldVO> columns) {
        StringBuilder sb = new StringBuilder();
        JSONObject props = item.getJSONObject("props");
        String header = props != null ? props.getString("header") : "卡片";
        sb.append("<el-card class=\"layout-card\" shadow=\"hover\">\n");
        if (StringUtils.isNotEmpty(header)) {
            sb.append("  <template #header><div class=\"card-header\"><span>").append(header).append("</span></div></template>\n");
        }
        JSONArray children = item.getJSONArray("children");
        if (children != null) {
            for (int i = 0; i < children.size(); i++) {
                sb.append(parseChild(children.getJSONObject(i), jsCode, config, columns));
            }
        }
        sb.append("</el-card>\n");
        return sb.toString();
    }

    private String parseCollapse(JSONObject item, StringBuilder jsCode, JSONObject config, List<ModelFieldVO> columns) {
        StringBuilder sb = new StringBuilder();
        sb.append("<el-collapse>\n");
        JSONArray children = item.getJSONArray("children");
        if (children != null) {
            for (int i = 0; i < children.size(); i++) {
                sb.append(parseChild(children.getJSONObject(i), jsCode, config, columns));
            }
        }
        sb.append("</el-collapse>\n");
        return sb.toString();
    }

    private String parseChild(JSONObject child, StringBuilder jsCode, JSONObject config, List<ModelFieldVO> columns) {
        if (child == null) {
            return "";
        }
        String type = child.getString("displayType");
        for (IComponentParser parser : parsers) {
            if (parser != this && parser.supports(type)) {
                return parser.parseToHtml(child, jsCode, config, columns);
            }
        }
        return "";
    }
}
