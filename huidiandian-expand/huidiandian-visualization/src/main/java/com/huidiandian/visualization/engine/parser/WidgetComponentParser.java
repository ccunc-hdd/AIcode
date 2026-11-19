package com.huidiandian.visualization.engine.parser;

import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.visualization.domain.vo.ModelFieldVO;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

/**
 * 静态辅助与展示类控件解析器（按钮、分割线、警告框、步骤条、指标卡等）
 *
 * @author huidiandian
 * @date 2026-11-20
 */
@Component
public class WidgetComponentParser implements IComponentParser {

    private static final List<String> WIDGET_TYPES = Arrays.asList(
            "button", "buttons", "divider", "alert", "steps", "timeline",
            "matrix", "badge", "breadcrumb", "image", "carousel", "explain"
    );

    @Override
    public boolean supports(String displayType) {
        return displayType != null && WIDGET_TYPES.contains(displayType.toLowerCase());
    }

    @Override
    public String parseToHtml(JSONObject item, StringBuilder jsCode, JSONObject config, List<ModelFieldVO> columns) {
        String displayType = item.getString("displayType");
        if (StringUtils.isEmpty(displayType)) {
            return "";
        }
        return switch (displayType.toLowerCase()) {
            case "button", "buttons" -> "<div class=\"widget-buttons\"><el-button type=\"primary\">" + (item.getString("nameDisplay") != null ? item.getString("nameDisplay") : "按钮") + "</el-button></div>\n";
            case "divider" -> "<el-divider content-position=\"left\">" + (item.getString("nameDisplay") != null ? item.getString("nameDisplay") : "") + "</el-divider>\n";
            case "alert" -> "<el-alert title=\"" + (item.getString("nameDisplay") != null ? item.getString("nameDisplay") : "提示信息") + "\" type=\"info\" show-icon />\n";
            case "image" -> "<div class=\"widget-image\"><el-image src=\"" + item.getString("defaultValue") + "\" fit=\"cover\" style=\"width:100%;height:100%;\" /></div>\n";
            case "matrix" -> "<div class=\"widget-matrix-card\"><el-statistic title=\"" + (item.getString("nameDisplay") != null ? item.getString("nameDisplay") : "指标") + "\" :value=\"8888\" /></div>\n";
            default -> "<div class=\"widget-generic\">" + (item.getString("nameDisplay") != null ? item.getString("nameDisplay") : "") + "</div>\n";
        };
    }
}
