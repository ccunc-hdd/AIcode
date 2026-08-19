package com.huidiandian.lowcode.service.impl.helper;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageRegistry;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcWorkPortalBizStage;
import com.huidiandian.lowcode.domain.SysLcWorkPortalStatStage;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.dto.WorkPortalConfigDTO;
import com.huidiandian.lowcode.mapper.SysLcDataServiceMapper;
import com.huidiandian.lowcode.mapper.SysLcPageRegistryMapper;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import com.huidiandian.system.domain.SysCategoryTree;
import com.huidiandian.system.service.ISysCategoryTreeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 通用工作门户页面生成器：根据配置生成 Vue 页面、数据服务并发布。
 */
@Component
public class WorkPortalPageGenerator {

    @Autowired
    private SysLcDynamicPageService dynamicPageService;

    @Autowired
    private SysLcDataServiceMapper dataServiceMapper;

    @Autowired
    private ISysLcModelService modelService;

    @Autowired
    private ISysCategoryTreeService categoryTreeService;

    @Autowired
    private WorkPortalRelateHelper relateHelper;

    @Autowired
    private SysLcPageRegistryMapper pageRegistryMapper;

    public Long generate(WorkPortalConfigDTO config, String vueSource) throws Exception {
        SysLcModelTable mainModel = modelService.getModelTableById(config.getMainModelId());
        if (mainModel == null) {
            throw new ServiceException("主模块不存在");
        }

        Long workPortalNodeId = resolveWorkPortalNodeId();
        String pageCode = "wp_" + config.getId();
        String servicePrefix = "api_wp_" + config.getId();

        createConfigDataService(config, mainModel, servicePrefix);
        if (config.getBizStages() != null) {
            for (SysLcWorkPortalBizStage stage : config.getBizStages()) {
                createBizStageDataService(mainModel, stage, servicePrefix);
            }
        }
        if (config.getStatStages() != null) {
            for (SysLcWorkPortalStatStage stage : config.getStatStages()) {
                if ("1".equals(stage.getStageType())) {
                    createStatChartDataService(stage, servicePrefix);
                }
            }
        }

        if (StringUtils.isEmpty(vueSource)) {
            vueSource = buildVueSource(config, mainModel, servicePrefix);
        }
        SysLcPageSource pageSource = buildPageSource(config, mainModel, workPortalNodeId, pageCode, vueSource);
        dynamicPageService.saveSource(pageSource);

        PagePublishDTO publishDTO = new PagePublishDTO();
        publishDTO.setPageCode(pageCode);
        publishDTO.setVersionNum(resolveNextVersion(pageCode, workPortalNodeId));
        publishDTO.setRoutePath("/dynamic/" + workPortalNodeId + "/" + pageCode);
        publishDTO.setTerminalType(LowCodeConstants.TERMINAL_PC);
        publishDTO.setPageCategory(String.valueOf(workPortalNodeId));
        dynamicPageService.publishVersion(publishDTO);

        return pageSource.getId();
    }

    private SysLcPageSource buildPageSource(WorkPortalConfigDTO config, SysLcModelTable mainModel,
            Long workPortalNodeId, String pageCode, String vueSource) {
        SysLcPageSource pageSource = new SysLcPageSource();
        pageSource.setPageCode(pageCode);
        pageSource.setPageName(config.getPortalName());
        pageSource.setVueSource(vueSource);
        pageSource.setStatus("0");
        pageSource.setTerminalType(LowCodeConstants.TERMINAL_PC);
        pageSource.setPageCategory(workPortalNodeId);
        pageSource.setPageFunctionType(LowCodeConstants.PAGE_FUNC_ID_PORTAL);
        pageSource.setPageType("list");
        pageSource.setPageDescription("通用工作门户：" + config.getPortalName());
        if (config.getPageId() != null) {
            pageSource.setId(config.getPageId());
        }
        return pageSource;
    }

    private Long resolveWorkPortalNodeId() {
        SysCategoryTree query = new SysCategoryTree();
        query.setNodeValue("work_portal");
        query.setCategoryType(LowCodeConstants.CATEGORY_TYPE_MODULE);
        List<SysCategoryTree> list = categoryTreeService.selectSysCategoryTreeList(query);
        if (list == null || list.isEmpty()) {
            throw new ServiceException("未找到工作门户分类节点，请先初始化分类树");
        }
        return list.get(0).getId();
    }

    private void createConfigDataService(WorkPortalConfigDTO config, SysLcModelTable mainModel, String prefix) {
        JSONObject cfg = buildConfigJson(config, mainModel);
        upsertDataService(prefix + "_config", "工作门户配置-" + config.getPortalName(),
                "SELECT '" + escapeSql(cfg.toJSONString()) + "' AS config_json", null);
    }

    public JSONObject buildConfigJsonPublic(WorkPortalConfigDTO config, SysLcModelTable mainModel) {
        JSONObject root = buildConfigJson(config, mainModel);
        root.put("servicePrefix", "api_wp_" + config.getId());
        return root;
    }

