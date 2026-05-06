package com.huidiandian.thirdparty.task;

import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.system.domain.SysApp;
import com.huidiandian.system.service.ISysAppService;
import com.huidiandian.thirdparty.domain.KgTask;
import com.huidiandian.thirdparty.mapper.KgTaskMapper;
import com.huidiandian.thirdparty.service.IAiJobService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * AI 任务状态自动同步定时任务
 * 
 * @author hdd
 */
@Component
public class AiJobSyncTask {

    private static final Logger log = LoggerFactory.getLogger(AiJobSyncTask.class);

    @Autowired
    private IAiJobService aiJobService;

    @Autowired
    private KgTaskMapper kgTaskMapper;

    @Autowired
    private ISysAppService sysAppService;

    /**
     * 每 30 秒同步一次运行中的任务状态 (支持多应用)
     */
    @Scheduled(fixedDelay = 30000)
    public void syncRunningJobs() {
        log.debug("开始执行 AI 任务状态多应用同步...");
        
        // 1. 首先同步主库（默认数据源）的任务
        try {
            syncAppJobs("MASTER");
        } catch (Exception e) {
            log.error("同步主库 AI 任务状态失败", e);
        }

        // 2. 同步各子应用库的任务
        List<SysApp> apps = sysAppService.selectActiveAppList();
        if (apps == null || apps.isEmpty()) {
            log.debug("未发现活跃应用，跳过同步");
            return;
        }

        for (SysApp app : apps) {
            String appKey = app.getAppKey();
            try {
                DynamicDataSourceContextHolder.push(appKey);
                syncAppJobs(appKey);
            } catch (Exception e) {
                log.error("同步应用 [{}] 的 AI 任务状态失败", appKey, e);
            } finally {
                DynamicDataSourceContextHolder.poll();
            }
        }
    }

    /**
     * 同步单个应用的运行中任务
     */
    private void syncAppJobs(String appKey) {
        KgTask query = new KgTask();
        query.setStatus("RUNNING");
        List<KgTask> runningTasks = kgTaskMapper.selectKgTaskList(query);
        
        if (runningTasks.isEmpty()) {
            return;
        }

        log.info("应用 [{}]: 发现 {} 个运行中的 AI 任务，准备同步状态", appKey, runningTasks.size());
        
        for (KgTask task : runningTasks) {
            try {
                aiJobService.syncJobStatus(task.getId());
                log.debug("应用 [{}], 任务 ID: {} 状态同步完成", appKey, task.getId());
            } catch (Exception e) {
                log.error("应用 [{}], 同步任务 ID: {} 状态失败", appKey, task.getId(), e);
            }
        }
    }
}
