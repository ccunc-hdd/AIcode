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
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcWorkbenchBizRule;
import com.huidiandian.lowcode.domain.SysLcWorkbenchCategory;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.dto.WorkbenchConfigDTO;
import com.huidiandian.lowcode.mapper.SysLcDataServiceMapper;
import com.huidiandian.lowcode.mapper.SysLcWorkbenchBizRuleMapper;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import com.huidiandian.lowcode.service.impl.helper.WorkPortalRelateHelper.WorkPortalRelateInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 通用工作台页面生成器（MVP）：
 * 90px 摘要条 + 左/顶导航 + 主表单页签 + 子模块关联维护 + 可选左右主从列表。
 */
@Component
public class WorkbenchPageGenerator {

    private static final Set<String> EXCLUDE_SUMMARY_COMPONENTS = Set.of(
            "editor", "textarea", "upload", "image-upload", "file-upload",
            "input-relate", "relate-dept", "relate-user"
    );

    @Autowired
    private ISysLcModelService modelService;

    @Autowired
    private SysLcDynamicPageService dynamicPageService;

    @Autowired
    private WorkPortalRelateHelper relateHelper;

    @Autowired
    private SysLcDataServiceMapper dataServiceMapper;

    @Autowired
    private SysLcWorkbenchBizRuleMapper bizRuleMapper;

    public Long generate(WorkbenchConfigDTO config) throws Exception {
        SysLcModelTable mainModel = modelService.getModelTableById(config.getMainModelId());
        if (mainModel == null) {
            throw new ServiceException("主模块不存在");
        }

        String pageCode = "workbench_" + config.getId();
        String servicePrefix = "api_wb_" + config.getId();

        createConfigDataService(config, mainModel, servicePrefix);
        syncBizRules(config, servicePrefix);

        String vueSource = buildVueSource(config, mainModel);

        SysLcPageSource pageSource = new SysLcPageSource();
        pageSource.setPageCode(pageCode);
        pageSource.setPageName(config.getWorkbenchName());
        pageSource.setVueSource(vueSource);
        pageSource.setStatus("0");
        pageSource.setTerminalType(LowCodeConstants.TERMINAL_PC);
        pageSource.setPageFunctionType(LowCodeConstants.PAGE_FUNC_ID_WORKBENCH);
        pageSource.setPageType("detail");
        pageSource.setModelId(mainModel.getId());
        pageSource.setPageDescription("通用工作台：" + config.getWorkbenchName());
        if (config.getPageId() != null) {
            pageSource.setId(config.getPageId());
        }
        dynamicPageService.saveSource(pageSource);

        PagePublishDTO publishDTO = new PagePublishDTO();
        publishDTO.setPageCode(pageCode);
        publishDTO.setVersionNum("1.0.0");
        publishDTO.setRoutePath("/dynamic/" + mainModel.getTableName() + "/" + pageCode);
        publishDTO.setTerminalType(LowCodeConstants.TERMINAL_PC);
        dynamicPageService.publishVersion(publishDTO);

        return pageSource.getId();
    }

    private void createConfigDataService(WorkbenchConfigDTO config, SysLcModelTable mainModel, String prefix) {
        JSONObject payload = new JSONObject();
        payload.put("workbenchId", config.getId());
        payload.put("workbenchName", config.getWorkbenchName());
        payload.put("mainModelId", mainModel.getId());
        payload.put("mainTableName", mainModel.getTableName());
        payload.put("layoutStyle", config.getLayoutStyle());
        payload.put("categoryEnabled", config.getCategoryEnabled());
        payload.put("leftModelId", config.getLeftModelId());
        payload.put("rightModelId", config.getRightModelId());
        String sql = "SELECT '" + escapeSql(payload.toJSONString()) + "' AS config_json FROM DUAL";
        upsertDataService(prefix + "_config", "通用工作台配置-" + config.getWorkbenchName(), sql);
    }

    private void syncBizRules(WorkbenchConfigDTO config, String prefix) {
        bizRuleMapper.deleteByWorkbenchId(config.getId());
        SysLcWorkbenchBizRule rule = new SysLcWorkbenchBizRule();
        rule.setId(IdUtils.getSnowflakeId());
        rule.setWorkbenchId(config.getId());
        rule.setServiceCode(prefix + "_config");
        rule.setServiceName("通用工作台配置");
        rule.setOrderNum(0);
        rule.setCreateTime(new Date());
        bizRuleMapper.insert(rule);
    }