    private JSONObject buildConfigJson(WorkPortalConfigDTO config, SysLcModelTable mainModel) {
        JSONObject root = new JSONObject();
        root.put("portalName", config.getPortalName());
        root.put("showTodoMsg", config.getShowTodoMsg());
        root.put("mainTableName", mainModel.getTableName());
        root.put("mainModelName", mainModel.getModuleName());
        root.put("mainModelId", mainModel.getId());
        root.put("listFields", relateHelper.buildListFields(mainModel));
        root.put("queryFields", relateHelper.buildQueryFields(mainModel));
        root.put("baseOtherModules", resolveBaseOtherModules(config, mainModel));

        JSONArray bizArr = new JSONArray();
        List<SysLcWorkPortalBizStage> bizStages = config.getBizStages();
        if (bizStages != null) {
            bizStages = bizStages.stream()
                    .sorted(Comparator.comparing(SysLcWorkPortalBizStage::getOrderNum,
                                    Comparator.nullsLast(Integer::compareTo))
                            .thenComparing(SysLcWorkPortalBizStage::getId, Comparator.nullsLast(Long::compareTo)))
                    .collect(Collectors.toList());
            for (SysLcWorkPortalBizStage stage : bizStages) {
                JSONArray subModelIds = parseJsonArray(stage.getSubModelIds());
                JSONObject item = new JSONObject();
                item.put("id", stage.getId());
                item.put("stageName", stage.getStageName());
                item.put("orderNum", stage.getOrderNum());
                item.put("showMainPagination", stage.getShowMainPagination());
                item.put("showMainQuery", stage.getShowMainQuery());
                item.put("subLinkType", stage.getSubLinkType());
                item.put("showSubBadge", stage.getShowSubBadge());
                item.put("showProgressBar", stage.getShowProgressBar());
                item.put("workbenchPageId", stage.getWorkbenchPageId());
                item.put("workbenchRoute", relateHelper.resolvePageRoute(stage.getWorkbenchPageId()));
                item.put("serviceCode", "api_wp_" + config.getId() + "_biz_" + stage.getId());
                item.put("subModels", relateHelper.enrichSubModels(mainModel, subModelIds,
                        "1".equals(stage.getShowSubBadge())));
                item.put("otherModels", resolveModelMeta(parseJsonArray(stage.getOtherModelIds())));
                bizArr.add(item);
            }
        }
        root.put("bizStages", bizArr);

        JSONArray statArr = new JSONArray();
        List<SysLcWorkPortalStatStage> statStages = config.getStatStages();
        if (statStages != null) {
            statStages = statStages.stream()
                    .sorted(Comparator.comparing(SysLcWorkPortalStatStage::getOrderNum,
                                    Comparator.nullsLast(Integer::compareTo))
                            .thenComparing(SysLcWorkPortalStatStage::getId, Comparator.nullsLast(Long::compareTo)))
                    .collect(Collectors.toList());
            for (SysLcWorkPortalStatStage stage : statStages) {
                JSONObject item = new JSONObject();
                item.put("id", stage.getId());
                item.put("stageName", stage.getStageName());
                item.put("orderNum", stage.getOrderNum());
                item.put("stageType", stage.getStageType());
                item.put("pageId", stage.getPageId());
                item.put("pageName", stage.getPageName());
                item.put("pageRoute", relateHelper.resolvePageRoute(stage.getPageId()));
                item.put("modelId", stage.getModelId());
                item.put("fieldId", stage.getFieldId());
                item.put("fieldName", stage.getFieldName());
                item.put("serviceCode", "api_wp_" + config.getId() + "_stat_" + stage.getId());
                item.put("chartType", resolveChartType(stage.getOrderNum()));
                statArr.add(item);
            }
        }
        root.put("statStages", statArr);
        root.put("hasStatStage", !statArr.isEmpty());
        return root;
    }

    private JSONArray resolveBaseOtherModules(WorkPortalConfigDTO config, SysLcModelTable mainModel) {
        Set<Long> excludeIds = relateHelper.collectBizSubModelIds(config.getBizStages());
        return relateHelper.buildBaseOtherModules(mainModel, excludeIds);
    }

    private JSONArray resolveModelMeta(JSONArray modelIds) {
        JSONArray arr = new JSONArray();
        if (modelIds == null) {
            return arr;
        }
        for (int i = 0; i < modelIds.size(); i++) {
            Long modelId = modelIds.getLong(i);
            SysLcModelTable model = modelService.getModelTableById(modelId);
            if (model != null) {
                JSONObject m = new JSONObject();
                m.put("id", model.getId());
                m.put("tableName", model.getTableName());
                m.put("moduleName", model.getModuleName());
                m.put("listRoute", "/dynamic/" + model.getTableName() + "/list");
                arr.add(m);
            }
        }
        return arr;
    }

