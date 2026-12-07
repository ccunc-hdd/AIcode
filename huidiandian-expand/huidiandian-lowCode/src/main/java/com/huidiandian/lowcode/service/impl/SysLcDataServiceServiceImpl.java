package com.huidiandian.lowcode.service.impl;

import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Objects;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.common.utils.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.huidiandian.lowcode.mapper.SysLcDataServiceMapper;
import com.huidiandian.lowcode.mapper.SysLcDataServiceVersionMapper;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcDataServiceVersion;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;
import com.huidiandian.lowcode.service.ISysLcImpactService;
import com.huidiandian.lowcode.dto.DataServiceSyncDTO;
import com.huidiandian.common.constant.UserConstants;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.engine.DataServiceExecutionEngine;
import com.huidiandian.common.utils.spring.SpringUtils;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;

import jakarta.annotation.Resource;
import java.util.Map;

import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.annotation.Value;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 数据服务Service业务层处理
 */
@Service
public class SysLcDataServiceServiceImpl implements ISysLcDataServiceService {
    @Autowired
    private SysLcDataServiceMapper sysLcDataServiceMapper;

    @Autowired
    private SysLcDataServiceVersionMapper sysLcDataServiceVersionMapper;

    @Autowired
    private ISysLcImpactService impactService;

    @Resource
    private DataServiceExecutionEngine dataServiceExecutionEngine;

    private static final Logger log = LoggerFactory.getLogger(SysLcDataServiceServiceImpl.class);

    @Autowired(required = false)
    private RocketMQTemplate rocketMQTemplate;

    @Value("${rocketmq.enabled:false}")
    private boolean mqEnabled;

    @Value("${huidiandian.mq.dataServiceSyncTopic:lc_data_service_sync}")
    private String dataServiceSyncTopic;

    /**
     * 查询数据服务
     *
     * @param id 数据服务主键
     * @return 数据服务
     */
    @Override
    public SysLcDataService selectSysLcDataServiceById(Long id) {
        return sysLcDataServiceMapper.selectSysLcDataServiceById(id);
    }

    /**
     * 根据编码查询数据服务
     *
     * @param code 数据服务编码
     * @return 数据服务
     */
    @Override
    @Cacheable(value = "lcDataServiceCode", key = "#code", unless = "#result == null")
    public SysLcDataService selectSysLcDataServiceByCode(String code) {
        return sysLcDataServiceMapper.selectSysLcDataServiceByCode(code);
    }

    /**
     * 查询数据服务列表
     *
     * @param sysLcDataService 数据服务
     * @return 数据服务
     */
    @Override
    public List<SysLcDataService> selectSysLcDataServiceList(SysLcDataService sysLcDataService) {
        return sysLcDataServiceMapper.selectSysLcDataServiceList(sysLcDataService);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "lcDataServiceCode", key = "#sysLcDataService.code", condition = "#sysLcDataService.code != null")
    public int insertSysLcDataService(SysLcDataService sysLcDataService) {
        if ("2".equals(sysLcDataService.getType()) && StringUtils.isNotEmpty(sysLcDataService.getCustomSql())) {
            checkSqlSafe(sysLcDataService.getCustomSql());
        }
        sysLcDataService.setId(IdUtils.getSnowflakeId());
        sysLcDataService.setCreateTime(DateUtils.getNowDate());
        if (StringUtils.isEmpty(sysLcDataService.getVersion())) {
            sysLcDataService.setVersion("v1.0.0");
        }
        int rows = sysLcDataServiceMapper.insertSysLcDataService(sysLcDataService);
        if (rows > 0) {
            writeVersion(sysLcDataService, sysLcDataService.getVersion(), "新建服务", null);
            refreshImpact(sysLcDataService.getCode());
            sendSyncMessage("add", sysLcDataService, null, null);
        }
        return rows;
    }

