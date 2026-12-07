package com.huidiandian.quartz.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.quartz.SchedulerFactoryBean;

import javax.sql.DataSource;
import java.util.Properties;

/**
 * 定时任务配置
 *
 * <p>通过 {@code huidiandian.cluster.enabled} 开关控制运行模式：
 * <ul>
 *   <li><b>false（默认/单机）</b>：Quartz 内存模式（RAM JobStore），无需 QRTZ_* 表，启动快、性能最优。</li>
 *   <li><b>true（集群）</b>：Quartz JDBC JobStore 模式，所有节点共享同一组 QRTZ_* 表，
 *       通过 {@code QRTZ_LOCKS} 数据库行锁竞争执行权，确保同一时刻仅单节点执行任务。
 *       <br>前置条件：数据库中须存在 QRTZ_* 系列表（共 11 张），初次部署请执行
 *       {@code sql/quartz.sql} 脚本。各节点须开启 chronyd/ntpd，时差建议控制在 1 秒内。</li>
 * </ul>
 *
 * @author huidiandian
 */
@Configuration
public class ScheduleConfig {

    /**
     * 集群模式开关，读取 application.yml 中的 huidiandian.cluster.enabled，默认 false（单机）
     */
    @Value("${huidiandian.cluster.enabled:false}")
    private boolean clusterEnabled;

    @Bean
    public SchedulerFactoryBean schedulerFactoryBean(DataSource dataSource) {
        SchedulerFactoryBean factory = new SchedulerFactoryBean();

        Properties prop = new Properties();
        prop.put("org.quartz.scheduler.instanceName", "huidiandianScheduler");
        // 线程池配置（单机/集群均适用）
        prop.put("org.quartz.threadPool.class", "org.quartz.simpl.SimpleThreadPool");
        prop.put("org.quartz.threadPool.threadCount", "20");
        prop.put("org.quartz.threadPool.threadPriority", "5");

        if (clusterEnabled) {
            // ===== 集群模式：JDBC JobStore + 分布式数据库锁 =====
            // AUTO：由 Quartz 自动生成唯一节点 ID（主机名+时间），集群中每个节点 ID 必须唯一
            prop.put("org.quartz.scheduler.instanceId", "AUTO");
            // 使用数据库持久化 JobStore，任务状态存储在 QRTZ_* 表中
            prop.put("org.quartz.jobStore.class", "org.springframework.scheduling.quartz.LocalDataSourceJobStore");
            // 开启集群模式，节点间通过 QRTZ_LOCKS 表的行锁竞争执行权
            prop.put("org.quartz.jobStore.isClustered", "true");
            // 节点心跳间隔（毫秒），超时未上报心跳的节点被视为宕机
            prop.put("org.quartz.jobStore.clusterCheckinInterval", "15000");
            prop.put("org.quartz.jobStore.maxMisfiresToHandleAtATime", "10");
            prop.put("org.quartz.jobStore.txIsolationLevelSerializable", "true");
            prop.put("org.quartz.jobStore.misfireThreshold", "12000");
            prop.put("org.quartz.jobStore.tablePrefix", "QRTZ_");
            factory.setDataSource(dataSource);
        } else {
            // ===== 单机模式：RAM JobStore（内存），无需数据库表，性能最优 =====
            prop.put("org.quartz.scheduler.instanceId", "NON_CLUSTERED");
            prop.put("org.quartz.jobStore.class", "org.quartz.simpl.RAMJobStore");
        }

        factory.setQuartzProperties(prop);
        factory.setSchedulerName("huidiandianScheduler");
        // 延时启动（秒），给 Spring 上下文充分初始化的时间
        factory.setStartupDelay(1);
        factory.setApplicationContextSchedulerContextKey("applicationContextKey");
        // 启动时更新已存在的 Job，避免每次修改 targetObject 后需手动清除 QRTZ_JOB_DETAILS 记录
        factory.setOverwriteExistingJobs(true);
        factory.setAutoStartup(true);

        return factory;
    }
}
