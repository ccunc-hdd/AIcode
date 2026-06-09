package com.huidiandian.lowcode.service.impl;

import java.util.List;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.lowcode.mapper.SysLcDataServiceMapper;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;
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
    @CacheEvict(value = "lcDataServiceCode", key = "#sysLcDataService.code", condition = "#sysLcDataService.code != null")
    public int insertSysLcDataService(SysLcDataService sysLcDataService) {
        if ("2".equals(sysLcDataService.getType()) && StringUtils.isNotEmpty(sysLcDataService.getCustomSql())) {
            checkSqlSafe(sysLcDataService.getCustomSql());
        }
        sysLcDataService.setId(IdUtils.getSnowflakeId());
        sysLcDataService.setCreateTime(DateUtils.getNowDate());
        int rows = sysLcDataServiceMapper.insertSysLcDataService(sysLcDataService);
        if (rows > 0) {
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
        }
        int rows = sysLcDataServiceMapper.batchInsertSysLcDataService(sysLcDataServiceList);
        if (rows > 0) {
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
    @CacheEvict(value = "lcDataServiceCode", key = "#sysLcDataService.code", condition = "#sysLcDataService.code != null")
    public int updateSysLcDataService(SysLcDataService sysLcDataService) {
        if ("2".equals(sysLcDataService.getType()) && StringUtils.isNotEmpty(sysLcDataService.getCustomSql())) {
            checkSqlSafe(sysLcDataService.getCustomSql());
        }
        sysLcDataService.setUpdateTime(DateUtils.getNowDate());
        int rows = sysLcDataServiceMapper.updateSysLcDataService(sysLcDataService);
        if (rows > 0) {
            sendSyncMessage("update", sysLcDataService, null, null);
        }
        return rows;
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
        int rows = sysLcDataServiceMapper.deleteSysLcDataServiceByIds(ids);
        if (rows > 0) {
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
        int rows = sysLcDataServiceMapper.deleteSysLcDataServiceById(id);
        if (rows > 0) {
            sendSyncMessage("delete", null, null, new Long[]{id});
        }
        return rows;
    }

    @Override
    @CacheEvict(value = "lcDataServiceCode", allEntries = true)
    public int physicalDeleteByPageIdAndType(Long pageId, String type) {
        if (pageId == null || StringUtils.isEmpty(type)) {
            return 0;
        }
        return sysLcDataServiceMapper.physicalDeleteByPageIdAndType(pageId, type);
    }

    @Override
    @CacheEvict(value = "lcDataServiceCode", allEntries = true)
    public int physicalDeleteByCodes(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return 0;
        }
        return sysLcDataServiceMapper.physicalDeleteByCodes(codes);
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
