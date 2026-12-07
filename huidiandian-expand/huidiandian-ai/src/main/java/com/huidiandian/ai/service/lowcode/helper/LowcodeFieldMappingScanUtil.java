package com.huidiandian.ai.service.lowcode.helper;

import java.util.LinkedHashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.huidiandian.common.utils.StringUtils;

/**
 * 字段映射路径扫描与 UI 专用字段识别（无 Spring 依赖，供各组件复用以避免循环引用）。
 */
public final class LowcodeFieldMappingScanUtil {

    private static final Pattern TABLE_COLUMN_PROP = Pattern.compile("<el-table-column[^>]+prop=\"([^\"]+)\"");
    private static final Pattern FORM_VMODEL = Pattern.compile(
            "v-model=\"(queryParams|form|advancedParams)\\.([a-zA-Z0-9_]+)\"");
    private static final Pattern UI_ONLY_PATH = Pattern.compile(
            "^(?:queryParams|form|advancedParams)\\.[a-z0-9_]*(?:_date_range|_time_range|_range|_date_start|_date_end|_time_start|_time_end|_range_start|_range_end|daterange|dateRange)$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern UI_ONLY_STATS_PATH = Pattern.compile(
            "^(?:stage|stats|chart|metric|stageCard)\\.[a-zA-Z0-9_]+$");
    /** 工作门户页：阶段角标/图表/指标卡等由 api_stats_* 服务回填，非物理列 */
    private static final Pattern UI_ONLY_PORTAL_STATS_PATH = Pattern.compile(
            "^(?:stageCounts|recentApplicationCount|statsChart|deptProgress|stepDuration)\\.[a-zA-Z0-9_]+$");
    private static final Pattern UI_ONLY_COUNT_SUFFIX = Pattern.compile("^[a-zA-Z0-9_]+\\.count$");
    /** LLM 自造的列表 ref 路径（如 todoList.person_name），非模板 v-model/row 绑定 */
    private static final Pattern INVENTED_LIST_REF_PATH = Pattern.compile(
            "^[a-z][a-zA-Z0-9]*List\\.[a-zA-Z0-9_]+$");

    private LowcodeFieldMappingScanUtil() {
    }

    public static boolean isUiOnlyMappingPath(String path) {
        if (StringUtils.isEmpty(path)) {
            return false;
        }
        return UI_ONLY_PATH.matcher(path).matches()
                || UI_ONLY_STATS_PATH.matcher(path).matches()
                || UI_ONLY_PORTAL_STATS_PATH.matcher(path).matches()
                || UI_ONLY_COUNT_SUFFIX.matcher(path).matches();
    }

    /**
     * 判断是否为 LLM 自造的列表 ref 路径（工作门户页常见，物理列须来自附录 B 而非英文名）。
     */
    public static boolean isInventedListRefPath(String path) {
        return StringUtils.isNotEmpty(path) && INVENTED_LIST_REF_PATH.matcher(path).matches();
    }

    public static LinkedHashSet<String> collectFieldMappingPaths(String vueSource) {
        LinkedHashSet<String> paths = new LinkedHashSet<>();
        if (StringUtils.isEmpty(vueSource)) {
            return paths;
        }
        Matcher vmodelMatcher = FORM_VMODEL.matcher(vueSource);
        while (vmodelMatcher.find()) {
            paths.add(vmodelMatcher.group(1) + "." + vmodelMatcher.group(2));
        }
        Matcher tablePropMatcher = TABLE_COLUMN_PROP.matcher(vueSource);
        while (tablePropMatcher.find()) {
            String prop = tablePropMatcher.group(1);
            if (!isSkippableListProp(prop)) {
                paths.add("row." + prop);
            }
        }
        return paths;
    }

    public static boolean isSkippableListProp(String prop) {
        return "id".equals(prop) || prop.endsWith("_action");
    }
}
