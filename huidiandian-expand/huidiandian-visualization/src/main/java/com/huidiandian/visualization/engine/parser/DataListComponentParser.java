package com.huidiandian.visualization.engine.parser;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.visualization.domain.vo.ModelFieldVO;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 数据列表组件解析器（多样式列表 + 数据服务绑定）
 *
 * @author huidiandian
 * @date 2026-11-23
 */
@Component
public class DataListComponentParser implements IComponentParser {

    @Override
    public boolean supports(String displayType) {
        return displayType != null && "datalist".equalsIgnoreCase(displayType);
    }

    @Override
    public String parseToHtml(JSONObject item, StringBuilder jsCode, JSONObject config, List<ModelFieldVO> columns) {
        String rawId = item.getString("id");
        if (StringUtils.isEmpty(rawId)) {
            rawId = item.getString("i");
        }
        if (StringUtils.isEmpty(rawId)) {
            rawId = "datalist_" + (System.currentTimeMillis() % 100000);
        }
        String listId = rawId.replaceAll("[^a-zA-Z0-9_]", "_");
        if (Character.isDigit(listId.charAt(0))) {
            listId = "dl_" + listId;
        }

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
        String listStyle = StringUtils.isNotEmpty(props.getString("listStyle")) ? props.getString("listStyle") : "table";
        String title = StringUtils.isNotEmpty(props.getString("title"))
                ? props.getString("title")
                : (StringUtils.isNotEmpty(item.getString("nameDisplay")) ? item.getString("nameDisplay") : "数据列表");
        int heightPx = props.getIntValue("height", 360);
        if (heightPx < 200) {
            heightPx = 360;
        }

        String titleField = defaultStr(props.getString("titleField"), "title");
        String subtitleField = defaultStr(props.getString("subtitleField"), "");
        String imageField = defaultStr(props.getString("imageField"), "image");
        String contentField = defaultStr(props.getString("contentField"), "content");
        String groupField = defaultStr(props.getString("groupField"), "");
        String dateField = defaultStr(props.getString("dateField"), "date");
        String taskNameField = defaultStr(props.getString("taskNameField"), "taskName");
        String startDateField = defaultStr(props.getString("startDateField"), "startDate");
        String endDateField = defaultStr(props.getString("endDateField"), "endDate");
        String progressField = defaultStr(props.getString("progressField"), "progress");
        String lngField = defaultStr(props.getString("lngField"), "lng");
        String latField = defaultStr(props.getString("latField"), "lat");
        String iconField = defaultStr(props.getString("iconField"), "icon");

        String refVar = "dataListRef_" + listId;
        String columnsVar = "dataListColumns_" + listId;
        String detailVar = "dataListDetailFields_" + listId;
        String iconMapVar = "dataListIconMap_" + listId;
        String paramsVar = "dataListParams_" + listId;

        if (jsCode != null) {
            jsCode.append("const ").append(refVar).append(" = ref();\n");
            jsCode.append("const ").append(columnsVar).append(" = ref(")
                    .append(toJsLiteral(props.get("columns"), false)).append(");\n");
            jsCode.append("const ").append(detailVar).append(" = ref(")
                    .append(toJsLiteral(props.get("detailFields"), false)).append(");\n");
            jsCode.append("const ").append(iconMapVar).append(" = ref(")
                    .append(toJsLiteral(props.get("iconMap"), true)).append(");\n");
            Object paramsObj = props.get("params");
            if (paramsObj == null) {
                paramsObj = props.get("queryBody");
            }
            jsCode.append("const ").append(paramsVar).append(" = ref(")
                    .append(toJsLiteral(paramsObj, true)).append(");\n");
        }

        StringBuilder sb = new StringBuilder();
        sb.append("<el-col :span=\"").append(span).append("\" class=\"col-").append(w)
                .append("\" style=\"margin-bottom: 16px;\">\n");
        sb.append("  <lc-data-list\n");
        sb.append("    ref=\"").append(refVar).append("\"\n");
        if (StringUtils.isNotEmpty(serviceCode)) {
            sb.append("    service-code=\"").append(escapeAttr(serviceCode.trim())).append("\"\n");
        }
        sb.append("    list-style=\"").append(escapeAttr(listStyle)).append("\"\n");
        sb.append("    title=\"").append(escapeAttr(title)).append("\"\n");
        sb.append("    height=\"").append(heightPx).append("px\"\n");
        sb.append("    title-field=\"").append(escapeAttr(titleField)).append("\"\n");
        if (StringUtils.isNotEmpty(subtitleField)) {
            sb.append("    subtitle-field=\"").append(escapeAttr(subtitleField)).append("\"\n");
        }
        sb.append("    image-field=\"").append(escapeAttr(imageField)).append("\"\n");
        sb.append("    content-field=\"").append(escapeAttr(contentField)).append("\"\n");
        if (StringUtils.isNotEmpty(groupField)) {
            sb.append("    group-field=\"").append(escapeAttr(groupField)).append("\"\n");
        }
        sb.append("    date-field=\"").append(escapeAttr(dateField)).append("\"\n");
        sb.append("    task-name-field=\"").append(escapeAttr(taskNameField)).append("\"\n");
        sb.append("    start-date-field=\"").append(escapeAttr(startDateField)).append("\"\n");
        sb.append("    end-date-field=\"").append(escapeAttr(endDateField)).append("\"\n");
        sb.append("    progress-field=\"").append(escapeAttr(progressField)).append("\"\n");
        sb.append("    lng-field=\"").append(escapeAttr(lngField)).append("\"\n");
        sb.append("    lat-field=\"").append(escapeAttr(latField)).append("\"\n");
        sb.append("    icon-field=\"").append(escapeAttr(iconField)).append("\"\n");
        sb.append("    :params=\"").append(paramsVar).append("\"\n");
        sb.append("    :columns=\"").append(columnsVar).append("\"\n");
        sb.append("    :detail-fields=\"").append(detailVar).append("\"\n");
        sb.append("    :icon-map=\"").append(iconMapVar).append("\"\n");
        boolean showActions = props.getBooleanValue("showActions", false);
        if (showActions) {
            sb.append("    :show-actions=\"true\"\n");
            String editRoute = props.getString("editRoute");
            if (StringUtils.isNotEmpty(editRoute)) {
                sb.append("    edit-route=\"").append(escapeAttr(editRoute)).append("\"\n");
            }
            String targetTable = props.getString("tableName");
            if (StringUtils.isEmpty(targetTable) && config != null) {
                targetTable = config.getString("tableName");
            }
            if (StringUtils.isNotEmpty(targetTable)) {
                sb.append("    table-name=\"").append(escapeAttr(targetTable)).append("\"\n");
            }
        }
        sb.append("  />\n");
        sb.append("</el-col>\n");
        return sb.toString();
    }

    private static String defaultStr(String val, String fallback) {
        return StringUtils.isNotEmpty(val) ? val : fallback;
    }

    private static String escapeAttr(String val) {
        if (val == null) {
            return "";
        }
        return val.replace("&", "&amp;")
                .replace("\"", "&quot;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    private static String toJsLiteral(Object value) {
        return toJsLiteral(value, false);
    }

    private static String toJsLiteral(Object value, boolean objectPreferred) {
        if (value == null) {
            return objectPreferred ? "{}" : "[]";
        }
        if (value instanceof JSONArray) {
            return JSON.toJSONString(value);
        }
        if (value instanceof JSONObject) {
            return JSON.toJSONString(value);
        }
        if (value instanceof String) {
            String s = ((String) value).trim();
            if (s.isEmpty()) {
                return objectPreferred ? "{}" : "[]";
            }
            if ((s.startsWith("{") && s.endsWith("}")) || (s.startsWith("[") && s.endsWith("]"))) {
                return s;
            }
            return JSON.toJSONString(s);
        }
        try {
            return JSON.toJSONString(value);
        } catch (Exception e) {
            return objectPreferred ? "{}" : "[]";
        }
    }
}