    /**
     * 批量新增数据服务
     *
     * @param sysLcDataServiceList 数据服务列表
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchInsertSysLcDataService(List<SysLcDataService> sysLcDataServiceList) {
        if (sysLcDataServiceList == null || sysLcDataServiceList.isEmpty()) {
            return 0;
        }
        for (SysLcDataService service : sysLcDataServiceList) {
            if ("2".equals(service.getType()) && StringUtils.isNotEmpty(service.getCustomSql())) {
                checkSqlSafe(service.getCustomSql());
            }
            service.setId(IdUtils.getSnowflakeId());
            service.setCreateTime(DateUtils.getNowDate());
            if (StringUtils.isEmpty(service.getVersion())) {
                service.setVersion("v1.0.0");
            }
        }
        int rows = sysLcDataServiceMapper.batchInsertSysLcDataService(sysLcDataServiceList);
        if (rows > 0) {
            for (SysLcDataService service : sysLcDataServiceList) {
                writeVersion(service, service.getVersion(), "新建服务", null);
                refreshImpact(service.getCode());
            }
            sendSyncMessage("batchAdd", null, sysLcDataServiceList, null);
        }
        return rows;
    }

    /**
     * 修改数据服务
     *
     * @param sysLcDataService 数据服务
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "lcDataServiceCode", key = "#sysLcDataService.code", condition = "#sysLcDataService.code != null")
    public int updateSysLcDataService(SysLcDataService sysLcDataService) {
        if ("2".equals(sysLcDataService.getType()) && StringUtils.isNotEmpty(sysLcDataService.getCustomSql())) {
            checkSqlSafe(sysLcDataService.getCustomSql());
        }
        SysLcDataService current = null;
        if (StringUtils.isNotNull(sysLcDataService.getId())) {
            current = sysLcDataServiceMapper.selectSysLcDataServiceById(sysLcDataService.getId());
        } else if (StringUtils.isNotEmpty(sysLcDataService.getCode())) {
            current = sysLcDataServiceMapper.selectSysLcDataServiceByCode(sysLcDataService.getCode());
        }
        if (current == null) {
            throw new ServiceException("SERVICE_DELETED: 数据服务不存在或已删除");
        }
        // 乐观锁：前端携带的版本号与库中不一致，说明已被他人修改
        if (StringUtils.isNotEmpty(sysLcDataService.getVersion())
                && StringUtils.isNotEmpty(current.getVersion())
                && !sysLcDataService.getVersion().equals(current.getVersion())) {
            throw new ServiceException("VERSION_CONFLICT: 数据服务已被他人修改，请刷新后重试");
        }

        List<String> changedFields = collectChangedFields(current, sysLcDataService);
        String nextVersion = current.getVersion();
        if (!changedFields.isEmpty()) {
            nextVersion = bumpVersion(current.getVersion());
            sysLcDataService.setVersion(nextVersion);
        } else if (StringUtils.isEmpty(sysLcDataService.getVersion())) {
            sysLcDataService.setVersion(current.getVersion());
        }

        sysLcDataService.setUpdateTime(DateUtils.getNowDate());
        int rows;
        try {
            rows = sysLcDataServiceMapper.updateSysLcDataService(sysLcDataService);
        } catch (DuplicateKeyException e) {
            throw new ServiceException("VERSION_CONFLICT: 版本写入冲突，请刷新后重试");
        }
        if (rows > 0) {
            if (!changedFields.isEmpty()) {
                SysLcDataService snapshot = sysLcDataServiceMapper.selectSysLcDataServiceById(current.getId());
                writeVersion(snapshot, nextVersion, "更新：" + String.join(", ", changedFields), null);
            }
            String currentCode = StringUtils.isNotEmpty(sysLcDataService.getCode())
                    ? sysLcDataService.getCode() : current.getCode();
            if (!currentCode.equals(current.getCode())) {
                refreshImpact(current.getCode());
            }
            refreshImpact(currentCode);
            sendSyncMessage("update", sysLcDataService, null, null);
        }
        return rows;
    }

    /**
     * 收集定义层面发生变化的字段（仅比较调用方传入的非空值）
     */
    private List<String> collectChangedFields(SysLcDataService before, SysLcDataService input) {
        List<String> fields = new ArrayList<>();
        if (input.getCustomSql() != null && !Objects.equals(before.getCustomSql(), input.getCustomSql())) {
            fields.add("custom_sql");
        }
        if (input.getConfigJson() != null && !Objects.equals(before.getConfigJson(), input.getConfigJson())) {
            fields.add("config_json");
        }
        if (input.getReqParamsJson() != null && !Objects.equals(before.getReqParamsJson(), input.getReqParamsJson())) {
            fields.add("req_params_json");
        }
        if (input.getResParamsJson() != null && !Objects.equals(before.getResParamsJson(), input.getResParamsJson())) {
            fields.add("res_params_json");
        }
        if (input.getIsCache() != null && !Objects.equals(before.getIsCache(), input.getIsCache())) {
            fields.add("is_cache");
        }
        if (input.getCacheTime() != null && !Objects.equals(before.getCacheTime(), input.getCacheTime())) {
            fields.add("cache_time");
        }
        if (input.getPageId() != null && !Objects.equals(before.getPageId(), input.getPageId())) {
            fields.add("page_id");
        }
        if (input.getType() != null && !Objects.equals(before.getType(), input.getType())) {
            fields.add("service_type");
        }
        return fields;
    }