    private void upsertDataService(String code, String name, String sql) {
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
        service.setUpdateTime(new Date());
        if (existing != null) {
            dataServiceMapper.updateSysLcDataService(service);
        } else {
            dataServiceMapper.insertSysLcDataService(service);
        }
    }

    private String buildVueSource(WorkbenchConfigDTO config, SysLcModelTable mainModel) {
        String layout = config.getLayoutStyle() == null ? "top_left" : config.getLayoutStyle();
        // 摘要条四种样式均保留（第二方案：无查看详情按钮）
        boolean hasTop = true;
        boolean hasLeftNav = "top_left".equals(layout) || "left".equals(layout);
        boolean hasTopNav = "top_top".equals(layout) || "top".equals(layout);

        List<SysLcModelColumn> mainColumns = modelService.selectModelColumnList(mainModel.getId());
        JSONArray infoFields = resolveInfoFields(mainColumns);
        JSONObject leftRight = resolveLeftRightMeta(config, mainModel);
        // 导航子模块仅来自分类配置（左侧列表模块不进导航）
        JSONArray categoryMeta = buildCategoriesMeta(config, mainModel, leftRight.getLong("leftModelId"));
        JSONArray navSubMeta = flattenCategoryTabs(categoryMeta);

        StringBuilder sb = new StringBuilder();
        appendTemplate(sb, hasTop, hasLeftNav, hasTopNav, leftRight);
        appendScript(sb, config, mainModel, infoFields, navSubMeta, categoryMeta, leftRight);
        appendStyle(sb, hasLeftNav);
        return sb.toString();
    }

    private JSONArray resolveInfoFields(List<SysLcModelColumn> columns) {
        JSONArray picked = new JSONArray();
        if (columns == null) {
            return picked;
        }
        List<SysLcModelColumn> business = new ArrayList<>();
        for (SysLcModelColumn c : columns) {
            if (!"business".equals(c.getColumnCategory())) {
                continue;
            }
            if (isRelateLike(c) || isHeavyComponent(c)) {
                continue;
            }
            business.add(c);
        }
        List<SysLcModelColumn> listCols = new ArrayList<>();
        for (SysLcModelColumn c : business) {
            if (c.getIsList() != null && c.getIsList() == 1) {
                listCols.add(c);
            }
        }
        List<SysLcModelColumn> source = listCols.isEmpty() ? business : listCols;
        int limit = Math.min(5, source.size());
        for (int i = 0; i < limit; i++) {
            SysLcModelColumn c = source.get(i);
            JSONObject o = new JSONObject();
            o.put("columnName", c.getColumnName());
            o.put("columnComment", StringUtils.isEmpty(c.getColumnComment()) ? c.getColumnName() : c.getColumnComment());
            picked.add(o);
        }
        return picked;
    }

    private boolean isRelateLike(SysLcModelColumn c) {
        String ct = c.getComponentType();
        if ("input-relate".equals(ct) || "relate-dept".equals(ct) || "relate-user".equals(ct)) {
            return true;
        }
        return StringUtils.isNotEmpty(c.getRelate());
    }

    private boolean isHeavyComponent(SysLcModelColumn c) {
        String ct = c.getComponentType();
        return ct != null && EXCLUDE_SUMMARY_COMPONENTS.contains(ct);
    }

    private JSONObject buildOneSubMeta(SysLcModelTable mainModel, SysLcModelTable model) {
        JSONObject obj = new JSONObject();
        obj.put("id", model.getId());
        obj.put("tableName", model.getTableName());
        obj.put("moduleName", model.getModuleName());
        WorkPortalRelateInfo relate = relateHelper.resolveRelate(mainModel, model);
        if (relate != null) {
            obj.put("related", true);
            obj.put("linkMode", relate.getLinkMode());
            obj.put("relateFieldName", relate.getRelateFieldName());
            obj.put("fkColumnName", relate.getFkColumnName());
            obj.put("oneToOne", isOneToOne(mainModel, relate));
        } else {
            obj.put("related", false);
            obj.put("linkMode", "none");
            obj.put("relateFieldName", "");
            obj.put("fkColumnName", "");
            obj.put("oneToOne", false);
        }
        return obj;
    }

    private boolean isOneToOne(SysLcModelTable mainModel, WorkPortalRelateInfo relate) {
        if (relate == null || !"relation".equals(relate.getLinkMode()) || StringUtils.isEmpty(relate.getRelateFieldName())) {
            return false;
        }
        List<SysLcModelColumn> cols = modelService.selectModelColumnList(mainModel.getId());
        if (cols == null) {
            return false;
        }
        for (SysLcModelColumn col : cols) {
            if (relate.getRelateFieldName().equals(col.getColumnName())) {
                Integer limit = col.getSelectLimit();
                return limit != null && limit == 1;
            }
        }
        return false;
    }

