package com.huidiandian.lowcode.service.impl;

import com.huidiandian.lowcode.domain.SysLcPage;
import com.huidiandian.lowcode.domain.SysLcPageHistory;
import com.huidiandian.lowcode.mapper.SysLcPageHistoryMapper;
import com.huidiandian.lowcode.mapper.SysLcPageMapper;
import com.huidiandian.lowcode.service.ISysLcPageService;
import com.huidiandian.lowcode.service.ITableManagerService;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;

import com.huidiandian.common.core.redis.RedisCache;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageConfig;
import com.huidiandian.lowcode.mapper.SysLcModelColumnMapper;
import com.huidiandian.lowcode.mapper.SysLcModelTableMapper;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 低代码页面管理服务实现类
 */
@Service
public class SysLcPageServiceImpl implements ISysLcPageService {

    private static final Logger log = LoggerFactory.getLogger(SysLcPageServiceImpl.class);

    @Resource
    private ITableManagerService tableManagerService;

    @Resource
    private SysLcPageMapper sysLcPageMapper;

    @Resource
    private SysLcPageHistoryMapper sysLcPageHistoryMapper;

    @Resource
    private RedisCache redisCache;

    @Resource
    private SysLcModelTableMapper sysLcModelTableMapper;

    @Resource
    private SysLcModelColumnMapper sysLcModelColumnMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String PAGE_SCHEMA_CACHE_KEY = "lc_page_schema:";

    @Override
    public SysLcPage getPageById(Long id) {
        return sysLcPageMapper.selectById(id);
    }

    @Override
    public SysLcPage getPageByPath(String pagePath) {
        return sysLcPageMapper.selectByPagePath(pagePath);
    }

    @Override
    public SysLcPageConfig getPageConfigByPath(String pagePath) {
        String cacheKey = PAGE_SCHEMA_CACHE_KEY + pagePath;
        SysLcPageConfig config = redisCache.getCacheObject(cacheKey);

        // 如果 Redis 中有数据，直接拿走，不需要查库验真了
        if (config != null) {
            return config;
        }

        // 走到这一步说明缓存没命中，兜底查库
        SysLcPage page = sysLcPageMapper.selectByPagePath(pagePath);

        // 只有且仅当库中有数据并且状态已启用，才会向 Redis 里装填
        if (page != null && page.getStatus() != null && page.getStatus() != 0) {
            config = new SysLcPageConfig();
            config.setPageName(page.getPageName());
            config.setSchema(page.getSchema());

            if (page.getSchema() != null) {
                redisCache.setCacheObject(cacheKey, config);
            }
            return config;
        }
        return null;
    }

    @Override
    public List<SysLcPage> getPageList(SysLcPage page) {
        return sysLcPageMapper.selectList(page);
    }

    @Override
    public int savePage(SysLcPage page) {
        page.setCreateTime(new Date());
        page.setUpdateTime(new Date());
        page.setPageType("page");
        if (page.getStatus() == null) {
            page.setStatus(0);
        }
        int result = sysLcPageMapper.insert(page);

        // 如果状态为启用，则立即缓存
        if (page.getStatus() != null && page.getStatus() != 0 && page.getSchema() != null
                && page.getPagePath() != null) {
            SysLcPageConfig config = new SysLcPageConfig();
            config.setPageName(page.getPageName());
            config.setSchema(page.getSchema());
            redisCache.setCacheObject(PAGE_SCHEMA_CACHE_KEY + page.getPagePath(), config);
        }

        return result;
    }

    @Override
    public int updatePage(SysLcPage page) {
        // 更新前，获取旧的数据，如果有 schema 存入历史记录
        SysLcPage oldPage = sysLcPageMapper.selectById(page.getId());

        // 清除旧的配置缓存
        if (oldPage != null && oldPage.getPagePath() != null) {
            redisCache.deleteObject(PAGE_SCHEMA_CACHE_KEY + oldPage.getPagePath());
        }

        if (Boolean.TRUE.equals(page.getSaveHistory()) && oldPage != null && oldPage.getSchema() != null
                && !oldPage.getSchema().isEmpty()) {
            // 只有当 schema 有改动时才需要保存历史（可选优化，目前直接存）
            SysLcPageHistory history = new SysLcPageHistory();
            history.setPageId(oldPage.getId());
            history.setSchema(oldPage.getSchema());
            history.setCreateTime(new Date());
            // 如果存在 SecurityUtils，可以 setCreateBy(SecurityUtils.getUsername())
            sysLcPageHistoryMapper.insertSysLcPageHistory(history);
        }

        if (page.getPageCode() == null && oldPage != null) {
            page.setPageCode(oldPage.getPageCode());
        }

        page.setUpdateTime(new Date());
        int result = sysLcPageMapper.update(page);
        // 如果页面类型是form，则同步页面表结构及字段元数据
        if (oldPage != null && "form".equals(oldPage.getPageType())) {
            page.setModelId(oldPage.getModelId());
            syncModelFromSchema(page);
        }
        // 页面启用状态下，我们主动将配置同步到 Redis，而不是仅仅删除缓存。
        // 如果页面被禁用，则从缓存中删除。
        if (page.getPagePath() != null) {
            if (page.getStatus() != null && page.getStatus() != 0 && page.getSchema() != null) {
                SysLcPageConfig config = new SysLcPageConfig();
                config.setPageName(page.getPageName());
                config.setSchema(page.getSchema());
                redisCache.setCacheObject(PAGE_SCHEMA_CACHE_KEY + page.getPagePath(), config);
            } else {
                redisCache.deleteObject(PAGE_SCHEMA_CACHE_KEY + page.getPagePath());
            }
        }

        return result;
    }

