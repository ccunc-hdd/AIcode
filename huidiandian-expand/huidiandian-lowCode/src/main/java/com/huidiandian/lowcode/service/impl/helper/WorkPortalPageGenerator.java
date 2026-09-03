package com.huidiandian.lowcode.service.impl.helper;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageRegistry;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcWorkPortalBizStage;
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

import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 通用工作门户发布器：创建数据服务、保存前端生成的 Vue 源码并发布。
 * <p>页面模板由前端 pc-work-portal.js 生成，后端不负责拼接 Vue 代码。</p>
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
        if (StringUtils.isEmpty(vueSource)) {
            throw new ServiceException("页面源码不能为空，请由前端生成器构建 vueSource 后提交");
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
                item.put("mainQueryCondition", stage.getMainQueryCondition());
                item.put("orderNum", stage.getOrderNum());
                item.put("showMainPagination", stage.getShowMainPagination());
                item.put("showMainQuery", stage.getShowMainQuery());
                item.put("subLinkType", stage.getSubLinkType());
                item.put("workbenchPageId", stage.getWorkbenchPageId());
                item.put("workbenchRoute", relateHelper.resolvePageRoute(stage.getWorkbenchPageId()));
                item.put("serviceCode", "api_wp_" + config.getId() + "_biz_" + stage.getId());
                item.put("subModels", relateHelper.enrichSubModels(mainModel, subModelIds));
                item.put("otherModels", resolveModelMeta(parseJsonArray(stage.getOtherModelIds())));
                bizArr.add(item);
            }
        }
        root.put("bizStages", bizArr);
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

    private void createBizStageDataService(SysLcModelTable mainModel, SysLcWorkPortalBizStage stage, String prefix) {
        String code = prefix + "_biz_" + stage.getId();
        String sql = relateHelper.buildBizStageSql(mainModel, stage, parseJsonArray(stage.getSubModelIds()));
        upsertDataService(code, "工作门户业务阶段-" + stage.getStageName(), sql, null);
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
