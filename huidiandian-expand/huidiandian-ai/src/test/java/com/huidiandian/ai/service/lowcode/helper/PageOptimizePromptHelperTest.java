package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.lang.reflect.Field;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.huidiandian.lowcode.domain.SysLcPageSource;

class PageOptimizePromptHelperTest {

    private PageOptimizePromptHelper helper;

    @BeforeEach
    void setUp() throws Exception {
        helper = new PageOptimizePromptHelper();
        PromptTemplateLoader loader = new PromptTemplateLoader();
        setField(loader, "externalDir", "");
        setField(loader, "hotReload", false);
        setField(helper, "promptTemplateLoader", loader);
    }

    @Test
    void buildPageOutline_extractsBlockAndSectionComments() {
        String vue = ""
                + "<!-- LC_BLOCK: lc_form_1 -->\n"
                + "<!-- 上方报送基本信息栏 -->\n"
                + "<div class=\"info\">x</div>\n"
                + "<!-- /LC_BLOCK -->\n"
                + "<!-- 解包自 lc-form 实例 1 -->\n";

        String outline = helper.buildPageOutline(vue);

        assertTrue(outline.contains("lc_form_1"));
        assertTrue(outline.contains("上方报送基本信息栏"));
        assertTrue(!outline.contains("解包自"));
    }

    @Test
    void buildExpandUserPrompt_replacesPlaceholders() {
        String prompt = helper.buildExpandUserPrompt("把标题改成只读", "- 区块标记: lc_form_1", "标题[title]");
        assertTrue(prompt.contains("把标题改成只读"));
        assertTrue(prompt.contains("lc_form_1"));
        assertTrue(prompt.contains("标题[title]"));
    }

    @Test
    void buildExpandUserPrompt_appendsErrorContextWhenPresent() {
        String prompt = helper.buildExpandUserPrompt(
                "修一下报错", "- 区块标记: lc_form_1", "标题[title]", "xxx is not defined");
        assertTrue(prompt.contains("修一下报错"));
        assertTrue(prompt.contains("用户粘贴的报错原文"));
        assertTrue(prompt.contains("xxx is not defined"));
    }

    @Test
    void buildTreeClickContext_extractsUnpackedListTreeHandler() {
        String vue = ""
                + "<el-tree @node-click=\"lc_lclist_1_handleTreeNodeClick\" />\n"
                + "const lc_lclist_1_prop_treeRelationField = ref('infotype');\n"
                + "const lc_lclist_1_handleTreeNodeClick = (nodeData) => {};\n";

        String context = helper.buildTreeClickContext(vue);

        assertTrue(context.contains("2.6 左树点击联动说明"));
        assertTrue(context.contains("lc_lclist_1_handleTreeNodeClick"));
        assertTrue(context.contains("infotype"));
        assertTrue(context.contains("queryParams["));
    }

    @Test
    void buildTreeClickContext_extractsObjectBindingTreeHandler() {
        String vue = ""
                + "<el-tree @node-click=\"lc_lclist_1.handleTreeNodeClick\" />\n"
                + "const lc_lclist_1 = createLcListRuntime({\n"
                + "  tableName: 'lc_a',\n"
                + "  treeRelationField: 'infotype',\n"
                + "});\n";

        String context = helper.buildTreeClickContext(vue);

        assertTrue(context.contains("2.6 左树点击联动说明"));
        assertTrue(context.contains("lc_lclist_1.handleTreeNodeClick"));
        assertTrue(context.contains("对象绑定"));
        assertTrue(context.contains("infotype"));
        assertTrue(context.contains("lc_lclist_1.handleQuery()"));
        assertTrue(context.contains("lc_lclist_1.queryParams"));
    }

    @Test
    void buildTreeClickContext_returnsEmptyWhenNoTree() {
        assertFalse(helper.buildTreeClickContext("<div>plain</div>").contains("2.6"));
    }

