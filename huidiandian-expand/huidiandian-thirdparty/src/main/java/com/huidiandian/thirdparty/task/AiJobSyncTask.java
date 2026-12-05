package com.huidiandian.thirdparty.task;

import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.system.domain.SysApp;
import com.huidiandian.system.service.IAppDatabaseService;
import com.huidiandian.system.service.ISysAppService;
import com.huidiandian.thirdparty.domain.KgTask;
import com.huidiandian.thirdparty.mapper.KgTaskMapper;
import com.huidiandian.thirdparty.service.IAiJobService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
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

    @Autowired
    private IAppDatabaseService appDatabaseService;

    /** 上一轮跳过的未就绪应用签名，仅当缺失集合变化时输出 WARN，避免日志刷屏 */
    private volatile String lastSkippedSignature = "";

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
            handleSyncException("MASTER", e);
        }

        // 2. 同步各子应用库的任务
        List<SysApp> apps = null;
        try {
            apps = sysAppService.selectActiveAppList();
        } catch (Exception e) {
            handleSyncException("FETCH_APPS", e);
            return;
        }

        if (apps == null || apps.isEmpty()) {
            log.debug("未发现活跃应用，跳过同步");
            return;
        }

        List<String> skippedApps = new ArrayList<>();
        for (SysApp app : apps) {
            String appKey = app.getAppKey();
            // 数据库不存在或不可连接时跳过，避免每 30 秒产生一次连接失败堆栈
            if (!appDatabaseService.isAppDatabaseAvailable(app)) {
                skippedApps.add(appKey);
                continue;
            }
            try {
                DynamicDataSourceContextHolder.push(appKey);
                syncAppJobs(appKey);
            } catch (Exception e) {
                handleSyncException(appKey, e);
            } finally {
                DynamicDataSourceContextHolder.poll();
            }
        }
        logSkippedApps(skippedApps);
    }

    /**
     * 仅在跳过集合发生变化时输出 WARN，避免定时任务反复刷同一条日志
     */
    private void logSkippedApps(List<String> skippedApps) {
        if (skippedApps.isEmpty()) {
            lastSkippedSignature = "";
            return;
        }
        String signature = String.join(",", skippedApps);
        if (!signature.equals(lastSkippedSignature)) {
            lastSkippedSignature = signature;
            log.warn("以下应用数据库不存在或不可连接，已跳过 AI 任务状态同步: {}", skippedApps);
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

    /**
     * 统一处理同步任务时的异常，智能识别并过滤由于“表不存在”产生的 SQL 异常，将其降级为高可读性 WARN 警告，避免日志泛滥。
     */
    private void handleSyncException(String appKey, Exception e) {
        if (isTableNotExistsException(e)) {
            log.warn("应用 [{}]: AI 任务相关表 'kg_task' 不存在，跳过状态同步（可能该应用库未启用 AI 模块或表尚未初始化）", appKey);
        } else {
            log.error("应用 [{}]: 同步 AI 任务状态时发生异常", appKey, e);
        }
    }

    /**
     * 递归判断异常原因中是否包含“表不存在”的 SQL 特征
     */
    private boolean isTableNotExistsException(Throwable t) {
        if (t == null) {
            return false;
        }
        String msg = t.getMessage();
        if (msg != null) {
            msg = msg.toLowerCase();
            if (msg.contains("doesn't exist") 
                    || msg.contains("not exist") 
                    || msg.contains("bad sql grammar") 
                    || (msg.contains("table") && msg.contains("not found"))
                    || (msg.contains("relation") && msg.contains("not exist"))
                    || msg.contains("不存在")) {
                return true;
            }
        }
        return isTableNotExistsException(t.getCause());
    }
}
