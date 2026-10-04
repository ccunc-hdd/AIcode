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
import com.huidiandian.lowcode.domain.SysLcWorkbenchCategory;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.dto.WorkbenchConfigDTO;
import com.huidiandian.lowcode.mapper.SysLcDataServiceMapper;
import com.huidiandian.lowcode.mapper.SysLcModelColumnMapper;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import com.huidiandian.lowcode.service.impl.helper.WorkPortalRelateHelper.WorkPortalRelateInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 通用工作台发布器：组装 configJson、创建关联列表数据服务、保存前端生成的 Vue 源码并发布。
 * <p>页面模板由前端 pc-workbench.js 生成，后端不负责拼接 Vue/HTML 代码。
 * 配置已写入 vueSource，不再单独落「配置型」数据服务。</p>
 */
@Component
public class WorkbenchPageGenerator {

    private static final Logger log = LoggerFactory.getLogger(WorkbenchPageGenerator.class);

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
    private SysLcModelColumnMapper modelColumnMapper;

    @Autowired
    private SysLcDataServiceMapper dataServiceMapper;

    @Autowired
    private RedisTemplate<Object, Object> redisTemplate;

    public Long generate(WorkbenchConfigDTO config, String vueSource) throws Exception {
        return generate(config, vueSource, LowCodeConstants.TERMINAL_PC);
    }

