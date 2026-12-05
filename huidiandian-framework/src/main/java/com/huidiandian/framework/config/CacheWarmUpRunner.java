package com.huidiandian.framework.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.framework.datasource.DynamicDataSource;
import com.huidiandian.system.domain.SysApp;
import com.huidiandian.system.service.ISysAppService;
import com.huidiandian.system.service.ISysConfigService;
import com.huidiandian.system.service.ISysDictTypeService;
import java.util.ArrayList;
import java.util.List;

/**
 * 多应用缓存启动预热器
 * 自动在系统启动时，依次切换至各子应用的数据源并预热其数据字典与参数配置缓存
 */
@Component
public class CacheWarmUpRunner implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(CacheWarmUpRunner.class);

    @Autowired
    private ISysAppService appService;

    @Autowired
    private ISysDictTypeService dictTypeService;

    @Autowired
    private ISysConfigService configService;

    @Autowired
    private DynamicDataSource dynamicDataSource;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        log.info(">>> 开始执行项目启动缓存预热 (支持多应用隔离) >>>");

        // 1. 先加载主库缓存（若依默认已在 PostConstruct 加载，这里做一次同步确保）
        try {
            log.info("加载主库数据字典与参数配置缓存...");
            dictTypeService.loadingDictCache();
            configService.loadingConfigCache();
        } catch (Exception e) {
            log.error("加载主库缓存失败", e);
        }

        // 2. 加载所有活跃子应用的缓存
        try {
            List<SysApp> activeApps = appService.selectActiveAppList();
            if (activeApps != null && !activeApps.isEmpty()) {
                List<String> skippedApps = new ArrayList<>();
                for (SysApp app : activeApps) {
                    String appKey = app.getAppKey();
                    if (StringUtils.isNotEmpty(appKey) && !"master".equals(appKey)) {
                        // 数据库不存在时启动阶段不会挂载数据源，这里直接跳过，避免连接报错
                        if (!dynamicDataSource.containsDataSource(appKey)) {
                            skippedApps.add(appKey);
                            continue;
                        }
                        log.info("开始预热子应用 [{}] 的字典与配置缓存...", appKey);
                        try {
                            // 动态切换当前线程的数据源至子应用
                            DynamicDataSourceContextHolder.push(appKey);

                            // 预热子库的字典和配置缓存
                            dictTypeService.loadingDictCache();
                            configService.loadingConfigCache();

                            log.info("子应用 [{}] 缓存预热成功", appKey);
                        } catch (Exception e) {
                            log.error("预热子应用 [{}] 缓存失败: {}", appKey, e.getMessage());
                        } finally {
                            // 恢复主数据源
                            DynamicDataSourceContextHolder.poll();
                        }
                    }
                }
                if (!skippedApps.isEmpty()) {
                    log.warn("以下子应用数据库不存在或不可连接，已跳过缓存预热: {}", skippedApps);
                }
            }
        } catch (Exception e) {
            log.error("获取活跃子应用列表失败，跳过子应用缓存预热", e);
        }

        log.info("<<< 项目启动缓存预热完成 <<<");
    }
}
