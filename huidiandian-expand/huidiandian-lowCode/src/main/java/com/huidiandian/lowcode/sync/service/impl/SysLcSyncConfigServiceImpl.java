package com.huidiandian.lowcode.sync.service.impl;

import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.http.HttpUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.sync.domain.SysLcSyncConfig;
import com.huidiandian.lowcode.sync.domain.SysLcSyncLog;
import com.huidiandian.lowcode.sync.mapper.SysLcSyncConfigMapper;
import com.huidiandian.lowcode.sync.mapper.SysLcSyncLogMapper;
import com.huidiandian.lowcode.sync.service.ISysLcSyncConfigService;
import com.huidiandian.lowcode.service.ISysLcDataService;
import com.huidiandian.quartz.domain.SysJob;
import com.huidiandian.quartz.service.ISysJobService;
import com.huidiandian.common.constant.ScheduleConstants;

/**
 * 数据同步配置Service业务层处理
 * 
 * @author huidiandian
 */
@Service
public class SysLcSyncConfigServiceImpl implements ISysLcSyncConfigService 
{
    private static final Logger log = LoggerFactory.getLogger(SysLcSyncConfigServiceImpl.class);

    @Autowired
    private SysLcSyncConfigMapper sysLcSyncConfigMapper;

    @Autowired
    private SysLcSyncLogMapper sysLcSyncLogMapper;

    @Autowired
    private ISysJobService sysJobService;

    @Autowired
    private ISysLcDataService sysLcDataService;

    @Override
    public SysLcSyncConfig selectSysLcSyncConfigById(Long id)
    {
        return sysLcSyncConfigMapper.selectSysLcSyncConfigById(id);
    }

    @Override
    public List<SysLcSyncConfig> selectSysLcSyncConfigList(SysLcSyncConfig sysLcSyncConfig)
    {
        return sysLcSyncConfigMapper.selectSysLcSyncConfigList(sysLcSyncConfig);
    }

    @Override
    @Transactional
    public int insertSysLcSyncConfig(SysLcSyncConfig sysLcSyncConfig)
    {
        sysLcSyncConfig.setId(IdUtils.getSnowflakeId());
        sysLcSyncConfig.setCreateTime(new Date());
        int rows = sysLcSyncConfigMapper.insertSysLcSyncConfig(sysLcSyncConfig);
        if (StringUtils.isNotEmpty(sysLcSyncConfig.getCronExpression())) {
            createOrUpdateJob(sysLcSyncConfig);
        }
        return rows;
    }

    @Override
    @Transactional
    public int updateSysLcSyncConfig(SysLcSyncConfig sysLcSyncConfig)
    {
        int rows = sysLcSyncConfigMapper.updateSysLcSyncConfig(sysLcSyncConfig);
        if (StringUtils.isNotEmpty(sysLcSyncConfig.getCronExpression())) {
            createOrUpdateJob(sysLcSyncConfig);
        } else if (sysLcSyncConfig.getJobId() != null) {
            try {
                SysJob job = sysJobService.selectJobById(sysLcSyncConfig.getJobId());
                if (job != null) {
                    sysJobService.deleteJob(job);
                }
            } catch (Exception e) {
                log.error("删除定时任务失败", e);
            }
            sysLcSyncConfig.setJobId(null);
            sysLcSyncConfigMapper.updateSysLcSyncConfig(sysLcSyncConfig);
        }
        return rows;
    }

    private void createOrUpdateJob(SysLcSyncConfig config) {
        SysJob job = null;
        if (config.getJobId() != null) {
            job = sysJobService.selectJobById(config.getJobId());
        }
        
        if (job == null) {
            job = new SysJob();
        }
        
        job.setJobName("SyncJob_" + config.getId());
        job.setJobGroup("DEFAULT");
        job.setInvokeTarget("sysLcSyncConfigServiceImpl.executeSync(" + config.getId() + "L)");
        job.setCronExpression(config.getCronExpression());
        job.setMisfirePolicy(ScheduleConstants.MISFIRE_DEFAULT);
        job.setConcurrent("1");
        job.setStatus(config.getStatus());
        job.setRemark(config.getSyncName());

        try {
            if (config.getJobId() == null) {
                sysJobService.insertJob(job);
                config.setJobId(job.getJobId());
                sysLcSyncConfigMapper.updateSysLcSyncConfig(config);
            } else {
                sysJobService.updateJob(job);
            }
        } catch (Exception e) {
            log.error("操作定时任务失败", e);
        }
    }

