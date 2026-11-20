package com.huidiandian.visualization.engine.parser;

import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.visualization.domain.vo.ModelFieldVO;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

/**
 * 图表类组件解析器（各类 ECharts 图表控件）
 *
 * @author huidiandian
 * @date 2026-11-20
 */
@Component
public class ChartComponentParser implements IComponentParser {

    private static final List<String> CHART_TYPES = Arrays.asList(
            "echarts", "barchart", "linechart", "piechart", "gaugechart", "radarchart"
    );

    @Override
    public boolean supports(String displayType) {
        return displayType != null && CHART_TYPES.contains(displayType.toLowerCase());
    }

    @Override
    public String parseToHtml(JSONObject item, StringBuilder jsCode, JSONObject config, List<ModelFieldVO> columns) {
        String chartId = "chart_" + item.getString("i");
        int w = item.getIntValue("w", 12);
        int h = item.getIntValue("h", 6) * 30;

        JSONObject props = item.getJSONObject("props");
        String serviceCode = props != null ? props.getString("serviceCode") : null;
        String title = props != null && props.getString("title") != null ? props.getString("title") : (item.getString("nameDisplay") != null ? item.getString("nameDisplay") : "业务统计图表");
        String displayType = item.getString("displayType") != null ? item.getString("displayType").toLowerCase() : "barchart";
        String chartType = "bar";
        if ("linechart".equals(displayType)) {
            chartType = "line";
        } else if ("piechart".equals(displayType)) {
            chartType = "pie";
        }

        StringBuilder sb = new StringBuilder();
        // 若绑定了数据服务，输出声明式低代码动态图表组件
        if (serviceCode != null && !serviceCode.trim().isEmpty()) {
            sb.append("<div class=\"chart-container col-").append(w).append("\" style=\"margin-bottom: 16px;\">\n");
            sb.append("  <lc-chart\n");
            sb.append("    service-code=\"").append(serviceCode.trim()).append("\"\n");
            sb.append("    chart-type=\"").append(chartType).append("\"\n");
            sb.append("    chart-title=\"").append(title).append("\"\n");
            sb.append("    height=\"").append(h).append("px\"\n");
            sb.append("  />\n");
            sb.append("</div>\n");
        } else {
            // 未绑定时输出基础视图与演示配置
            sb.append("<div class=\"chart-container col-").append(w).append("\" style=\"height:").append(h).append("px;\">\n");
            sb.append("  <v-chart class=\"echart-view\" :option=\"chartOption_").append(item.getString("i")).append("\" autoresize />\n");
            sb.append("</div>\n");

            if (jsCode != null) {
                jsCode.append("  const chartOption_").append(item.getString("i")).append(" = ref({\n")
                        .append("    title: { text: '").append(title).append("' },\n")
                        .append("    tooltip: { trigger: 'axis' },\n")
                        .append("    xAxis: { type: 'category', data: ['一月', '二月', '三月', '四月'] },\n")
                        .append("    yAxis: { type: 'value' },\n")
                        .append("    series: [{ data: [120, 200, 150, 80], type: '").append(chartType).append("' }]\n")
                        .append("  });\n");
            }
        }
        return sb.toString();
    }
}
