package com.huidiandian.ai.service.lowcode.helper;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;

/**
 * 步骤 2.2 仅保留图表/统计数据服务 JSON 子集。
 */
public final class LowcodeChartStatsJsonFilter {

    private LowcodeChartStatsJsonFilter() {
    }

    public static String filterChartStatsServicesJson(String jsonText) {
        if (StringUtils.isEmpty(jsonText) || "[]".equals(jsonText.trim())) {
            return "[]";
        }
        try {
            JSONArray arr = JSON.parseArray(jsonText);
            if (arr == null || arr.isEmpty()) {
                return "[]";
            }
            JSONArray filtered = new JSONArray();
            for (int i = 0; i < arr.size(); i++) {
                Object item = arr.get(i);
                if (!(item instanceof JSONObject obj)) {
                    continue;
                }
                String code = obj.getString("serviceCode");
                if (code == null) {
                    code = obj.getString("code");
                }
                if (isChartOrStatsService(code)) {
                    filtered.add(obj);
                }
            }
            return filtered.isEmpty() ? "[]" : filtered.toJSONString();
        } catch (Exception e) {
            return "[]";
        }
    }

    private static boolean isChartOrStatsService(String serviceCode) {
        if (StringUtils.isEmpty(serviceCode)) {
            return false;
        }
        String lower = serviceCode.toLowerCase();
        return lower.startsWith("api_chart_") || lower.startsWith("api_stats_");
    }
}