    @Override
    @Transactional
    public int deleteSysLcSyncConfigByIds(Long[] ids)
    {
        for (Long id : ids) {
            SysLcSyncConfig config = sysLcSyncConfigMapper.selectSysLcSyncConfigById(id);
            if (config != null && config.getJobId() != null) {
                try {
                    SysJob job = sysJobService.selectJobById(config.getJobId());
                    if (job != null) {
                        sysJobService.deleteJob(job);
                    }
                } catch (Exception e) {
                    log.error("删除定时任务失败", e);
                }
            }
        }
        return sysLcSyncConfigMapper.deleteSysLcSyncConfigByIds(ids);
    }

    @Override
    public void executeSync(Long id) {
        SysLcSyncConfig config = sysLcSyncConfigMapper.selectSysLcSyncConfigById(id);
        if (config == null || "1".equals(config.getStatus())) {
            return;
        }

        long startTime = System.currentTimeMillis();
        SysLcSyncLog syncLog = new SysLcSyncLog();
        syncLog.setId(IdUtils.getSnowflakeId());
        syncLog.setConfigId(id);
        syncLog.setSyncName(config.getSyncName());
        
        try {
            List<Map<String, Object>> sourceData = fetchData(config);
            int count = syncToTarget(config, sourceData);
            
            syncLog.setStatus("0");
            syncLog.setSyncCount(count);
        } catch (Exception e) {
            log.error("数据同步失败", e);
            syncLog.setStatus("1");
            syncLog.setErrorMessage(e.getMessage());
        } finally {
            syncLog.setCostTime(System.currentTimeMillis() - startTime);
            sysLcSyncLogMapper.insertSysLcSyncLog(syncLog);
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> fetchData(SysLcSyncConfig config) {
        if ("api".equalsIgnoreCase(config.getSourceType())) {
            JSONObject sourceConfig = JSON.parseObject(config.getSourceConfig());
            String url = sourceConfig.getString("url");
            String method = sourceConfig.getString("method");
            String params = sourceConfig.getString("params");
            
            String response;
            if ("POST".equalsIgnoreCase(method)) {
                response = HttpUtils.sendPost(url, params);
            } else {
                response = HttpUtils.sendGet(url, params);
            }
            
            if (StringUtils.isEmpty(response)) {
                return Collections.emptyList();
            }

            Object json = JSON.parse(response);
            if (json instanceof JSONArray) {
                List<?> list = ((JSONArray) json).toJavaList(Map.class);
                return (List<Map<String, Object>>) list;
            } else if (json instanceof JSONObject) {
                JSONArray data = ((JSONObject) json).getJSONArray("data");
                if (data != null) {
                    List<?> list = data.toJavaList(Map.class);
                    return (List<Map<String, Object>>) list;
                }
            }
            throw new RuntimeException("无法解析 API 响应数据");
        } else if ("database".equalsIgnoreCase(config.getSourceType())) {
            throw new UnsupportedOperationException("Database source syncing requires dynamic datasource configuration.");
        }
        return Collections.emptyList();
    }

    private int syncToTarget(SysLcSyncConfig config, List<Map<String, Object>> sourceData) {
        if (sourceData == null || sourceData.isEmpty()) {
            return 0;
        }
        
        JSONArray mappings = JSON.parseArray(config.getFieldMapping());
        String targetTable = config.getTargetTable();
        Long modelId = sysLcDataService.getModelIdByTableName(targetTable);
        if (modelId == null) {
            throw new RuntimeException("目标表对应的模型不存在: " + targetTable);
        }

        int count = 0;
        for (Map<String, Object> srcRow : sourceData) {
            Map<String, Object> targetRow = new HashMap<>();
            for (int i = 0; i < mappings.size(); i++) {
                JSONObject m = mappings.getJSONObject(i);
                String srcField = m.getString("source");
                String dstField = m.getString("target");
                targetRow.put(dstField, srcRow.get(srcField));
            }
            
            sysLcDataService.insertData(targetTable, targetRow);
            count++;
        }
        return count;
    }
}
