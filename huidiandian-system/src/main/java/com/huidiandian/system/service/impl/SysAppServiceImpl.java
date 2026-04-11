package com.huidiandian.system.service.impl;

import java.util.List;
import java.security.SecureRandom;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.common.constant.CacheConstants;
import jakarta.annotation.PostConstruct;
import java.util.Collection;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.huidiandian.system.mapper.SysAppMapper;
import com.huidiandian.system.domain.SysApp;
import com.huidiandian.system.domain.SysAppQuota;
import com.huidiandian.system.domain.SysConfig;
import com.huidiandian.system.mapper.SysAppQuotaMapper;
import com.huidiandian.system.service.ISysAppService;
import com.huidiandian.system.service.IAppDatabaseService;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.Snowflake;
import org.springframework.beans.factory.annotation.Value;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.system.service.ISysConfigService;
import com.huidiandian.system.mapper.SysUserMapper;
import com.huidiandian.system.mapper.SysUserRoleMapper;
import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.system.domain.SysUserRole;
import java.util.Collections;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import com.alibaba.fastjson2.JSON;
import java.util.ArrayList;

@Service
public class SysAppServiceImpl implements ISysAppService {
    private static final Logger log = LoggerFactory.getLogger(SysAppServiceImpl.class);

    @Autowired
    private SysAppMapper sysAppMapper;
    
    @Autowired
    private SysAppQuotaMapper sysAppQuotaMapper;
    
    @Autowired
    private IAppDatabaseService appDatabaseService;

    @Autowired
    private ISysConfigService configService;

    @Autowired
    private RedisCache redisCache;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private SysUserRoleMapper sysUserRoleMapper;

    @Value("${rocketmq.enabled:false}")
    private boolean mqEnabled;

    @Value("${spring.datasource.druid.master.url}")
    private String masterDbUrl;

    @Value("${spring.datasource.druid.master.username}")
    private String masterDbUsername;

    @Value("${spring.datasource.druid.master.password}")
    private String masterDbPassword;

    @Value("${huidiandian.initSqlPath:classpath:sql/init.sql}")
    private String initSqlPath;

    @Autowired(required = false)
    private RocketMQTemplate rocketMQTemplate;

    @Value("${huidiandian.mq.topic}")
    private String appTopic;

    @Value("${huidiandian.mq.tag}")
    private String appTag;

    @PostConstruct
    public void init() {
        loadingAppCache();
        appDatabaseService.loadAllAppDatasources();
    }

    @Override
    public SysApp selectSysAppByAppId(Long appId) {
        return sysAppMapper.selectSysAppByAppId(appId);
    }