    private JSONObject resolveLeftRightMeta(WorkbenchConfigDTO config, SysLcModelTable mainModel) {
        JSONObject meta = new JSONObject();
        Long leftId = config.getLeftModelId();
        Long rightId = config.getRightModelId();

        meta.put("enabled", leftId != null);
        meta.put("leftModelId", leftId);
        meta.put("rightModelId", rightId);

        if (leftId == null) {
            return meta;
        }

        SysLcModelTable leftModel = modelService.getModelTableById(leftId);
        if (leftModel == null) {
            meta.put("enabled", false);
            return meta;
        }
        meta.put("leftTableName", leftModel.getTableName());
        meta.put("leftModuleName", leftModel.getModuleName());

        WorkPortalRelateInfo leftRelate = relateHelper.resolveRelate(mainModel, leftModel);
        if (leftRelate != null) {
            meta.put("leftLinkMode", leftRelate.getLinkMode());
            meta.put("leftRelateFieldName", leftRelate.getRelateFieldName());
            meta.put("leftFkColumnName", leftRelate.getFkColumnName());
        } else {
            meta.put("leftLinkMode", "none");
        }

        if (rightId != null) {
            SysLcModelTable rightModel = modelService.getModelTableById(rightId);
            if (rightModel != null) {
                meta.put("rightTableName", rightModel.getTableName());
                meta.put("rightModuleName", rightModel.getModuleName());
                WorkPortalRelateInfo rightRelate = relateHelper.resolveRelate(leftModel, rightModel);
                if (rightRelate != null) {
                    meta.put("rightLinkMode", rightRelate.getLinkMode());
                    meta.put("rightRelateFieldName", rightRelate.getRelateFieldName());
                    meta.put("rightFkColumnName", rightRelate.getFkColumnName());
                } else {
                    meta.put("rightLinkMode", "none");
                }
            }
        }
        return meta;
    }

    /**
     * 分类导航元数据：仅来自分类配置；左侧列表模块不进入导航。
     * 每组含 tabs（完整子模块元数据），供生成页直接渲染。
     */
    private JSONArray buildCategoriesMeta(WorkbenchConfigDTO config, SysLcModelTable mainModel, Long leftModelId) {
        JSONArray result = new JSONArray();
        if (!"1".equals(config.getCategoryEnabled()) || config.getCategories() == null) {
            return result;
        }
        Set<Long> used = new HashSet<>();
        for (SysLcWorkbenchCategory cat : config.getCategories()) {
            JSONObject g = new JSONObject();
            g.put("key", "cat_" + (cat.getId() != null ? cat.getId() : cat.getOrderNum()));
            g.put("label", cat.getCategoryName());
            JSONArray tabs = new JSONArray();
            if (StringUtils.isNotEmpty(cat.getSubModelIds())) {
                try {
                    JSONArray ids = JSON.parseArray(cat.getSubModelIds());
                    for (int i = 0; i < ids.size(); i++) {
                        Long id = ids.getLong(i);
                        if (id == null || used.contains(id)) {
                            continue;
                        }
                        if (leftModelId != null && leftModelId.equals(id)) {
                            continue;
                        }
                        SysLcModelTable m = modelService.getModelTableById(id);
                        if (m == null) {
                            continue;
                        }
                        JSONObject tab = buildOneSubMeta(mainModel, m);
                        tab.put("key", m.getTableName());
                        tab.put("label", m.getModuleName());
                        tabs.add(tab);
                        used.add(id);
                    }
                } catch (Exception ignored) {
                    // ignore
                }
            }
            g.put("tabs", tabs);
            if (!tabs.isEmpty()) {
                result.add(g);
            }
        }
        return result;
    }

    private JSONArray flattenCategoryTabs(JSONArray categoryMeta) {
        JSONArray arr = new JSONArray();
        if (categoryMeta == null) {
            return arr;
        }
        for (int i = 0; i < categoryMeta.size(); i++) {
            JSONArray tabs = categoryMeta.getJSONObject(i).getJSONArray("tabs");
            if (tabs == null) {
                continue;
            }
            for (int j = 0; j < tabs.size(); j++) {
                arr.add(tabs.getJSONObject(j));
            }
        }
        return arr;
    }

