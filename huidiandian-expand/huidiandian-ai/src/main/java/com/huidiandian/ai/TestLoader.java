package com.huidiandian.ai;

import java.util.regex.Matcher;
import java.util.regex.Pattern;


public class TestLoader {
    public static void main(String[] args) {
        String source = "<!-- LC_DYNAMIC_START: field_nrfb_lanmu -->\n" +
                "                <el-form-item label=\"内容栏目\" prop=\"nrfb_lanmu\" data-lc-type=\"relate\" data-lc-table=\"lc_nrfb\" data-lc-desc=\"内容栏目\">\n" +
                "                  <span v-if=\"isReadOnly\">{{ getLabel(nrfbLanmuOptions, form.nrfb_lanmu) }}</span>\n" +
                "              <el-select v-else v-model=\"form.nrfb_lanmu\" placeholder=\"请选择内容栏目\" style=\"width: 100%\">\n" +
                "                <el-option v-for=\"item in nrfbLanmuOptions\" :key=\"item.id\" :label=\"item.name\" :value=\"item.id\" />\n" +
                "              </el-select>\n" +
                "                </el-form-item>";
        String rawField = "nrfb_lanmu";
        String physicalField = "nrfb_lanmu";
        String tableName = "lc_nrfb";

        boolean res = isRelateOrSystemUserDeptField(source, rawField, physicalField, tableName);
        System.out.println("isRelateOrSystemUserDeptField output: " + res);
    }

    private static boolean isRelateOrSystemUserDeptField(String source, String rawField, String physicalField, String tableName) {
        for (String field : new String[] { rawField, physicalField }) {
            if (field == null || field.isEmpty()) {
                continue;
            }
            
            Pattern relatePattern = Pattern.compile(
                    "data-lc-type=\"relate\"[\\s\\S]{0,400}?v-model=\"(?:queryParams|form|advancedParams)\\." + Pattern.quote(field) + "\""
                    + "|v-model=\"(?:queryParams|form|advancedParams)\\." + Pattern.quote(field) + "\"[\\s\\S]{0,400}?data-lc-type=\"relate\"",
                    Pattern.CASE_INSENSITIVE);
            Matcher matcher = relatePattern.matcher(source);
            boolean isTrueRelateField = false;
            while (matcher.find()) {
                String matchSegment = matcher.group();
                Matcher tableMatcher = Pattern.compile("data-lc-table=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE).matcher(matchSegment);
                if (tableMatcher.find()) {
                    String refTable = tableMatcher.group(1);
                    if (tableName != null && !tableName.isEmpty() && refTable.equalsIgnoreCase(tableName)) {
                        continue;
                    }
                }
                isTrueRelateField = true;
                break;
            }
            if (isTrueRelateField) {
                return true;
            }

            Pattern sysTableNear = Pattern.compile(
                    "v-model=\"(?:queryParams|form|advancedParams)\\." + Pattern.quote(field) + "\"[\\s\\S]{0,400}?data-lc-table=\"(?:sys_dept|sys_user)\"",
                    Pattern.CASE_INSENSITIVE);
            if (sysTableNear.matcher(source).find()) {
                return true;
            }
            Pattern sysTableNear2 = Pattern.compile(
                    "data-lc-table=\"(?:sys_dept|sys_user)\"[\\s\\S]{0,400}?v-model=\"(?:queryParams|form|advancedParams)\\." + Pattern.quote(field) + "\"",
                    Pattern.CASE_INSENSITIVE);
            if (sysTableNear2.matcher(source).find()) {
                return true;
            }
        }
        return false;
    }
}
