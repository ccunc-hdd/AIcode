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
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcWorkPortalBizStage;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.dto.WorkPortalConfigDTO;
import com.huidiandian.lowcode.mapper.SysLcDataServiceMapper;
import com.huidiandian.lowcode.mapper.SysLcPageSourceMapper;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.common.utils.spring.SpringUtils;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 通用工作门户发布器：创建数据服务、保存前端生成的 Vue 源码并发布。
 * <p>页面模板由前端 pc-work-portal.js 生成，后端不负责拼接 Vue 代码。</p>
 */
@Component
public class WorkPortalPageGenerator {

    private static final Logger log = LoggerFactory.getLogger(WorkPortalPageGenerator.class);

    @Autowired
    private SysLcDynamicPageService dynamicPageService;

    @Autowired
    private SysLcDataServiceMapper dataServiceMapper;

    @Autowired
    private ISysLcModelService modelService;

    @Autowired
    private WorkPortalRelateHelper relateHelper;

    @Autowired
    private SysLcPageSourceMapper pageSourceMapper;

    @Autowired(required = false)
    private RedisTemplate<Object, Object> redisTemplate;

    public Long generate(WorkPortalConfigDTO config, String vueSource) throws Exception {
        return generate(config, vueSource, LowCodeConstants.TERMINAL_PC);
    }

    /**
     * 生成并发布工作门户页面。
     * <p>电脑版与手机版共用同一 pageCode（sys_lc_page_source 唯一键含 terminal_type），
     * 数据服务两端共用，手机版只换页面形态与路由前缀（/mobile/dynamic/...）。</p>
     *
     * @param terminalType pc 电脑版；mobile 手机版
     */
    public Long generate(WorkPortalConfigDTO config, String vueSource, String terminalType) throws Exception {
        SysLcModelTable mainModel = modelService.getModelTableById(config.getMainModelId());
        if (mainModel == null) {
            throw new ServiceException("主模块不存在");
        }
        if (config.getBizStages() == null || config.getBizStages().isEmpty()) {
            throw new ServiceException("请先配置业务阶段后再生成页面");
        }
        if (StringUtils.isEmpty(vueSource)) {
            throw new ServiceException("页面源码不能为空，请由前端生成器构建 vueSource 后提交");
        }

        String resolvedTerminal = LowCodeConstants.TERMINAL_MOBILE.equals(terminalType)
                ? LowCodeConstants.TERMINAL_MOBILE : LowCodeConstants.TERMINAL_PC;
        boolean mobile = LowCodeConstants.TERMINAL_MOBILE.equals(resolvedTerminal);
        String pageCode = "wp_" + config.getId();
        String servicePrefix = "api_wp_" + config.getId();

        // 先落库页面（挂主模块），再只生成业务阶段列表数据服务并绑定 pageId
        // 配置已写入 vueSource，不再落 _config 型数据服务
        SysLcPageSource pageSource = buildPageSource(config, mainModel, pageCode, vueSource, resolvedTerminal);
        if (mobile) {
            SysLcPageSource existing = selectPageSource(pageCode, resolvedTerminal, mainModel.getId());
            if (existing != null) {
                pageSource.setId(existing.getId());
            }
        }
        dynamicPageService.saveSource(pageSource);
        Long pageId = pageSource.getId();

        removeUnusedConfigDataService(servicePrefix);
        Set<String> createdServiceCodes = new HashSet<>();
        if (config.getBizStages() != null) {
            for (SysLcWorkPortalBizStage stage : config.getBizStages()) {
                createBizStageDataService(mainModel, stage, servicePrefix, pageId, createdServiceCodes);
                createStageSubModuleListServices(mainModel, stage, servicePrefix, pageId, createdServiceCodes);
                createStageOtherModuleListServices(stage, servicePrefix, pageId, createdServiceCodes);
            }
        }

        PagePublishDTO publishDTO = new PagePublishDTO();
        publishDTO.setPageCode(pageCode);
        publishDTO.setModelId(mainModel.getId());
        publishDTO.setVersionNum(dynamicPageService.getNextVersion(
                pageCode, resolvedTerminal, mainModel.getId()));
        publishDTO.setRoutePath((mobile ? "/mobile" : "") + "/dynamic/" + mainModel.getTableName() + "/" + pageCode);
        publishDTO.setTerminalType(resolvedTerminal);
        dynamicPageService.publishVersion(publishDTO);

        // 直写 Mapper 不走 @CacheEvict，事务提交后再清，避免接口继续跑旧 SQL
        refreshPortalCacheAfterCommit(servicePrefix, createdServiceCodes);

        return pageId;
    }