    private void appendTemplate(StringBuilder sb, boolean hasTop, boolean hasLeftNav, boolean hasTopNav, JSONObject leftRight) {
        boolean lrEnabled = leftRight.getBooleanValue("enabled");
        sb.append("<template>\n");
        sb.append("  <div class=\"wb-detail\" :class=\"{ 'wb-solo': soloMode }\">\n");
        if (hasTop) {
            sb.append("    <div v-if=\"!soloMode\" class=\"wb-header\">\n");
            sb.append("      <div class=\"wb-header-bar\">\n");
            sb.append("        <div class=\"wb-header-main\">\n");
            sb.append("          <div class=\"wb-header-title-text\">{{ workbenchName }}</div>\n");
            sb.append("          <div class=\"wb-header-fields\">\n");
            sb.append("            <div v-for=\"f in infoFields\" :key=\"f.columnName\" class=\"wb-info-item\">\n");
            sb.append("              <span class=\"wb-info-label\">{{ f.columnComment }}：</span>\n");
            sb.append("              <span class=\"wb-info-value\">{{ formatValue(mainRecord[f.columnName]) }}</span>\n");
            sb.append("            </div>\n");
            sb.append("          </div>\n");
            sb.append("        </div>\n");
            sb.append("      </div>\n");
            sb.append("    </div>\n");
        }

        sb.append("    <div class=\"wb-body\">\n");
        if (hasLeftNav) {
            sb.append("      <div v-if=\"!soloMode\" class=\"wb-left-nav\">\n");
            sb.append("        <div class=\"wb-nav-item\" :class=\"{ active: activeNode === 'main' }\" @click=\"activeNode = 'main'\">\n");
            sb.append("          <span>{{ mainModuleName }}</span>\n");
            sb.append("        </div>\n");
            sb.append("        <div v-for=\"group in navGroups\" :key=\"group.key\" class=\"wb-nav-group\">\n");
            sb.append("          <div class=\"wb-nav-group-title\" :class=\"{ expanded: expandedGroups[group.key] !== false }\"\n");
            sb.append("               @click=\"toggleGroup(group.key)\">\n");
            sb.append("            <span>{{ group.label }}</span>\n");
            sb.append("            <span class=\"wb-nav-caret\">{{ expandedGroups[group.key] === false ? '▸' : '▾' }}</span>\n");
            sb.append("          </div>\n");
            sb.append("          <div v-show=\"expandedGroups[group.key] !== false\" class=\"wb-nav-group-body\">\n");
            sb.append("            <div v-for=\"tab in group.tabs\" :key=\"tab.key\" class=\"wb-nav-item\"\n");
            sb.append("                 :class=\"{ active: activeNode === tab.key }\" @click=\"activeNode = tab.key\">\n");
            sb.append("              <span>{{ tab.label }}</span>\n");
            sb.append("            </div>\n");
            sb.append("          </div>\n");
            sb.append("        </div>\n");
            if (lrEnabled) {
                sb.append("        <div class=\"wb-left-list-panel\">\n");
                sb.append("          <div class=\"wb-left-list-head\">\n");
                sb.append("            <span>{{ leftRight.leftModuleName }}</span>\n");
                sb.append("            <el-button type=\"primary\" link size=\"small\" @click=\"addLeftRow\">添加{{ leftRight.leftModuleName }}</el-button>\n");
                sb.append("          </div>\n");
                sb.append("          <lc-list v-if=\"leftRight.leftTableName\" ref=\"leftListRef\"\n");
                sb.append("            :table-name=\"leftRight.leftTableName\"\n");
                sb.append("            :default-query-params=\"leftQueryParams\"\n");
                sb.append("            view-type=\"table\" layout-mode=\"compact\"\n");
                sb.append("            :show-operations=\"false\" :row-buttons=\"[]\"\n");
                sb.append("            :toolbar-buttons=\"['add','edit','batchDelete']\"\n");
                sb.append("            :show-search=\"false\" :show-advanced=\"false\" :page-size=\"8\"\n");
                sb.append("            :extra-form-data=\"leftExtraFormData\"\n");
                sb.append("            @row-click=\"onLeftRowClick\" />\n");
                sb.append("        </div>\n");
            }
            sb.append("      </div>\n");
        }

        sb.append("      <div class=\"wb-content\">\n");
        if (hasTopNav) {
            sb.append("        <el-tabs v-if=\"!soloMode\" v-model=\"activeNode\" class=\"wb-top-tabs\">\n");
            sb.append("          <el-tab-pane :label=\"mainModuleName\" name=\"main\" />\n");
            sb.append("          <el-tab-pane v-for=\"tab in flatTabs\" :key=\"tab.key\" :label=\"tab.label\" :name=\"tab.key\" />\n");
            if (lrEnabled) {
                sb.append("          <el-tab-pane :label=\"leftRight.leftModuleName\" name=\"lr_panel\" />\n");
            }
            sb.append("        </el-tabs>\n");
        }

        sb.append("        <div v-show=\"activeNode === 'main'\" class=\"wb-tab-content\">\n");
        sb.append("          <lc-form :table-name=\"mainTableName\" :id=\"currentId\" mode=\"edit\" @saved=\"onMainSaved\" />\n");
        sb.append("        </div>\n");

        sb.append("        <div v-for=\"sub in navSubModels\" :key=\"sub.tableName\" v-show=\"activeNode === sub.tableName\" class=\"wb-tab-content\">\n");
        sb.append("          <lc-relate-form-list v-if=\"sub.related && sub.relateFieldName\"\n");
        sb.append("            :table-name=\"mainTableName\" :id=\"currentId\"\n");
        sb.append("            :default-active-field=\"sub.relateFieldName\" nav-position=\"none\" />\n");
        sb.append("          <lc-list v-else\n");
        sb.append("            :table-name=\"sub.tableName\" view-type=\"table\"\n");
        sb.append("            :show-operations=\"false\" :row-buttons=\"[]\"\n");
        sb.append("            :toolbar-buttons=\"['add','edit','view','batchDelete','import','export']\" />\n");
        sb.append("        </div>\n");

        if (lrEnabled) {
            sb.append("        <div v-show=\"activeNode === 'lr_panel'\" class=\"wb-tab-content wb-lr-right\">\n");
            if (!hasLeftNav) {
                sb.append("          <div class=\"wb-lr-split\">\n");
                sb.append("            <div class=\"wb-lr-split-left\">\n");
                sb.append("              <div class=\"wb-left-list-head\">\n");
                sb.append("                <span>{{ leftRight.leftModuleName }}</span>\n");
                sb.append("                <el-button type=\"primary\" link size=\"small\" @click=\"addLeftRow\">添加{{ leftRight.leftModuleName }}</el-button>\n");
                sb.append("              </div>\n");
                sb.append("              <lc-list v-if=\"leftRight.leftTableName\" ref=\"leftListRef\"\n");
                sb.append("                :table-name=\"leftRight.leftTableName\"\n");
                sb.append("                :default-query-params=\"leftQueryParams\"\n");
                sb.append("                view-type=\"table\" layout-mode=\"compact\"\n");
                sb.append("                :show-operations=\"false\" :row-buttons=\"[]\"\n");
                sb.append("                :toolbar-buttons=\"['add','edit','batchDelete']\"\n");
                sb.append("                :show-search=\"false\" :show-advanced=\"false\" :page-size=\"8\"\n");
                sb.append("                :extra-form-data=\"leftExtraFormData\"\n");
                sb.append("                @row-click=\"onLeftRowClick\" />\n");
                sb.append("            </div>\n");
                sb.append("            <div class=\"wb-lr-split-right\">\n");
            }
            sb.append("          <div class=\"wb-lr-right-head\">\n");
            sb.append("            <span>{{ leftRight.rightModuleName || '详情' }}</span>\n");
            sb.append("            <el-button v-if=\"leftRight.rightTableName && selectedLeftId\" type=\"primary\" link size=\"small\"\n");
            sb.append("              @click=\"addRightRow\">添加{{ leftRight.rightModuleName }}</el-button>\n");
            sb.append("          </div>\n");
            sb.append("          <lc-list v-if=\"leftRight.rightTableName && selectedLeftId\"\n");
            sb.append("            :table-name=\"leftRight.rightTableName\"\n");
            sb.append("            :default-query-params=\"rightQueryParams\"\n");
            sb.append("            view-type=\"table\" :show-operations=\"false\" :row-buttons=\"[]\"\n");
            sb.append("            :toolbar-buttons=\"['add','edit','view','batchDelete','import','export']\"\n");
            sb.append("            :extra-form-data=\"rightExtraFormData\" />\n");
            sb.append("          <lc-form v-else-if=\"selectedLeftId && leftRight.leftTableName\"\n");
            sb.append("            :table-name=\"leftRight.leftTableName\" :id=\"selectedLeftId\" mode=\"edit\" />\n");
            sb.append("          <el-empty v-else description=\"请在左侧选择一条数据\" :image-size=\"72\" />\n");
            if (!hasLeftNav) {
                sb.append("            </div>\n");
                sb.append("          </div>\n");
            }
            sb.append("        </div>\n");
        }

        sb.append("      </div>\n");
        sb.append("    </div>\n");
        sb.append("  </div>\n");
        sb.append("</template>\n\n");
    }

