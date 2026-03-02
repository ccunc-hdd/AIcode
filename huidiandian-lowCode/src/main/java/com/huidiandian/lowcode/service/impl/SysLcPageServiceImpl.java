package com.huidiandian.lowcode.service.impl;

import com.huidiandian.lowcode.domain.SysLcPage;
import com.huidiandian.lowcode.domain.SysLcPageTable;
import com.huidiandian.lowcode.domain.SysLcPageHistory;
import com.huidiandian.lowcode.mapper.SysLcPageHistoryMapper;
import com.huidiandian.lowcode.mapper.SysLcPageMapper;
import com.huidiandian.lowcode.mapper.SysLcPageTableMapper;
import com.huidiandian.lowcode.service.ISysLcPageService;
import com.huidiandian.lowcode.service.ITableManagerService;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.Date;
import java.util.List;
import com.huidiandian.lowcode.domain.SysLcPageConfig;
import com.huidiandian.common.core.redis.RedisCache;

/**
 * 低代码页面管理服务实现类
 */
@Service
public class SysLcPageServiceImpl implements ISysLcPageService {

    @Resource
    private ITableManagerService tableManagerService;

    @Resource
    private SysLcPageMapper sysLcPageMapper;

    @Resource
    private SysLcPageTableMapper sysLcPageTableMapper;

    @Resource
    private SysLcPageHistoryMapper sysLcPageHistoryMapper;

    @Resource
    private RedisCache redisCache;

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
        if (page.getStatus() == null) {
            page.setStatus(0);
        }
        int result = sysLcPageMapper.insert(page);

        syncPageTablesFromSchema(page); // 同步页面表结构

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

        syncPageTablesFromSchema(page); // 同步页面表结构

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

        try {
            newPage.setCreateBy(com.huidiandian.common.utils.SecurityUtils.getUsername());
            newPage.setUpdateBy(com.huidiandian.common.utils.SecurityUtils.getUsername());
        } catch (Exception e) {
            // 如果 SecurityUtils 不可用则忽略 (例如在后台定时任务中调用)
        }
        newPage.setCreateTime(new Date());
        newPage.setUpdateTime(new Date());

        return this.savePage(newPage);
    }

    private void syncPageTablesFromSchema(SysLcPage page) {
        if (page.getSchema() == null || page.getSchema().isEmpty()) {
            return;
        }

        List<com.fasterxml.jackson.databind.JsonNode> formNodes = tableManagerService
                .extractAllFormsFromSchema(page.getSchema());

        for (int i = 0; i < formNodes.size(); i++) {
            com.fasterxml.jackson.databind.JsonNode formNode = formNodes.get(i);
            String formId = "";
            if (formNode.has("id")) {
                formId = formNode.get("id").asText();
            } else if (formNode.has("key")) {
                formId = formNode.get("key").asText();
            } else {
                formId = "form_" + i;
            }

            // 表名规则: 如果有多个form，加后缀，否则就用 pageCode
            String tableName = page.getPageCode();
            if (formNodes.size() > 1) {
                tableName = tableName + "_" + i;
            }

            // 查找是否已经关联过这个 formId
            SysLcPageTable queryParam = new SysLcPageTable();
            queryParam.setFormId(formId);
            List<SysLcPageTable> existingTables = sysLcPageTableMapper.selectList(queryParam);
            SysLcPageTable existing = existingTables.isEmpty() ? null : existingTables.get(0);

            if (existing != null) {
                // 更新现有表映射信息 (如果有变动)
                if (!existing.getTableName().equals(tableName)) {
                    existing.setTableName(tableName);
                    existing.setUpdateTime(new Date());
                    sysLcPageTableMapper.update(existing);
                }
            } else {
                // 插入新的映射
                SysLcPageTable newTable = new SysLcPageTable();
                newTable.setFormId(formId);
                newTable.setTableName(tableName);
                newTable.setCreateTime(new Date());
                newTable.setUpdateTime(new Date());
                sysLcPageTableMapper.insert(newTable);
            }
        }
    }

    @Override
    public int savePageTable(SysLcPageTable pageTable) {
        pageTable.setCreateTime(new Date());
        pageTable.setUpdateTime(new Date());
        return sysLcPageTableMapper.insert(pageTable);
    }

    @Override
    public int updatePageTable(SysLcPageTable pageTable) {
        pageTable.setUpdateTime(new Date());
        return sysLcPageTableMapper.update(pageTable);
    }

}
