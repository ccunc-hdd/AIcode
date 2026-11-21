package com.huidiandian.visualization.engine;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.visualization.adapter.IModelMetadataAdapter;
import com.huidiandian.visualization.domain.entity.SysVisualizationTemplate;
import com.huidiandian.visualization.domain.vo.ModelFieldVO;
import com.huidiandian.visualization.engine.parser.IComponentParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 可视化设计器页面编译器引擎
 *
 * @author huidiandian
 * @date 2026-11-20
 */
@Component
public class VisualizationCompilerEngine {

    private static final Logger log = LoggerFactory.getLogger(VisualizationCompilerEngine.class);

    private final List<IComponentParser> parsers;
    private final IModelMetadataAdapter modelMetadataAdapter;

    public VisualizationCompilerEngine(List<IComponentParser> parsers, IModelMetadataAdapter modelMetadataAdapter) {
        this.parsers = parsers;
        this.modelMetadataAdapter = modelMetadataAdapter;
    }

    /**
     * 编译模板为 Vue 3 动态页面源码
     *
     * @param template 模板实体
     * @return 编译出的 Vue 3 SFC 代码
     */
    public String compileToVueSfc(SysVisualizationTemplate template) {
        if (template == null || StringUtils.isEmpty(template.getConfigs())) {
            return "<template><div class=\"empty-page\">暂无配置</div></template>";
        }

        JSONObject configObj;
        try {
            configObj = JSONObject.parseObject(template.getConfigs());
        } catch (Exception e) {
            log.error("解析模板配置失败: {}", e.getMessage());
            return "<template><div>页面配置格式错误</div></template>";
        }

        JSONArray htmlList = configObj.getJSONArray("html");
        JSONObject formConf = configObj.getJSONObject("form");
        if (formConf == null) {
            formConf = new JSONObject();
        }
        if (StringUtils.isNotEmpty(template.getModuleId())) {
            String tableName = modelMetadataAdapter.getTableNameByModuleId(template.getModuleId());
            if (StringUtils.isNotEmpty(tableName)) {
                formConf.put("tableName", tableName);
            }
            formConf.put("moduleId", template.getModuleId());
        }

        StringBuilder htmlBuilder = new StringBuilder();
        StringBuilder jsBuilder = new StringBuilder();
        List<ModelFieldVO> columns = new ArrayList<>();

        if (htmlList != null) {
            for (int i = 0; i < htmlList.size(); i++) {
                JSONObject item = htmlList.getJSONObject(i);
                String displayType = item.getString("displayType");
                boolean matched = false;
                for (IComponentParser parser : parsers) {
                    if (parser.supports(displayType)) {
                        htmlBuilder.append(parser.parseToHtml(item, jsBuilder, formConf, columns));
                        matched = true;
                        break;
                    }
                }
                if (!matched) {
                    htmlBuilder.append("<!-- 未识别的组件类型: ").append(displayType).append(" -->\n");
                }
            }
        }

        // 同步字段属性至元数据
        if (StringUtils.isNotEmpty(template.getModuleId()) && !columns.isEmpty()) {
            modelMetadataAdapter.syncColumnRules(template.getModuleId(), columns);
        }

        // 拼接生成 Vue 3 SFC 代码
        StringBuilder sfc = new StringBuilder();
        sfc.append("<template>\n")
                .append("  <div class=\"visualization-dynamic-page\">\n")
                .append("    <el-form ref=\"elFormRef\" :model=\"formData\" label-position=\"right\" label-width=\"120px\">\n")
                .append("      <el-row :gutter=\"15\">\n")
                .append(htmlBuilder)
                .append("      </el-row>\n")
                .append("    </el-form>\n")
                .append("  </div>\n")
                .append("</template>\n\n")
                .append("<script setup lang=\"ts\">\n")
                .append("import { ref, reactive, onMounted } from 'vue';\n")
                .append("import { useRouter } from 'vue-router';\n")
                .append("import { ElMessage, ElMessageBox } from 'element-plus';\n")
                .append("import request from '@/utils/request';\n\n")
                .append("const router = useRouter();\n")
                .append("const elFormRef = ref();\n")
                .append("const formData = reactive({});\n")
                .append(jsBuilder)
                .append("\n")
                .append("onMounted(() => {\n");

        String onloadJs = formConf.getString("onloadJs");
        if (StringUtils.isNotEmpty(onloadJs)) {
            sfc.append("  // 用户自定义 onload 逻辑\n  ").append(onloadJs).append("\n");
        }

        sfc.append("});\n")
                .append("</script>\n\n")
                .append("<style scoped>\n")
                .append(".visualization-dynamic-page { padding: 15px; background: #fff; min-height: 100vh; }\n")
                .append("</style>\n");

        return sfc.toString();
    }
}
