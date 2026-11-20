package com.huidiandian.visualization.engine.parser;

import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.visualization.domain.vo.ModelFieldVO;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

/**
 * 表单控件类解析器（输入、选择、日期、上传、关联等）
 *
 * @author huidiandian
 * @date 2026-11-20
 */
@Component
public class FormComponentParser implements IComponentParser {

    private static final List<String> FORM_TYPES = Arrays.asList(
            "string", "input", "text", "textarea", "clob", "int", "float", "number", "input-number", "link",
            "select", "radio", "checkbox", "checkbox-group", "switch", "slider", "rate", "color-picker", "transfer",
            "date", "date-picker", "datetime", "time", "time-picker", "time-select",
            "file", "files", "upload", "img", "imgs", "image-upload", "audio", "video",
            "editor", "remark", "cascader", "city", "city-select", "map",
            "relate", "input-relate", "relate-user", "relate-dept", "tree", "sign", "formula", "autonumber"
    );

    @Override
    public boolean supports(String displayType) {
        return displayType != null && FORM_TYPES.contains(displayType.toLowerCase());
    }

    @Override
    public String parseToHtml(JSONObject item, StringBuilder jsCode, JSONObject config, List<ModelFieldVO> columns) {
        String displayType = item.getString("displayType");
        String columnName = item.getString("columnName");
        String nameDisplay = item.getString("nameDisplay");
        if (StringUtils.isEmpty(columnName)) {
            columnName = item.getString("name");
        }
        if (StringUtils.isEmpty(columnName)) {
            columnName = item.getString("i");
        }
        if (StringUtils.isEmpty(nameDisplay)) {
            nameDisplay = item.getString("label");
        }
        if (StringUtils.isEmpty(nameDisplay)) {
            nameDisplay = item.getString("name");
        }

        // 收集列信息用于反向同步
        if (columns != null && StringUtils.isNotEmpty(columnName)) {
            ModelFieldVO vo = new ModelFieldVO();
            vo.setColumnName(columnName);
            vo.setNameDisplay(nameDisplay);
            vo.setDisplayType(displayType);
            vo.setRequired(item.getIntValue("required", 0));
            vo.setSn(item.getIntValue("sn", 20));
            columns.add(vo);
        }

        if (jsCode != null && StringUtils.isNotEmpty(columnName)) {
            jsCode.append("formData.").append(columnName).append(" = '';\n");
        }

        int span = item.getIntValue("span", 24);
        int w = item.getIntValue("w", 12);
        boolean required = item.getIntValue("required", 0) == 1;
        boolean disabled = item.getIntValue("disabled", 0) == 1;
        boolean readonly = item.getIntValue("readonly", 0) == 1;
        String placeholder = item.getString("placeholder");

        StringBuilder sb = new StringBuilder();
        sb.append("<el-col :span=\"").append(span).append("\" class=\"form-item-col col-").append(w).append("\">\n");
        sb.append("  <el-form-item label=\"").append(nameDisplay).append("\" prop=\"").append(columnName).append("\"");
        if (required) {
            sb.append(" :rules=\"[{ required: true, message: '").append(nameDisplay).append("不能为空', trigger: 'blur' }]\"");
        }
        sb.append(">\n");

        // 内部控件渲染
        sb.append(renderInnerWidget(displayType, columnName, placeholder, disabled, readonly, item));

        sb.append("  </el-form-item>\n");
        sb.append("</el-col>\n");
        return sb.toString();
    }