    private JSONArray parseJsonArray(String json) {
        if (StringUtils.isEmpty(json)) {
            return new JSONArray();
        }
        try {
            return JSON.parseArray(json);
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private String resolveChartType(Integer orderNum) {
        if (orderNum == null) {
            return "bar";
        }
        int mod = orderNum % 3;
        if (mod == 0) {
            return "bar";
        }
        if (mod == 1) {
            return "line";
        }
        return "pie";
    }

    private void createBizStageDataService(SysLcModelTable mainModel, SysLcWorkPortalBizStage stage, String prefix) {
        String code = prefix + "_biz_" + stage.getId();
        String sql = relateHelper.buildBizStageSql(mainModel, stage, parseJsonArray(stage.getSubModelIds()));
        upsertDataService(code, "工作门户业务阶段-" + stage.getStageName(), sql, null);
    }

    private void createStatChartDataService(SysLcWorkPortalStatStage stage, String prefix) {
        SysLcModelTable model = modelService.getModelTableById(stage.getModelId());
        SysLcModelColumn field = modelService.getModelColumnById(stage.getFieldId());
        if (model == null || field == null) {
            return;
        }
        String code = prefix + "_stat_" + stage.getId();
        String sql = "SELECT `" + field.getColumnName() + "` AS name, COUNT(*) AS value "
                + "FROM `" + model.getTableName() + "` WHERE del_flag = '0' "
                + "GROUP BY `" + field.getColumnName() + "` ORDER BY value DESC";
        upsertDataService(code, "工作门户统计-" + stage.getStageName(), sql, null);
    }

    private void upsertDataService(String code, String name, String sql, Long pageId) {
        SysLcDataService existing = dataServiceMapper.selectSysLcDataServiceByCode(code);
        SysLcDataService service = existing != null ? existing : new SysLcDataService();
        if (existing == null) {
            service.setId(IdUtils.getSnowflakeId());
            service.setCreateTime(new Date());
        }
        service.setCode(code);
        service.setName(name);
        service.setType("2");
        service.setCustomSql(sql);
        service.setStatus("0");
        service.setDelFlag("0");
        service.setPageId(pageId);
        service.setUpdateTime(new Date());
        if (existing != null) {
            dataServiceMapper.updateSysLcDataService(service);
        } else {
            dataServiceMapper.insertSysLcDataService(service);
        }
    }

    private String escapeSql(String s) {
        return s.replace("'", "''");
    }

    private String buildVueSource(WorkPortalConfigDTO config, SysLcModelTable mainModel, String servicePrefix) {
        StringBuilder sb = new StringBuilder();
        appendTemplate(sb, mainModel, servicePrefix);
        appendScript(sb, mainModel, servicePrefix);
        appendStyle(sb);
        return sb.toString();
    }

    private void appendTemplate(StringBuilder sb, SysLcModelTable mainModel, String servicePrefix) {
        sb.append("<template>\n");
        sb.append("  <div class=\"wp-container\">\n");
        sb.append("    <div class=\"wp-left\">\n");
        sb.append("      <div class=\"wp-stage-list\">\n");
        sb.append("        <div class=\"wp-stage-item\" :class=\"{ active: activeStage === 'base' }\" @click=\"activeStage = 'base'\">\n");
        sb.append("          <el-icon><DataBoard /></el-icon><span>基础数据</span>\n");
        sb.append("        </div>\n");
        sb.append("        <div v-for=\"(s, idx) in portalConfig.bizStages\" :key=\"s.id\" class=\"wp-stage-item\" :class=\"{ active: activeStage === s.id }\" @click=\"activeStage = s.id\">\n");
        sb.append("          <el-icon><Setting /></el-icon><span>{{ s.stageName }}</span>\n");
        sb.append("        </div>\n");
        sb.append("        <div v-if=\"portalConfig.hasStatStage\" class=\"wp-stage-item\" :class=\"{ active: activeStage === 'stat' }\" @click=\"activeStage = 'stat'\">\n");
        sb.append("          <el-icon><TrendCharts /></el-icon><span>统计分析</span>\n");
        sb.append("        </div>\n");
        sb.append("      </div>\n");
        sb.append("      <div v-if=\"portalConfig.showTodoMsg === '1'\" class=\"wp-bottom-tabs\">\n");
        sb.append("        <el-tabs v-model=\"bottomTab\">\n");
        sb.append("          <el-tab-pane label=\"待办\" name=\"todo\"><lc-todo-list simple /></el-tab-pane>\n");
        sb.append("          <el-tab-pane label=\"消息\" name=\"msg\"><lc-message-list simple /></el-tab-pane>\n");
        sb.append("        </el-tabs>\n");
        sb.append("      </div>\n");
        sb.append("    </div>\n");
        sb.append("    <div class=\"wp-right\">\n");
        // 基础数据
        sb.append("      <div v-show=\"activeStage === 'base'\" class=\"wp-content\">\n");
        sb.append("        <div class=\"wp-section-header\"><el-icon><DataBoard /></el-icon><h3>").append(escapeJs(mainModel.getModuleName())).append("列表</h3></div>\n");
        sb.append("        <lc-list :table-name=\"portalConfig.mainTableName\" layout-mode=\"table\" :show-search=\"true\" :show-toolbar=\"true\" form-open-type=\"dialog\" />\n");
        sb.append("        <div v-if=\"baseOtherModules.length\" class=\"wp-section-header\" style=\"margin-top:24px\"><el-icon><Grid /></el-icon><h3>关联模块</h3></div>\n");
        sb.append("        <div class=\"wp-module-links\" v-if=\"baseOtherModules.length\">\n");
        sb.append("          <div v-for=\"m in baseOtherModules\" :key=\"m.id\" class=\"wp-link-card\" @click=\"openModuleList(m)\">\n");
        sb.append("            <div class=\"wp-link-icon\"><el-icon><Folder /></el-icon></div>\n");
        sb.append("            <span>{{ m.moduleName }}</span>\n");
        sb.append("          </div>\n");
        sb.append("        </div>\n");
        sb.append("      </div>\n");
        // 业务阶段
        sb.append("      <div v-for=\"s in portalConfig.bizStages\" :key=\"'biz-'+s.id\" v-show=\"activeStage === s.id\" class=\"wp-content\">\n");
        sb.append("        <div class=\"wp-section-header\"><el-icon><DataBoard /></el-icon><h3>").append(escapeJs(mainModel.getModuleName())).append("列表</h3></div>\n");
        sb.append("        <el-form v-if=\"s.showMainQuery === '1' && (portalConfig.queryFields || []).length\" :model=\"ensureCardQuery(s)\" inline class=\"wp-biz-query\">\n");
        sb.append("          <el-form-item v-for=\"f in portalConfig.queryFields\" :key=\"f.columnName\" :label=\"f.columnComment\">\n");
        sb.append("            <el-input v-model=\"cardQuery[s.id][f.columnName]\" clearable placeholder=\"请输入\" @keyup.enter=\"searchBizCards(s)\" />\n");
        sb.append("          </el-form-item>\n");
        sb.append("          <el-form-item>\n");
        sb.append("            <el-button type=\"primary\" @click=\"searchBizCards(s)\">搜索</el-button>\n");
        sb.append("            <el-button @click=\"resetBizQuery(s)\">重置</el-button>\n");
        sb.append("          </el-form-item>\n");
        sb.append("        </el-form>\n");
        sb.append("        <lc-list v-if=\"s.showMainQuery !== '1'\" :table-name=\"portalConfig.mainTableName\" layout-mode=\"table\" :show-search=\"false\" :show-toolbar=\"true\" form-open-type=\"dialog\" />\n");
        // 子模块卡片区域
        sb.append("        <div v-if=\"s.subModels && s.subModels.length\" class=\"wp-section-header\" style=\"margin-top:24px\">\n");
        sb.append("          <el-icon><Grid /></el-icon><h3>{{ s.stageName }}</h3>\n");
        sb.append("          <span class=\"wp-more-link\" @click=\"loadBizCards(s)\">更多</span>\n");
        sb.append("        </div>\n");
        sb.append("        <div v-loading=\"cardLoading[s.id]\" class=\"wp-card-grid\">\n");
        sb.append("          <div v-for=\"row in cardData[s.id] || []\" :key=\"row.id\" class=\"wp-data-card\">\n");
        sb.append("            <div class=\"wp-card-title\">{{ row[portalConfig.listFields[0]?.columnName] || '—' }}\n");
        sb.append("              <el-tag v-if=\"s.workbenchRoute\" size=\"small\" type=\"info\" class=\"wp-card-tag\" @click=\"openWorkbench(s, row)\">{{ portalConfig.mainModelName }}工作台</el-tag>\n");
        sb.append("            </div>\n");
        sb.append("            <div class=\"wp-card-fields\">\n");
        sb.append("              <div v-for=\"f in portalConfig.listFields.slice(1)\" :key=\"f.columnName\" class=\"wp-card-field\">\n");
        sb.append("                <span class=\"wp-field-label\">{{ f.columnComment }}：</span>\n");
        sb.append("                <span class=\"wp-field-value\">{{ row[f.columnName] ?? '—' }}</span>\n");
        sb.append("              </div>\n");
        sb.append("            </div>\n");
        sb.append("            <div class=\"wp-sub-btns\">\n");
        sb.append("              <el-badge v-for=\"sm in s.subModels\" :key=\"sm.id\" :value=\"s.showSubBadge === '1' ? (row[sm.badgeKey] || 0) : undefined\" :hidden=\"s.showSubBadge !== '1' || !(row[sm.badgeKey] > 0)\">\n");
        sb.append("                <el-button size=\"small\" :type=\"getBtnType(sm)\" round @click=\"openSubModule(s, sm, row)\">{{ sm.moduleName }} <span v-if=\"s.showSubBadge === '1'\" class=\"wp-badge-num\">{{ row[sm.badgeKey] || 0 }}</span></el-button>\n");
        sb.append("              </el-badge>\n");
        sb.append("            </div>\n");
        sb.append("            <el-progress v-if=\"s.showProgressBar === '1'\" :percentage=\"calcProgress(s, row)\" :stroke-width=\"10\" :color=\"progressColors\" class=\"wp-progress\" />\n");
        sb.append("            <div v-if=\"s.showProgressBar === '1'\" class=\"wp-progress-text\">报名进度 <span class=\"wp-progress-num\">{{ row._filledCount || 0 }} / {{ (s.subModels || []).length }}</span></div>\n");
        sb.append("          </div>\n");
        sb.append("          <el-empty v-if=\"!(cardData[s.id] || []).length && !cardLoading[s.id]\" description=\"暂无数据\" />\n");
        sb.append("        </div>\n");
        sb.append("        <pagination v-if=\"s.showMainPagination === '1' && cardPagination[s.id]?.total > 0\" :total=\"cardPagination[s.id].total\" v-model:page=\"cardPagination[s.id].pageNum\" v-model:limit=\"cardPagination[s.id].pageSize\" @pagination=\"() => loadBizCards(s)\" />\n");
        // 其他模块
        sb.append("        <div v-if=\"s.otherModels && s.otherModels.length\" class=\"wp-section-header\" style=\"margin-top:24px\"><el-icon><Grid /></el-icon><h3>关联模块</h3></div>\n");
        sb.append("        <div class=\"wp-module-links\" v-if=\"s.otherModels && s.otherModels.length\">\n");
        sb.append("          <div v-for=\"m in s.otherModels\" :key=\"m.id\" class=\"wp-link-card\" @click=\"openModuleList(m)\">\n");
        sb.append("            <div class=\"wp-link-icon\"><el-icon><Folder /></el-icon></div>\n");
        sb.append("            <span>{{ m.moduleName }}</span>\n");
        sb.append("          </div>\n");
        sb.append("        </div>\n");
        sb.append("      </div>\n");
        // 统计分析
        sb.append("      <div v-show=\"activeStage === 'stat'\" class=\"wp-content\">\n");
        sb.append("        <div v-if=\"statPageItems.length\" class=\"wp-section-header\"><el-icon><Document /></el-icon><h3>统计报表</h3></div>\n");
        sb.append("        <div class=\"wp-stat-page-grid\" v-if=\"statPageItems.length\">\n");
        sb.append("          <div v-for=\"(st, idx) in statPageItems\" :key=\"st.id\" class=\"wp-stat-page-card\" @click=\"openStatPage(st)\">\n");
        sb.append("            <div class=\"wp-stat-icon\" :style=\"{ background: gradientColors[idx % gradientColors.length] }\"><el-icon><Document /></el-icon></div>\n");
        sb.append("            <div class=\"wp-stat-info\"><div class=\"wp-stat-title\">{{ st.stageName }}</div><div class=\"wp-stat-desc\">{{ st.pageName || '查看详情' }}</div></div>\n");
        sb.append("          </div>\n");
        sb.append("        </div>\n");
        sb.append("        <div v-if=\"statChartItems.length\" class=\"wp-section-header\" style=\"margin-top:24px\"><el-icon><TrendCharts /></el-icon><h3>数据概览</h3></div>\n");
        sb.append("        <div class=\"wp-stat-chart-grid\" v-if=\"statChartItems.length\">\n");
        sb.append("          <div v-for=\"(st, idx) in statChartItems\" :key=\"st.id\" class=\"wp-stat-num-card\">\n");
        sb.append("            <div class=\"wp-stat-num-icon\" :style=\"{ background: gradientColors[idx % gradientColors.length] }\"><el-icon><TrendCharts /></el-icon></div>\n");
        sb.append("            <div class=\"wp-stat-num-value\">{{ statValues[st.id] ?? '—' }}</div>\n");
        sb.append("            <div class=\"wp-stat-num-label\">{{ st.stageName }}</div>\n");
        sb.append("          </div>\n");
        sb.append("        </div>\n");
        sb.append("        <el-row :gutter=\"16\" style=\"margin-top:24px\">\n");
        sb.append("          <el-col v-for=\"st in statChartItems\" :key=\"'chart-'+st.id\" :span=\"12\" class=\"wp-chart-col\">\n");
        sb.append("            <lc-chart :service-code=\"st.serviceCode\" :chart-type=\"st.chartType\" :chart-title=\"st.stageName\" height=\"300px\" />\n");
        sb.append("          </el-col>\n");
        sb.append("        </el-row>\n");
        sb.append("      </div>\n");
        sb.append("    </div>\n");
        // 弹窗：模块列表
        sb.append("    <el-dialog v-model=\"listDialog.open\" :title=\"listDialog.title\" width=\"90%\" append-to-body destroy-on-close>\n");
        sb.append("      <lc-list v-if=\"listDialog.open\" :table-name=\"listDialog.tableName\" :default-query-params=\"listDialog.queryParams\" layout-mode=\"table\" />\n");
        sb.append("    </el-dialog>\n");
        // 弹窗：主模块详情 + 子模块页签
        sb.append("    <el-dialog v-model=\"relateDialog.open\" :title=\"relateDialog.title\" width=\"92%\" append-to-body destroy-on-close>\n");
        sb.append("      <lc-relate-form-list v-if=\"relateDialog.open\" :table-name=\"portalConfig.mainTableName\" :id=\"relateDialog.mainId\" :default-active-field=\"relateDialog.activeField\" nav-position=\"top\" />\n");
        sb.append("    </el-dialog>\n");
        sb.append("  </div>\n");
        sb.append("</template>\n\n");
    }

    private void appendScript(StringBuilder sb, SysLcModelTable mainModel, String servicePrefix) {
        sb.append("<script setup>\n");
        sb.append("import { ref, reactive, computed, onMounted, watch } from 'vue'\n");
        sb.append("import request from '@/utils/request'\n");
        sb.append("import { useRouter } from 'vue-router'\n");
        sb.append("import { DataBoard, Setting, TrendCharts, Grid, Folder, Document } from '@element-plus/icons-vue'\n\n");
        sb.append("const router = useRouter()\n");
        sb.append("const activeStage = ref('base')\n");
        sb.append("const bottomTab = ref('todo')\n");
        sb.append("const portalConfig = ref({ bizStages: [], statStages: [], hasStatStage: false, listFields: [], mainTableName: '")
                .append(mainModel.getTableName()).append("', mainModelName: '")
                .append(escapeJs(mainModel.getModuleName())).append("' })\n");
        sb.append("const cardData = reactive({})\n");
        sb.append("const cardLoading = reactive({})\n");
        sb.append("const cardPagination = reactive({})\n");
        sb.append("const cardQuery = reactive({})\n");
        sb.append("const baseOtherModules = ref([])\n");
        sb.append("const statValues = reactive({})\n");
        sb.append("const listDialog = reactive({ open: false, title: '', tableName: '', queryParams: {} })\n");
        sb.append("const relateDialog = reactive({ open: false, title: '', mainId: null, activeField: '' })\n\n");

        sb.append("const gradientColors = ['linear-gradient(135deg, #667eea 0%, #764ba2 100%)', 'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)', 'linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)', 'linear-gradient(135deg, #43e97b 0%, #38f9d7 100%)', 'linear-gradient(135deg, #fa709a 0%, #fee140 100%)']\n");
        sb.append("const progressColors = [{ color: '#f56c6c', percentage: 30 }, { color: '#e6a23c', percentage: 60 }, { color: '#409eff', percentage: 80 }, { color: '#67c23a', percentage: 100 }]\n");
        sb.append("const btnTypes = ['primary', 'success', 'warning', 'danger', 'info']\n");
        sb.append("function getBtnType(sm) { return btnTypes[Math.abs(hashCode(sm.moduleName || '')) % btnTypes.length] }\n");
        sb.append("function hashCode(str) { let h = 0; for (let i = 0; i < str.length; i++) h = ((h << 5) - h) + str.charCodeAt(i); return h }\n\n");

        sb.append("const statPageItems = computed(() => (portalConfig.value.statStages || []).filter(s => s.stageType === '0'))\n");
        sb.append("const statChartItems = computed(() => (portalConfig.value.statStages || []).filter(s => s.stageType === '1'))\n\n");

        sb.append("async function loadConfig() {\n");
        sb.append("  const res = await request({ url: '/api/lc/data-service/").append(servicePrefix)
                .append("_config', method: 'get' })\n");
        sb.append("  if (res.data && res.data.length > 0 && res.data[0].config_json) {\n");
        sb.append("    portalConfig.value = JSON.parse(res.data[0].config_json)\n");
        sb.append("    baseOtherModules.value = portalConfig.value.baseOtherModules || []\n");
        sb.append("  }\n");
        sb.append("}\n\n");

        sb.append("function ensurePagination(stage) {\n");
        sb.append("  if (!cardPagination[stage.id]) {\n");
        sb.append("    cardPagination[stage.id] = { pageNum: 1, pageSize: 10, total: 0 }\n");
        sb.append("  }\n");
        sb.append("  return cardPagination[stage.id]\n");
        sb.append("}\n\n");

        sb.append("function ensureCardQuery(stage) {\n");
        sb.append("  if (!cardQuery[stage.id]) {\n");
        sb.append("    cardQuery[stage.id] = {}\n");
        sb.append("    for (const f of portalConfig.value.queryFields || []) {\n");
        sb.append("      cardQuery[stage.id][f.columnName] = ''\n");
        sb.append("    }\n");
        sb.append("  }\n");
        sb.append("  return cardQuery[stage.id]\n");
        sb.append("}\n\n");

        sb.append("function searchBizCards(stage) {\n");
        sb.append("  const pg = cardPagination[stage.id]\n");
        sb.append("  if (pg) pg.pageNum = 1\n");
        sb.append("  loadBizCards(stage)\n");
        sb.append("}\n\n");

        sb.append("function resetBizQuery(stage) {\n");
        sb.append("  const q = ensureCardQuery(stage)\n");
        sb.append("  for (const k of Object.keys(q)) q[k] = ''\n");
        sb.append("  searchBizCards(stage)\n");
        sb.append("}\n\n");

        sb.append("async function loadBizCards(stage) {\n");
        sb.append("  if (stage.showMainQuery === '1') ensureCardQuery(stage)\n");
        sb.append("  cardLoading[stage.id] = true\n");
        sb.append("  try {\n");
        sb.append("    const pg = ensurePagination(stage)\n");
        sb.append("    const params = stage.showMainPagination === '1' ? { pageNum: pg.pageNum, pageSize: pg.pageSize } : {}\n");
        sb.append("    if (stage.showMainQuery === '1') Object.assign(params, cardQuery[stage.id] || {})\n");
        sb.append("    const res = await request({ url: '/api/lc/data-service/' + stage.serviceCode, method: 'get', params })\n");
        sb.append("    cardData[stage.id] = res.rows || res.data || []\n");
        sb.append("    if (stage.showMainPagination === '1') pg.total = res.total || cardData[stage.id].length\n");
        sb.append("  } finally { cardLoading[stage.id] = false }\n");
        sb.append("}\n\n");

        sb.append("function calcProgress(stage, row) {\n");
        sb.append("  const total = (stage.subModels || []).length\n");
        sb.append("  if (!total) return 0\n");
        sb.append("  const filled = Number(row._filledCount || 0)\n");
        sb.append("  return Math.min(100, Math.round(filled / total * 100))\n");
        sb.append("}\n\n");

        sb.append("function openModuleList(m) {\n");
        sb.append("  listDialog.title = m.moduleName\n");
        sb.append("  listDialog.tableName = m.tableName\n");
        sb.append("  listDialog.queryParams = {}\n");
        sb.append("  listDialog.open = true\n");
        sb.append("}\n\n");

        sb.append("function openSubModule(stage, subModel, row) {\n");
        sb.append("  if (stage.subLinkType === '0') {\n");
        sb.append("    relateDialog.title = portalConfig.value.mainModelName + ' - ' + subModel.moduleName\n");
        sb.append("    relateDialog.mainId = row.id\n");
        sb.append("    relateDialog.activeField = subModel.relateFieldName || ''\n");
        sb.append("    relateDialog.open = true\n");
        sb.append("    return\n");
        sb.append("  }\n");
        sb.append("  listDialog.title = subModel.moduleName\n");
        sb.append("  listDialog.tableName = subModel.tableName\n");
        sb.append("  if (subModel.linkMode === 'fk') {\n");
        sb.append("    listDialog.queryParams = { [subModel.fkColumnName]: row.id }\n");
        sb.append("  } else if (subModel.relateFieldName) {\n");
        sb.append("    listDialog.queryParams = { relateMainTable: portalConfig.value.mainTableName, relateMainId: row.id, relateFieldName: subModel.relateFieldName }\n");
        sb.append("  } else {\n");
        sb.append("    listDialog.queryParams = {}\n");
        sb.append("  }\n");
        sb.append("  listDialog.open = true\n");
        sb.append("}\n\n");

        sb.append("function openWorkbench(stage, row) {\n");
        sb.append("  if (!stage.workbenchRoute) return\n");
        sb.append("  router.push({ path: stage.workbenchRoute, query: { id: row.id } })\n");
        sb.append("}\n\n");

        sb.append("function openStatPage(st) {\n");
        sb.append("  if (st.pageRoute) router.push(st.pageRoute)\n");
        sb.append("}\n\n");

        sb.append("async function loadStatValues() {\n");
        sb.append("  for (const st of statChartItems.value) {\n");
        sb.append("    try {\n");
        sb.append("      const res = await request({ url: '/api/lc/data-service/' + st.serviceCode, method: 'get' })\n");
        sb.append("      const data = res.data || []\n");
        sb.append("      statValues[st.id] = data.reduce((sum, r) => sum + (Number(r.value) || 0), 0)\n");
        sb.append("    } catch(e) { statValues[st.id] = '—' }\n");
        sb.append("  }\n");
        sb.append("}\n\n");

        sb.append("watch(activeStage, (val) => {\n");
        sb.append("  const stage = (portalConfig.value.bizStages || []).find(s => s.id === val)\n");
        sb.append("  if (stage && !cardData[stage.id]) loadBizCards(stage)\n");
        sb.append("})\n\n");

        sb.append("onMounted(async () => { await loadConfig(); await loadStatValues() })\n");
        sb.append("</script>\n\n");
    }

    private void appendStyle(StringBuilder sb) {
        sb.append("<style scoped>\n");
        sb.append(".wp-container { display: flex; height: calc(100vh - 84px); overflow: hidden; background: #f0f2f5; }\n");
        sb.append(".wp-left { width: 200px; min-width: 200px; display: flex; flex-direction: column; background: #fff; border-radius: 12px; margin: 12px; padding: 16px 12px; box-shadow: 0 2px 12px rgba(0,0,0,.04); }\n");
        sb.append(".wp-stage-list { flex: 1; overflow-y: auto; }\n");
        sb.append(".wp-stage-item { display: flex; align-items: center; gap: 10px; padding: 14px 16px; margin-bottom: 8px; border-radius: 10px; cursor: pointer; font-size: 14px; color: #606266; transition: all .25s; }\n");
        sb.append(".wp-stage-item:hover { background: #f5f7fa; }\n");
        sb.append(".wp-stage-item.active { background: linear-gradient(135deg, #409eff, #66b1ff); color: #fff; font-weight: 600; box-shadow: 0 4px 12px rgba(64,158,255,.3); }\n");
        sb.append(".wp-stage-item .el-icon { font-size: 18px; }\n");
        sb.append(".wp-bottom-tabs { margin-top: 12px; max-height: 240px; overflow: hidden; }\n");
        sb.append(".wp-right { flex: 1; overflow-y: auto; padding: 16px 20px; }\n");
        sb.append(".wp-content { animation: fadeIn .3s ease; }\n");
        sb.append("@keyframes fadeIn { from { opacity: 0; transform: translateY(8px); } to { opacity: 1; transform: none; } }\n");
        sb.append(".wp-section-header { display: flex; align-items: center; gap: 8px; margin-bottom: 16px; }\n");
        sb.append(".wp-section-header h3 { margin: 0; font-size: 16px; font-weight: 600; color: #303133; }\n");
        sb.append(".wp-section-header .el-icon { font-size: 20px; color: #409eff; }\n");
        sb.append(".wp-more-link { margin-left: auto; font-size: 13px; color: #409eff; cursor: pointer; }\n");
        sb.append(".wp-module-links { display: grid; grid-template-columns: repeat(auto-fill, minmax(140px, 1fr)); gap: 12px; margin-bottom: 16px; }\n");
        sb.append(".wp-link-card { display: flex; align-items: center; gap: 10px; padding: 14px 16px; background: #fff; border-radius: 10px; cursor: pointer; transition: all .2s; box-shadow: 0 1px 4px rgba(0,0,0,.06); }\n");
        sb.append(".wp-link-card:hover { box-shadow: 0 4px 12px rgba(0,0,0,.1); transform: translateY(-2px); }\n");
        sb.append(".wp-link-icon { width: 36px; height: 36px; border-radius: 8px; background: linear-gradient(135deg, #409eff, #66b1ff); display: flex; align-items: center; justify-content: center; color: #fff; font-size: 18px; }\n");
        sb.append(".wp-biz-query { margin-bottom: 16px; padding: 12px 16px; background: #fff; border-radius: 10px; box-shadow: 0 1px 4px rgba(0,0,0,.04); }\n");
        // 卡片网格 - 三列
        sb.append(".wp-card-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; }\n");
        sb.append(".wp-data-card { background: #fff; border-radius: 12px; padding: 20px; box-shadow: 0 2px 8px rgba(0,0,0,.04); transition: all .2s; }\n");
        sb.append(".wp-data-card:hover { box-shadow: 0 4px 16px rgba(0,0,0,.08); transform: translateY(-2px); }\n");
        sb.append(".wp-card-title { font-size: 15px; font-weight: 600; color: #303133; margin-bottom: 12px; display: flex; align-items: center; justify-content: space-between; }\n");
        sb.append(".wp-card-tag { cursor: pointer; }\n");
        sb.append(".wp-card-fields { margin-bottom: 12px; }\n");
        sb.append(".wp-card-field { font-size: 13px; line-height: 2; display: flex; }\n");
        sb.append(".wp-field-label { color: #909399; min-width: 56px; }\n");
        sb.append(".wp-field-value { color: #303133; }\n");
        sb.append(".wp-sub-btns { display: flex; flex-wrap: wrap; gap: 8px; margin: 12px 0 8px; }\n");
        sb.append(".wp-badge-num { margin-left: 4px; }\n");
        sb.append(".wp-progress { margin-top: 8px; }\n");
        sb.append(".wp-progress-text { font-size: 12px; color: #909399; margin-top: 4px; display: flex; justify-content: space-between; }\n");
        sb.append(".wp-progress-num { color: #409eff; font-weight: 600; }\n");
        // 统计分析
        sb.append(".wp-stat-page-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 16px; }\n");
        sb.append(".wp-stat-page-card { display: flex; align-items: center; gap: 16px; padding: 20px 24px; background: #fff; border-radius: 12px; cursor: pointer; transition: all .2s; box-shadow: 0 2px 8px rgba(0,0,0,.04); }\n");
        sb.append(".wp-stat-page-card:hover { box-shadow: 0 4px 16px rgba(0,0,0,.1); transform: translateY(-2px); }\n");
        sb.append(".wp-stat-icon { width: 48px; height: 48px; border-radius: 12px; display: flex; align-items: center; justify-content: center; color: #fff; font-size: 22px; flex-shrink: 0; }\n");
        sb.append(".wp-stat-info { flex: 1; }\n");
        sb.append(".wp-stat-title { font-size: 15px; font-weight: 600; color: #303133; }\n");
        sb.append(".wp-stat-desc { font-size: 12px; color: #909399; margin-top: 4px; }\n");
        sb.append(".wp-stat-chart-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; }\n");
        sb.append(".wp-stat-num-card { background: #fff; border-radius: 12px; padding: 20px; text-align: center; box-shadow: 0 2px 8px rgba(0,0,0,.04); transition: all .2s; }\n");
        sb.append(".wp-stat-num-card:hover { box-shadow: 0 4px 12px rgba(0,0,0,.08); }\n");
        sb.append(".wp-stat-num-icon { width: 44px; height: 44px; border-radius: 10px; display: flex; align-items: center; justify-content: center; color: #fff; font-size: 20px; margin: 0 auto 12px; }\n");
        sb.append(".wp-stat-num-value { font-size: 28px; font-weight: 700; color: #303133; }\n");
        sb.append(".wp-stat-num-label { font-size: 13px; color: #909399; margin-top: 4px; }\n");
        sb.append(".wp-chart-col { margin-bottom: 16px; }\n");
        sb.append("@media (max-width: 1200px) { .wp-card-grid { grid-template-columns: repeat(2, 1fr); } .wp-stat-chart-grid { grid-template-columns: repeat(2, 1fr); } }\n");
        sb.append("</style>\n");
    }

    private String escapeJs(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "\\\\").replace("'", "\\'");
    }

    private String resolveNextVersion(String pageCode, Long pageCategory) {
        SysLcPageRegistry registry = pageRegistryMapper.selectByPageCode(
                pageCode, LowCodeConstants.TERMINAL_PC, null, String.valueOf(pageCategory));
        if (registry == null || StringUtils.isEmpty(registry.getCurrentVersion())) {
            return "1.0.0";
        }
        String current = registry.getCurrentVersion();
        String[] parts = current.split("\\.");
        try {
            int patch = Integer.parseInt(parts[parts.length - 1]) + 1;
            if (parts.length >= 3) {
                return parts[0] + "." + parts[1] + "." + patch;
            }
        } catch (NumberFormatException ignored) {
            // fall through
        }
        return current + ".1";
    }
}
