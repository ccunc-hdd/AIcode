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
 * 通用工作台发布器：组装 configJson、创建数据服务、保存前端生成的 Vue 源码并发布。
 * <p>页面模板由前端 pc-workbench.js 生成，后端不负责拼接 Vue/HTML 代码。</p>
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

    public Long generate(WorkbenchConfigDTO config, String vueSource) throws Exception {
        SysLcModelTable mainModel = modelService.getModelTableById(config.getMainModelId());
        if (mainModel == null) {
            throw new ServiceException("主模块不存在");
        }
        if (StringUtils.isEmpty(vueSource)) {
            throw new ServiceException("页面源码不能为空，请由前端生成器构建 vueSource 后提交");
        }

        String pageCode = "workbench_" + config.getId();
        String servicePrefix = "api_wb_" + config.getId();

        createConfigDataService(config, mainModel, servicePrefix);
        syncBizRules(config, servicePrefix);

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
        publishDTO.setModelId(mainModel.getId());
        publishDTO.setVersionNum(dynamicPageService.getNextVersion(
                pageCode, LowCodeConstants.TERMINAL_PC, mainModel.getId()));
        publishDTO.setRoutePath("/dynamic/" + mainModel.getTableName() + "/" + pageCode);
        publishDTO.setTerminalType(LowCodeConstants.TERMINAL_PC);
        dynamicPageService.publishVersion(publishDTO);

        return pageSource.getId();
    }

    public JSONObject buildConfigJsonPublic(WorkbenchConfigDTO config) {
        SysLcModelTable mainModel = modelService.getModelTableById(config.getMainModelId());
        if (mainModel == null) {
            throw new ServiceException("主模块不存在");
        }
        JSONObject root = buildConfigJson(config, mainModel);
        root.put("servicePrefix", "api_wb_" + config.getId());
        return root;
    }

    private void createConfigDataService(WorkbenchConfigDTO config, SysLcModelTable mainModel, String prefix) {
        JSONObject payload = buildConfigJson(config, mainModel);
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

    private JSONObject buildConfigJson(WorkbenchConfigDTO config, SysLcModelTable mainModel) {
        List<SysLcModelColumn> mainColumns = modelService.selectModelColumnList(mainModel.getId());
        JSONObject leftRight = resolveLeftRightMeta(config, mainModel);
        JSONArray categoryMeta = buildCategoriesMeta(config, mainModel, leftRight.getLong("leftModelId"));

        JSONObject root = new JSONObject();
        root.put("id", config.getId());
        root.put("workbenchName", config.getWorkbenchName());
        root.put("layoutStyle", config.getLayoutStyle() == null ? "top_left" : config.getLayoutStyle());
        root.put("categoryEnabled", config.getCategoryEnabled());
        root.put("mainModelId", mainModel.getId());
        root.put("mainTableName", mainModel.getTableName());
        root.put("mainModuleName", mainModel.getModuleName());
        root.put("infoFields", resolveInfoFields(mainColumns));
        root.put("mainFormFields", resolveFormFields(mainColumns));
        root.put("leftRight", leftRight);
        root.put("categoryMeta", categoryMeta);
        root.put("navSubModels", flattenCategoryTabs(categoryMeta));
        return root;
    }

    private JSONArray resolveInfoFields(List<SysLcModelColumn> columns) {
        JSONArray picked = new JSONArray();
        if (columns == null) {
            return picked;
        }
        List<SysLcModelColumn> business = filterBusinessFields(columns);
        List<SysLcModelColumn> listCols = new ArrayList<>();
        for (SysLcModelColumn c : business) {
            if (c.getIsList() != null && c.getIsList() == 1) {
                listCols.add(c);
            }
        }
        List<SysLcModelColumn> source = listCols.isEmpty() ? business : listCols;
        int limit = Math.min(5, source.size());
        for (int i = 0; i < limit; i++) {
            picked.add(toFieldMeta(source.get(i)));
        }
        return picked;
    }

    private JSONArray resolveFormFields(List<SysLcModelColumn> columns) {
        JSONArray picked = new JSONArray();
        if (columns == null) {
            return picked;
        }
        // 与 pc-form 一致：业务字段全量入表单（含上传/关联/编辑器等）
        for (SysLcModelColumn c : columns) {
            if (!"business".equals(c.getColumnCategory())) {
                continue;
            }
            if ("id".equalsIgnoreCase(c.getColumnName())) {
                continue;
            }
            picked.add(toFormFieldMeta(c));
        }
        return picked;
    }

    private JSONObject toFormFieldMeta(SysLcModelColumn c) {
        JSONObject o = toFieldMeta(c);
        o.put("componentType", normalizeFormComponentType(c.getComponentType()));
        o.put("relate", c.getRelate());
        o.put("relateType", StringUtils.isEmpty(c.getRelateType()) ? "select" : c.getRelateType());
        o.put("span", c.getSpan());
        o.put("columnCategory", c.getColumnCategory());
        return o;
    }

    private String normalizeFormComponentType(String ct) {
        if (StringUtils.isEmpty(ct)) {
            return "input";
        }
        if ("number".equals(ct)) {
            return "input-number";
        }
        if ("date".equals(ct)) {
            return "date-picker";
        }
        if ("date-time".equals(ct)) {
            return "datetime";
        }
        if ("upload-image".equals(ct) || "image".equals(ct)) {
            return "image-upload";
        }
        if ("upload-file".equals(ct) || "file".equals(ct)) {
            return "upload";
        }
        if ("audio-upload".equals(ct)) {
            return "audio";
        }
        if ("video-upload".equals(ct)) {
            return "video";
        }
        if ("related".equals(ct)) {
            return "input-relate";
        }
        return ct;
    }

    private JSONArray resolveListColumns(List<SysLcModelColumn> columns) {
        JSONArray picked = new JSONArray();
        if (columns == null) {
            return picked;
        }
        List<SysLcModelColumn> listCols = new ArrayList<>();
        List<SysLcModelColumn> business = new ArrayList<>();
        for (SysLcModelColumn c : filterBusinessFields(columns)) {
            if ("id".equalsIgnoreCase(c.getColumnName())) {
                continue;
            }
            business.add(c);
            if (c.getIsList() != null && c.getIsList() == 1) {
                listCols.add(c);
            }
        }
        List<SysLcModelColumn> source = listCols.isEmpty() ? business : listCols;
        int limit = Math.min(6, source.size());
        for (int i = 0; i < limit; i++) {
            picked.add(toFieldMeta(source.get(i)));
        }
        return picked;
    }

    private JSONArray resolveQueryFields(List<SysLcModelColumn> columns) {
        JSONArray picked = new JSONArray();
        if (columns == null) {
            return picked;
        }
        for (SysLcModelColumn c : filterBusinessFields(columns)) {
            if ("id".equalsIgnoreCase(c.getColumnName())) {
                continue;
            }
            if (c.getIsQuery() != null && c.getIsQuery() == 1) {
                picked.add(toFieldMeta(c));
            }
        }
        return picked;
    }

    private List<SysLcModelColumn> filterBusinessFields(List<SysLcModelColumn> columns) {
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
        return business;
    }

    private JSONObject toFieldMeta(SysLcModelColumn c) {
        JSONObject o = new JSONObject();
        o.put("columnName", c.getColumnName());
        o.put("columnComment", StringUtils.isEmpty(c.getColumnComment()) ? c.getColumnName() : c.getColumnComment());
        o.put("componentType", normalizeComponentType(c.getComponentType()));
        o.put("required", c.getIsRequired() != null && c.getIsRequired() == 1);
        o.put("optionType", c.getOptionType());
        o.put("options", c.getOptions());
        return o;
    }

    private String normalizeComponentType(String ct) {
        if (StringUtils.isEmpty(ct)) {
            return "input";
        }
        if ("input-number".equals(ct) || "number".equals(ct)) {
            return "number";
        }
        if ("datetime".equals(ct) || "date-time".equals(ct)) {
            return "datetime";
        }
        if ("date".equals(ct) || "daterange".equals(ct) || "date-picker".equals(ct)) {
            return "date";
        }
        if ("textarea".equals(ct)) {
            return "textarea";
        }
        if ("switch".equals(ct) || "radio".equals(ct) || "checkbox".equals(ct)
                || "checkbox-group".equals(ct) || "select".equals(ct) || "select-multiple".equals(ct)
                || "cascader".equals(ct) || "tree-select".equals(ct) || "transfer".equals(ct)) {
            return ct;
        }
        return "input";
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
        obj.put("key", model.getTableName());
        obj.put("label", model.getModuleName());
        List<SysLcModelColumn> cols = modelService.selectModelColumnList(model.getId());
        obj.put("columns", resolveListColumns(cols));
        obj.put("queryFields", resolveQueryFields(cols));
        obj.put("formFields", resolveFormFields(cols));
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
        List<SysLcModelColumn> leftCols = modelService.selectModelColumnList(leftModel.getId());
        meta.put("leftColumns", resolveListColumns(leftCols));
        meta.put("leftQueryFields", resolveQueryFields(leftCols));
        meta.put("leftFormFields", resolveFormFields(leftCols));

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
                List<SysLcModelColumn> rightCols = modelService.selectModelColumnList(rightModel.getId());
                meta.put("rightColumns", resolveListColumns(rightCols));
                meta.put("rightQueryFields", resolveQueryFields(rightCols));
                meta.put("rightFormFields", resolveFormFields(rightCols));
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
                        tabs.add(buildOneSubMeta(mainModel, m));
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

    private String escapeSql(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("'", "''");
    }
}