    /**
     * 生成并发布工作台页面。
     * <p>电脑版与手机版共用同一 pageCode（sys_lc_page_source 唯一键含 terminal_type），
     * 关联列表数据服务两端共用；手机版只换页面形态与路由前缀 /mobile/dynamic/...</p>
     *
     * @param terminalType pc 电脑版；mobile 手机版
     */
    public Long generate(WorkbenchConfigDTO config, String vueSource, String terminalType) throws Exception {
        SysLcModelTable mainModel = modelService.getModelTableById(config.getMainModelId());
        if (mainModel == null) {
            throw new ServiceException("主模块不存在");
        }
        if (StringUtils.isEmpty(vueSource)) {
            throw new ServiceException("页面源码不能为空，请由前端生成器构建 vueSource 后提交");
        }

        boolean mobile = LowCodeConstants.TERMINAL_MOBILE.equals(terminalType);
        String resolvedTerminal = mobile ? LowCodeConstants.TERMINAL_MOBILE : LowCodeConstants.TERMINAL_PC;
        String pageCode = "workbench_" + config.getId();
        String servicePrefix = "api_wb_" + config.getId();

        // 先落库页面，再把数据服务按 pageId 绑到生成页
        SysLcPageSource pageSource = new SysLcPageSource();
        pageSource.setPageCode(pageCode);
        pageSource.setPageName(config.getWorkbenchName() + (mobile ? "（手机版）" : ""));
        pageSource.setVueSource(vueSource);
        pageSource.setStatus("0");
        pageSource.setTerminalType(resolvedTerminal);
        pageSource.setPageFunctionType(LowCodeConstants.PAGE_FUNC_ID_WORKBENCH);
        pageSource.setPageType("detail");
        pageSource.setModelId(mainModel.getId());
        pageSource.setPageDescription("通用工作台：" + config.getWorkbenchName() + (mobile ? "（手机版）" : ""));
        if (mobile) {
            SysLcPageSource existing = selectPageSource(pageCode, resolvedTerminal, mainModel.getId());
            if (existing != null) {
                pageSource.setId(existing.getId());
            }
        } else if (config.getPageId() != null) {
            pageSource.setId(config.getPageId());
        }
        dynamicPageService.saveSource(pageSource);

        Long pageId = pageSource.getId();
        // 只生成关联列表专用数据服务（配置已写入 vueSource，不再落 config 型数据服务）
        createRelateListDataServices(config, mainModel, servicePrefix, pageId);

        PagePublishDTO publishDTO = new PagePublishDTO();
        publishDTO.setPageCode(pageCode);
        publishDTO.setModelId(mainModel.getId());
        publishDTO.setVersionNum(dynamicPageService.getNextVersion(pageCode, resolvedTerminal, mainModel.getId()));
        publishDTO.setRoutePath((mobile ? "/mobile" : "") + "/dynamic/" + mainModel.getTableName() + "/" + pageCode);
        publishDTO.setTerminalType(resolvedTerminal);
        dynamicPageService.publishVersion(publishDTO);
        // 事务提交后再清，避免并发请求把提交前的旧 SQL 重新写入缓存
        refreshWorkbenchCacheAfterCommit(servicePrefix);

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

    public JSONObject buildConfigJsonPublic(WorkbenchConfigDTO config) {
        SysLcModelTable mainModel = modelService.getModelTableById(config.getMainModelId());
        if (mainModel == null) {
            throw new ServiceException("主模块不存在");
        }
        JSONObject root = buildConfigJson(config, mainModel);
        root.put("servicePrefix", "api_wb_" + config.getId());
        return root;
    }

    /**
     * 为工作台各关联列表生成专用数据服务（正向/反向中间表或外键，不走默认 /lowCode/data 列表）。
     */
    private void createRelateListDataServices(WorkbenchConfigDTO config, SysLcModelTable mainModel,
                                              String prefix, Long pageId) {
        JSONObject leftRight = resolveLeftRightMeta(config, mainModel, prefix);
        JSONArray navSubs = flattenCategoryTabs(
                buildCategoriesMeta(config, mainModel, leftRight.getLong("leftModelId"), prefix));
        for (int i = 0; i < navSubs.size(); i++) {
            JSONObject sub = navSubs.getJSONObject(i);
            if (sub == null || Boolean.TRUE.equals(sub.getBoolean("oneToOne"))) {
                continue;
            }
            upsertRelateListService(prefix, mainModel.getTableName(), sub.getString("tableName"),
                    sub.getString("moduleName"), sub.getString("linkMode"),
                    sub.getString("fkColumnName"), sub.getString("relateFieldName"),
                    sub.getLong("id"), pageId, false, null);
        }
        if (Boolean.TRUE.equals(leftRight.getBoolean("enabled"))) {
            upsertRelateListService(prefix, mainModel.getTableName(),
                    leftRight.getString("leftTableName"), leftRight.getString("leftModuleName"),
                    leftRight.getString("leftLinkMode"), leftRight.getString("leftFkColumnName"),
                    leftRight.getString("leftRelateFieldName"),
                    leftRight.getLong("leftModelId"), pageId, false, null);
            if (StringUtils.isNotEmpty(leftRight.getString("rightTableName"))) {
                upsertRelateListService(prefix, leftRight.getString("leftTableName"),
                        leftRight.getString("rightTableName"), leftRight.getString("rightModuleName"),
                        leftRight.getString("rightLinkMode"), leftRight.getString("rightFkColumnName"),
                        leftRight.getString("rightRelateFieldName"),
                        leftRight.getLong("rightModelId"), pageId, true,
                        leftRight.getString("leftTableName"));
            }
        }
    }

    private void upsertRelateListService(String prefix, String parentTable, String childTable,
                                         String moduleName, String linkMode, String fkColumn,
                                         String relateField, Long childModelId, Long pageId,
                                         boolean rightOfLeft, String leftTable) {
        if (StringUtils.isEmpty(childTable) || childModelId == null) {
            return;
        }
        if (!"relation".equals(linkMode) && !"fk".equals(linkMode) && !"reverse".equals(linkMode)) {
            return;
        }
        if (("relation".equals(linkMode) || "reverse".equals(linkMode))
                && (StringUtils.isEmpty(relateField) || StringUtils.isEmpty(parentTable))) {
            return;
        }
        if ("fk".equals(linkMode) && StringUtils.isEmpty(fkColumn)) {
            return;
        }
        List<SysLcModelColumn> cols = modelService.selectModelColumnList(childModelId);
        List<SysLcModelColumn> queryCols = filterQueryColumns(cols);
        String code = rightOfLeft
                ? prefix + "_list_" + childTable + "_p_" + leftTable
                : prefix + "_list_" + childTable;
        String name = "工作台列表-" + (StringUtils.isEmpty(moduleName) ? childTable : moduleName);
        String sql = buildRelateListSql(childTable, linkMode, fkColumn, parentTable, relateField, queryCols);
        String reqParams = buildRelateListReqParams(queryCols);
        upsertDataService(code, name, sql, reqParams, childModelId, pageId);
    }

    private List<SysLcModelColumn> filterQueryColumns(List<SysLcModelColumn> cols) {
        List<SysLcModelColumn> out = new ArrayList<>();
        if (cols == null) {
            return out;
        }
        for (SysLcModelColumn c : cols) {
            if (c.getIsQuery() != null && c.getIsQuery() == 1
                    && StringUtils.isNotEmpty(c.getColumnName())
                    && !"id".equalsIgnoreCase(c.getColumnName())) {
                out.add(c);
            }
        }
        return out;
    }

    private String buildRelateListSql(String childTable, String linkMode, String fkColumn,
                                      String parentTable, String relateField,
                                      List<SysLcModelColumn> queryCols) {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT x.* FROM `").append(childTable).append("` x WHERE x.del_flag = '0'");
        if ("relation".equals(linkMode)) {
            // 正向：相关字段在父表，中间表 main=父表，relate_id=子表id
            sql.append(" AND x.id IN (")
                    .append("SELECT r.relate_id FROM `sys_lc_data_relation` r ")
                    .append("WHERE r.main_table = '").append(escapeSql(parentTable)).append("' ")
                    .append("AND r.field_name = '").append(escapeSql(relateField)).append("' ")
                    .append("AND CAST(r.main_id AS CHAR) = CAST(:mainId AS CHAR(64))")
                    .append(')');
        } else if ("reverse".equals(linkMode)) {
            // 反向：相关字段在子表，中间表 main=子表，relate_id=父表id
            sql.append(" AND x.id IN (")
                    .append("SELECT r.main_id FROM `sys_lc_data_relation` r ")
                    .append("WHERE r.main_table = '").append(escapeSql(childTable)).append("' ")
                    .append("AND r.field_name = '").append(escapeSql(relateField)).append("' ")
                    .append("AND r.relate_table = '").append(escapeSql(parentTable)).append("' ")
                    .append("AND CAST(r.relate_id AS CHAR) = CAST(:mainId AS CHAR(64))")
                    .append(')');
        } else {
            sql.append(" AND CAST(x.`").append(fkColumn).append("` AS CHAR) = CAST(:mainId AS CHAR(64))");
        }
        if (queryCols != null) {
            for (SysLcModelColumn c : queryCols) {
                String name = c.getColumnName();
                String ct = c.getComponentType() == null ? "" : c.getComponentType();
                if ("select".equals(ct) || "radio".equals(ct) || "switch".equals(ct)
                        || "cascader".equals(ct) || "tree-select".equals(ct)
                        || "date".equals(ct) || "datetime".equals(ct) || "number".equals(ct)
                        || "input-number".equals(ct)) {
                    appendOptionalEquals(sql, name);
                } else {
                    appendOptionalLike(sql, name);
                }
            }
        }
        sql.append(" ORDER BY x.id DESC");
        return sql.toString();
    }

    /** 未传查询参数为 JDBC NULL，必须用 IS NULL，不能用 IFNULL(:p,'')。 */
    private void appendOptionalEquals(StringBuilder sql, String name) {
        sql.append(" AND (:").append(name).append(" IS NULL OR :").append(name)
                .append(" = '' OR x.`").append(name).append("` = :").append(name).append(')');
    }

    private void appendOptionalLike(StringBuilder sql, String name) {
        sql.append(" AND (:").append(name).append(" IS NULL OR :").append(name)
                .append(" = '' OR x.`").append(name).append("` LIKE CONCAT('%', :")
                .append(name).append(", '%'))");
    }

    private String buildRelateListReqParams(List<SysLcModelColumn> queryCols) {
        JSONArray arr = new JSONArray();
        JSONObject mainId = new JSONObject();
        mainId.put("name", "mainId");
        mainId.put("type", "Long");
        mainId.put("required", true);
        mainId.put("description", "父记录ID（主表或左侧列表选中行）");
        arr.add(mainId);
        if (queryCols != null) {
            for (SysLcModelColumn c : queryCols) {
                JSONObject p = new JSONObject();
                p.put("name", c.getColumnName());
                p.put("type", "String");
                p.put("required", false);
                p.put("description", StringUtils.isEmpty(c.getColumnComment())
                        ? c.getColumnName() : c.getColumnComment());
                arr.add(p);
            }
        }
        return arr.toJSONString();
    }

    private void upsertDataService(String code, String name, String sql, String reqParamsJson,
                                   Long modelId, Long pageId) {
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
     * 重新生成后更新缓存：配置缓存（含双前缀 lcDataServiceCode）和接口结果缓存。
     * 直写 Mapper 不走 @CacheEvict，不删的话接口会继续跑旧 SQL。
     */
    private void refreshWorkbenchCacheAfterCommit(String servicePrefix) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            refreshWorkbenchCache(servicePrefix);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                refreshWorkbenchCache(servicePrefix);
            }
        });
    }

    private void refreshWorkbenchCache(String servicePrefix) {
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
        log.info("工作台重新生成后已更新缓存, prefix={}, count={}", servicePrefix, keys.size());
    }

    private JSONObject buildConfigJson(WorkbenchConfigDTO config, SysLcModelTable mainModel) {
        List<SysLcModelColumn> mainColumns = modelService.selectModelColumnList(mainModel.getId());
        String servicePrefix = "api_wb_" + config.getId();
        JSONObject leftRight = resolveLeftRightMeta(config, mainModel, servicePrefix);
        JSONArray categoryMeta = buildCategoriesMeta(config, mainModel, leftRight.getLong("leftModelId"), servicePrefix);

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
        root.put("servicePrefix", servicePrefix);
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
        // 表单字段独立组装，避免列表用 normalizeComponentType 把 video/editor 等收成 input
        JSONObject o = new JSONObject();
        o.put("columnName", c.getColumnName());
        o.put("columnComment", StringUtils.isEmpty(c.getColumnComment()) ? c.getColumnName() : c.getColumnComment());
        o.put("componentType", normalizeFormComponentType(c.getComponentType()));
        o.put("required", c.getIsRequired() != null && c.getIsRequired() == 1);
        o.put("optionType", c.getOptionType());
        o.put("options", c.getOptions());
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
        // 保持模型原始组件类型（video/audio/editor/cascader/upload 等），供 pc-form 映射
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
        // 列表/摘要字段也保留原始组件类型，禁止把 video/audio/editor/upload/relate 收成 input
        return ct;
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

    private JSONObject buildOneSubMeta(SysLcModelTable mainModel, SysLcModelTable model, String servicePrefix) {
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
        WorkPortalRelateInfo relate = resolveListRelate(mainModel, model);
        boolean oneToOne = false;
        if (relate != null) {
            obj.put("related", true);
            obj.put("linkMode", relate.getLinkMode());
            obj.put("relateFieldName", relate.getRelateFieldName());
            obj.put("fkColumnName", relate.getFkColumnName());
            oneToOne = isOneToOne(mainModel, relate);
            obj.put("oneToOne", oneToOne);
        } else {
            obj.put("related", false);
            obj.put("linkMode", "none");
            obj.put("relateFieldName", "");
            obj.put("fkColumnName", "");
            obj.put("oneToOne", false);
        }
        // 列表一律走关联主模块的专用数据服务，不走默认 /list（一对一表单除外）
        if (!oneToOne && isListServiceLink(relate)) {
            obj.put("listServiceCode", servicePrefix + "_list_" + model.getTableName());
        } else {
            obj.put("listServiceCode", "");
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

    private JSONObject resolveLeftRightMeta(WorkbenchConfigDTO config, SysLcModelTable mainModel, String servicePrefix) {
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

        WorkPortalRelateInfo leftRelate = resolveListRelate(mainModel, leftModel);
        if (leftRelate != null) {
            meta.put("leftLinkMode", leftRelate.getLinkMode());
            meta.put("leftRelateFieldName", leftRelate.getRelateFieldName());
            meta.put("leftFkColumnName", leftRelate.getFkColumnName());
            if (isListServiceLink(leftRelate)) {
                meta.put("leftListServiceCode", servicePrefix + "_list_" + leftModel.getTableName());
            } else {
                meta.put("leftListServiceCode", "");
            }
        } else {
            meta.put("leftLinkMode", "none");
            meta.put("leftListServiceCode", "");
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
                WorkPortalRelateInfo rightRelate = resolveListRelate(leftModel, rightModel);
                if (rightRelate != null) {
                    meta.put("rightLinkMode", rightRelate.getLinkMode());
                    meta.put("rightRelateFieldName", rightRelate.getRelateFieldName());
                    meta.put("rightFkColumnName", rightRelate.getFkColumnName());
                    if (isListServiceLink(rightRelate)) {
                        meta.put("rightListServiceCode",
                                servicePrefix + "_list_" + rightModel.getTableName() + "_p_" + leftModel.getTableName());
                    } else {
                        meta.put("rightListServiceCode", "");
                    }
                } else {
                    meta.put("rightLinkMode", "none");
                    meta.put("rightListServiceCode", "");
                }
            }
        }
        return meta;
    }

    private JSONArray buildCategoriesMeta(WorkbenchConfigDTO config, SysLcModelTable mainModel,
                                          Long leftModelId, String servicePrefix) {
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
                        tabs.add(buildOneSubMeta(mainModel, m, servicePrefix));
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

    /**
     * 配置页左右列表候选：门户关联（正向中间表 / 物理外键）加上子表 input-relate 指向当前模块的反向关联。
     * 与 {@link #resolveListRelate} 同一套规则，供右侧孙模块下拉使用。
     */
    public List<SysLcModelTable> listRelatedListModels(Long modelId) {
        if (modelId == null) {
            return new ArrayList<>();
        }
        SysLcModelTable parent = modelService.getModelTableById(modelId);
        if (parent == null || StringUtils.isEmpty(parent.getTableName())) {
            return new ArrayList<>();
        }
        Map<Long, SysLcModelTable> result = new LinkedHashMap<>();
        List<SysLcModelTable> portalRelated = relateHelper.listRelatedSubModels(modelId);
        if (portalRelated != null) {
            for (SysLcModelTable model : portalRelated) {
                if (model != null && model.getId() != null) {
                    result.put(model.getId(), model);
                }
            }
        }
        List<Long> reverseIds = modelColumnMapper.selectTableIdsByInputRelate(parent.getTableName());
        if (reverseIds == null) {
            return new ArrayList<>(result.values());
        }
        for (Long id : reverseIds) {
            if (id == null || modelId.equals(id) || result.containsKey(id)) {
                continue;
            }
            SysLcModelTable model = modelService.getModelTableById(id);
            if (model != null) {
                result.put(id, model);
            }
        }
        return new ArrayList<>(result.values());
    }

    /**
     * 工作台列表关联：在门户关联（正向中间表 / 物理外键）之外，补上子表 input-relate 指向父表的反向关联。
     * 不改 {@link WorkPortalRelateHelper#resolveRelate}，避免把反向相关字段算进工作门户子模块。
     */
    private WorkPortalRelateInfo resolveListRelate(SysLcModelTable parent, SysLcModelTable child) {
        WorkPortalRelateInfo relate = relateHelper.resolveRelate(parent, child);
        if (relate != null || parent == null || child == null) {
            return relate;
        }
        List<SysLcModelColumn> cols = modelService.selectModelColumnList(child.getId());
        if (cols == null) {
            return null;
        }
        for (SysLcModelColumn col : cols) {
            if (!"input-relate".equals(col.getComponentType()) || !matchesRelateTarget(col.getRelate(), parent.getTableName())) {
                continue;
            }
            WorkPortalRelateInfo info = new WorkPortalRelateInfo();
            info.setSubModelId(child.getId());
            info.setSubTableName(child.getTableName());
            info.setSubModuleName(child.getModuleName());
            info.setLinkMode("reverse");
            info.setRelateFieldName(col.getColumnName());
            info.setRelateFieldComment(col.getColumnComment());
            return info;
        }
        return null;
    }

    private boolean isListServiceLink(WorkPortalRelateInfo relate) {
        if (relate == null) {
            return false;
        }
        String mode = relate.getLinkMode();
        return "relation".equals(mode) || "fk".equals(mode) || "reverse".equals(mode);
    }

    private boolean matchesRelateTarget(String relate, String tableName) {
        if (StringUtils.isEmpty(relate) || StringUtils.isEmpty(tableName)) {
            return false;
        }
        for (String part : relate.split(",")) {
            if (tableName.equals(part.trim())) {
                return true;
            }
        }
        return false;
    }

    private String escapeSql(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("'", "''");
    }
}