    @Override
    public int deletePage(List<Long> ids) {
        // 删除对应的 Redis 缓存映射
        for (Long id : ids) {
            SysLcPage oldPage = sysLcPageMapper.selectById(id);
            if (oldPage != null && oldPage.getPagePath() != null) {
                redisCache.deleteObject(PAGE_SCHEMA_CACHE_KEY + oldPage.getPagePath());
            }
        }
        // 批量删除页面
        return sysLcPageMapper.deleteByIds(ids);
    }

    @Override
    public int copyPage(Long id) {
        SysLcPage sourcePage = sysLcPageMapper.selectById(id);
        if (sourcePage == null) {
            return 0;
        }

        SysLcPage newPage = new SysLcPage();
        newPage.setPageName(sourcePage.getPageName() + "_副本");
        newPage.setPagePath(sourcePage.getPagePath() + "_" + System.currentTimeMillis());
        newPage.setPageCode(sourcePage.getPageCode() + "_" + System.currentTimeMillis());
        newPage.setSchema(sourcePage.getSchema());
        newPage.setRemark(sourcePage.getRemark());
        newPage.setStatus(sourcePage.getStatus());
        newPage.setModelId(sourcePage.getModelId());

        try {
            newPage.setCreateBy(com.huidiandian.common.utils.SecurityUtils.getUsername());
            newPage.setUpdateBy(com.huidiandian.common.utils.SecurityUtils.getUsername());
        } catch (Exception e) {
            log.debug("获取当前用户信息失败(可能是后台定时任务中调用)", e);
        }
        newPage.setCreateTime(new Date());
        newPage.setUpdateTime(new Date());

        return this.savePage(newPage);
    }

    /**
     * 将页面 Schema 中的字段同步到后端模型
     */
    private void syncModelFromSchema(SysLcPage page) {
        if (page.getSchema() == null || page.getSchema().isEmpty() || page.getModelId() == null) {
            return;
        }

        try {
            JsonNode rootNode = objectMapper.readTree(page.getSchema());
            List<JsonNode> formFields = new ArrayList<>();
            tableManagerService.findAllFieldsForForm(rootNode, formFields);

            // 获取当前模型的现有列
            List<SysLcModelColumn> existingColumns = sysLcModelColumnMapper.selectByTableId(page.getModelId());
            Map<String, SysLcModelColumn> columnMap = existingColumns.stream()
                    .collect(Collectors.toMap(SysLcModelColumn::getColumnName, c -> c));

            SysLcModelTable modelTable = sysLcModelTableMapper.selectById(page.getModelId());
            Map<String, String> amisToMysqlMap = tableManagerService.getAmisToMysqlTypeMap();

            int sortOrder = 1;
            for (JsonNode fieldNode : formFields) {
                String fieldName = fieldNode.get("name").asText();
                String label = fieldNode.has("label") ? fieldNode.get("label").asText() : fieldName;
                String type = fieldNode.has("type") ? fieldNode.get("type").asText() : "input-text";

                // 提取校验信息
                String validations = fieldNode.has("validations") ? fieldNode.get("validations").toString() : null;
                String validationErrors = fieldNode.has("validationErrors")
                        ? fieldNode.get("validationErrors").toString()
                        : null;
                Integer isRequired = (fieldNode.has("required") && fieldNode.get("required").asBoolean()) ? 1 : 0;

                if (columnMap.containsKey(fieldName)) {
                    // 更新现有列
                    SysLcModelColumn column = columnMap.get(fieldName);
                    column.setColumnComment(label);
                    column.setComponentType(type);
                    column.setIsRequired(isRequired);
                    column.setValidations(validations);
                    column.setValidationErrors(validationErrors);
                    column.setSortOrder(sortOrder++);
                    column.setUpdateTime(new Date());
                    if (fieldNode.has("valueFormat")) {
                        column.setDateFormat(fieldNode.get("valueFormat").asText());
                    }
                    sysLcModelColumnMapper.updateSysLcModelColumn(column);
                } else {
                    // 新增列
                    SysLcModelColumn newColumn = new SysLcModelColumn();
                    newColumn.setTableId(page.getModelId());
                    newColumn.setColumnName(fieldName);
                    newColumn.setColumnComment(label);
                    newColumn.setComponentType(type);
                    newColumn.setIsRequired(isRequired);
                    newColumn.setValidations(validations);
                    newColumn.setValidationErrors(validationErrors);
                    newColumn.setSortOrder(sortOrder++);
                    newColumn.setIsInsert(1);
                    newColumn.setIsEdit(1);
                    newColumn.setIsDetail(1);
                    newColumn.setColumnCategory("business");
                    newColumn.setCreateTime(new Date());
                    newColumn.setUpdateTime(new Date());
                    if (fieldNode.has("valueFormat")) {
                        newColumn.setDateFormat(fieldNode.get("valueFormat").asText());
                    }
                    // 推断 MySQL 类型
                    String mysqlType = amisToMysqlMap.getOrDefault(type, "varchar(255)");
                    newColumn.setColumnType(mysqlType);

                    sysLcModelColumnMapper.insertSysLcModelColumn(newColumn);

                    // 执行物理加列
                    if (modelTable != null) {
                        if ("VARCHAR".equalsIgnoreCase(mysqlType)) {
                            mysqlType = "VARCHAR(255)";
                        }
                        sysLcModelColumnMapper.addPhysicalColumn(modelTable.getTableName(), fieldName, mysqlType,
                                label);
                    }
                }
            }
        } catch (Exception e) {
            log.error("同步模型自 Schema 失败", e);
        }
    }

}