    @Override
    public List<SysApp> selectSysAppList(SysApp sysApp) {
        // 实施人员只能看自己创建的应用；超管可以看全部
        if (!SecurityUtils.isAdmin() && SecurityUtils.hasRole("implementer")) {
            sysApp.setOwnerId(SecurityUtils.getUserId());
        }
        return sysAppMapper.selectSysAppList(sysApp);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertSysApp(SysApp sysApp) throws Exception {
        // 1. 如果 appKey 为空，则自动在后端生成
        if (sysApp.getAppKey() == null || sysApp.getAppKey().trim().isEmpty()) {
            sysApp.setAppKey(generateUniqueAppKey());
        }
        sysApp.setAppId(Snowflake.getInstance().nextId());
        sysApp.setOwnerId(SecurityUtils.getUserId());
        sysApp.setCreateBy(SecurityUtils.getUsername());
        sysApp.setCreateTime(DateUtils.getNowDate());
        sysApp.setStatus("0"); // 0=创建中
        
        // 设置数据库连接模板
        sysApp.setDbUsername(masterDbUsername);
        if (sysApp.getDbUrl() == null || sysApp.getDbUrl().trim().isEmpty()) {
            // 使用更健壮的方式提取 baseUrl 并拼接新库名
            String baseUrl = getBaseUrl(masterDbUrl);
            sysApp.setDbUrl(baseUrl + "db_" + sysApp.getAppKey() + "?useUnicode=true&characterEncoding=UTF-8&zeroDateTimeBehavior=convertToNull&useSSL=true&serverTimezone=GMT%2B8&allowMultiQueries=true");
        }
        if (sysApp.getDbPassword() == null || sysApp.getDbPassword().trim().isEmpty()) {
            sysApp.setDbPassword(masterDbPassword);
        }
        
        // 2. 插入微应用基础记录（执行后在事务内可见，但物理库未拉起前未提交）
        int rows = sysAppMapper.insertSysApp(sysApp);
        
        // 3. 初始化微应用配额记录
        SysAppQuota quota = new SysAppQuota();
        quota.setQuotaId(Snowflake.getInstance().nextId());
        quota.setAppId(sysApp.getAppId());
        quota.setMaxTables(50);
        quota.setMaxRowsPerTable(10000);
        quota.setMaxUsers(100);
        quota.setCreateBy(SecurityUtils.getUsername());
        quota.setCreateTime(DateUtils.getNowDate());
        sysAppQuotaMapper.insertSysAppQuota(quota);
        
        // 4. 注册事务同步：只有在事务提交后才执行物理建库和同步配置
        String appKey = sysApp.getAppKey();
        String appName = sysApp.getAppName();
        Long appId = sysApp.getAppId();
        // 将配额数据写入 Redis，供 QuotaInterceptor 实时判断使用
        redisCache.setCacheObject("app_quota:" + appKey + ":maxTables", quota.getMaxTables());
        redisCache.setCacheObject("app_quota:" + appKey + ":maxRowsPerTable", quota.getMaxRowsPerTable());
        redisCache.setCacheObject("app_quota:" + appKey + ":maxUsers", quota.getMaxUsers());
        redisCache.setCacheObject("app_quota:" + appKey + ":currentTables", 0);
        
        // 4. 发送 RocketMQ 消息进行异步建库和初始化 或 直接同步初始化
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    triggerAppInitialization(sysApp);
                }
            });
        } else {
            // 非事务环境直接触发
            triggerAppInitialization(sysApp);
        }
        
        return rows;
    }
    
    /** 辅助方法：从 jdbcUrl 提取到端口那一级 */
    private String getBaseUrl(String url) {
        // jdbc:mysql://localhost:3306/db_name
        int protoIndex = url.indexOf("//");
        if (protoIndex == -1) {
            return url;
        }
        int slashIndex = url.indexOf("/", protoIndex + 2);
        if (slashIndex > -1) {
            return url.substring(0, slashIndex + 1);
        }
        return url.endsWith("/") ? url : url + "/";
    }

    /** 触发应用初始化逻辑（MQ或同步） */
    private void triggerAppInitialization(SysApp sysApp) {
        String appKey = sysApp.getAppKey();
        if (mqEnabled && rocketMQTemplate != null) {
            try {
                String destination = appTopic + ":" + appTag;
                rocketMQTemplate.convertAndSend(destination, JSON.toJSONString(sysApp));
                log.info("已通过 RocketMQ 发送应用创建消息: {}", appKey);
            } catch (Exception e) {
                log.error("发送应用创建消息失败: {}", appKey, e);
                // 发送失败则尝试同步走兜底，确保应用可用
                initAppDatabase(sysApp);
            }
        } else {
            log.info("RocketMQ 未启用，执行同步应用初始化: {}", appKey);
            new Thread(() -> initAppDatabase(sysApp)).start();
        }
        resetAppCache();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateSysApp(SysApp sysApp) {
        sysApp.setUpdateTime(DateUtils.getNowDate());
        sysApp.setUpdateBy(SecurityUtils.getUsername());
        int rows = sysAppMapper.updateSysApp(sysApp);
        if (rows > 0) {
            resetAppCache();
        }
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteSysAppByAppIds(Long[] appIds) {
        int rows = 0;
        List<String> appKeysToDrop = new ArrayList<>();
        for (Long appId : appIds) {
            SysApp app = sysAppMapper.selectSysAppByAppId(appId);
            if (app != null) {
                // 删除配额表
                sysAppQuotaMapper.deleteSysAppQuotaByAppId(appId);
                // 删除微应用表
                sysAppMapper.deleteSysAppByAppId(appId);
                appKeysToDrop.add(app.getAppKey());
                rows++;
            }
        }
        
        if (!appKeysToDrop.isEmpty()) {
            // 事务提交后，批量清理物理库
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    for (String appKey : appKeysToDrop) {
                        try {
                            appDatabaseService.dropAppDatabase(appKey);
                        } catch (Exception e) {
                            log.error("物理删除子应用 [{}] 失败，请手动清理", appKey, e);
                        }
                    }
                    resetAppCache();
                }
            });
        }
        
        return rows;
    }

    /** 生成唯一应用标识（循环 + SecureRandom，最多重试 10 次） */
    private String generateUniqueAppKey() {
        final String characters = "abcdefghijklmnopqrstuvwxyz0123456789";
        final SecureRandom random = new SecureRandom();
        for (int retry = 0; retry < 10; retry++) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 6; i++) {
                sb.append(characters.charAt(random.nextInt(characters.length())));
            }
            String appKey = sb.toString();
            if (sysAppMapper.checkAppKeyUnique(appKey) == null) {
                return appKey;
            }
            log.warn("生成的 appKey [{}] 已存在，重试中... ({})", appKey, retry + 1);
        }
        throw new RuntimeException("生成唯一 appKey 失败，请重试");
    }

    /**
     * 加载应用缓存
     */
    @Override
    public void loadingAppCache() {
        List<SysApp> list = sysAppMapper.selectSysAppList(new SysApp());
        for (SysApp app : list) {
            redisCache.setCacheObject(getCacheKey(app.getAppKey()), app);
        }
    }

    /**
     * 清理应用缓存
     */
    @Override
    public void clearAppCache() {
        Collection<String> keys = redisCache.keys(CacheConstants.SYS_APP_KEY + "*");
        redisCache.deleteObject(keys);
    }

    /**
     * 重置应用缓存
     */
    @Override
    public void resetAppCache() {
        clearAppCache();
        loadingAppCache();
    }

    @Override
    public SysApp selectSysAppByAppKey(String appKey) {
        if (StringUtils.isEmpty(appKey)) {
            return null;
        }
        // 1. 优先从 Redis 缓存获取
        SysApp app = redisCache.getCacheObject(getCacheKey(appKey));
        if (app != null) {
            return app;
        }
        // 2. 缓存未命中，查询数据库
        app = sysAppMapper.checkAppKeyUnique(appKey);
        // 3. 将结果存回 Redis，以便后续请求复用
        if (app != null) {
            redisCache.setCacheObject(getCacheKey(appKey), app);
        }
        return app;
    }

    /**
     * 设置cache key
     *
     * @param configKey 参数键
     * @return 缓存键key
     */
    private String getCacheKey(String configKey) {
        return CacheConstants.SYS_APP_KEY + configKey;
    }

    @Override
    public void initAppDatabase(SysApp sysApp) {
        String appKey = sysApp.getAppKey();
        String appName = sysApp.getAppName();
        Long appId = sysApp.getAppId();

        try {
            log.info("开始初始化应用数据库: [{} - {}]", appKey, appName);
            // 1. 调用物理建库程序
            appDatabaseService.createAndMountAppDatabase(appKey, appName, initSqlPath);

            // 2. 初始化子库配置
            try {
                DynamicDataSourceContextHolder.push(appKey);
                configService.updateConfigValueByKey("sys.index.title", appName);
                log.info("已同步子库 [{}] 的系统标题为: {}", appKey, appName);
            } finally {
                DynamicDataSourceContextHolder.poll();
            }

            // 3. 将创建者信息同步到子库，并设为超管
            if (sysApp.getOwnerId() != null) {
                SysUser owner = sysUserMapper.selectUserById(sysApp.getOwnerId());
                if (owner != null) {
                    try {
                        DynamicDataSourceContextHolder.push(appKey);
                        if (sysUserMapper.selectUserById(owner.getId()) == null) {
                            sysUserMapper.insertUser(owner);
                            log.info("用户 [{}] 在子库 [{}] 不存在，已执行插入", owner.getUserName(), appKey);
                        }
                        sysUserRoleMapper.deleteUserRoleByUserId(owner.getId());
                        SysUserRole userRole = new SysUserRole();
                        userRole.setUserId(owner.getId());
                        userRole.setRoleId(1L);
                        sysUserRoleMapper.batchUserRole(Collections.singletonList(userRole));
                        log.info("已同步创建者 [{}] 到子库 [{}] 并绑定超管角色", owner.getUserName(), appKey);
                    } catch (Exception e) {
                        log.error("同步创建者到子库过程出错: {}", appKey, e);
                    } finally {
                        DynamicDataSourceContextHolder.poll();
                    }
                }
            }

            // 4. 更新应用状态为正常
            SysApp okApp = new SysApp();
            okApp.setAppId(appId);
            okApp.setStatus("1"); // 1=正常
            sysAppMapper.updateSysApp(okApp);

            // 5. 重置应用缓存
            resetAppCache();

            log.info("应用 [{}] 数据库初始化成功", appKey);
        } catch (Exception e) {
            log.error("处理应用数据库初始化失败: {}", appKey, e);
            try {
                SysApp failApp = new SysApp();
                failApp.setAppId(appId);
                failApp.setStatus("2"); // 2=异常
                sysAppMapper.updateSysApp(failApp);
                resetAppCache();
            } catch (Exception inner) {
                log.error("更新应用 [{}] 状态为异常失败", appKey, inner);
            }
        }
    }
}
