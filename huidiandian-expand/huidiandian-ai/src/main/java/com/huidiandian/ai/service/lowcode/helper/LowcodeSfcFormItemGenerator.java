package com.huidiandian.ai.service.lowcode.helper;

import java.util.Set;

import org.springframework.stereotype.Component;

import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcModelColumn;

/**
 * 按 sfc-generator/mapping/pc-element.js 规则生成表单项 HTML。
 */
@Component
public class LowcodeSfcFormItemGenerator {

    private static final Set<String> FULL_ROW_TYPES = Set.of(
            "textarea", "upload", "image-upload", "editor", "code-editor", "transfer", "map");

    private static final Set<String> SELECT_TYPES = Set.of(
            "select", "cascader", "checkbox", "radio", "tree-select", "transfer", "checkbox-group", "dept");

    public String buildFormItemHtml(SysLcModelColumn col, String tableName, Integer spanOverride) {
        int span = resolveSpan(col, spanOverride);
        String label = StringUtils.isNotEmpty(col.getColumnComment()) ? col.getColumnComment() : col.getColumnName();
        String inner = mapToElementTag(col, tableName);
        return "          <el-col :span=\"" + span + "\">\n"
                + "            <el-form-item label=\"" + escapeAttr(label) + "\" prop=\"" + col.getColumnName() + "\">\n"
                + "              " + inner + "\n"
                + "            </el-form-item>\n"
                + "          </el-col>";
    }

    public String buildLcDynamicFormItemBlock(String markerId, SysLcModelColumn col, String tableName,
            Integer spanOverride) {
        String label = StringUtils.isNotEmpty(col.getColumnComment()) ? col.getColumnComment() : col.getColumnName();
        String inner = mapToElementTag(col, tableName);
        String blockId = StringUtils.isNotEmpty(markerId) ? markerId : "relate_" + col.getColumnName();
        String lcType = isSelectType(col.getComponentType()) ? "options" : "field";
        return "<!-- LC_DYNAMIC_START: " + blockId + " -->\n"
                + "                <el-form-item label=\"" + escapeAttr(label) + "\" prop=\"" + col.getColumnName()
                + "\" data-lc-type=\"" + lcType + "\" data-lc-table=\"" + tableName + "\" data-lc-desc=\""
                + escapeAttr(label) + "\">\n"
                + "                  " + inner + "\n"
                + "                </el-form-item>\n"
                + "                <!-- LC_DYNAMIC_END -->";
    }

    /**
     * 模型列元数据缺失时的兜底控件（保证 SFC_FIELD 占位符仍被替换为可编译组件）。
     */
    public String mapToFallbackElementTag(String columnName, String tableName) {
        String value = "form." + columnName;
        String prop = "v-model=\"" + value + "\"";
        return readWriteSpan(value, "<el-input v-else " + prop + " placeholder=\"请输入\" />");
    }

