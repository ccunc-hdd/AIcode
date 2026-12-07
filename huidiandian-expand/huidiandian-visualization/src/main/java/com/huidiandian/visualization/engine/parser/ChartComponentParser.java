package com.huidiandian.visualization.engine.parser;

import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;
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
            "echarts", "barchart", "linechart", "piechart", "gaugechart", "radarchart", "radar", "scatterchart", "scatter"
    );

    @Override
    public boolean supports(String displayType) {
        return displayType != null && CHART_TYPES.contains(displayType.toLowerCase());
    }

    @Override
    public String parseToHtml(JSONObject item, StringBuilder jsCode, JSONObject config, List<ModelFieldVO> columns) {
        String rawId = item.getString("id");
        if (StringUtils.isEmpty(rawId)) {
            rawId = item.getString("i");
        }
        if (StringUtils.isEmpty(rawId)) {
            rawId = "chart_" + (System.currentTimeMillis() % 100000);
        }
        String chartId = rawId.replaceAll("[^a-zA-Z0-9_]", "_");
        if (Character.isDigit(chartId.charAt(0))) {
            chartId = "c_" + chartId;
        }

        int span = item.getIntValue("span", 0);
        int w = item.getIntValue("w", 12);
        if (span <= 0) {
            span = (w > 0 && w <= 24) ? w : 12;
        }
        int h = item.getIntValue("h", 6) * 45;
        if (h < 260) {
            h = 260;
        }

        JSONObject props = item.getJSONObject("props");
        String serviceCode = props != null ? props.getString("serviceCode") : null;
        String title = props != null && props.getString("title") != null ? props.getString("title") : (item.getString("nameDisplay") != null ? item.getString("nameDisplay") : "业务统计图表");
        String displayType = item.getString("displayType") != null ? item.getString("displayType").toLowerCase() : "barchart";
        String chartType = "bar";
        if ("linechart".equals(displayType)) {
            chartType = "line";
        } else if ("piechart".equals(displayType)) {
            chartType = "pie";
        } else if ("radarchart".equals(displayType) || "radar".equals(displayType)) {
            chartType = "radar";
        } else if ("scatterchart".equals(displayType) || "scatter".equals(displayType)) {
            chartType = "scatter";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("<el-col :span=\"").append(span).append("\" class=\"col-").append(w).append("\" style=\"margin-bottom: 16px;\">\n");

        // 若绑定了数据服务，输出声明式低代码动态图表组件
        if (serviceCode != null && !serviceCode.trim().isEmpty()) {
            sb.append("  <div class=\"chart-container\" style=\"background:#fff;border-radius:8px;padding:12px;border:1px solid #e2e8f0;box-sizing:border-box;overflow:hidden;\">\n");
            sb.append("    <lc-chart\n");
            sb.append("      service-code=\"").append(serviceCode.trim()).append("\"\n");
            sb.append("      chart-type=\"").append(chartType).append("\"\n");
            sb.append("      chart-title=\"").append(title).append("\"\n");
            sb.append("      height=\"").append(h).append("px\"\n");
            sb.append("      :custom-style=\"{ background: 'transparent', border: 'none', borderRadius: '0', boxShadow: 'none', padding: '0', width: '100%' }\"\n");
            sb.append("    />\n");
            sb.append("  </div>\n");
        } else {
            // 未绑定时输出基础视图与演示配置
            String optVar = "chartOption_" + chartId;
            sb.append("  <div class=\"chart-container\" style=\"background:#fff;border-radius:8px;padding:12px;border:1px solid #e2e8f0;box-shadow:0 1px 4px rgba(0,0,0,0.05);\">\n");
            sb.append("    <div style=\"font-weight:600;font-size:14px;color:#1e293b;margin-bottom:8px;\">").append(title).append("</div>\n");
            sb.append("    <v-chart class=\"echart-view\" :option=\"").append(optVar).append("\" style=\"height:").append(h).append("px;width:100%;\" autoresize />\n");
            sb.append("  </div>\n");

            if (jsCode != null) {
                if ("pie".equals(chartType)) {
                    jsCode.append("const ").append(optVar).append(" = ref({\n")
                            .append("  tooltip: { trigger: 'item' },\n")
                            .append("  legend: { bottom: '0', left: 'center' },\n")
                            .append("  series: [{\n")
                            .append("    name: '").append(title).append("',\n")
                            .append("    type: 'pie',\n")
                            .append("    radius: ['40%', '70%'],\n")
                            .append("    avoidLabelOverlap: false,\n")
                            .append("    itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },\n")
                            .append("    data: [\n")
                            .append("      { value: 42, name: '专业技术' },\n")
                            .append("      { value: 28, name: '管理技能' },\n")
                            .append("      { value: 18, name: '安全合规' },\n")
                            .append("      { value: 12, name: '新员工入职' }\n")
                            .append("    ]\n")
                            .append("  }]\n")
                            .append("});\n");
                } else if ("line".equals(chartType)) {
                    jsCode.append("const ").append(optVar).append(" = ref({\n")
                            .append("  tooltip: { trigger: 'axis' },\n")
                            .append("  grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },\n")
                            .append("  xAxis: { type: 'category', boundaryGap: false, data: ['1月', '2月', '3月', '4月', '5月', '6月', '7月', '8月', '9月', '10月', '11月', '12月'] },\n")
                            .append("  yAxis: { type: 'value' },\n")
                            .append("  series: [{\n")
                            .append("    name: '计划实施数',\n")
                            .append("    type: 'line',\n")
                            .append("    smooth: true,\n")
                            .append("    areaStyle: { opacity: 0.2 },\n")
                            .append("    data: [12, 18, 25, 34, 42, 38, 29, 35, 46, 52, 48, 60]\n")
                            .append("  }]\n")
                            .append("});\n");
                } else {
                    jsCode.append("const ").append(optVar).append(" = ref({\n")
                            .append("  tooltip: { trigger: 'axis' },\n")
                            .append("  grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },\n")
                            .append("  xAxis: { type: 'category', data: ['技术研发部', '生产运营部', '市场营销部', '人力资源部', '质量安全部'] },\n")
                            .append("  yAxis: { type: 'value' },\n")
                            .append("  series: [{\n")
                            .append("    name: '培训期数',\n")
                            .append("    type: 'bar',\n")
                            .append("    barWidth: '40%',\n")
                            .append("    data: [26, 35, 18, 14, 22]\n")
                            .append("  }]\n")
                            .append("});\n");
                }
            }
        }
        sb.append("</el-col>\n");
        return sb.toString();
    }
}
