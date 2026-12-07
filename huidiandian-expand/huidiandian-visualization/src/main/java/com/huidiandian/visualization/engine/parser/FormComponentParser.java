package com.huidiandian.visualization.engine.parser;

import com.alibaba.fastjson2.JSONArray;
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
            "relate", "input-relate", "relate-user", "relate-dept", "tree", "sign", "formula", "autonumber",
            "keywords", "captcha", "progress"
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

        int span = item.getIntValue("span", 0);
        int w = item.getIntValue("w", 12);
        if (span <= 0) {
            span = (w > 0 && w <= 24) ? w : 12;
        }
        boolean required = item.getIntValue("required", 0) == 1;
        boolean disabled = item.getIntValue("disabled", 0) == 1;
        boolean readonly = item.getIntValue("readonly", 0) == 1;
        String placeholder = item.getString("placeholder");

        // 特殊处理 remark 说明文字
        if ("remark".equalsIgnoreCase(displayType)) {
            String defaultVal = item.getString("defaultValue");
            if (StringUtils.isEmpty(defaultVal)) {
                defaultVal = placeholder != null ? placeholder : "业务说明说明";
            }
            StringBuilder sb = new StringBuilder();
            sb.append("<el-col :span=\"").append(span).append("\" class=\"col-").append(w).append("\" style=\"margin-bottom: 12px;\">\n");
            sb.append("  <div class=\"remark-field\" style=\"border-left: 4px solid #409EFF; padding: 8px 14px; background: #f0f7ff; border-radius: 0 4px 4px 0;\">\n");
            sb.append("    <p style=\"margin:0;color:#334155;font-size:13px;line-height:1.6;\">").append(defaultVal).append("</p>\n");
            sb.append("  </div>\n");
            sb.append("</el-col>\n");
            return sb.toString();
        }

        StringBuilder sb = new StringBuilder();
        int h = item.getIntValue("h", 0);
        boolean isCustomHeight = item.getBooleanValue("isCustomHeight", false);
        String extraHeightStyle = (isCustomHeight && h > 0) ? (" style=\"min-height: " + (h * 40) + "px;\"") : "";
        sb.append("<el-col :span=\"").append(span).append("\" class=\"form-item-col col-").append(w).append("\"").append(extraHeightStyle).append(">\n");
        sb.append("  <el-form-item label=\"").append(nameDisplay).append("\" prop=\"").append(columnName != null ? columnName : "").append("\"");
        if (required) {
            sb.append(" :rules=\"[{ required: true, message: '").append(nameDisplay).append("不能为空', trigger: 'blur' }]\"");
        }
        sb.append(">\n");

        // 内部控件渲染
        sb.append(renderInnerWidget(displayType, columnName, placeholder, disabled, readonly, item, jsCode, config));

        sb.append("  </el-form-item>\n");
        sb.append("</el-col>\n");
        return sb.toString();
    }

    private String renderInnerWidget(String displayType, String field, String placeholder, boolean disabled, boolean readonly, JSONObject item, StringBuilder jsCode, JSONObject config) {
        if (StringUtils.isEmpty(placeholder)) {
            placeholder = "请输入";
        }
        String disabledAttr = disabled ? " disabled" : "";
        String readonlyAttr = readonly ? " readonly" : "";

        // 提取物理表名用于关联组件
        String currentTable = item.getString("tableName");
        if (StringUtils.isEmpty(currentTable) && config != null) {
            currentTable = config.getString("tableName");
        }
        if (StringUtils.isEmpty(currentTable)) {
            currentTable = "lc_annual_plan_pl";
        }

        JSONObject props = item.getJSONObject("props");
        String dataSourceMode = props != null ? props.getString("dataSourceMode") : "static";
        boolean isDynamic = "category".equals(dataSourceMode) || "customApi".equals(dataSourceMode);

        String cleanField = field != null ? field.replaceAll("[^a-zA-Z0-9_]", "_") : "field";
        String optsVar = "opts_" + cleanField;

        // 若配置了数据类别接口或第三方/自定义接口动态数据
        if (isDynamic && jsCode != null) {
            String apiUrl = props.getString("apiUrl");
            if ("category".equals(dataSourceMode)) {
                String catType = props.getString("categoryType");
                if (StringUtils.isEmpty(apiUrl)) {
                    apiUrl = "/system/categoryTree/tree" + (StringUtils.isNotEmpty(catType) ? "?categoryType=" + catType.trim() : "");
                }
            }
            if (StringUtils.isEmpty(apiUrl)) {
                apiUrl = "/system/categoryTree/tree";
            }
            String apiMethod = props.getString("apiMethod") != null ? props.getString("apiMethod").toLowerCase() : "get";

            if (!jsCode.toString().contains("const " + optsVar + " =")) {
                jsCode.append("const ").append(optsVar).append(" = ref([]);\n")
                      .append("const fetchOpts_").append(cleanField).append(" = async () => {\n")
                      .append("  try {\n")
                      .append("    const res = await request({ url: '").append(apiUrl).append("', method: '").append(apiMethod).append("' });\n")
                      .append("    ").append(optsVar).append(".value = res.data || res.rows || (Array.isArray(res) ? res : []);\n")
                      .append("  } catch (e) {\n")
                      .append("    console.error('加载选项数据异常:', e);\n")
                      .append("  }\n")
                      .append("};\n")
                      .append("fetchOpts_").append(cleanField).append("();\n\n");
            }
        }

        String labelField = props != null && StringUtils.isNotEmpty(props.getString("labelField")) ? props.getString("labelField").trim() : "label";
        String valueField = props != null && StringUtils.isNotEmpty(props.getString("valueField")) ? props.getString("valueField").trim() : "value";
        String childrenField = props != null && StringUtils.isNotEmpty(props.getString("childrenField")) ? props.getString("childrenField").trim() : "children";

        return switch (displayType.toLowerCase()) {
            case "string", "input", "link" -> "    <el-input v-model=\"formData." + field + "\" placeholder=\"" + placeholder + "\"" + disabledAttr + readonlyAttr + " clearable />\n";
            case "text", "textarea", "clob" -> "    <el-input type=\"textarea\" :rows=\"3\" v-model=\"formData." + field + "\" placeholder=\"" + placeholder + "\"" + disabledAttr + readonlyAttr + " />\n";
            case "int", "float", "number", "input-number" -> "    <el-input-number v-model=\"formData." + field + "\" :min=\"0\" style=\"width:100%;\"" + disabledAttr + " />\n";
            case "editor" -> "    <Editor v-model=\"formData." + field + "\" :min-height=\"300\" />\n";
            case "select" -> {
                if (isDynamic) {
                    yield "    <el-select v-model=\"formData." + field + "\" placeholder=\"" + placeholder + "\" style=\"width:100%;\"" + disabledAttr + " clearable filterable>\n"
                        + "      <el-option v-for=\"opt in " + optsVar + "\" :key=\"opt['" + valueField + "']\" :label=\"opt['" + labelField + "']\" :value=\"opt['" + valueField + "']\" />\n"
                        + "    </el-select>\n";
                }
                JSONArray options = item.getJSONArray("optionsArray");
                if (options == null) {
                    options = item.getJSONArray("options");
                }
                StringBuilder opts = new StringBuilder();
                if (options != null && !options.isEmpty()) {
                    for (int i = 0; i < options.size(); i++) {
                        JSONObject opt = options.getJSONObject(i);
                        opts.append("<el-option label=\"").append(opt.getString("label")).append("\" value=\"").append(opt.getString("value")).append("\" />");
                    }
                } else {
                    opts.append("<el-option label=\"选项1\" value=\"1\" />");
                }
                yield "    <el-select v-model=\"formData." + field + "\" placeholder=\"" + placeholder + "\" style=\"width:100%;\"" + disabledAttr + " clearable>" + opts + "</el-select>\n";
            }
            case "radio" -> {
                if (isDynamic) {
                    yield "    <el-radio-group v-model=\"formData." + field + "\"" + disabledAttr + ">\n"
                        + "      <el-radio v-for=\"opt in " + optsVar + "\" :key=\"opt['" + valueField + "']\" :label=\"opt['" + valueField + "']\">{{ opt['" + labelField + "'] }}</el-radio>\n"
                        + "    </el-radio-group>\n";
                }
                JSONArray options = item.getJSONArray("optionsArray");
                if (options == null) {
                    options = item.getJSONArray("options");
                }
                StringBuilder opts = new StringBuilder();
                if (options != null && !options.isEmpty()) {
                    for (int i = 0; i < options.size(); i++) {
                        JSONObject opt = options.getJSONObject(i);
                        opts.append("<el-radio label=\"").append(opt.getString("value")).append("\">").append(opt.getString("label")).append("</el-radio>");
                    }
                } else {
                    opts.append("<el-radio label=\"1\">选项一</el-radio><el-radio label=\"2\">选项二</el-radio>");
                }
                yield "    <el-radio-group v-model=\"formData." + field + "\"" + disabledAttr + ">" + opts + "</el-radio-group>\n";
            }
            case "checkbox", "checkbox-group" -> {
                if (isDynamic) {
                    yield "    <el-checkbox-group v-model=\"formData." + field + "\"" + disabledAttr + ">\n"
                        + "      <el-checkbox v-for=\"opt in " + optsVar + "\" :key=\"opt['" + valueField + "']\" :label=\"opt['" + valueField + "']\">{{ opt['" + labelField + "'] }}</el-checkbox>\n"
                        + "    </el-checkbox-group>\n";
                }
                JSONArray options = item.getJSONArray("optionsArray");
                if (options == null) {
                    options = item.getJSONArray("options");
                }
                StringBuilder opts = new StringBuilder();
                if (options != null && !options.isEmpty()) {
                    for (int i = 0; i < options.size(); i++) {
                        JSONObject opt = options.getJSONObject(i);
                        opts.append("<el-checkbox label=\"").append(opt.getString("value")).append("\">").append(opt.getString("label")).append("</el-checkbox>");
                    }
                } else {
                    opts.append("<el-checkbox label=\"1\">选项一</el-checkbox>");
                }
                yield "    <el-checkbox-group v-model=\"formData." + field + "\"" + disabledAttr + ">" + opts + "</el-checkbox-group>\n";
            }
            case "cascader" -> {
                if (isDynamic) {
                    yield "    <el-cascader v-model=\"formData." + field + "\" :options=\"" + optsVar + "\" :props=\"{ value: '" + valueField + "', label: '" + labelField + "', children: '" + childrenField + "', emitPath: false, checkStrictly: true }\" placeholder=\"" + placeholder + "\" style=\"width:100%;\" clearable filterable" + disabledAttr + " />\n";
                }
                yield "    <el-cascader v-model=\"formData." + field + "\" placeholder=\"" + placeholder + "\" style=\"width:100%;\"" + disabledAttr + " />\n";
            }
            case "switch" -> "    <el-switch v-model=\"formData." + field + "\"" + disabledAttr + " />\n";
            case "rate" -> {
                int max = props != null && props.getIntValue("max", 5) > 0 ? props.getIntValue("max", 5) : 5;
                boolean allowHalf = props != null && props.getBooleanValue("allowHalf", false);
                boolean showScore = props != null && props.getBooleanValue("showScore", false);
                boolean showText = props != null && props.getBooleanValue("showText", false);
                StringBuilder rateSb = new StringBuilder("    <el-rate v-model=\"formData.").append(field).append("\"");
                if (max != 5) rateSb.append(" :max=\"").append(max).append("\"");
                if (allowHalf) rateSb.append(" allow-half");
                if (showScore) rateSb.append(" show-score");
                if (showText) rateSb.append(" show-text");
                rateSb.append(disabledAttr).append(" />\n");
                yield rateSb.toString();
            }
            case "slider" -> "    <el-slider v-model=\"formData." + field + "\"" + disabledAttr + " />\n";
            case "color-picker" -> "    <el-color-picker v-model=\"formData." + field + "\"" + disabledAttr + " />\n";
            case "progress" -> "    <el-progress :percentage=\"Number(formData." + field + " || 0)\" style=\"width:100%;\" />\n";
            case "keywords" -> "    <el-input v-model=\"formData." + field + "\" placeholder=\"" + placeholder + "\"" + disabledAttr + " clearable />\n";
            case "captcha" -> "    <el-input v-model=\"formData." + field + "\" placeholder=\"" + placeholder + "\"" + disabledAttr + " clearable />\n";
            case "autonumber" -> "    <el-input v-model=\"formData." + field + "\" placeholder=\"系统按规则自动生成\" disabled readonly />\n";
            case "formula" -> "    <el-input v-model=\"formData." + field + "\" placeholder=\"公式自动计算\" readonly />\n";
            case "sign" -> "    <el-input v-model=\"formData." + field + "\" placeholder=\"请完成电子签名\"" + disabledAttr + " />\n";
            case "transfer" -> {
                if (isDynamic) {
                    yield "    <el-transfer v-model=\"formData." + field + "\" :data=\"" + optsVar + "\" :props=\"{ key: '" + valueField + "', label: '" + labelField + "' }\" />\n";
                }
                yield "    <el-transfer v-model=\"formData." + field + "\" :data=\"[]\" />\n";
            }
            case "date", "date-picker" -> "    <el-date-picker v-model=\"formData." + field + "\" type=\"date\" value-format=\"YYYY-MM-DD\" placeholder=\"选择日期\" style=\"width:100%;\"" + disabledAttr + " />\n";
            case "datetime" -> "    <el-date-picker v-model=\"formData." + field + "\" type=\"datetime\" value-format=\"YYYY-MM-DD HH:mm:ss\" placeholder=\"选择日期时间\" style=\"width:100%;\"" + disabledAttr + " />\n";
            case "time", "time-picker" -> "    <el-time-picker v-model=\"formData." + field + "\" value-format=\"HH:mm:ss\" placeholder=\"选择时间\" style=\"width:100%;\"" + disabledAttr + " />\n";
            case "time-select" -> "    <el-time-select v-model=\"formData." + field + "\" placeholder=\"选择时间点\" style=\"width:100%;\"" + disabledAttr + " />\n";
            case "file", "files", "upload" -> "    <file-upload v-model=\"formData." + field + "\"" + disabledAttr + " />\n";
            case "img", "imgs", "image-upload" -> "    <image-upload v-model=\"formData." + field + "\"" + disabledAttr + " />\n";
            case "audio" -> "    <audio-upload v-model=\"formData." + field + "\"" + disabledAttr + " />\n";
            case "video" -> "    <video-upload v-model=\"formData." + field + "\"" + disabledAttr + " />\n";
            case "input-relate", "relate" -> "    <RelatedField v-model=\"formData." + field + "\" table-name=\"" + currentTable + "\" column-name=\"" + field + "\" placeholder=\"" + placeholder + "\"" + disabledAttr + " />\n";
            case "relate-user" -> "    <RelatedField v-model=\"formData." + field + "\" table-name=\"" + currentTable + "\" column-name=\"" + field + "\" dialog-type=\"select\" show-type=\"title\" placeholder=\"请选择用户\"" + disabledAttr + " />\n";
            case "relate-dept" -> {
                if (jsCode != null && !jsCode.toString().contains("deptOptions")) {
                    jsCode.append("const deptOptions = ref([]);\n")
                          .append("const getDeptTreeData = async () => {\n")
                          .append("  try {\n")
                          .append("    const res = await request({ url: '/system/user/deptTree', method: 'get' });\n")
                          .append("    deptOptions.value = res.data || [];\n")
                          .append("  } catch (e) {\n")
                          .append("    console.error('加载部门树数据异常:', e);\n")
                          .append("  }\n")
                          .append("};\n")
                          .append("getDeptTreeData();\n\n");
                }
                yield "    <el-cascader v-model=\"formData." + field + "\" :options=\"deptOptions\" :props=\"{ value: 'id', label: 'label', children: 'children', emitPath: false, checkStrictly: true }\" placeholder=\"请选择部门\" style=\"width:100%;\" clearable filterable" + disabledAttr + " />\n";
            }
            case "city", "city-select" -> "    <city-select v-model=\"formData." + field + "\" placeholder=\"请选择城市\"" + disabledAttr + " />\n";
            case "map" -> {
                String mapMode = "path".equalsIgnoreCase(item.getString("options"))
                        || (props != null && "path".equalsIgnoreCase(props.getString("mode"))) ? "path" : "picker";
                yield "    <map-select v-model=\"formData." + field + "\" mode=\"" + mapMode + "\" placeholder=\"请选择地图坐标\"" + disabledAttr + " />\n";
            }
            default -> "    <el-input v-model=\"formData." + field + "\" placeholder=\"" + placeholder + "\"" + disabledAttr + " />\n";
        };
    }
}
