package com.huidiandian.ai.service.lowcode.helper;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * 低代码组件详细使用说明提取与生成辅助类 (从 classpath:docs/components/ 读取 Markdown 文档)
 * 
 * @author huidiandian
 */
@Component
public class LowcodeComponentDocHelper {

    private static final Logger log = LoggerFactory.getLogger(LowcodeComponentDocHelper.class);

    // 默认的低代码组件使用说明，以防本地 Classpath 资源文件不存在时兜底
    private static final Map<String, String> FALLBACK_DOCS = new HashMap<>();

    static {
        FALLBACK_DOCS.put("lc-form", 
            "### LcForm (低代码通用表单组件)\n" +
            "- **作用**：根据数据库表结构自适应生成新增、修改、查看只读表单，自带校验与图片/视频/文件上传。\n" +
            "- **属性**：\n" +
            "  - `table-name` (String, 必填): 物理表名（如 'lc_order'）。\n" +
            "  - `id` (Number/String, 选填): 主键ID（修改/查看/审批时必填，新增时为 null）。\n" +
            "  - `mode` (String, 默认 'add'): 模式（add: 新增, edit/update: 修改, copy: 复制, detail/view: 查看只读, audit: 审批）。\n" +
            "  - `layout-mode` (String, 默认 'standard'): 布局风格（standard: 全页标准, compact: 弹窗/侧边栏紧凑）。\n" +
            "- **事件**：\n" +
            "  - `@success` / `@save-success`: 保存成功后回调。\n" +
            "  - `@cancel`: 点击取消按钮回调。\n" +
            "- **自省说明**：不要逐个手写 el-form-item 输入控件，LcForm 会根据元数据自动渲染所有表字段！"
        );
        FALLBACK_DOCS.put("lc-list", 
            "### LcList (低代码通用列表组件)\n" +
            "- **作用**：提供物理表自适应分页表格、左树联动过滤、搜索区、工具栏、行级操作、弹窗挂载等完整列表模块。\n" +
            "- **属性**：\n" +
            "  - `table-name` (String, 必填): 物理表名（如 'lc_order'）。\n" +
            "  - `service-code` (String, 选填): 自定义 SQL 数据服务编码（自定义列表场景）。\n" +
            "  - `form-path` (String, 选填): 表单路由，若需要联动跳转或详情，需要从详情页路由中提取填入。\n" +
            "  - `form-open-type` (String, 默认 'dialog'): 表单打开方式（dialog: 弹窗, router: 路由跳转）。\n" +
            "  - `view-type` (String, 默认 'table'): 列表风格（table: 表格样式, card: 卡片网格样式）。\n" +
            "  - `layout-mode` (String, 默认 'standard'): 布局风格（standard: 全宽, compact: 窄侧边栏或小区域）。\n" +
            "  - `show-tree` (Boolean, 默认 false): 是否显示左树。\n" +
            "  - `tree-table-name` (String): 左树对应表（如 'sys_dept'）。\n" +
            "  - `tree-relation-field` (String, 默认 'categoryId'): 左树联动过滤键。\n" +
            "  - `tree-title` (String, 默认 '组织与分类架构'): 左树标题。\n" +
            "  - `:default-query-params` (Object): 默认附加查询条件。\n" +
            "  - `:toolbar-buttons` (Array): 工具栏可见按钮，如 `['add', 'batchDelete', 'export']`。\n" +
            "  - `:row-buttons` (Array): 行操作按钮，如 `['view', 'edit', 'delete']`。\n" +
            "  - `:page-size` (Number, 默认 10): 默认每页查询数量。\n" +
            "- **事件**：\n" +
            "  - `@row-click`: 点击行回调。\n" +
            "- **注意事项**：经典列表场景下，左侧树与右侧列表必须使用单个 LcList + `show-tree=\"true\"`，禁止拆分。"
        );
        FALLBACK_DOCS.put("lc-stats", 
            "### LcStats (统计数字指标区组件)\n" +
            "- **作用**：快速执行 SQL 自定义数据服务，自动渲染为 simple单值大字或绚丽的统计卡片网格。\n" +
            "- **属性**：\n" +
            "  - `service-code` (String, 必填): 数据服务编码（如 'api_stats_xxx'）。\n" +
            "  - `layout` (String, 默认 'grid'): 布局方式（simple: 单值, grid: 多卡片网格）。\n" +
            "  - `cols` (Number, 默认 4): 网格等分列数：1, 2, 3, 4, 6。\n" +
            "  - `theme` (String, 默认 'gradient'): 视觉风格（gradient: 变色渐变, light: 亮白, dark: 暗黑, glass: 高光玻璃拟态）。\n" +
            "  - `title` (String): simple单值模式下的标题名称。\n" +
            "  - `unit` (String): 数值展示物理单位（如 元, 个, %）。\n" +
            "  - `value-key` (String): 要读取展示的 SQL 返回列字段名。\n" +
            "  - `:labels-map` (Object, 必填): 属性列与中文名称的映射表。格式：`{ sqlAliasKey: '中文标签' }`，绑定必须用冒号！\n" +
            "- **自省说明**：禁止为 lc-stats 组件编写 fetch 逻辑，全部数据交互由组件根据 serviceCode 自动执行。"
        );
        FALLBACK_DOCS.put("lc-chart", 
            "### LcChart (低代码数据图表组件)\n" +
            "- **作用**：根据 SQL 数据服务返回的数据，渲染为折线图、柱状图、饼图等常见 ECharts 图表。\n" +
            "- **属性**：\n" +
            "  - `service-code` (String, 必填): 数据服务编码（如 'api_chart_xxx'）。\n" +
            "  - `chart-type` (String, 默认 'line'): 图表类型（line: 折线图, bar: 柱状图, pie: 饼图）。\n" +
            "  - `chart-title` (String): 图表顶部主标题。\n" +
            "  - `height` (String, 默认 '350px'): 图表区域高度。\n" +
            "  - `:labels-map` (Object): 数据列与中文释义的映射。\n" +
            "- **自省说明**：禁止在页面中 `import echarts` 或手动初始化 ECharts 示例，全由组件内部渲染。"
        );
        FALLBACK_DOCS.put("lc-audit-record", 
            "### LcAuditRecord (审批历史时间轴组件)\n" +
            "- **作用**：根据流程实例 ID (instanceId)，自动以时间轴样式渲染所有的工作流审核批注历史。\n" +
            "- **属性**：\n" +
            "  - `:instance-id` (String, 必填): 流程实例 ID，通常为业务主表记录的 `instanceId`。"
        );
        FALLBACK_DOCS.put("lc-todo-list", 
            "### LcTodoList (待办任务列表组件)\n" +
            "- **作用**：展示当前登录用户的待审核审批任务，支持直接办理、驳回等流程操作。\n" +
            "- **属性**：内置自适应参数，通常无必须填写的外部参数。"
        );
        FALLBACK_DOCS.put("lc-button-link", 
            "### LcButtonLink (纯跳转按钮组件)\n" +
            "- **作用**：独立的页面跳转或外链跳转按钮。\n" +
            "- **属性**：\n" +
            "  - `name` (String, 默认 '跳转'): 按钮显示的文本。\n" +
            "  - `link` (String, 必填): 跳转路径，通常是 `{target_node_detail_templates}` 里的路径。\n" +
            "  - `type` (String, 默认 'primary'): 按钮风格类型（primary, success, warning, danger, info）。\n" +
            "  - `icon` (String): 按钮上的 Element Plus 图标名。"
        );
        FALLBACK_DOCS.put("lc-relate-form-list",
            "### LcRelateFormList (低代码表单关联子表列表/详情页签组件)\n" +
            "- **作用**：常用于详情页。自动解析当前表下所有 `isDetail === 1` 且属于 `input-relate` 的关联字段，以 Tab 页签方式展示，根据关联的数据量自动渲染为 LcForm (单条数据) 或 LcList (多条数据)。\n" +
            "- **属性**：\n" +
            "  - `table-name` (String, 必填): 物理主表名（如 'lc_order'）。\n" +
            "  - `id` / `main-id` (Number/String, 必填): 关联的主表记录 ID（详情查看或编辑时必填）。\n" +
            "  - `v-model` (String): 新增模式时绑定临时记录数据值（通常留空即可）。\n" +
            "  - `relate-fields` (String/Array): 显示指定的相关字段（以逗号分隔的字符串，或数组）。如果为空，则显示全部的相关字段。\n" +
            "  - `custom-class` (String): 自定义外层样式类名。\n" +
            "  - `custom-style` (String/Object): 自定义外层内联样式。\n" +
            "- **插槽**：\n" +
            "  - `#list`: 作用域插槽，暴露 `{ field }`，用于定制列表渲染循环体。\n" +
            "  - `#form`: 作用域插槽，暴露 `{ field }`，用于定制表单/详情渲染体。"
        );
    }

