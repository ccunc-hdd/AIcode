package com.huidiandian.lowcode.service.impl.helper;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcWorkbenchBizRule;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.dto.WorkbenchConfigDTO;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 通用工作台页面生成器：根据配置生成工作台Vue页面并发布。
 */
@Component
public class WorkbenchPageGenerator {

    @Autowired
    private ISysLcModelService modelService;

    @Autowired
    private SysLcDynamicPageService dynamicPageService;

    @Autowired
    private WorkPortalRelateHelper relateHelper;

    public Long generate(WorkbenchConfigDTO config) throws Exception {
        SysLcModelTable mainModel = modelService.getModelTableById(config.getMainModelId());
        if (mainModel == null) {
            throw new ServiceException("主模块不存在");
        }

        List<SysLcModelTable> subModels = resolveSubModels(config.getSubModelIds());
        String pageCode = "workbench_" + config.getId();
        String vueSource = buildVueSource(config, mainModel, subModels);

        SysLcPageSource pageSource = new SysLcPageSource();
        pageSource.setPageCode(pageCode);
        pageSource.setPageName(config.getWorkbenchName());
        pageSource.setVueSource(vueSource);
        pageSource.setStatus("0");
        pageSource.setTerminalType(LowCodeConstants.TERMINAL_PC);
        pageSource.setPageFunctionType(LowCodeConstants.PAGE_FUNC_ID_WORKBENCH);
        pageSource.setPageType("detail");
        pageSource.setPageDescription("通用工作台：" + config.getWorkbenchName());
        if (config.getPageId() != null) {
            pageSource.setId(config.getPageId());
        }
        dynamicPageService.saveSource(pageSource);

        PagePublishDTO publishDTO = new PagePublishDTO();
        publishDTO.setPageCode(pageCode);
        publishDTO.setVersionNum("1.0.0");
        publishDTO.setRoutePath("/dynamic/workbench/" + pageCode);
        publishDTO.setTerminalType(LowCodeConstants.TERMINAL_PC);
        dynamicPageService.publishVersion(publishDTO);

        return pageSource.getId();
    }

    private List<SysLcModelTable> resolveSubModels(String subModelIdsJson) {
        List<SysLcModelTable> result = new ArrayList<>();
        if (StringUtils.isEmpty(subModelIdsJson)) {
            return result;
        }
        try {
            JSONArray arr = JSON.parseArray(subModelIdsJson);
            for (int i = 0; i < arr.size(); i++) {
                SysLcModelTable model = modelService.getModelTableById(arr.getLong(i));
                if (model != null) {
                    result.add(model);
                }
            }
        } catch (Exception ignored) {
        }
        return result;
    }

    private String buildVueSource(WorkbenchConfigDTO config, SysLcModelTable mainModel, List<SysLcModelTable> subModels) {
        String layout = config.getLayoutStyle();
        if (layout == null) { layout = "top_left"; }

        boolean hasTop = layout.startsWith("top");
        boolean hasLeftNav = "top_left".equals(layout) || "left".equals(layout);
        boolean hasTopNav = "top_top".equals(layout) || "top".equals(layout);
        boolean firstTabIsMain = !hasTop;

        StringBuilder sb = new StringBuilder();
        appendTemplate(sb, config, mainModel, subModels, hasTop, hasLeftNav, hasTopNav, firstTabIsMain);
        appendScript(sb, config, mainModel, subModels);
        appendStyle(sb, hasLeftNav);
        return sb.toString();
    }