    @Test
    void buildTreeClickContext_warnsUnpackedLcListRef() {
        String vue = ""
                + "<div ref=\"lcListRef\" class=\"lc_lclist_1-wrapper\"></div>\n"
                + "const lc_lclist_1_queryParams = reactive({});\n"
                + "const handleNavNodeClick = (node) => {};\n"
                + "@node-click=\"handleNavNodeClick\"\n";

        String context = helper.buildTreeClickContext(vue);

        assertTrue(context.contains("ref 说明"));
        assertTrue(context.contains("禁止"));
        assertTrue(context.contains("lc_lclist_1_handleQuery"));
    }

    @Test
    void buildTreeClickContext_warnsObjectBindingLcListRef() {
        String vue = ""
                + "<div ref=\"lcListRef\" class=\"lc_lclist_1-wrapper\"></div>\n"
                + "const lc_lclist_1 = createLcListRuntime({ tableName: 'lc_a' });\n"
                + "lc_lclist_1.queryParams.year = 2024;\n"
                + "const handleNavNodeClick = (node) => {};\n"
                + "@node-click=\"handleNavNodeClick\"\n";

        String context = helper.buildTreeClickContext(vue);

        assertTrue(context.contains("ref 说明"));
        assertTrue(context.contains("lc_lclist_1.handleQuery"));
        assertTrue(context.contains("lc_lclist_1.queryParams"));
    }

    @Test
    void buildUserPrompt_appendsErrorContextWhenPresent() {
        String prompt = helper.buildUserPrompt("改标题", "", "<template></template>", "", "Unexpected token");
        assertTrue(prompt.contains("改标题"));
        assertTrue(prompt.contains("Unexpected token"));
        assertTrue(prompt.contains("优先采信"));
    }

    @Test
    void buildUserPrompt_includesStructurePackSectionWithoutDuplicatingFieldWhitelist() {
        String prompt = helper.buildUserPrompt(
                "加按钮", "", "<template></template>", "### 2.6 本页数据服务", "", "- 页面名称: 测试页");
        assertTrue(prompt.contains("### 2.7 子系统关联结构与页面目录"));
        assertTrue(prompt.contains("{target_nodes_modules_columns_relate}"));
        assertTrue(prompt.contains("{target_node_modules_selectlevel}"));
        assertTrue(prompt.contains("{target_node_modules_templates}"));
        assertTrue(prompt.contains("页面名称: 测试页"));
        assertTrue(prompt.contains("禁止与 2.4/2.6 重复抄录"));
        assertTrue(prompt.contains("{target_node_modules_columns_columnNames}"));
        assertFalse(prompt.contains("参考页源码片段"));
    }

    @Test
    void buildExpandUserPrompt_includesStructurePackPlaceholders() {
        String prompt = helper.buildExpandUserPrompt(
                "改关联模块", "- 区块标记: main", "标题[title]", "", "- 页面编码: p1");
        assertTrue(prompt.contains("### 3.2 各模块关联"));
        assertTrue(prompt.contains("{target_nodes_modules_columns_relate}"));
        assertTrue(prompt.contains("{target_node_modules_selectlevel}"));
        assertTrue(prompt.contains("{target_node_modules_templates}"));
        assertTrue(prompt.contains("页面编码: p1"));
        assertFalse(prompt.contains("可用参考页"));
    }

    @Test
    void buildPageIdentityContext_omitsLongDescription() {
        SysLcPageSource page = new SysLcPageSource();
        page.setId(88L);
        page.setPageName("报送工作台");
        page.setPageCode("report_wb");
        page.setPageType("dynamic");
        page.setPageCategory(12L);
        page.setModelId(34L);
        page.setModelTableName("lc_report");
        page.setPageDescription("这是很长的业务口径描述，不应出现在身份上下文");

        String identity = helper.buildPageIdentityContext(page);
        assertTrue(identity.contains("报送工作台"));
        assertTrue(identity.contains("report_wb"));
        assertTrue(identity.contains("lc_report"));
        assertTrue(identity.contains("88"));
        assertFalse(identity.contains("很长的业务口径"));
    }

