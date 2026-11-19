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

        StringBuilder sb = new StringBuilder();
        sb.append("<div class=\"chart-container col-").append(w).append("\" style=\"height:").append(h).append("px;\">\n");
        sb.append("  <v-chart class=\"echart-view\" :option=\"chartOption_").append(item.getString("i")).append("\" autoresize />\n");
        sb.append("</div>\n");

        if (jsCode != null) {
            jsCode.append("  const chartOption_").append(item.getString("i")).append(" = ref({\n")
                    .append("    title: { text: '").append(item.getString("nameDisplay") != null ? item.getString("nameDisplay") : "图表").append("' },\n")
                    .append("    tooltip: { trigger: 'axis' },\n")
                    .append("    xAxis: { type: 'category', data: ['一月', '二月', '三月', '四月'] },\n")
                    .append("    yAxis: { type: 'value' },\n")
                    .append("    series: [{ data: [120, 200, 150, 80], type: 'bar' }]\n")
                    .append("  });\n");
        }
        return sb.toString();
    }
}