    private void appendTemplate(StringBuilder sb, WorkbenchConfigDTO config, SysLcModelTable mainModel,
                                List<SysLcModelTable> subModels, boolean hasTop, boolean hasLeftNav,
                                boolean hasTopNav, boolean firstTabIsMain) {
        sb.append("<template>\n");
        sb.append("  <div class=\"workbench-container\">\n");

        if (hasTop) {
            sb.append("    <!-- 顶部标题栏 -->\n");
            sb.append("    <div class=\"wb-top-bar\">\n");
            sb.append("      <div class=\"wb-top-left\">\n");
            sb.append("        <span class=\"wb-title\">{{ config.workbenchName }}</span>\n");
            sb.append("        <span class=\"wb-sub-info\">{{ mainRecord.title || '' }}</span>\n");
            sb.append("      </div>\n");
            sb.append("      <div class=\"wb-top-right\">\n");
            sb.append("        <el-button type=\"success\" @click=\"viewDetail\"><el-icon><View /></el-icon>查看详情</el-button>\n");
            sb.append("        <el-button type=\"warning\" @click=\"handleExport\"><el-icon><Download /></el-icon>导出</el-button>\n");
            sb.append("      </div>\n");
            sb.append("    </div>\n");
        }

        sb.append("    <div class=\"wb-body\">\n");

        if (hasLeftNav) {
            sb.append("      <!-- 左侧页签导航 -->\n");
            sb.append("      <div class=\"wb-left-nav\">\n");
            sb.append("        <div v-for=\"tab in tabs\" :key=\"tab.key\" class=\"wb-nav-item\"\n");
            sb.append("             :class=\"{ active: activeTab === tab.key }\" @click=\"activeTab = tab.key\">\n");
            sb.append("          <el-icon><component :is=\"tab.icon\" /></el-icon>\n");
            sb.append("          <span>{{ tab.label }}</span>\n");
            sb.append("          <el-icon v-if=\"tab.done\" class=\"wb-done-icon\" color=\"#67c23a\"><CircleCheckFilled /></el-icon>\n");
            sb.append("        </div>\n");
            sb.append("      </div>\n");
        }

        sb.append("      <!-- 内容区域 -->\n");
        sb.append("      <div class=\"wb-content\">\n");

        if (hasTopNav) {
            sb.append("        <el-tabs v-model=\"activeTab\" class=\"wb-top-tabs\">\n");
            sb.append("          <el-tab-pane v-for=\"tab in tabs\" :key=\"tab.key\" :label=\"tab.label\" :name=\"tab.key\" />\n");
            sb.append("        </el-tabs>\n");
        }

        sb.append("        <!-- 主模块内容 -->\n");
        sb.append("        <div v-show=\"activeTab === 'main'\" class=\"wb-tab-content\">\n");
        sb.append("          <lc-form :table-name=\"mainTableName\" :id=\"currentId\" mode=\"edit\" @saved=\"onMainSaved\" />\n");
        sb.append("        </div>\n");

        sb.append("        <!-- 子模块内容 -->\n");
        sb.append("        <div v-for=\"sub in subModels\" :key=\"sub.tableName\" v-show=\"activeTab === sub.tableName\" class=\"wb-tab-content\">\n");
        sb.append("          <lc-relate-form-list :table-name=\"mainTableName\" :id=\"currentId\"\n");
        sb.append("            :default-active-field=\"sub.relateFieldName\" nav-position=\"none\" />\n");
        sb.append("        </div>\n");

        sb.append("      </div>\n");
        sb.append("    </div>\n");
        sb.append("  </div>\n");
        sb.append("</template>\n\n");
    }

    private void appendScript(StringBuilder sb, WorkbenchConfigDTO config, SysLcModelTable mainModel,
                              List<SysLcModelTable> subModels) {
        sb.append("<script setup>\n");
        sb.append("import { ref, computed, onMounted } from 'vue'\n");
        sb.append("import { useRoute, useRouter } from 'vue-router'\n");
        sb.append("import request from '@/utils/request'\n");
        sb.append("import { View, Download, CircleCheckFilled, Document, Folder } from '@element-plus/icons-vue'\n\n");

        sb.append("const route = useRoute()\n");
        sb.append("const router = useRouter()\n");
        sb.append("const mainTableName = ref('").append(mainModel.getTableName()).append("')\n");
        sb.append("const currentId = computed(() => route.query?.id || route.query?.mainId)\n");
        sb.append("const activeTab = ref('main')\n");
        sb.append("const mainRecord = ref({})\n\n");

        sb.append("const config = ref({\n");
        sb.append("  workbenchName: '").append(escapeJs(config.getWorkbenchName())).append("'\n");
        sb.append("})\n\n");

        sb.append("const subModels = ref(").append(buildSubModelsJson(subModels)).append(")\n\n");

        sb.append("const tabs = computed(() => {\n");
        sb.append("  const list = [{ key: 'main', label: '").append(escapeJs(mainModel.getModuleName())).append("', icon: 'Document', done: false }]\n");
        sb.append("  for (const sub of subModels.value) {\n");
        sb.append("    list.push({ key: sub.tableName, label: sub.moduleName, icon: 'Folder', done: false })\n");
        sb.append("  }\n");
        sb.append("  return list\n");
        sb.append("})\n\n");

        sb.append("async function loadMainRecord() {\n");
        sb.append("  if (!currentId.value) return\n");
        sb.append("  const res = await request({ url: '/lowCode/data/' + mainTableName.value + '/' + currentId.value, method: 'get' })\n");
        sb.append("  if (res.code === 200 && res.data) mainRecord.value = res.data\n");
        sb.append("}\n\n");

        sb.append("function onMainSaved() { loadMainRecord() }\n\n");

        sb.append("function viewDetail() {\n");
        sb.append("  router.push({ path: '/dynamic/' + mainTableName.value + '/detail', query: { id: currentId.value } })\n");
        sb.append("}\n\n");

        sb.append("function handleExport() {\n");
        sb.append("  if (!currentId.value) return\n");
        sb.append("  window.open('/lowCode/data/' + mainTableName.value + '/export?id=' + currentId.value, '_blank')\n");
        sb.append("}\n\n");

        if (config.getBizRules() != null && !config.getBizRules().isEmpty()) {
            sb.append("async function executeBizRules() {\n");
            sb.append("  const rules = ").append(buildBizRulesJson(config.getBizRules())).append("\n");
            sb.append("  for (const rule of rules) {\n");
            sb.append("    try {\n");
            sb.append("      await request({ url: '/api/lc/data-service/' + rule.serviceCode, method: 'get',\n");
            sb.append("        params: { mainId: currentId.value } })\n");
            sb.append("    } catch (e) { console.warn('业务规则执行失败:', rule.serviceCode, e) }\n");
            sb.append("  }\n");
            sb.append("}\n\n");
        }

        sb.append("onMounted(async () => {\n");
        sb.append("  await loadMainRecord()\n");
        if (config.getBizRules() != null && !config.getBizRules().isEmpty()) {
            sb.append("  await executeBizRules()\n");
        }
        sb.append("})\n");
        sb.append("</script>\n\n");
    }