    /**
     * 根据自定义组件名称列表，拼接出对应的详细使用文档
     */
    public String getComponentDocs(List<String> componentNames) {
        if (componentNames == null || componentNames.isEmpty()) {
            return "（页面中未识别到自定义组件或未配置 ref 属性）\n";
        }
        
        StringBuilder sb = new StringBuilder();
        sb.append("## 附录：当前页面所使用的低代码自定义组件库使用指南\n");
        sb.append("请在优化代码时，确保所有自定义组件严格遵守以下 API 参数设计，不要凭空猜测属性：\n\n");
        
        for (String compName : componentNames) {
            String lowerName = compName.toLowerCase();
            // 兼容 kebab-case (lc-form) 和 PascalCase (LcForm)
            String matchKey = null;
            if (lowerName.equals("lcform") || lowerName.equals("lc-form")) matchKey = "lc-form";
            else if (lowerName.equals("lclist") || lowerName.equals("lc-list")) matchKey = "lc-list";
            else if (lowerName.equals("lcstats") || lowerName.equals("lc-stats")) matchKey = "lc-stats";
            else if (lowerName.equals("lcchart") || lowerName.equals("lc-chart")) matchKey = "lc-chart";
            else if (lowerName.equals("lcauditrecord") || lowerName.equals("lc-audit-record")) matchKey = "lc-audit-record";
            else if (lowerName.equals("lctodolist") || lowerName.equals("lc-todo-list")) matchKey = "lc-todo-list";
            else if (lowerName.equals("lcbuttonlink") || lowerName.equals("lc-button-link")) matchKey = "lc-button-link";
            else if (lowerName.equals("lcrelateformlist") || lowerName.equals("lc-relate-form-list")) matchKey = "lc-relate-form-list";
            
            if (matchKey != null) {
                sb.append(readDocFromClasspath(matchKey)).append("\n\n");
            } else {
                sb.append("### ").append(compName).append("\n");
                sb.append("- 类型：低代码自定义扩展组件。\n");
                sb.append("- 使用指南：请遵循 Vue 3 组件规范和 Element Plus 使用规范传入 props 和监听 events。\n\n");
            }
        }
        
        return sb.toString();
    }

    /**
     * 从 Classpath 路径下尝试读取 Markdown 文件内容，读取失败则采用 Fallback 默认值
     */
    private String readDocFromClasspath(String componentKey) {
        String resourcePath = "docs/components/" + componentKey + ".md";
        try {
            ClassPathResource resource = new ClassPathResource(resourcePath);
            if (resource.exists()) {
                try (InputStream is = resource.getInputStream();
                     BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                    return reader.lines().collect(Collectors.joining("\n"));
                }
            }
        } catch (Exception e) {
            log.warn("Failed to load component doc from classpath: {}", resourcePath, e);
        }
        // 读取失败或者不存在则返回硬编码默认值兜底
        return FALLBACK_DOCS.get(componentKey);
    }
}