    public String mapToElementTag(SysLcModelColumn col, String tableName) {
        String component = StringUtils.isNotEmpty(col.getComponentType()) ? col.getComponentType() : "input";
        String prop = "v-model=\"form." + col.getColumnName() + "\"";
        String value = "form." + col.getColumnName();
        String comment = StringUtils.isNotEmpty(col.getColumnComment()) ? col.getColumnComment() : col.getColumnName();
        String optionsVar = LowcodeVueTextUtil.toCamelCase(col.getColumnName()) + "Options";
        return switch (component) {
            case "textarea" -> readWriteSpan(value,
                    "<el-input v-else type=\"textarea\" " + prop + " :rows=\"3\" placeholder=\"请输入" + comment + "\" />");
            case "input-number" -> readWriteSpan(value,
                    "<el-input-number v-else " + prop + " placeholder=\"请输入" + comment + "\" />");
            case "select" -> selectLike(col, prop, value, comment, "el-select", "el-option");
            case "cascader" -> selectLike(col, prop, value, comment, "el-cascader",
                    ":options=\"" + optionsVar + "\" :props=\"{ label: 'name', value: 'id', children: 'children', emitPath: false }\"");
            case "tree-select" -> selectLike(col, prop, value, comment, "el-tree-select",
                    ":data=\"" + optionsVar + "\" :props=\"{ label: 'name', value: 'id', children: 'children' }\"");
            case "radio" -> "<span v-if=\"isReadOnly\">{{ getLabel(" + optionsVar
                    + ", " + value + ") }}</span>\n"
                    + "              <el-radio-group v-else " + prop + ">\n"
                    + "                <el-radio v-for=\"item in " + optionsVar
                    + "\" :key=\"item.id\" :label=\"item.id\">{{ item.name }}</el-radio>\n"
                    + "              </el-radio-group>";
            case "checkbox" -> "<el-checkbox " + prop + " label=\"" + escapeAttr(comment) + "\" :disabled=\"isReadOnly\" />";
            case "checkbox-group" -> selectLike(col, prop, value, comment, "el-checkbox-group",
                    "<el-checkbox v-for=\"item in " + optionsVar
                            + "\" :key=\"item.id\" :label=\"item.id\">{{ item.name }}</el-checkbox>");
            case "switch" -> "<el-switch " + prop + " :disabled=\"isReadOnly\" />";
            case "date-picker" -> readWriteSpan(value,
                    "<el-date-picker v-else " + prop + " type=\"date\" placeholder=\"选择日期\" style=\"width: 100%\" />");
            case "time-picker" -> readWriteSpan(value,
                    "<el-time-picker v-else " + prop + " placeholder=\"选择时间\" style=\"width: 100%\" />");
            case "time-select" -> readWriteSpan(value,
                    "<el-time-select v-else " + prop + " placeholder=\"选择时间\" style=\"width: 100%\" />");
            case "rate" -> "<el-rate " + prop + " :disabled=\"isReadOnly\" />";
            case "slider" -> "<el-slider " + prop + " :disabled=\"isReadOnly\" />";
            case "color-picker" -> "<el-color-picker " + prop + " :disabled=\"isReadOnly\" />";
            case "transfer" -> "<div v-if=\"isReadOnly\">{{ getLabel(" + optionsVar + ", " + value
                    + ") }}</div>\n              <el-transfer v-else " + prop + " :data=\"" + optionsVar
                    + "\" :props=\"{ label: 'name', key: 'id' }\" />";
            case "editor" -> "<div v-if=\"isReadOnly\" v-html=\"" + value
                    + "\" class=\"editor-content-view\"></div>\n              <Editor v-else " + prop + " :min-height=\"500\" />";
            case "code-editor" -> "<MonacoEditor " + prop + " language=\"javascript\" height=\"500px\" :read-only=\"isReadOnly\" />";
            case "input-relate" -> buildRelatedField(col, tableName, prop, comment);
            case "relate-user" -> buildRelatedField(col, tableName, prop, comment);
            case "image-upload" -> "<image-upload " + prop + " :action=\"getUploadAction('" + tableName
                    + "')\" :disabled=\"isReadOnly\" />";
            case "audio" -> "<audio-upload " + prop + " :action=\"getUploadAction('" + tableName
                    + "')\" :disabled=\"isReadOnly\" />";
            case "video" -> "<video-upload " + prop + " :action=\"getUploadAction('" + tableName
                    + "')\" :disabled=\"isReadOnly\" />";
            case "upload" -> "<file-upload " + prop + " :action=\"getUploadAction('" + tableName
                    + "')\" :disabled=\"isReadOnly\" />";
            case "city-select" -> "<city-select " + prop + " placeholder=\"请选择" + comment + "\" :disabled=\"isReadOnly\" />";
            case "relate-dept" -> "<span v-if=\"isReadOnly\">{{ getLabel(" + optionsVar + ", " + value
                    + ") }}</span>\n              <el-cascader v-else " + prop + " :options=\"" + optionsVar
                    + "\" :props=\"{ label: 'label', value: 'id', children: 'children', emitPath: false }\" placeholder=\"请选择"
                    + comment + "\" style=\"width: 100%\" />";
            case "map" -> "<map-select " + prop + " placeholder=\"请选择" + comment + "\" :disabled=\"isReadOnly\" />";
            default -> readWriteSpan(value, "<el-input v-else " + prop + " placeholder=\"请输入" + comment + "\" />");
        };
    }

    public boolean isSelectType(String componentType) {
        return SELECT_TYPES.contains(componentType);
    }

    private int resolveSpan(SysLcModelColumn col, Integer spanOverride) {
        if (spanOverride != null && spanOverride > 0) {
            return spanOverride;
        }
        String componentType = col.getComponentType();
        return FULL_ROW_TYPES.contains(componentType) ? 24 : 12;
    }

    private String buildRelatedField(SysLcModelColumn col, String tableName, String prop, String comment) {
        String dialogType = StringUtils.isNotEmpty(col.getRelateType()) ? col.getRelateType() : "select";
        String showType = "select".equals(dialogType) ? "title" : "table";
        return "<RelatedField " + prop + " table-name=\"" + tableName + "\" column-name=\"" + col.getColumnName()
                + "\" dialog-type=\"" + dialogType + "\" show-type=\"" + showType + "\" placeholder=\"请选择"
                + comment + "\" :disabled=\"isReadOnly\" />";
    }

    private String selectLike(SysLcModelColumn col, String prop, String value, String comment,
            String tag, String innerTemplate) {
        String optionsVar = LowcodeVueTextUtil.toCamelCase(col.getColumnName()) + "Options";
        if ("el-select".equals(tag)) {
            return "<span v-if=\"isReadOnly\">{{ getLabel(" + optionsVar + ", " + value + ") }}</span>\n"
                    + "              <el-select v-else " + prop + " placeholder=\"请选择" + comment + "\" style=\"width: 100%\">\n"
                    + "                <el-option v-for=\"item in " + optionsVar
                    + "\" :key=\"item.id\" :label=\"item.name\" :value=\"item.id\" />\n"
                    + "              </el-select>";
        }
        if ("el-checkbox-group".equals(tag)) {
            return "<span v-if=\"isReadOnly\">{{ getLabel(" + optionsVar + ", " + value + ") }}</span>\n"
                    + "              <el-checkbox-group v-else " + prop + ">\n                "
                    + innerTemplate + "\n              </el-checkbox-group>";
        }
        return "<span v-if=\"isReadOnly\">{{ getLabel(" + optionsVar + ", " + value + ") }}</span>\n"
                + "              <" + tag + " v-else " + prop + " " + innerTemplate + " placeholder=\"请选择" + comment
                + "\" style=\"width: 100%\" />";
    }

    private String readWriteSpan(String value, String editTag) {
        return "<span v-if=\"isReadOnly\">{{ " + value + " }}</span>\n              " + editTag;
    }

    private String escapeAttr(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("\"", "&quot;");
    }
}
