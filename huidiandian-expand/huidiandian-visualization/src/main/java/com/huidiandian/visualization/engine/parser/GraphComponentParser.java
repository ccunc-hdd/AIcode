package com.huidiandian.visualization.engine.parser;

import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Component;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.visualization.domain.vo.ModelFieldVO;

/**
 * 图谱与图分析类组件解析器（AntV G6 / L7 / S2 可视化组件矩阵）
 *
 * @author huidiandian
 * @date 2026-11-26
 */
@Component
public class GraphComponentParser implements IComponentParser {

    private static final List<String> GRAPH_TYPES = Arrays.asList(
            "orgtree", "datalineage", "relationgraph", "sankey", "fishbone",
            "radialtree", "clustergraph", "pipeline", "flylinemap", "heatmap", "pivotsheet"
    );

    @Override
    public boolean supports(String displayType) {
        return displayType != null && GRAPH_TYPES.contains(displayType.toLowerCase());
    }

    @Override
    public String parseToHtml(JSONObject item, StringBuilder jsCode, JSONObject config, List<ModelFieldVO> columns) {
        String displayType = item.getString("displayType");
        if (StringUtils.isEmpty(displayType)) {
            return "";
        }
        displayType = displayType.toLowerCase();

        int span = item.getIntValue("span", 0);
        int w = item.getIntValue("w", 24);
        if (span <= 0) {
            span = (w > 0 && w <= 24) ? w : 24;
        }

        JSONObject props = item.getJSONObject("props");
        if (props == null) {
            props = new JSONObject();
        }

        String serviceCode = props.getString("serviceCode");
        String title = StringUtils.isNotEmpty(props.getString("title"))
                ? props.getString("title")
                : (StringUtils.isNotEmpty(item.getString("nameDisplay")) ? item.getString("nameDisplay") : "图分析组件");
        int height = props.getIntValue("height", 480);
        if (height < 200) {
            height = 480;
        }

        String tagName;
        switch (displayType) {
            case "orgtree":
                tagName = "lc-org-tree";
                break;
            case "datalineage":
                tagName = "lc-data-lineage";
                break;
            case "relationgraph":
                tagName = "lc-relation-graph";
                break;
            case "sankey":
                tagName = "lc-sankey";
                break;
            case "fishbone":
                tagName = "lc-fishbone";
                break;
            case "radialtree":
                tagName = "lc-radial-tree";
                break;
            case "clustergraph":
                tagName = "lc-cluster-graph";
                break;
            case "pipeline":
                tagName = "lc-pipeline-graph";
                break;
            case "flylinemap":
                tagName = "lc-l7-flyline";
                break;
            case "heatmap":
                tagName = "lc-l7-heatmap";
                break;
            case "pivotsheet":
                tagName = "lc-s2-pivot-sheet";
                break;
            default:
                tagName = "lc-graph";
                break;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("<el-col :span=\"").append(span).append("\" class=\"col-").append(w)
                .append("\" style=\"margin-bottom: 16px;\">\n");
        sb.append("  <div class=\"graph-container\" style=\"background:#fff;border-radius:8px;padding:12px;border:1px solid #e2e8f0;box-sizing:border-box;overflow:hidden;\">\n");
        sb.append("    <").append(tagName).append("\n");

        if (StringUtils.isNotEmpty(serviceCode)) {
            sb.append("      service-code=\"").append(escapeAttr(serviceCode.trim())).append("\"\n");
        }
        sb.append("      title=\"").append(escapeAttr(title)).append("\"\n");
        sb.append("      height=\"").append(height).append("px\"\n");

        if ("orgtree".equals(displayType)) {
            String direction = props.getString("direction");
            if (StringUtils.isNotEmpty(direction)) {
                sb.append("      direction=\"").append(escapeAttr(direction)).append("\"\n");
            }
        }

        sb.append("    />\n");
        sb.append("  </div>\n");
        sb.append("</el-col>\n");

        return sb.toString();
    }

    private String escapeAttr(String val) {
        if (val == null) {
            return "";
        }
        return val.replace("\"", "&quot;");
    }
}
