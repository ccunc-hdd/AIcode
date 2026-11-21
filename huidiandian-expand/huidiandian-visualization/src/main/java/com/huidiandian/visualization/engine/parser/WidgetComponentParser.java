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
        int span = item.getIntValue("span", 0);
        int w = item.getIntValue("w", 12);
        if (span <= 0) {
            span = (w > 0 && w <= 24) ? w : 12;
        }
        JSONObject props = item.getJSONObject("props");
        String nameDisplay = item.getString("nameDisplay");

        StringBuilder sb = new StringBuilder();
        sb.append("<el-col :span=\"").append(span).append("\" class=\"col-").append(w).append("\" style=\"margin-bottom: 12px;\">\n");

        switch (displayType.toLowerCase()) {
            case "button", "buttons" -> {
                String btnText = props != null && props.getString("text") != null ? props.getString("text") : (StringUtils.isNotEmpty(nameDisplay) ? nameDisplay : "提交申报计划");
                sb.append("  <div class=\"widget-buttons\" style=\"display: flex; gap: 10px;\">\n");
                sb.append("    <el-button type=\"primary\" icon=\"Check\">").append(btnText).append("</el-button>\n");
                sb.append("    <el-button icon=\"Refresh\">重置</el-button>\n");
                sb.append("  </div>\n");
            }
            case "divider" -> {
                String divTitle = props != null && props.getString("title") != null ? props.getString("title") : nameDisplay;
                sb.append("  <el-divider content-position=\"left\"><span style=\"font-weight:600;color:#334155;\">").append(divTitle != null ? divTitle : "").append("</span></el-divider>\n");
            }
            case "alert" -> {
                String alertTitle = props != null && StringUtils.isNotEmpty(props.getString("title")) ? props.getString("title") : (StringUtils.isNotEmpty(nameDisplay) ? nameDisplay : "操作提示");
                String alertType = props != null && props.getString("type") != null ? props.getString("type") : "info";
                String alertDesc = props != null && props.getString("description") != null ? props.getString("description") : "";
                sb.append("  <el-alert title=\"").append(alertTitle).append("\" type=\"").append(alertType).append("\"");
                if (StringUtils.isNotEmpty(alertDesc)) {
                    sb.append(" description=\"").append(alertDesc).append("\"");
                }
                sb.append(" show-icon />\n");
            }
            case "image" -> sb.append("  <div class=\"widget-image\"><el-image src=\"").append(item.getString("defaultValue")).append("\" fit=\"cover\" style=\"width:100%;height:100%;border-radius:6px;\" /></div>\n");
            case "matrix" -> {
                String title = props != null && props.getString("title") != null ? props.getString("title") : (StringUtils.isNotEmpty(nameDisplay) ? nameDisplay : "核心指标");
                Object val = props != null && props.get("value") != null ? props.get("value") : (item.get("defaultValue") != null ? item.get("defaultValue") : 128);
                String unit = props != null && props.getString("unit") != null ? props.getString("unit") : (props != null && props.getString("suffix") != null ? props.getString("suffix") : "");
                String color = props != null && props.getString("color") != null ? props.getString("color") : "#1d4ed8";
                String serviceCode = props != null ? props.getString("serviceCode") : null;
                String valueField = props != null ? props.getString("valueField") : null;
                
                com.alibaba.fastjson2.JSONObject styleObj = item.getJSONObject("style");
                String bg = "#eff6ff";
                if (props != null && StringUtils.isNotEmpty(props.getString("bgColor"))) {
                    bg = props.getString("bgColor");
                } else if (styleObj != null && StringUtils.isNotEmpty(styleObj.getString("background-color"))) {
                    bg = styleObj.getString("background-color");
                }
                String borderRadius = styleObj != null && StringUtils.isNotEmpty(styleObj.getString("border-radius")) ? styleObj.getString("border-radius") : "8px";
                String boxShadow = styleObj != null && StringUtils.isNotEmpty(styleObj.getString("box-shadow")) ? styleObj.getString("box-shadow") : "0 1px 4px rgba(0,0,0,0.05)";

                String matrixId = item.getString("i");
                if (StringUtils.isEmpty(matrixId)) {
                    matrixId = item.getString("id");
                }
                if (StringUtils.isEmpty(matrixId)) {
                    matrixId = "m_" + Math.abs(item.hashCode());
                }
                String cleanId = matrixId.replaceAll("[^a-zA-Z0-9_]", "_");

                sb.append("  <div class=\"widget-matrix-box\" style=\"background: ").append(bg)
                  .append("; border: 1px solid #e2e8f0; border-radius: ").append(borderRadius)
                  .append("; padding: 14px 18px; box-shadow: ").append(boxShadow).append(";\">\n");

                if (StringUtils.isNotEmpty(serviceCode) && jsCode != null) {
                    String statVar = "statVal_" + cleanId;
                    String fetchFunc = "fetchStat_" + cleanId;
                    String targetField = StringUtils.isNotEmpty(valueField) ? valueField.trim() : "";

                    sb.append("    <el-statistic title=\"").append(title).append("\" :value=\"").append(statVar).append("\" :value-style=\"{ color: '").append(color).append("', fontWeight: 'bold' }\">\n");

                    jsCode.append("const ").append(statVar).append(" = ref(").append(val).append(");\n");
                    jsCode.append("const ").append(fetchFunc).append(" = async () => {\n")
                          .append("  try {\n")
                          .append("    const res = await request({ url: '/api/lc/data-service/").append(serviceCode.trim()).append("', method: 'get' });\n")
                          .append("    const list = res.data || res.rows || (Array.isArray(res) ? res : []);\n")
                          .append("    if (list && list.length > 0) {\n")
                          .append("      const row = list[0];\n");
                    if (StringUtils.isNotEmpty(targetField)) {
                        jsCode.append("      if (row['").append(targetField).append("'] !== undefined) {\n")
                              .append("        ").append(statVar).append(".value = row['").append(targetField).append("'];\n")
                              .append("      } else {\n")
                              .append("        ").append(statVar).append(".value = Object.values(row)[0];\n")
                              .append("      }\n");
                    } else {
                        jsCode.append("      ").append(statVar).append(".value = Object.values(row)[0];\n");
                    }
                    jsCode.append("    }\n")
                          .append("  } catch (e) {\n")
                          .append("    console.error('加载指标统计数据异常:', e);\n")
                          .append("  }\n")
                          .append("};\n");
                    jsCode.append(fetchFunc).append("();\n\n");
                } else {
                    sb.append("    <el-statistic title=\"").append(title).append("\" :value=\"").append(val).append("\" :value-style=\"{ color: '").append(color).append("', fontWeight: 'bold' }\">\n");
                }

                if (StringUtils.isNotEmpty(unit)) {
                    sb.append("      <template #suffix><span style=\"font-size: 13px; color: #64748b; margin-left: 4px;\">").append(unit).append("</span></template>\n");
                }
                sb.append("    </el-statistic>\n");
                sb.append("  </div>\n");
            }
            default -> sb.append("  <div class=\"widget-generic\">").append(nameDisplay != null ? nameDisplay : "").append("</div>\n");
        }

        sb.append("</el-col>\n");
        return sb.toString();
    }
}
