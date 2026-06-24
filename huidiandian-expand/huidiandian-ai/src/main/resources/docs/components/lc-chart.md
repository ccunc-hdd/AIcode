### LcChart (低代码数据图表组件)
- **作用**：根据 SQL 数据服务返回的数据，渲染为折线图、柱状图、饼图等常见 ECharts 图表。
- **属性**：
  - `service-code` (String, 必填): 数据服务编码（如 'api_chart_xxx'）。
  - `chart-type` (String, 默认 'line'): 图表类型（line: 折线图, bar: 柱状图, pie: 饼图）。
  - `chart-title` (String): 图表顶部主标题。
  - `height` (String, 默认 '350px'): 图表区域高度。
  - `:labels-map` (Object): 数据列与中文释义的映射。
- **自省说明**：禁止在页面中 `import echarts` 或手动初始化 ECharts 示例，全由组件内部渲染。
