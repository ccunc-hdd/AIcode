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
}