    /** 按（页面编码 + 终端 + 模型）查页面源码记录，用于手机版记录的更新而非重复新增 */
    private SysLcPageSource selectPageSource(String pageCode, String terminalType, Long modelId) {
        SysLcPageSource query = new SysLcPageSource();
        query.setPageCode(pageCode);
        query.setTerminalType(terminalType);
        query.setModelId(modelId);
        List<SysLcPageSource> list = dynamicPageService.selectSourceList(query);
        return (list == null || list.isEmpty()) ? null : list.get(0);
    }

    private SysLcPageSource buildPageSource(WorkPortalConfigDTO config, SysLcModelTable mainModel,
            String pageCode, String vueSource, String terminalType) {
        boolean mobile = LowCodeConstants.TERMINAL_MOBILE.equals(terminalType);
        SysLcPageSource pageSource = new SysLcPageSource();
        pageSource.setPageCode(pageCode);
        pageSource.setPageName(config.getPortalName() + (mobile ? "（手机版）" : ""));
        pageSource.setVueSource(vueSource);
        pageSource.setStatus("0");
        pageSource.setTerminalType(terminalType);
        pageSource.setModelId(mainModel.getId());
        pageSource.setPageCategory(mainModel.getCategoryId());
        pageSource.setPageFunctionType(LowCodeConstants.PAGE_FUNC_ID_PORTAL);
        pageSource.setPageType("list");
        pageSource.setPageDescription("通用工作门户：" + config.getPortalName() + (mobile ? "（手机版）" : ""));
        // 配置表只保存电脑版页面 id，手机版记录按（编码+终端+模型）定位
        if (!mobile && config.getPageId() != null) {
            pageSource.setId(config.getPageId());
        }
        return pageSource;
    }

