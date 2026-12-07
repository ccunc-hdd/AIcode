package com.huidiandian.visualization.engine;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.visualization.adapter.IModelMetadataAdapter;
import com.huidiandian.visualization.domain.entity.SysVisualizationTemplate;
import com.huidiandian.visualization.domain.vo.ModelFieldVO;
import com.huidiandian.visualization.engine.parser.ChartComponentParser;
import com.huidiandian.visualization.engine.parser.ContainerComponentParser;
import com.huidiandian.visualization.engine.parser.DataListComponentParser;
import com.huidiandian.visualization.engine.parser.FormComponentParser;
import com.huidiandian.visualization.engine.parser.IComponentParser;
import com.huidiandian.visualization.engine.parser.WidgetComponentParser;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 可视化页面编译器引擎单元测试
 *
 * @author huidiandian
 * @date 2026-11-20
 */
public class VisualizationCompilerEngineTest {

    private VisualizationCompilerEngine compilerEngine;

    @BeforeEach
    public void setUp() {
        List<IComponentParser> parsers = new ArrayList<>();
        FormComponentParser formParser = new FormComponentParser();
        ContainerComponentParser containerParser = new ContainerComponentParser(parsers);
        ChartComponentParser chartParser = new ChartComponentParser();
        WidgetComponentParser widgetParser = new WidgetComponentParser();
        DataListComponentParser dataListParser = new DataListComponentParser();

        parsers.add(formParser);
        parsers.add(containerParser);
        parsers.add(chartParser);
        parsers.add(widgetParser);
        parsers.add(dataListParser);

        IModelMetadataAdapter metadataAdapter = new IModelMetadataAdapter() {
            @Override
            public String getTableNameByModuleId(String moduleId) {
                return "tb_test";
            }

            @Override
            public List<ModelFieldVO> listColumns(String moduleId, String tableName) {
                return new ArrayList<>();
            }

            @Override
            public void syncColumnRules(String moduleId, List<ModelFieldVO> columns) {
                // mock sync
            }
        };

        compilerEngine = new VisualizationCompilerEngine(parsers, metadataAdapter);
    }

    @Test
    @DisplayName("测试空模板配置编译")
    public void testEmptyTemplate() {
        SysVisualizationTemplate template = new SysVisualizationTemplate();
        template.setConfigs(null);

        String result = compilerEngine.compileToVueSfc(template);
        Assertions.assertNotNull(result);
        Assertions.assertTrue(result.contains("暂无配置"));
    }

    @Test
    @DisplayName("测试表单控件与栅格容器生成 Vue 3 SFC 代码")
    public void testCompileFormComponents() {
        SysVisualizationTemplate template = new SysVisualizationTemplate();
        template.setName("用户登记表");
        template.setModuleId("1001");

        JSONObject config = new JSONObject();
        JSONArray html = new JSONArray();

        // 1. 输入框
        JSONObject inputComp = new JSONObject();
        inputComp.put("displayType", "input");
        inputComp.put("name", "username");
        inputComp.put("nameDisplay", "用户名");
        inputComp.put("span", 12);
        inputComp.put("placeholder", "请输入用户名");
        html.add(inputComp);

        // 2. 选择框
        JSONObject selectComp = new JSONObject();
        selectComp.put("displayType", "select");
        selectComp.put("name", "gender");
        selectComp.put("nameDisplay", "性别");
        selectComp.put("span", 12);
        html.add(selectComp);

        // 3. 栅格容器
        JSONObject rowComp = new JSONObject();
        rowComp.put("displayType", "row");
        rowComp.put("span", 24);
        html.add(rowComp);

        config.put("html", html);
        config.put("form", new JSONObject());
        template.setConfigs(config.toJSONString());

        String sfcCode = compilerEngine.compileToVueSfc(template);

        Assertions.assertNotNull(sfcCode);
        Assertions.assertTrue(sfcCode.contains("<template>"));
        Assertions.assertTrue(sfcCode.contains("el-form ref=\"elFormRef\""));
        Assertions.assertTrue(sfcCode.contains("<el-input v-model=\"formData.username\""));
        Assertions.assertTrue(sfcCode.contains("<el-select v-model=\"formData.gender\""));
        Assertions.assertTrue(sfcCode.contains("<script setup lang=\"ts\">"));
        Assertions.assertTrue(sfcCode.contains("formData.username = '';"));
        Assertions.assertTrue(sfcCode.contains("formData.gender = '';"));
    }