    private void appendScript(StringBuilder sb, WorkbenchConfigDTO config, SysLcModelTable mainModel,
                              JSONArray infoFields, JSONArray navSubMeta, JSONArray categoryMeta,
                              JSONObject leftRight) {
        sb.append("<script setup>\n");
        sb.append("import { ref, computed, reactive, onMounted, watch } from 'vue'\n");
        sb.append("import { useRoute } from 'vue-router'\n");
        sb.append("import request from '@/utils/request'\n\n");

        sb.append("const route = useRoute()\n");
        sb.append("const workbenchName = '").append(escapeJs(config.getWorkbenchName())).append("'\n");
        sb.append("const mainModuleName = '").append(escapeJs(mainModel.getModuleName())).append("'\n");
        sb.append("const mainTableName = '").append(escapeJs(mainModel.getTableName())).append("'\n");
        sb.append("const currentId = computed(() => route.query?.id || route.query?.mainId)\n");
        // 浏览器参数：
        //   node = 左侧树节点 key（main | 子模块表名 | lr_panel），决定右侧区域显示哪块内容
        //   only = 1/true 时仅渲染右侧对应区域（隐藏顶栏与左侧树，便于嵌入/预取）
        sb.append("const queryNode = computed(() => {\n");
        sb.append("  const q = route.query || {}\n");
        sb.append("  const raw = q.node || q.panel || q.menu || ''\n");
        sb.append("  return Array.isArray(raw) ? String(raw[0] || '') : String(raw || '')\n");
        sb.append("})\n");
        sb.append("const soloMode = computed(() => {\n");
        sb.append("  const q = route.query || {}\n");
        sb.append("  const raw = q.only ?? q.solo ?? q.embed\n");
        sb.append("  const v = Array.isArray(raw) ? raw[0] : raw\n");
        sb.append("  return v === true || v === 1 || v === '1' || v === 'true'\n");
        sb.append("})\n");
        sb.append("const activeNode = ref('main')\n");
        sb.append("const mainRecord = ref({})\n");
        sb.append("const infoFields = ").append(infoFields.toJSONString()).append("\n");
        // 导航子模块：仅分类配置中的模块（不含左侧数据列表）
        sb.append("const navSubModels = ").append(navSubMeta.toJSONString()).append("\n");
        // 分类分组：每组 tabs 含完整子模块元数据
        sb.append("const categoryMeta = ").append(categoryMeta.toJSONString()).append("\n");
        sb.append("const leftRight = ").append(leftRight.toJSONString()).append("\n");
        sb.append("const selectedLeftId = ref(null)\n");
        sb.append("const leftListRef = ref(null)\n");
        sb.append("const expandedGroups = reactive({})\n\n");

        sb.append("const navGroups = computed(() => {\n");
        sb.append("  return (categoryMeta || []).map(g => ({\n");
        sb.append("    key: g.key,\n");
        sb.append("    label: g.label,\n");
        sb.append("    tabs: (g.tabs || []).map(t => ({\n");
        sb.append("      key: t.key || t.tableName,\n");
        sb.append("      label: t.label || t.moduleName\n");
        sb.append("    }))\n");
        sb.append("  })).filter(g => g.tabs.length)\n");
        sb.append("})\n\n");

        sb.append("const flatTabs = computed(() => {\n");
        sb.append("  const list = []\n");
        sb.append("  for (const g of navGroups.value) list.push(...g.tabs)\n");
        sb.append("  return list\n");
        sb.append("})\n\n");

        sb.append("const validNodeKeys = computed(() => {\n");
        sb.append("  const keys = new Set(['main'])\n");
        sb.append("  for (const t of flatTabs.value) keys.add(t.key)\n");
        sb.append("  if (leftRight.enabled) keys.add('lr_panel')\n");
        sb.append("  return keys\n");
        sb.append("})\n\n");

        sb.append("function resolveNodeKey(raw) {\n");
        sb.append("  if (!raw) return 'main'\n");
        sb.append("  if (validNodeKeys.value.has(raw)) return raw\n");
        sb.append("  const byName = (navSubModels || []).find(s => s.moduleName === raw || s.tableName === raw)\n");
        sb.append("  if (byName) return byName.tableName\n");
        sb.append("  if (leftRight.enabled && (raw === leftRight.leftTableName || raw === leftRight.leftModuleName)) return 'lr_panel'\n");
        sb.append("  return 'main'\n");
        sb.append("}\n\n");

        sb.append("function applyRouteNode() {\n");
        sb.append("  const key = resolveNodeKey(queryNode.value)\n");
        sb.append("  activeNode.value = key\n");
        sb.append("  for (const g of categoryMeta || []) {\n");
        sb.append("    const hit = (g.tabs || []).some(t => (t.key || t.tableName) === key)\n");
        sb.append("    if (hit) expandedGroups[g.key] = true\n");
        sb.append("  }\n");
        sb.append("}\n\n");

        sb.append("const leftQueryParams = computed(() => {\n");
        sb.append("  const p = {}\n");
        sb.append("  if (!currentId.value) return p\n");
        sb.append("  if (leftRight.leftLinkMode === 'fk' && leftRight.leftFkColumnName) {\n");
        sb.append("    p[leftRight.leftFkColumnName] = currentId.value\n");
        sb.append("  }\n");
        sb.append("  return p\n");
        sb.append("})\n\n");

        sb.append("const rightQueryParams = computed(() => {\n");
        sb.append("  const p = {}\n");
        sb.append("  if (!selectedLeftId.value) return p\n");
        sb.append("  if (leftRight.rightLinkMode === 'fk' && leftRight.rightFkColumnName) {\n");
        sb.append("    p[leftRight.rightFkColumnName] = selectedLeftId.value\n");
        sb.append("  }\n");
        sb.append("  return p\n");
        sb.append("})\n\n");

        sb.append("const leftExtraFormData = computed(() => {\n");
        sb.append("  const d = {}\n");
        sb.append("  if (leftRight.leftLinkMode === 'fk' && leftRight.leftFkColumnName && currentId.value) {\n");
        sb.append("    d[leftRight.leftFkColumnName] = currentId.value\n");
        sb.append("  }\n");
        sb.append("  return d\n");
        sb.append("})\n\n");

        sb.append("const rightExtraFormData = computed(() => {\n");
        sb.append("  const d = {}\n");
        sb.append("  if (leftRight.rightLinkMode === 'fk' && leftRight.rightFkColumnName && selectedLeftId.value) {\n");
        sb.append("    d[leftRight.rightFkColumnName] = selectedLeftId.value\n");
        sb.append("  }\n");
        sb.append("  return d\n");
        sb.append("})\n\n");

        sb.append("function toggleGroup(key) {\n");
        sb.append("  expandedGroups[key] = expandedGroups[key] === false\n");
        sb.append("}\n\n");

        sb.append("function formatValue(v) {\n");
        sb.append("  if (v === null || v === undefined || v === '') return '—'\n");
        sb.append("  if (typeof v === 'object') { try { return JSON.stringify(v) } catch (e) { return String(v) } }\n");
        sb.append("  return v\n");
        sb.append("}\n\n");

        sb.append("async function loadMainRecord() {\n");
        sb.append("  if (!currentId.value) return\n");
        sb.append("  try {\n");
        sb.append("    const res = await request({ url: '/lowCode/data/' + mainTableName + '/' + currentId.value, method: 'get' })\n");
        sb.append("    if (res.code === 200 && res.data) mainRecord.value = res.data\n");
        sb.append("  } catch (e) { console.error(e) }\n");
        sb.append("}\n\n");

        sb.append("function onMainSaved() { loadMainRecord() }\n\n");

        sb.append("function onLeftRowClick(row) {\n");
        sb.append("  selectedLeftId.value = row?.id\n");
        sb.append("  activeNode.value = 'lr_panel'\n");
        sb.append("}\n\n");

        sb.append("function addLeftRow() {\n");
        sb.append("  activeNode.value = 'lr_panel'\n");
        sb.append("  leftListRef.value?.handleAdd?.()\n");
        sb.append("}\n\n");

        sb.append("function addRightRow() {\n");
        sb.append("  activeNode.value = 'lr_panel'\n");
        sb.append("}\n\n");

        sb.append("watch(currentId, (id) => { if (id) loadMainRecord() }, { immediate: true })\n");
        sb.append("watch(queryNode, () => applyRouteNode(), { immediate: true })\n\n");

        sb.append("onMounted(() => {\n");
        sb.append("  for (const g of categoryMeta) expandedGroups[g.key] = true\n");
        sb.append("  applyRouteNode()\n");
        sb.append("})\n");
        sb.append("</script>\n\n");
    }