    /** 历史遗留的配置型数据服务已无调用方，重新生成时清理 */
    private void removeUnusedConfigDataService(String prefix) {
        SysLcDataService existing = dataServiceMapper.selectSysLcDataServiceByCode(prefix + "_config");
        if (existing != null && existing.getId() != null) {
            dataServiceMapper.deleteSysLcDataServiceById(existing.getId());
        }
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
        root.put("firstSelectField", relateHelper.resolveFirstSelectField(mainModel));

        String servicePrefix = "api_wp_" + config.getId();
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
                JSONArray subModels = relateHelper.enrichSubModels(mainModel, subModelIds);
                enrichSubModelServiceCodes(subModels, servicePrefix);
                JSONObject item = new JSONObject();
                item.put("id", stage.getId());
                item.put("stageName", stage.getStageName());
                item.put("mainQueryCondition", stage.getMainQueryCondition());
                item.put("orderNum", stage.getOrderNum());
                item.put("showMainPagination", stage.getShowMainPagination());
                item.put("showMainQuery", stage.getShowMainQuery());
                item.put("mainCardColumns", "1".equals(stage.getMainCardColumns()) ? "1" : "2");
                item.put("mainButtons", parseJsonArray(stage.getMainButtons()));
                item.put("mainListStyle", "table".equals(stage.getMainListStyle()) ? "table" : "card");
                item.put("subLinkType", stage.getSubLinkType());
                item.put("workbenchPageId", stage.getWorkbenchPageId());
                item.put("workbenchRoute", relateHelper.resolvePageRoute(stage.getWorkbenchPageId()));
                item.put("workbenches", buildWorkbenchEntries(stage));
                item.put("serviceCode", servicePrefix + "_biz_" + stage.getId());
                item.put("subModels", subModels);
                item.put("otherModels", resolveOtherModelMeta(parseJsonArray(stage.getOtherModelIds()), servicePrefix));
                bizArr.add(item);
            }
        }
        root.put("bizStages", bizArr);
        return root;
    }

    /**
     * 构建业务阶段的工作台入口列表（支持多选）。
     * <p>优先读取 workbench_page_ids（JSON 数组），为空时回退到历史的单选 workbench_page_id；
     * 未发布（无注册路由）的工作台不会生成入口。</p>
     *
     * @param stage 业务阶段
     * @return 工作台入口数组，元素为 {pageId, route, name}
     */
    private JSONArray buildWorkbenchEntries(SysLcWorkPortalBizStage stage) {
        JSONArray arr = new JSONArray();
        if (stage == null) {
            return arr;
        }
        for (Long pageId : parseWorkbenchIds(stage.getWorkbenchPageIds(), stage.getWorkbenchPageId())) {
            String route = relateHelper.resolvePageRoute(pageId);
            if (StringUtils.isEmpty(route)) {
                log.warn("[WorkPortal] 工作台页面 {} 尚未发布，跳过入口生成", pageId);
                continue;
            }
            SysLcPageSource page = pageSourceMapper.selectById(pageId);
            JSONObject wb = new JSONObject();
            wb.put("pageId", pageId);
            wb.put("route", route);
            wb.put("name", page != null && StringUtils.isNotEmpty(page.getPageName())
                    ? page.getPageName() : "工作台");
            arr.add(wb);
        }
        return arr;
    }

    /**
     * 解析工作台页面ID列表：JSON 数组优先，兼容逗号分隔字符串与历史单选字段
     */
    private List<Long> parseWorkbenchIds(String idsText, Long fallbackId) {
        List<Long> result = new ArrayList<>();
        if (StringUtils.isNotEmpty(idsText)) {
            try {
                JSONArray arr = JSON.parseArray(idsText);
                for (int i = 0; i < arr.size(); i++) {
                    Long v = arr.getLong(i);
                    if (v != null && !result.contains(v)) {
                        result.add(v);
                    }
                }
            } catch (Exception e) {
                for (String part : idsText.split(",")) {
                    try {
                        Long v = Long.valueOf(part.trim());
                        if (!result.contains(v)) {
                            result.add(v);
                        }
                    } catch (NumberFormatException ignored) {
                        // 非法片段忽略
                    }
                }
            }
        }
        if (result.isEmpty() && fallbackId != null) {
            result.add(fallbackId);
        }
        return result;
    }

    private void enrichSubModelServiceCodes(JSONArray subModels, String servicePrefix) {
        if (subModels == null) {
            return;
        }
        for (int i = 0; i < subModels.size(); i++) {
            JSONObject sm = subModels.getJSONObject(i);
            if (relateHelper.isRelateListLink(sm)) {
                sm.put("listServiceCode", servicePrefix + "_sub_" + sm.getString("tableName"));
            } else {
                sm.put("listServiceCode", "");
            }
        }
    }

    private JSONArray resolveOtherModelMeta(JSONArray modelIds, String servicePrefix) {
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
                m.put("listServiceCode", servicePrefix + "_other_" + model.getTableName());
                m.put("columns", relateHelper.buildListFields(model));
                m.put("queryFields", relateHelper.buildQueryFields(model));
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

    private void createBizStageDataService(SysLcModelTable mainModel, SysLcWorkPortalBizStage stage,
            String prefix, Long pageId, Set<String> createdServiceCodes) {
        String code = prefix + "_biz_" + stage.getId();
        createdServiceCodes.add(code);
        String sql = relateHelper.buildBizStageSql(mainModel, stage, parseJsonArray(stage.getSubModelIds()));
        String reqParams = "1".equals(stage.getShowMainQuery())
                ? relateHelper.buildBizStageReqParams(mainModel)
                : "[]";
        upsertDataService(code, "工作门户业务阶段-" + stage.getStageName(), sql, reqParams,
                mainModel.getId(), pageId);
    }

    private void createStageSubModuleListServices(SysLcModelTable mainModel, SysLcWorkPortalBizStage stage,
            String prefix, Long pageId, Set<String> createdServiceCodes) {
        JSONArray subModels = relateHelper.enrichSubModels(mainModel, parseJsonArray(stage.getSubModelIds()));
        if (subModels == null) {
            return;
        }
        for (int i = 0; i < subModels.size(); i++) {
            JSONObject sm = subModels.getJSONObject(i);
            if (!relateHelper.isRelateListLink(sm)) {
                continue;
            }
            String tableName = sm.getString("tableName");
            String code = prefix + "_sub_" + tableName;
            if (!createdServiceCodes.add(code)) {
                continue;
            }
            SysLcModelTable subModel = modelService.getModelTableById(sm.getLong("id"));
            if (subModel == null) {
                continue;
            }
            String sql = relateHelper.buildRelateListSql(mainModel, subModel, sm);
            String reqParams = relateHelper.buildRelateListReqParams(subModel);
            upsertDataService(code, "工作门户子模块-" + sm.getString("moduleName"), sql, reqParams,
                    subModel.getId(), pageId);
        }
    }

    private void createStageOtherModuleListServices(SysLcWorkPortalBizStage stage, String prefix, Long pageId,
            Set<String> createdServiceCodes) {
        JSONArray modelIds = parseJsonArray(stage.getOtherModelIds());
        if (modelIds == null) {
            return;
        }
        for (int i = 0; i < modelIds.size(); i++) {
            Long modelId = modelIds.getLong(i);
            SysLcModelTable model = modelService.getModelTableById(modelId);
            if (model == null) {
                continue;
            }
            String code = prefix + "_other_" + model.getTableName();
            if (!createdServiceCodes.add(code)) {
                continue;
            }
            String sql = relateHelper.buildStandaloneListSql(model);
            String reqParams = relateHelper.buildStandaloneListReqParams(model);
            upsertDataService(code, "工作门户关联模块-" + model.getModuleName(), sql, reqParams,
                    model.getId(), pageId);
        }
    }

    private void upsertDataService(String code, String name, String sql, String reqParamsJson, Long modelId,
            Long pageId) {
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
        service.setReqParamsJson(reqParamsJson);
        service.setStatus("0");
        service.setDelFlag("0");
        service.setModelId(modelId);
        service.setPageId(pageId);
        service.setUpdateTime(new Date());
        if (existing != null) {
            dataServiceMapper.updateSysLcDataService(service);
        } else {
            dataServiceMapper.insertSysLcDataService(service);
        }
    }

    /**
     * 重新生成后清理配置缓存与结果缓存。
     * 直写 Mapper 不走 @CacheEvict，不删则接口会继续执行旧 SQL（查询过滤表现为无效）。
     */
    private void refreshPortalCacheAfterCommit(String servicePrefix, Set<String> serviceCodes) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            refreshPortalCache(servicePrefix, serviceCodes);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                refreshPortalCache(servicePrefix, serviceCodes);
            }
        });
    }

    private void refreshPortalCache(String servicePrefix, Set<String> serviceCodes) {
        try {
            CacheManager cacheManager = SpringUtils.getBean(CacheManager.class);
            if (cacheManager != null) {
                Cache cache = cacheManager.getCache("lcDataServiceCode");
                if (cache != null && serviceCodes != null) {
                    for (String code : serviceCodes) {
                        cache.evict(code);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("清理数据服务配置缓存失败, prefix={}: {}", servicePrefix, e.getMessage());
        }
        if (redisTemplate == null || StringUtils.isEmpty(servicePrefix)) {
            return;
        }
        String pattern = "*" + servicePrefix + "*";
        Set<Object> keys = new HashSet<>();
        redisTemplate.execute((RedisCallback<Object>) connection -> {
            ScanOptions options = ScanOptions.scanOptions().match(pattern).count(200).build();
            try (Cursor<byte[]> cursor = connection.scan(options)) {
                while (cursor.hasNext()) {
                    keys.add(new String(cursor.next(), StandardCharsets.UTF_8));
                }
            }
            return null;
        });
        if (keys.isEmpty()) {
            return;
        }
        redisTemplate.delete(keys);
        log.info("工作门户重新生成后已更新缓存, prefix={}, count={}", servicePrefix, keys.size());
    }
}
