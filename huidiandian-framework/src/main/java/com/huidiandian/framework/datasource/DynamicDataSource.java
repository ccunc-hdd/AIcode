package com.huidiandian.framework.datasource;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.enums.DataSourceType;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.spring.SpringUtils;
import com.huidiandian.system.domain.SysApp;
import com.huidiandian.system.service.IAppDatabaseService;
import com.huidiandian.system.service.ISysAppService;

/**
 * 动态数据源
 * 增强集群容错能力：严禁静默回退主库串库，支持节点未就绪时的懒加载自动感知
 * 
 * @author huidiandian
 */
public class DynamicDataSource extends AbstractRoutingDataSource
{
    private static final Logger log = LoggerFactory.getLogger(DynamicDataSource.class);

    private final Map<Object, Object> targetDataSources;

    /** 未就绪应用的告警日志时间，按应用限频，避免每次请求都输出 WARN */
    private static final long UNAVAILABLE_LOG_INTERVAL_MILLIS = 5 * 60 * 1000L;
    private final Map<String, Long> unavailableLogTime = new ConcurrentHashMap<>();

    public DynamicDataSource(DataSource defaultTargetDataSource, Map<Object, Object> targetDataSources)
    {
        super.setDefaultTargetDataSource(defaultTargetDataSource);
        this.targetDataSources = new ConcurrentHashMap<>(targetDataSources);
        super.setTargetDataSources(this.targetDataSources);
        // 关键安全配置：严禁未匹配数据源静默降级到主库，防止集群多租户数据串库事故
        super.setLenientFallback(false);
        super.afterPropertiesSet();
    }

    @Override
    protected Object determineCurrentLookupKey()
    {
        return DynamicDataSourceContextHolder.getDataSourceType();
    }

    @Override
    protected DataSource determineTargetDataSource()
    {
        Object lookupKey = determineCurrentLookupKey();
        if (lookupKey != null && !containsDataSource(lookupKey.toString())) {
            // 集群容错：本节点若未挂载该数据源，尝试现场懒加载自愈
            lazyLoadAppDataSource(lookupKey.toString());
            String appKey = lookupKey.toString();
            if (!containsDataSource(appKey)
                    && !DataSourceType.MASTER.name().equalsIgnoreCase(appKey)
                    && !DataSourceType.SLAVE.name().equalsIgnoreCase(appKey)) {
                logUnavailableApp(appKey);
                throw new ServiceException("应用 [" + appKey + "] 数据库未就绪，请联系管理员");
            }
        }
        return super.determineTargetDataSource();
    }

    /**
     * 未就绪应用的告警按应用限频输出，防止前端反复请求时日志刷屏
     */
    private void logUnavailableApp(String appKey)
    {
        long now = System.currentTimeMillis();
        Long lastLogTime = unavailableLogTime.get(appKey);
        if (lastLogTime == null || now - lastLogTime > UNAVAILABLE_LOG_INTERVAL_MILLIS) {
            unavailableLogTime.put(appKey, now);
            log.warn("[多应用] 应用 [{}] 数据库未就绪，请求无法路由到对应数据源", appKey);
        }
    }

    /**
     * 懒加载自愈兜底机制：
     * 当集群中某个节点因启动时间差或网络抖动未能及时通过广播收到挂载通知时，
     * 在首次请求到达该节点时现场向主库查询并拉起连接池。
     */
    private void lazyLoadAppDataSource(String appKey)
    {
        if (DataSourceType.MASTER.name().equalsIgnoreCase(appKey) 
                || DataSourceType.SLAVE.name().equalsIgnoreCase(appKey)) {
            return;
        }

        synchronized (this) {
            if (containsDataSource(appKey)) {
                return;
            }
            try {
                ISysAppService sysAppService = SpringUtils.getBean(ISysAppService.class);
                IAppDatabaseService appDatabaseService = SpringUtils.getBean(IAppDatabaseService.class);
                if (sysAppService != null && appDatabaseService != null) {
                    // 强制在主库上下文中查询应用登记信息，避免递归死锁
                    DynamicDataSourceContextHolder.push(DataSourceType.MASTER.name());
                    SysApp app;
                    try {
                        app = sysAppService.selectSysAppByAppKey(appKey);
                    } finally {
                        DynamicDataSourceContextHolder.poll();
                    }

                    if (app != null && "1".equals(app.getStatus())) {
                        appDatabaseService.loadAppDatasource(app);
                        log.info("[集群容错-懒加载] 成功为当前节点按需挂载应用数据源: {}", appKey);
                    } else {
                        log.warn("[集群容错-懒加载] 应用 [{}] 不存在或状态非正常(1)，跳过挂载", appKey);
                    }
                }
            } catch (Throwable e) {
                log.warn("[集群容错-懒加载] 尝试加载应用 [{}] 数据源发生异常: {}", appKey, e.getMessage());
            }
        }
    }

    /**
     * 动态添加数据源
     */
    public synchronized void addDataSource(String key, DataSource dataSource)
    {
        this.targetDataSources.put(key, dataSource);
        super.setTargetDataSources(this.targetDataSources);
        super.afterPropertiesSet();
    }

    /**
     * 检查数据源是否存在
     */
    public boolean containsDataSource(String key)
    {
        return this.targetDataSources.containsKey(key);
    }
    
    /**
     * 动态移除数据源
     */
    public synchronized void removeDataSource(String key)
    {
        if (this.targetDataSources.containsKey(key)) {
            // Close Druid data source if it is a druid data source to release active connections
            Object dataSource = this.targetDataSources.get(key);
            if (dataSource instanceof com.alibaba.druid.pool.DruidDataSource) {
                ((com.alibaba.druid.pool.DruidDataSource) dataSource).close();
            }
            this.targetDataSources.remove(key);
            super.setTargetDataSources(this.targetDataSources);
            super.afterPropertiesSet();
        }
    }
}