    private void appendStyle(StringBuilder sb, boolean hasLeftNav) {
        sb.append("<style scoped lang=\"scss\">\n");
        sb.append(".wb-detail { display: flex; flex-direction: column; height: 100%; overflow: hidden; box-sizing: border-box; background: #f0f2f5; }\n");
        sb.append(".wb-detail.wb-solo { background: #fff; }\n");
        sb.append(".wb-detail.wb-solo .wb-body { padding: 0; }\n");
        sb.append(".wb-detail.wb-solo .wb-content { box-shadow: none; border-radius: 0; }\n");
        sb.append(".wb-header { flex-shrink: 0; margin: 12px 16px 8px; background: #fff; border-radius: 8px; overflow: hidden; }\n");
        sb.append(".wb-header-bar { padding: 10px 16px; min-height: 90px; box-sizing: border-box;\n");
        sb.append("  background: linear-gradient(135deg, #409eff 0%, #337ecc 100%); color: #fff; }\n");
        sb.append(".wb-header-title-text { font-size: 16px; font-weight: 600; margin-bottom: 8px; }\n");
        sb.append(".wb-header-fields { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 6px 16px; }\n");
        sb.append(".wb-info-item { display: flex; align-items: center; font-size: 13px; min-width: 0; }\n");
        sb.append(".wb-info-label { color: rgba(255,255,255,.85); white-space: nowrap; margin-right: 4px; }\n");
        sb.append(".wb-info-value { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }\n");
        sb.append(".wb-body { flex: 1; min-height: 0; display: flex; padding: 0 16px 16px; gap: 12px; }\n");
        if (hasLeftNav) {
            sb.append(".wb-left-nav { width: 260px; min-width: 260px; background: #fff; border-radius: 8px; padding: 12px 10px;\n");
            sb.append("  overflow-y: auto; box-shadow: 0 2px 8px rgba(0,0,0,.06); display: flex; flex-direction: column; gap: 8px; }\n");
            sb.append(".wb-nav-group { margin-bottom: 4px; }\n");
            sb.append(".wb-nav-group-title { display: flex; align-items: center; justify-content: space-between; height: 48px; padding: 0 14px;\n");
            sb.append("  border-radius: 8px; background: #f0f5ff; border: 1px solid transparent; cursor: pointer; font-weight: 600; color: #606266;\n");
            sb.append("  box-shadow: 0 2px 6px rgba(0,0,0,.06); margin: 4px 0; }\n");
            sb.append(".wb-nav-group-title:hover, .wb-nav-group-title.expanded { background: #dbeafe; border-color: #409eff; }\n");
            sb.append(".wb-nav-group-body { padding: 4px 0 4px 4px; }\n");
            sb.append(".wb-nav-item { display: flex; align-items: center; height: 44px; padding: 0 14px; margin: 4px 0; border-radius: 8px;\n");
            sb.append("  cursor: pointer; color: #606266; border: 1px solid transparent; box-shadow: 0 2px 6px rgba(0,0,0,.04); transition: all .2s; }\n");
            sb.append(".wb-nav-item:hover { background: #eef4ff; border-color: #409eff; }\n");
            sb.append(".wb-nav-item.active { background: #dbeafe; border-color: #409eff; font-weight: 600; box-shadow: 0 0 0 2px rgba(64,158,255,.25); }\n");
            sb.append(".wb-left-list-panel { margin-top: 8px; border-top: 1px solid #ebeef5; padding-top: 10px; }\n");
            sb.append(".wb-left-list-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 8px; font-weight: 600; color: #606266; }\n");
        }
        sb.append(".wb-content { flex: 1; min-width: 0; background: #fff; border-radius: 8px; padding: 12px 16px; overflow: auto;\n");
        sb.append("  box-shadow: 0 2px 8px rgba(0,0,0,.06); }\n");
        sb.append(".wb-top-tabs { margin-bottom: 12px; }\n");
        sb.append(".wb-tab-content { min-height: 200px; }\n");
        sb.append(".wb-lr-right-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px; font-weight: 600; }\n");
        sb.append(".wb-lr-split { display: flex; gap: 12px; min-height: 360px; }\n");
        sb.append(".wb-lr-split-left { width: 38%; min-width: 280px; border-right: 1px solid #ebeef5; padding-right: 12px; }\n");
        sb.append(".wb-lr-split-right { flex: 1; min-width: 0; }\n");
        sb.append("</style>\n");
    }

    private String escapeJs(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "\\\\").replace("'", "\\'");
    }

    private String escapeSql(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("'", "''");
    }
}