    @Test
    @DisplayName("测试数据列表组件编译为 lc-data-list")
    public void testCompileDataListComponent() {
        SysVisualizationTemplate template = new SysVisualizationTemplate();
        template.setName("事件地图列表");
        template.setModuleId("1001");

        JSONObject config = new JSONObject();
        JSONArray html = new JSONArray();

        JSONObject listComp = new JSONObject();
        listComp.put("displayType", "datalist");
        listComp.put("i", "dl_map_1");
        listComp.put("nameDisplay", "事件列表");
        listComp.put("span", 24);
        JSONObject props = new JSONObject();
        props.put("serviceCode", "event_list_svc");
        props.put("listStyle", "map");
        props.put("title", "事件地图");
        props.put("lngField", "lng");
        props.put("latField", "lat");
        props.put("iconField", "icon");
        props.put("params", JSONObject.of("pageNum", 1, "pageSize", 50, "status", "1"));
        props.put("iconMap", JSONObject.of("事故", "/icons/a.png", "巡检", "/icons/b.png"));
        props.put("detailFields", JSONArray.of(
                JSONObject.of("field", "title", "label", "标题"),
                JSONObject.of("field", "status", "label", "状态")
        ));
        listComp.put("props", props);
        html.add(listComp);

        config.put("html", html);
        config.put("form", new JSONObject());
        template.setConfigs(config.toJSONString());

        String sfcCode = compilerEngine.compileToVueSfc(template);
        Assertions.assertNotNull(sfcCode);
        Assertions.assertTrue(sfcCode.contains("<lc-data-list"));
        Assertions.assertTrue(sfcCode.contains("service-code=\"event_list_svc\""));
        Assertions.assertTrue(sfcCode.contains("list-style=\"map\""));
        Assertions.assertTrue(sfcCode.contains("lng-field=\"lng\""));
        Assertions.assertTrue(sfcCode.contains("lat-field=\"lat\""));
        Assertions.assertTrue(sfcCode.contains(":params=\"dataListParams_dl_map_1\""));
        Assertions.assertTrue(sfcCode.contains("const dataListParams_dl_map_1 = ref("));
        Assertions.assertTrue(sfcCode.contains(":icon-map=\"dataListIconMap_dl_map_1\""));
        Assertions.assertTrue(sfcCode.contains("const dataListIconMap_dl_map_1 = ref("));
        Assertions.assertTrue(sfcCode.contains("const dataListDetailFields_dl_map_1 = ref("));
    }