    @Test
    void buildUserPrompt_includesClickBindingContext() {
        String vue = ""
                + "<template>\n"
                + "  <button @click=\"lc_lclist_1_handleQuery\">q</button>\n"
                + "</template>\n"
                + "<script setup>\n"
                + "const lc_lclist_1_handleQuery = () => {}\n"
                + "</script>\n"
                + "<style scoped>\n"
                + ".box .el-tree-node__content { height: auto; }\n"
                + "</style>\n";
        String prompt = helper.buildUserPrompt("改搜索逻辑", "", vue, "", "");
        assertTrue(prompt.contains("2.8 元素点击"));
        assertTrue(prompt.contains("lc_lclist_1_handleQuery"));
        assertTrue(prompt.contains(":deep()"));
        assertTrue(prompt.contains("整段替换"));
    }

    @Test
    void expandAndPatchPrompts_distinguishDisplayNullFromQueryFilter() {
        String expandSystem = helper.getExpandSystemPrompt();
        assertTrue(expandSystem.contains("任意需求"));
        assertTrue(expandSystem.contains("过滤 null 字符串"));
        assertTrue(expandSystem.contains("禁止误用"));
        assertTrue(expandSystem.contains("重置须清外层导航过滤"));
        assertTrue(expandSystem.contains("sys_category_tree"));
        assertTrue(expandSystem.contains("写入当前年度") || expandSystem.contains("不存在则创建")
                || expandSystem.contains("雪花"));
        assertTrue(expandSystem.contains("非开发用户口语") || expandSystem.contains("平台能力映射"));
        assertTrue(expandSystem.contains("两个数据服务") || expandSystem.contains("查分类树"));
        assertTrue(expandSystem.contains("必须列满两条") || expandSystem.contains("禁止合并成一条"));
        assertTrue(expandSystem.contains("查业务表") || expandSystem.contains("冒充"));
        assertFalse(expandSystem.contains("禁止拆成先查后写两段"));

        String expandUser = helper.buildExpandUserPrompt("过滤null字符串", "- 区块: list", "标题[title]");
        assertTrue(expandUser.contains("模板展示"));
        assertTrue(expandUser.contains("不要写成 default-query-params"));
        assertTrue(expandUser.contains("JOIN") || expandUser.contains("sys_category_tree")
                || expandUser.contains("级联/下拉/单选"));
        assertTrue(expandUser.contains("两个数据服务") || expandUser.contains("平台能力映射"));
        assertTrue(expandUser.contains("必须列两条") || expandUser.contains("sys_category_tree"));

        String system = helper.getSystemPrompt();
        assertTrue(system.contains("展示空值 / 字符串 null"));
        assertTrue(system.contains("重置与外层导航树"));
        assertTrue(system.contains("lc_lclist_N.handleQuery") || system.contains("lc_lclist_N.queryParams"));
        assertTrue(system.contains("方法/事件绑定修改") || system.contains("左树点击联动"));
        assertTrue(system.contains("整段替换"));
        assertTrue(system.contains("sys_category_tree"));
        assertTrue(system.contains("级联 / 下拉选项 / 单选") || system.contains("文本 options"));
        assertTrue(system.contains("条件写入") || system.contains("不存在则创建"));
        assertTrue(system.contains(":id") || system.contains("雪花"));
        assertTrue(system.contains("INSERT"));
        assertTrue(system.contains("口语") || system.contains("两个数据服务"));
        assertTrue(system.contains("必须") && system.contains("两条"));
        assertTrue(system.contains("反例") || system.contains("严禁"));

        String fullSystem = helper.getFullPageSystemPrompt();
        assertTrue(fullSystem.contains("完整"));
        assertTrue(fullSystem.contains("禁止"));
        assertTrue(fullSystem.contains("lc_lclist_N.queryParams") || fullSystem.contains("方法/事件绑定修改"));
        assertTrue(fullSystem.contains("sys_category_tree"));
        assertTrue(fullSystem.contains("INSERT") || fullSystem.contains("雪花") || fullSystem.contains(":id"));
        assertTrue(fullSystem.contains("必须")
                && (fullSystem.contains("两条") || fullSystem.contains("SELECT + INSERT")));
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