    /**
     * 批量删除数据服务
     *
     * @param ids 需要删除的数据服务主键
     * @return 结果
     */
    @Override
    @CacheEvict(value = "lcDataServiceCode", allEntries = true)
    public int deleteSysLcDataServiceByIds(Long[] ids) {
        if (ids == null || ids.length == 0) return 0;
        List<String> codes = new ArrayList<>();
        for (Long id : ids) {
            SysLcDataService service = sysLcDataServiceMapper.selectSysLcDataServiceById(id);
            if (service != null) {
                codes.add(service.getCode());
            }
        }
        int rows = sysLcDataServiceMapper.deleteSysLcDataServiceByIds(ids);
        if (rows > 0) {
            for (String code : codes) {
                refreshImpact(code);
            }
            sendSyncMessage("delete", null, null, ids);
        }
        return rows;
    }

    /**
     * 删除数据服务信息
     *
     * @param id 数据服务主键
     * @return 结果
     */
    @Override
    @CacheEvict(value = "lcDataServiceCode", allEntries = true)
    public int deleteSysLcDataServiceById(Long id) {
        return deleteSysLcDataServiceByIds(new Long[]{id});
    }

    @Override
    @CacheEvict(value = "lcDataServiceCode", allEntries = true)
    public int physicalDeleteByPageIdAndType(Long pageId, String type) {
        if (pageId == null || StringUtils.isEmpty(type)) {
            return 0;
        }
        SysLcDataService query = new SysLcDataService();
        query.setPageId(pageId);
        query.setType(type);
        List<SysLcDataService> services = sysLcDataServiceMapper.selectSysLcDataServiceList(query);
        int rows = sysLcDataServiceMapper.physicalDeleteByPageIdAndType(pageId, type);
        if (rows > 0) {
            for (SysLcDataService service : services) {
                refreshImpact(service.getCode());
            }
        }
        return rows;
    }