    @Test
    @DisplayName("全面测试可视化设计器所有表单星组件与相关表单控件的编译")
    public void testCompileAllFormStarComponents() {
        SysVisualizationTemplate template = new SysVisualizationTemplate();
        template.setName("表单星组件全矩阵测试页");
        template.setModuleId("1001");

        JSONObject config = new JSONObject();
        JSONArray html = new JSONArray();

        // 1. 评分星组件 (核心测试：rate 表单星组件)
        JSONObject rateComp = new JSONObject();
        rateComp.put("displayType", "rate");
        rateComp.put("name", "star_level");
        rateComp.put("nameDisplay", "综合评分星级");
        rateComp.put("span", 12);
        JSONObject rateProps = new JSONObject();
        rateProps.put("max", 5);
        rateProps.put("allowHalf", true);
        rateProps.put("showScore", true);
        rateProps.put("showText", true);
        rateComp.put("props", rateProps);
        html.add(rateComp);

        // 2. 文本输入框 (input)
        JSONObject inputComp = new JSONObject();
        inputComp.put("displayType", "input");
        inputComp.put("name", "title");
        inputComp.put("nameDisplay", "标题名称");
        inputComp.put("span", 12);
        inputComp.put("required", 1);
        html.add(inputComp);

        // 3. 多行文本框 (textarea)
        JSONObject textareaComp = new JSONObject();
        textareaComp.put("displayType", "textarea");
        textareaComp.put("name", "summary");
        textareaComp.put("nameDisplay", "摘要说明");
        textareaComp.put("span", 24);
        html.add(textareaComp);

        // 4. 数字输入框 (input-number)
        JSONObject numberComp = new JSONObject();
        numberComp.put("displayType", "input-number");
        numberComp.put("name", "score");
        numberComp.put("nameDisplay", "数值评分");
        numberComp.put("span", 12);
        html.add(numberComp);

        // 5. 下拉选择 (select)
        JSONObject selectComp = new JSONObject();
        selectComp.put("displayType", "select");
        selectComp.put("name", "category");
        selectComp.put("nameDisplay", "业务分类");
        selectComp.put("span", 12);
        JSONArray selectOptions = new JSONArray();
        selectOptions.add(JSONObject.of("label", "五星推荐", "value", "5star"));
        selectOptions.add(JSONObject.of("label", "常规申报", "value", "normal"));
        selectComp.put("optionsArray", selectOptions);
        html.add(selectComp);

        // 6. 单选框 (radio)
        JSONObject radioComp = new JSONObject();
        radioComp.put("displayType", "radio");
        radioComp.put("name", "priority");
        radioComp.put("nameDisplay", "重要程度");
        radioComp.put("span", 12);
        JSONArray radioOptions = new JSONArray();
        radioOptions.add(JSONObject.of("label", "特级", "value", "1"));
        radioOptions.add(JSONObject.of("label", "普通", "value", "2"));
        radioComp.put("optionsArray", radioOptions);
        html.add(radioComp);

        // 7. 复选框 (checkbox)
        JSONObject checkboxComp = new JSONObject();
        checkboxComp.put("displayType", "checkbox");
        checkboxComp.put("name", "tags");
        checkboxComp.put("nameDisplay", "属性标签");
        checkboxComp.put("span", 12);
        JSONArray checkOptions = new JSONArray();
        checkOptions.add(JSONObject.of("label", "重点项目", "value", "key"));
        checkOptions.add(JSONObject.of("label", "星标示范", "value", "star"));
        checkboxComp.put("optionsArray", checkOptions);
        html.add(checkboxComp);

        // 8. 开关组件 (switch)
        JSONObject switchComp = new JSONObject();
        switchComp.put("displayType", "switch");
        switchComp.put("name", "is_active");
        switchComp.put("nameDisplay", "启用状态");
        switchComp.put("span", 12);
        html.add(switchComp);

        // 9. 滑块组件 (slider)
        JSONObject sliderComp = new JSONObject();
        sliderComp.put("displayType", "slider");
        sliderComp.put("name", "progress");
        sliderComp.put("nameDisplay", "完成进度");
        sliderComp.put("span", 12);
        html.add(sliderComp);

        // 10. 颜色选择器 (color-picker)
        JSONObject colorComp = new JSONObject();
        colorComp.put("displayType", "color-picker");
        colorComp.put("name", "theme_color");
        colorComp.put("nameDisplay", "标识颜色");
        colorComp.put("span", 12);
        html.add(colorComp);

        // 11. 日期选择器 (date-picker)
        JSONObject dateComp = new JSONObject();
        dateComp.put("displayType", "date-picker");
        dateComp.put("name", "record_date");
        dateComp.put("nameDisplay", "登记日期");
        dateComp.put("span", 12);
        html.add(dateComp);

        // 12. 时间选择器 (time-picker)
        JSONObject timeComp = new JSONObject();
        timeComp.put("displayType", "time-picker");
        timeComp.put("name", "record_time");
        timeComp.put("nameDisplay", "登记时间");
        timeComp.put("span", 12);
        html.add(timeComp);

        // 13. 文件上传 (upload)
        JSONObject uploadComp = new JSONObject();
        uploadComp.put("displayType", "upload");
        uploadComp.put("name", "attachment");
        uploadComp.put("nameDisplay", "附件清单");
        uploadComp.put("span", 12);
        html.add(uploadComp);

        // 14. 图片上传 (image-upload)
        JSONObject imgComp = new JSONObject();
        imgComp.put("displayType", "image-upload");
        imgComp.put("name", "cover_img");
        imgComp.put("nameDisplay", "封面图片");
        imgComp.put("span", 12);
        html.add(imgComp);

        // 15. 富文本编辑器 (editor)
        JSONObject editorComp = new JSONObject();
        editorComp.put("displayType", "editor");
        editorComp.put("name", "detail_content");
        editorComp.put("nameDisplay", "图文详情");
        editorComp.put("span", 24);
        html.add(editorComp);

        // 16. 业务说明字段 (remark)
        JSONObject remarkComp = new JSONObject();
        remarkComp.put("displayType", "remark");
        remarkComp.put("name", "notice_tip");
        remarkComp.put("defaultValue", "提示：本页面涵盖可视化设计器全套表单星组件与输入选择组件");
        remarkComp.put("span", 24);
        html.add(remarkComp);

        // 17. 关键词组件 (keywords)
        JSONObject kwComp = new JSONObject();
        kwComp.put("displayType", "keywords");
        kwComp.put("name", "keywords");
        kwComp.put("nameDisplay", "关键字");
        kwComp.put("span", 12);
        html.add(kwComp);

        // 18. 自动编号 (autonumber)
        JSONObject autoComp = new JSONObject();
        autoComp.put("displayType", "autonumber");
        autoComp.put("name", "code");
        autoComp.put("nameDisplay", "自动编号");
        autoComp.put("span", 12);
        html.add(autoComp);

        // 19. 按钮组 (buttons：提交与重置)
        JSONObject btnComp = new JSONObject();
        btnComp.put("displayType", "buttons");
        btnComp.put("span", 24);
        JSONObject btnProps = new JSONObject();
        JSONArray btnList = new JSONArray();
        JSONObject submitBtn = new JSONObject();
        submitBtn.put("text", "保存记录");
        submitBtn.put("type", "primary");
        submitBtn.put("action", "submit");
        submitBtn.put("submitTargetTable", "lc_test");
        submitBtn.put("submitSuccessAction", "back");
        btnList.add(submitBtn);

        JSONObject resetBtn = new JSONObject();
        resetBtn.put("text", "重置填写");
        resetBtn.put("action", "reset");
        btnList.add(resetBtn);
        btnProps.put("btnList", btnList);
        btnComp.put("props", btnProps);
        html.add(btnComp);

        config.put("html", html);
        JSONObject formConf = new JSONObject();
        formConf.put("tableName", "lc_test");
        config.put("form", formConf);
        template.setConfigs(config.toJSONString());

        // 执行编译
        String sfcCode = compilerEngine.compileToVueSfc(template);

        // 断言验证 SFC 生成完整性
        Assertions.assertNotNull(sfcCode);
        Assertions.assertTrue(sfcCode.contains("<el-rate v-model=\"formData.star_level\""));
        Assertions.assertTrue(sfcCode.contains("allow-half"));
        Assertions.assertTrue(sfcCode.contains("show-score"));
        Assertions.assertTrue(sfcCode.contains("show-text"));
        Assertions.assertTrue(sfcCode.contains("<el-input v-model=\"formData.title\""));
        Assertions.assertTrue(sfcCode.contains("type=\"textarea\" :rows=\"3\" v-model=\"formData.summary\""));
        Assertions.assertTrue(sfcCode.contains("<el-input-number v-model=\"formData.score\""));
        Assertions.assertTrue(sfcCode.contains("<el-select v-model=\"formData.category\""));
        Assertions.assertTrue(sfcCode.contains("<el-radio-group v-model=\"formData.priority\""));
        Assertions.assertTrue(sfcCode.contains("<el-checkbox-group v-model=\"formData.tags\""));
        Assertions.assertTrue(sfcCode.contains("<el-switch v-model=\"formData.is_active\""));
        Assertions.assertTrue(sfcCode.contains("<el-slider v-model=\"formData.progress\""));
        Assertions.assertTrue(sfcCode.contains("<el-color-picker v-model=\"formData.theme_color\""));
        Assertions.assertTrue(sfcCode.contains("<el-date-picker v-model=\"formData.record_date\" type=\"date\""));
        Assertions.assertTrue(sfcCode.contains("<el-time-picker v-model=\"formData.record_time\""));
        Assertions.assertTrue(sfcCode.contains("<file-upload v-model=\"formData.attachment\""));
        Assertions.assertTrue(sfcCode.contains("<image-upload v-model=\"formData.cover_img\""));
        Assertions.assertTrue(sfcCode.contains("<Editor v-model=\"formData.detail_content\""));
        Assertions.assertTrue(sfcCode.contains("本页面涵盖可视化设计器全套表单星组件与输入选择组件"));
        Assertions.assertTrue(sfcCode.contains("<el-input v-model=\"formData.keywords\""));
        Assertions.assertTrue(sfcCode.contains("<el-input v-model=\"formData.code\" placeholder=\"系统按规则自动生成\""));
        Assertions.assertTrue(sfcCode.contains("@click=\"handleSubmitForm\""));
        Assertions.assertTrue(sfcCode.contains("@click=\"handleResetForm\""));
        Assertions.assertTrue(sfcCode.contains("url: targetUrl"));
        Assertions.assertTrue(sfcCode.contains("/lowCode/data/lc_test"));
        Assertions.assertTrue(sfcCode.contains("onMounted(async () =>"));
        Assertions.assertTrue(sfcCode.contains("const queryId = route.query.id || route.params.id"));
    }
}