    private String renderInnerWidget(String displayType, String field, String placeholder, boolean disabled, boolean readonly, JSONObject item) {
        if (StringUtils.isEmpty(placeholder)) {
            placeholder = "请输入";
        }
        String disabledAttr = disabled ? " disabled" : "";
        String readonlyAttr = readonly ? " readonly" : "";

        return switch (displayType.toLowerCase()) {
            case "string", "input", "link" -> "    <el-input v-model=\"formData." + field + "\" placeholder=\"" + placeholder + "\"" + disabledAttr + readonlyAttr + " clearable />\n";
            case "text", "textarea", "clob" -> "    <el-input type=\"textarea\" :rows=\"3\" v-model=\"formData." + field + "\" placeholder=\"" + placeholder + "\"" + disabledAttr + readonlyAttr + " />\n";
            case "int", "float", "number", "input-number" -> "    <el-input-number v-model=\"formData." + field + "\" :min=\"0\" style=\"width:100%;\"" + disabledAttr + " />\n";
            case "editor" -> "    <Editor v-model=\"formData." + field + "\" :min-height=\"300\" />\n";
            case "remark" -> "    <div class=\"remark-field\" style=\"border-left: 3px solid #409eff; padding: 6px 0 6px 12px; margin-bottom: 4px;\"><p style=\"margin:0;color:#606266;font-size:14px;line-height:1.6;\">{{ formData." + field + " || '" + placeholder + "' }}</p></div>\n";
            case "select" -> "    <el-select v-model=\"formData." + field + "\" placeholder=\"" + placeholder + "\" style=\"width:100%;\"" + disabledAttr + " clearable><el-option label=\"选项1\" value=\"1\" /></el-select>\n";
            case "radio" -> "    <el-radio-group v-model=\"formData." + field + "\"" + disabledAttr + "><el-radio label=\"1\">选项一</el-radio><el-radio label=\"2\">选项二</el-radio></el-radio-group>\n";
            case "checkbox", "checkbox-group" -> "    <el-checkbox-group v-model=\"formData." + field + "\"" + disabledAttr + "><el-checkbox label=\"1\">选项一</el-checkbox></el-checkbox-group>\n";
            case "cascader" -> "    <el-cascader v-model=\"formData." + field + "\" placeholder=\"" + placeholder + "\" style=\"width:100%;\"" + disabledAttr + " />\n";
            case "switch" -> "    <el-switch v-model=\"formData." + field + "\"" + disabledAttr + " />\n";
            case "rate" -> "    <el-rate v-model=\"formData." + field + "\"" + disabledAttr + " />\n";
            case "slider" -> "    <el-slider v-model=\"formData." + field + "\"" + disabledAttr + " />\n";
            case "color-picker" -> "    <el-color-picker v-model=\"formData." + field + "\"" + disabledAttr + " />\n";
            case "transfer" -> "    <el-transfer v-model=\"formData." + field + "\" :data=\"[]\" />\n";
            case "date", "date-picker" -> "    <el-date-picker v-model=\"formData." + field + "\" type=\"date\" value-format=\"YYYY-MM-DD\" placeholder=\"选择日期\" style=\"width:100%;\"" + disabledAttr + " />\n";
            case "datetime" -> "    <el-date-picker v-model=\"formData." + field + "\" type=\"datetime\" value-format=\"YYYY-MM-DD HH:mm:ss\" placeholder=\"选择日期时间\" style=\"width:100%;\"" + disabledAttr + " />\n";
            case "time", "time-picker" -> "    <el-time-picker v-model=\"formData." + field + "\" value-format=\"HH:mm:ss\" placeholder=\"选择时间\" style=\"width:100%;\"" + disabledAttr + " />\n";
            case "time-select" -> "    <el-time-select v-model=\"formData." + field + "\" placeholder=\"选择时间点\" style=\"width:100%;\"" + disabledAttr + " />\n";
            case "file", "files", "upload" -> "    <file-upload v-model=\"formData." + field + "\"" + disabledAttr + " />\n";
            case "img", "imgs", "image-upload" -> "    <image-upload v-model=\"formData." + field + "\"" + disabledAttr + " />\n";
            case "audio" -> "    <audio-upload v-model=\"formData." + field + "\"" + disabledAttr + " />\n";
            case "video" -> "    <video-upload v-model=\"formData." + field + "\"" + disabledAttr + " />\n";
            case "input-relate", "relate" -> "    <RelatedField v-model=\"formData." + field + "\" placeholder=\"" + placeholder + "\"" + disabledAttr + " />\n";
            case "relate-user" -> "    <RelatedField v-model=\"formData." + field + "\" dialog-type=\"select\" show-type=\"title\" placeholder=\"请选择用户\"" + disabledAttr + " />\n";
            case "relate-dept" -> "    <el-cascader v-model=\"formData." + field + "\" placeholder=\"请选择部门\" style=\"width:100%;\"" + disabledAttr + " />\n";
            case "city", "city-select" -> "    <city-select v-model=\"formData." + field + "\" placeholder=\"请选择城市\"" + disabledAttr + " />\n";
            case "map" -> "    <map-select v-model=\"formData." + field + "\" placeholder=\"请选择地图坐标\"" + disabledAttr + " />\n";
            default -> "    <el-input v-model=\"formData." + field + "\" placeholder=\"" + placeholder + "\"" + disabledAttr + " />\n";
        };
    }
}