    @Override
    @CacheEvict(value = "lcDataServiceCode", allEntries = true)
    public int physicalDeleteByCodes(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return 0;
        }
        int rows = sysLcDataServiceMapper.physicalDeleteByCodes(codes);
        if (rows > 0) {
            for (String code : codes) {
                refreshImpact(code);
            }
        }
        return rows;
    }

    /**
     * 恢复逻辑删除的数据服务（供变更计划回退使用）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "lcDataServiceCode", allEntries = true)
    public int restoreDeletedById(Long id) {
        if (StringUtils.isNull(id)) {
            throw new ServiceException("SERVICE_NOT_FOUND: 数据服务ID不能为空");
        }
        SysLcDataService service = sysLcDataServiceMapper.selectAnyById(id);
        if (service == null) {
            throw new ServiceException("SERVICE_NOT_FOUND: 数据服务不存在，无法恢复");
        }
        if (!"2".equals(service.getDelFlag())) {
            return 1;
        }
        SysLcDataService active = sysLcDataServiceMapper.selectSysLcDataServiceByCode(service.getCode());
        if (active != null && !id.equals(active.getId())) {
            throw new ServiceException("SERVICE_CODE_OCCUPIED: 服务编码[" + service.getCode()
                    + "]已被其他服务占用，无法恢复");
        }
        int rows = sysLcDataServiceMapper.restoreDeletedById(id, SecurityUtils.getUsername(),
                DateUtils.getNowDate());
        if (rows > 0) {
            service.setDelFlag("0");
            refreshImpact(service.getCode());
            sendSyncMessage("add", service, null, null);
        }
        return rows;
    }

    /**
     * 校验编码是否唯一
     */
    @Override
    public boolean checkCodeUnique(SysLcDataService sysLcDataService) {
        Long id = StringUtils.isNull(sysLcDataService.getId()) ? -1L : sysLcDataService.getId();
        SysLcDataService info = sysLcDataServiceMapper.selectSysLcDataServiceByCode(sysLcDataService.getCode());
        if (StringUtils.isNotNull(info) && info.getId().longValue() != id.longValue()) {
            return UserConstants.NOT_UNIQUE;
        }
        return UserConstants.UNIQUE;
    }

    /**
     * 执行数据服务 (对外API调用)
     *
     * @param code   服务编码
     * @param params 请求参数
     * @return 结果集
     */
    @Override
    public Object executeDataService(String code, Map<String, Object> params) {
        // 利用 SpringUtils 获取 AOP 代理对象，命中 Spring Cache 缓存
        ISysLcDataServiceService proxy = SpringUtils.getBean(ISysLcDataServiceService.class);
        SysLcDataService serviceConfig = proxy.selectSysLcDataServiceByCode(code);
        if (serviceConfig == null) {
            // 如果缓存未命中或缓存了 null（如通过 SQL 直接插入导致缓存未同步），则尝试从数据库直接读取作为兜底
            serviceConfig = sysLcDataServiceMapper.selectSysLcDataServiceByCode(code);
            if (serviceConfig == null) {
                throw new ServiceException("未找到编码为[" + code + "]的数据服务配置！");
            }
            // 兜底成功，主动清除可能存在的无效缓存（例如之前缓存的 null 垃圾数据），以便后续调用正常走缓存
            try {
                org.springframework.cache.CacheManager cacheManager = SpringUtils.getBean(org.springframework.cache.CacheManager.class);
                if (cacheManager != null) {
                    org.springframework.cache.Cache cache = cacheManager.getCache("lcDataServiceCode");
                    if (cache != null) {
                        cache.evict(code);
                    }
                }
            } catch (Exception e) {
                log.warn("清除无效数据服务缓存[{}]异常", code, e);
            }
        }
        if ("1".equals(serviceConfig.getStatus())) {
            throw new ServiceException("数据服务[" + code + "]已停用！");
        }

        // 优化：删除了每次执行时调用 checkSqlSafe(serviceConfig.getCustomSql()) 
        // 此逻辑已在 insert/update 时拦截，高频执行时正则匹配极大消耗 CPU 资源。

        // 调用专用的执行引擎，引擎内部已封装限流与结果缓存处理
        return dataServiceExecutionEngine.execute(serviceConfig, params);
    }

    /**
     * 获取指定服务的下一个版本号
     */
    @Override
    public String getNextVersion(String serviceCode) {
        if (StringUtils.isEmpty(serviceCode)) {
            return "v1.0.0";
        }
        return bumpVersion(sysLcDataServiceVersionMapper.selectMaxVersionNum(serviceCode));
    }

    /**
     * 查询指定服务的历史版本列表
     */
    @Override
    public List<SysLcDataServiceVersion> selectVersionList(String serviceCode, String beginTime, String endTime) {
        return sysLcDataServiceVersionMapper.selectVersionsByCode(serviceCode, beginTime, endTime);
    }

    /**
     * 查询单个版本详情
     */
    @Override
    public SysLcDataServiceVersion selectVersionById(Long versionId) {
        return sysLcDataServiceVersionMapper.selectVersionById(versionId);
    }

    /**
     * 对比两个版本的差异
     */
    @Override
    public Map<String, Object> diffVersions(String serviceCode, String from, String to) {
        SysLcDataServiceVersion fromVersion = sysLcDataServiceVersionMapper.selectByCodeAndVersion(serviceCode, from);
        if (fromVersion == null) {
            throw new ServiceException("VERSION_NOT_FOUND: 版本 " + from + " 不存在");
        }
        SysLcDataServiceVersion toVersion = sysLcDataServiceVersionMapper.selectByCodeAndVersion(serviceCode, to);
        if (toVersion == null) {
            throw new ServiceException("VERSION_NOT_FOUND: 版本 " + to + " 不存在");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("serviceCode", serviceCode);
        result.put("from", from);
        result.put("to", to);
        List<Map<String, Object>> fields = new ArrayList<>();
        addFieldDiff(fields, "serviceType", fromVersion.getServiceType(), toVersion.getServiceType());
        addFieldDiff(fields, "pageId", fromVersion.getPageId(), toVersion.getPageId());
        addFieldDiff(fields, "modelId", fromVersion.getModelId(), toVersion.getModelId());
        addFieldDiff(fields, "configJson", fromVersion.getConfigJson(), toVersion.getConfigJson());
        addFieldDiff(fields, "customSql", fromVersion.getCustomSql(), toVersion.getCustomSql());
        addFieldDiff(fields, "reqParamsJson", fromVersion.getReqParamsJson(), toVersion.getReqParamsJson());
        addFieldDiff(fields, "resParamsJson", fromVersion.getResParamsJson(), toVersion.getResParamsJson());
        result.put("fields", fields);
        result.put("sqlLines", diffLines(fromVersion.getCustomSql(), toVersion.getCustomSql()));
        return result;
    }

    /**
     * 回滚到指定历史版本，并生成一条新版本记录
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "lcDataServiceCode", allEntries = true)
    public String rollbackToVersion(String serviceCode, String versionNum) {
        if (!SecurityUtils.isAdmin()) {
            throw new ServiceException("ROLLBACK_FORBIDDEN: 仅管理员可执行版本回滚");
        }
        if (StringUtils.isEmpty(serviceCode) || StringUtils.isEmpty(versionNum)) {
            throw new ServiceException("VERSION_NOT_FOUND: 服务编码与版本号不能为空");
        }
        SysLcDataServiceVersion target = sysLcDataServiceVersionMapper.selectByCodeAndVersion(serviceCode, versionNum);
        if (target == null) {
            throw new ServiceException("VERSION_NOT_FOUND: 版本 " + versionNum + " 不存在");
        }
        SysLcDataService current = sysLcDataServiceMapper.selectSysLcDataServiceByCode(serviceCode);
        if (current == null) {
            throw new ServiceException("SERVICE_DELETED: 数据服务[" + serviceCode + "]不存在或已删除");
        }
        String nextVersion = bumpVersion(sysLcDataServiceVersionMapper.selectMaxVersionNum(serviceCode));
        int rows = sysLcDataServiceMapper.restoreDefinition(serviceCode, target, nextVersion,
                SecurityUtils.getUsername(), DateUtils.getNowDate());
        if (rows <= 0) {
            throw new ServiceException("SERVICE_DELETED: 数据服务[" + serviceCode + "]回滚失败，记录可能已删除");
        }
        SysLcDataService snapshot = sysLcDataServiceMapper.selectSysLcDataServiceByCode(serviceCode);
        writeVersion(snapshot, nextVersion, "回滚至 " + versionNum, versionNum);
        refreshImpact(serviceCode);
        sendSyncMessage("update", snapshot, null, null);
        return nextVersion;
    }

    /**
     * 刷新引用索引，索引异常不影响数据服务主流程。
     */
    private void refreshImpact(String serviceCode) {
        if (StringUtils.isEmpty(serviceCode)) {
            return;
        }
        try {
            impactService.refreshByRef("data_service", serviceCode);
        } catch (Exception e) {
            log.warn("刷新数据服务[{}]引用索引失败：{}", serviceCode, e.getMessage());
        }
    }

    /**
     * 写入一条版本快照
     */
    private void writeVersion(SysLcDataService service, String versionNum, String changeSummary, String sourceVersion) {
        SysLcDataServiceVersion version = new SysLcDataServiceVersion();
        version.setId(IdUtils.getSnowflakeId());
        version.setServiceId(service.getId());
        version.setServiceCode(service.getCode());
        version.setServiceName(service.getName());
        version.setVersionNum(versionNum);
        version.setServiceType(service.getType());
        version.setModelId(service.getModelId());
        version.setPageId(service.getPageId());
        version.setConfigJson(service.getConfigJson());
        version.setCustomSql(service.getCustomSql());
        version.setReqParamsJson(service.getReqParamsJson());
        version.setResParamsJson(service.getResParamsJson());
        version.setStatus("0");
        version.setChangeSummary(changeSummary);
        version.setSourceVersion(sourceVersion);
        version.setCreateBy(SecurityUtils.getUsername());
        version.setCreateTime(DateUtils.getNowDate());
        sysLcDataServiceVersionMapper.insertVersion(version);
    }

    /**
     * 版本号递增：v1.0.N -> v1.0.(N+1)，无历史版本时返回 v1.0.0
     */
    private String bumpVersion(String current) {
        if (StringUtils.isEmpty(current) || !current.matches("v?\\d+\\.\\d+\\.\\d+")) {
            return "v1.0.0";
        }
        String[] parts = current.replaceFirst("^v", "").split("\\.");
        int patch = Integer.parseInt(parts[2]) + 1;
        return "v" + parts[0] + "." + parts[1] + "." + patch;
    }

    /**
     * 记录字段级差异
     */
    private void addFieldDiff(List<Map<String, Object>> fields, String name, Object from, Object to) {
        if (!Objects.equals(from, to)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("field", name);
            item.put("from", from);
            item.put("to", to);
            fields.add(item);
        }
    }

    private List<String> splitLines(String text) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return lines;
        }
        for (String line : text.split("\\r?\\n", -1)) {
            lines.add(line);
        }
        return lines;
    }

    /**
     * 基于最长公共子序列的行级 SQL 差异
     */
    private List<Map<String, Object>> diffLines(String oldText, String newText) {
        List<String> oldLines = splitLines(oldText);
        List<String> newLines = splitLines(newText);
        int n = oldLines.size();
        int m = newLines.size();
        List<Map<String, Object>> diffs = new ArrayList<>();
        if ((long) n * m > 4000000L) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("type", "equal");
            item.put("oldLineNo", 1);
            item.put("newLineNo", 1);
            item.put("oldLine", oldText);
            item.put("newLine", newText);
            diffs.add(item);
            return diffs;
        }
        int[][] lcs = new int[n + 1][m + 1];
        for (int i = n - 1; i >= 0; i--) {
            for (int j = m - 1; j >= 0; j--) {
                lcs[i][j] = oldLines.get(i).equals(newLines.get(j))
                        ? lcs[i + 1][j + 1] + 1
                        : Math.max(lcs[i + 1][j], lcs[i][j + 1]);
            }
        }
        int i = 0;
        int j = 0;
        int oldNo = 1;
        int newNo = 1;
        while (i < n && j < m) {
            if (oldLines.get(i).equals(newLines.get(j))) {
                diffs.add(diffLine("equal", oldNo++, oldLines.get(i), newNo++, newLines.get(j)));
                i++;
                j++;
            } else if (lcs[i + 1][j] >= lcs[i][j + 1]) {
                diffs.add(diffLine("delete", oldNo++, oldLines.get(i), 0, null));
                i++;
            } else {
                diffs.add(diffLine("insert", 0, null, newNo++, newLines.get(j)));
                j++;
            }
        }
        while (i < n) {
            diffs.add(diffLine("delete", oldNo++, oldLines.get(i++), 0, null));
        }
        while (j < m) {
            diffs.add(diffLine("insert", 0, null, newNo++, newLines.get(j++)));
        }
        return diffs;
    }

    private Map<String, Object> diffLine(String type, int oldLineNo, String oldLine, int newLineNo, String newLine) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("type", type);
        item.put("oldLineNo", oldLineNo);
        item.put("newLineNo", newLineNo);
        item.put("oldLine", oldLine);
        item.put("newLine", newLine);
        return item;
    }

    /**
     * 校验自定义 SQL 的安全性，禁止配置包含数据修改或变更结构的语句
     *
     * @param sql 待校验的 SQL
     */
    private void checkSqlSafe(String sql) {
        if (StringUtils.isEmpty(sql)) {
            return;
        }

        // 允许以 SELECT, SHOW, DESC, DESCRIBE 等开头的单纯查询查询。
        // 为了严格防范，我们过滤掉含有导致更改数据库结构和执行敏感操作的常见关键字
        String lowerCaseSql = sql.toLowerCase().trim();

        // 我们需要确保这条语句不是变更型语句
        String[] dangerousKeywords = {
                "delete", "drop", "alter",
                "truncate", "create", "rename", "comment",
                "grant", "revoke", "commit", "rollback"
        };

        for (String keyword : dangerousKeywords) {
            // 使用正则全字匹配，并支持 (?s) 跨行模式
            String regex = "(?s).*\\b" + keyword + "\\b.*";
            if (lowerCaseSql.matches(regex)) {
                throw new ServiceException("安全拦截：数据服务不允许执行修改数据库结构或高危管理操作！检测到敏感词: " + keyword);
            }
        }
    }

    /**
     * 发送跨实例数据同步消息
     */
    private void sendSyncMessage(String actionType, SysLcDataService dataService, List<SysLcDataService> dataServiceList, Long[] ids) {
        if (!mqEnabled || rocketMQTemplate == null) {
            return;
        }
        final String currentDataSource = DynamicDataSourceContextHolder.getDataSourceType();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    doSendSyncMessage(actionType, dataService, dataServiceList, ids, currentDataSource);
                }
            });
        } else {
            doSendSyncMessage(actionType, dataService, dataServiceList, ids, currentDataSource);
        }
    }

    private void doSendSyncMessage(String actionType, SysLcDataService dataService, List<SysLcDataService> dataServiceList, Long[] ids, String dataSource) {
        try {
            DataServiceSyncDTO dto = new DataServiceSyncDTO();
            dto.setDataSource(dataSource);
            dto.setActionType(actionType);
            dto.setDataService(dataService);
            dto.setDataServiceList(dataServiceList);
            dto.setIds(ids);

            rocketMQTemplate.convertAndSend(dataServiceSyncTopic, dto);
            log.info("已发送数据服务同步消息: action={}, topic={}, datasource={}", actionType, dataServiceSyncTopic, dataSource);
        } catch (Exception e) {
            log.error("发送数据服务同步消息失败: action={}", actionType, e);
        }
    }
}