    private void appendStyle(StringBuilder sb, boolean hasLeftNav) {
        sb.append("<style scoped lang=\"scss\">\n");
        sb.append(".workbench-container { display: flex; flex-direction: column; height: calc(100vh - 84px); background: #f0f2f5; }\n");
        sb.append(".wb-top-bar { display: flex; align-items: center; justify-content: space-between; padding: 12px 20px;\n");
        sb.append("  background: linear-gradient(135deg, #409eff 0%, #337ecc 100%); color: #fff; flex-shrink: 0; }\n");
        sb.append(".wb-top-left { display: flex; align-items: center; gap: 16px; }\n");
        sb.append(".wb-title { font-size: 16px; font-weight: 600; }\n");
        sb.append(".wb-sub-info { font-size: 13px; opacity: 0.85; }\n");
        sb.append(".wb-top-right { display: flex; gap: 8px; }\n");
        sb.append(".wb-body { display: flex; flex: 1; overflow: hidden; }\n");

        if (hasLeftNav) {
            sb.append(".wb-left-nav { width: 200px; min-width: 200px; background: #fff; padding: 16px 12px;\n");
            sb.append("  overflow-y: auto; border-right: 1px solid #ebeef5; }\n");
            sb.append(".wb-nav-item { display: flex; align-items: center; gap: 10px; padding: 12px 16px;\n");
            sb.append("  margin-bottom: 6px; border-radius: 8px; cursor: pointer; font-size: 14px; color: #606266; transition: all .2s; }\n");
            sb.append(".wb-nav-item:hover { background: #f5f7fa; }\n");
            sb.append(".wb-nav-item.active { background: linear-gradient(135deg, #409eff, #66b1ff); color: #fff; font-weight: 600; }\n");
            sb.append(".wb-done-icon { margin-left: auto; }\n");
        }

        sb.append(".wb-content { flex: 1; overflow-y: auto; padding: 20px; }\n");
        sb.append(".wb-top-tabs { margin-bottom: 16px; }\n");
        sb.append(".wb-tab-content { animation: fadeIn .3s ease; }\n");
        sb.append("@keyframes fadeIn { from { opacity: 0; transform: translateY(6px); } to { opacity: 1; transform: none; } }\n");
        sb.append("</style>\n");
    }

    private String buildSubModelsJson(List<SysLcModelTable> subModels) {
        JSONArray arr = new JSONArray();
        for (SysLcModelTable model : subModels) {
            JSONObject obj = new JSONObject();
            obj.put("id", model.getId());
            obj.put("tableName", model.getTableName());
            obj.put("moduleName", model.getModuleName());
            obj.put("relateFieldName", "");
            arr.add(obj);
        }
        return arr.toJSONString();
    }

    private String buildBizRulesJson(List<SysLcWorkbenchBizRule> rules) {
        JSONArray arr = new JSONArray();
        for (SysLcWorkbenchBizRule rule : rules) {
            JSONObject obj = new JSONObject();
            obj.put("serviceCode", rule.getServiceCode());
            obj.put("serviceName", rule.getServiceName());
            arr.add(obj);
        }
        return arr.toJSONString();
    }

    private String escapeJs(String s) {
        if (s == null) { return ""; }
        return s.replace("\\", "\\\\").replace("'", "\\'");
    }
}
