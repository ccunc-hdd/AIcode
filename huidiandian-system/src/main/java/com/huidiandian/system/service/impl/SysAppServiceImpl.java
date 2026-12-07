package com.huidiandian.system.service.impl;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.io.InputStreamResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.web.multipart.MultipartFile;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.constant.CacheConstants;
import com.huidiandian.common.constant.Constants;
import com.huidiandian.common.constant.UserConstants;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.core.domain.entity.SysRole;
import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.common.core.domain.event.AppInitEvent;
import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.Snowflake;
import com.huidiandian.system.domain.SysApp;
import com.huidiandian.system.domain.SysAppQuota;
import com.huidiandian.system.domain.SysUserRole;
import com.huidiandian.system.mapper.SysAppMapper;
import com.huidiandian.system.mapper.SysAppQuotaMapper;
import com.huidiandian.system.mapper.SysRoleMapper;
import com.huidiandian.system.mapper.SysUserMapper;
import com.huidiandian.system.mapper.SysUserRoleMapper;
import com.huidiandian.system.service.IAppDatabaseService;
import com.huidiandian.system.service.ISysAppService;
import com.huidiandian.system.service.ISysConfigService;
import com.huidiandian.system.service.DatasourceSyncPublisher;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class SysAppServiceImpl implements ISysAppService {
    private static final Logger log = LoggerFactory.getLogger(SysAppServiceImpl.class);

    @Autowired
    private SysAppMapper sysAppMapper;

    private static final String SYS_APP_LIST_KEY = CacheConstants.SYS_APP_KEY + "active_list";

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

    @Autowired
    private SysRoleMapper sysRoleMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    @Qualifier("threadPoolTaskExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    @Value("${huidiandian.buildServiceUrl}")
    private String buildServiceUrl;

    @Value("${huidiandian.buildServiceToken}")
    private String buildServiceToken;

    @Value("${dsh.baseUrl:http://localhost:3099}")
    private String dshBaseUrl;

    @Value("${dsh.integrationToken:${huidiandian.buildServiceToken}}")
    private String dshIntegrationToken;

    @Value("${dsh.hmacSecret:}")
    private String dshHmacSecret;

    @Value("${dsh.ticketTtlSeconds:120}")
    private int dshTicketTtlSeconds;

    /**
     * 平台对接的 DSH 业务系统标识（对应 DSH systems[].systemId），与应用备注字段无关。
     */
    @Value("${dsh.systemId:huidiandian}")
    private String dshSystemId;

    @Value("${octop.baseUrl:http://127.0.0.1:8088}")
    private String octopBaseUrl;

    @Value("${octop.backUrl:}")
    private String octopBackUrl;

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

    @Value("${huidiandian.mysqlHost:localhost}")
    private String confMysqlHost;

    @Value("${huidiandian.mysqlPort:3306}")
    private String confMysqlPort;

    @Autowired(required = false)
    private RocketMQTemplate rocketMQTemplate;

    @Autowired(required = false)
    private DatasourceSyncPublisher datasourceSyncPublisher;

    @Value("${huidiandian.mq.topic}")
    private String appTopic;

    @Value("${huidiandian.mq.tag}")
    private String appTag;

    private boolean sysAppTableExists = false;

    /**
     * 系统统一保留的应用标识黑名单，禁止用户创建或导入与系统主程序同名的 appKey
     */
    private static final java.util.Set<String> RESERVED_APP_KEYS = java.util.Set.of(
            "_main_", "main", "master", "admin", "system", "root", "default", "platform", "huidiandian", "ry", "base"
    );

    /**
     * 校验当前操作人是否具备应用的操作权限（管理员、创建人、负责人之一均允许）
     */
    private boolean hasAppOperatePermission(SysApp app, Long userId) {
        if (app == null || userId == null) {
            return false;
        }
        if (SecurityUtils.isAdmin(userId)) {
            return true;
        }
        if (userId.equals(app.getOwnerId())) {
            return true;
        }
        if (StringUtils.isNotEmpty(app.getManagerIds())) {
            String[] managers = app.getManagerIds().split(",");
            for (String m : managers) {
                if (StringUtils.isNotEmpty(m) && String.valueOf(userId).equals(m.trim())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 校验应用标识格式与是否命中保留字
     */
    private void validateAppKeyFormat(String appKey) {
        if (StringUtils.isEmpty(appKey)) {
            throw new ServiceException("应用标识不能为空");
        }
        String key = appKey.trim().toLowerCase();
        if (RESERVED_APP_KEYS.contains(key)) {
            throw new ServiceException("应用标识 [" + appKey + "] 为系统保留标识，禁止使用");
        }
        if (!key.matches("^[a-z0-9_-]{3,32}$")) {
            throw new ServiceException("应用标识仅允许3-32位小写字母、数字、下划线或短横线");
        }
    }

    @PostConstruct
    public void init() {
        try {
            jdbcTemplate.queryForList("SELECT 1 FROM sys_app LIMIT 1");
            sysAppTableExists = true;
        } catch (Exception e) {
            sysAppTableExists = false;
            log.warn("========== [多应用] 检测到当前数据库中不存在 sys_app 表，跳过系统缓存与多应用数据源加载 ==========");
        }

        if (sysAppTableExists) {
            loadingAppCache();
            appDatabaseService.loadAllAppDatasources();
        }
    }

    @Override
    public SysApp selectSysAppByAppId(Long appId) {
        if (!sysAppTableExists) {
            return null;
        }
        SysApp app = sysAppMapper.selectSysAppByAppId(appId);
        if (app != null) {
            app.setManagerNames(resolveManagerNames(app.getManagerIds()));
        }
        return app;
    }

    @Override
    public List<SysApp> selectSysAppList(SysApp sysApp) {
        if (!sysAppTableExists) {
            return new ArrayList<>();
        }
        // 实施人员只能看自己创建的应用；超管可以看全部
        if (!SecurityUtils.isAdmin() && SecurityUtils.hasRole("implementer")) {
            sysApp.setOwnerId(SecurityUtils.getUserId());
        }
        List<SysApp> list = sysAppMapper.selectSysAppList(sysApp);
        fillManagerNames(list);
        return list;
    }

    @Override
    public List<SysApp> selectSysAppListAll(SysApp sysApp) {
        if (!sysAppTableExists) {
            return new ArrayList<>();
        }
        List<SysApp> list = sysAppMapper.selectSysAppList(sysApp);
        fillManagerNames(list);
        return list;
    }

    /** 按 managerIds 回填负责人姓名（仅展示，不落库） */
    private void fillManagerNames(List<SysApp> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        for (SysApp app : list) {
            app.setManagerNames(resolveManagerNames(app.getManagerIds()));
        }
    }

    private String resolveManagerNames(String managerIds) {
        if (StringUtils.isEmpty(managerIds)) {
            return "";
        }
        String[] idArr = managerIds.split(",");
        List<String> names = new ArrayList<>();
        for (String idStr : idArr) {
            if (StringUtils.isEmpty(idStr)) {
                continue;
            }
            try {
                SysUser user = sysUserMapper.selectUserById(Long.valueOf(idStr.trim()));
                if (user != null) {
                    names.add(StringUtils.isNotEmpty(user.getNickName()) ? user.getNickName() : user.getUserName());
                }
            } catch (NumberFormatException ignored) {
                // ignore invalid id
            }
        }
        return String.join(",", names);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int changeAppOwner(Long appId, Long ownerId) {
        if (appId == null || ownerId == null) {
            throw new ServiceException("应用或所有者不能为空");
        }
        SysApp exist = sysAppMapper.selectSysAppByAppId(appId);
        if (exist == null) {
            throw new ServiceException("应用不存在");
        }
        SysUser owner = sysUserMapper.selectUserById(ownerId);
        if (owner == null) {
            throw new ServiceException("目标用户不存在");
        }
        SysApp update = new SysApp();
        update.setAppId(appId);
        update.setOwnerId(ownerId);
        update.setUpdateTime(DateUtils.getNowDate());
        int rows = sysAppMapper.updateSysApp(update);
        if (rows > 0) {
            resetAppCache();
        }
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int changeAppManager(Long appId, String managerIds) {
        if (appId == null) {
            throw new ServiceException("应用不能为空");
        }
        SysApp exist = sysAppMapper.selectSysAppByAppId(appId);
        if (exist == null) {
            throw new ServiceException("应用不存在");
        }
        SysApp update = new SysApp();
        update.setAppId(appId);
        update.setManagerIds(managerIds == null ? "" : managerIds);
        update.setUpdateTime(DateUtils.getNowDate());
        int rows = sysAppMapper.updateSysApp(update);
        if (rows > 0) {
            resetAppCache();
        }
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertSysApp(SysApp sysApp) throws Exception {
        // J1: 应用名称非空及防重校验
        if (StringUtils.isEmpty(sysApp.getAppName()) || sysApp.getAppName().trim().isEmpty()) {
            throw new ServiceException("应用名称不能为空");
        }
        sysApp.setAppName(sysApp.getAppName().trim());
        SysApp existNameApp = sysAppMapper.checkAppNameUnique(sysApp.getAppName());
        if (existNameApp != null) {
            throw new ServiceException("应用名称 [" + sysApp.getAppName() + "] 已存在，请更换");
        }

        // J1 & J2: 应用标识校验与生成
        if (sysApp.getAppKey() != null && !sysApp.getAppKey().trim().isEmpty()) {
            String customKey = sysApp.getAppKey().trim().toLowerCase();
            validateAppKeyFormat(customKey);
            SysApp existKeyApp = sysAppMapper.checkAppKeyUnique(customKey);
            if (existKeyApp != null) {
                throw new ServiceException("应用标识 [" + customKey + "] 已存在，请更换");
            }
            sysApp.setAppKey(customKey);
        } else {
            sysApp.setAppKey(generateUniqueAppKey());
        }

        Long currentUserId = SecurityUtils.getUserId();
        sysApp.setAppId(Snowflake.getInstance().nextId());
        sysApp.setOwnerId(currentUserId);
        if (StringUtils.isEmpty(sysApp.getManagerIds()) && currentUserId != null) {
            sysApp.setManagerIds(String.valueOf(currentUserId));
        }
        sysApp.setCreateTime(DateUtils.getNowDate());
        sysApp.setStatus("0"); // 0=创建中

        // 设置数据库连接模板
        sysApp.setDbUsername(masterDbUsername);
        if (sysApp.getDbUrl() == null || sysApp.getDbUrl().trim().isEmpty()) {
            // 使用更健壮的方式提取 baseUrl 并拼接新库名
            String baseUrl = getBaseUrl(masterDbUrl);
            sysApp.setDbUrl(baseUrl + "db_" + sysApp.getAppKey()
                    + "?useUnicode=true&characterEncoding=UTF-8&zeroDateTimeBehavior=convertToNull&useSSL=true&serverTimezone=GMT%2B8&allowMultiQueries=true");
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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int copySysApp(Long sourceAppId, String targetAppName) {
        if (sourceAppId == null) {
            throw new ServiceException("源应用不能为空");
        }
        if (StringUtils.isEmpty(targetAppName) || targetAppName.trim().isEmpty()) {
            throw new ServiceException("目标应用名称不能为空");
        }

        SysApp sourceApp = sysAppMapper.selectSysAppByAppId(sourceAppId);
        if (sourceApp == null) {
            throw new ServiceException("源应用不存在");
        }
        if (!"1".equals(sourceApp.getStatus())) {
            throw new ServiceException("仅正常状态的应用可以复制");
        }
        Long currentUserId = SecurityUtils.getUserId();
        if (!hasAppOperatePermission(sourceApp, currentUserId)) {
            throw new ServiceException("无权复制该应用，仅管理员或应用负责人允许操作");
        }

        String cleanTargetAppName = targetAppName.trim();
        SysApp existNameApp = sysAppMapper.checkAppNameUnique(cleanTargetAppName);
        if (existNameApp != null) {
            throw new ServiceException("目标应用名称 [" + cleanTargetAppName + "] 已存在，请更换");
        }

        String username = SecurityUtils.getUsername();
        SysApp targetApp = new SysApp();
        targetApp.setAppId(Snowflake.getInstance().nextId());
        targetApp.setAppKey(generateUniqueAppKey());
        targetApp.setAppName(cleanTargetAppName);
        targetApp.setDbUrl(getBaseUrl(masterDbUrl) + "db_" + targetApp.getAppKey()
                + "?useUnicode=true&characterEncoding=UTF-8&zeroDateTimeBehavior=convertToNull"
                + "&useSSL=true&serverTimezone=GMT%2B8&allowMultiQueries=true");
        targetApp.setDbUsername(masterDbUsername);
        targetApp.setDbPassword(masterDbPassword);
        targetApp.setFrontendUrl(sourceApp.getFrontendUrl());
        targetApp.setIsIndependentPrompt(sourceApp.getIsIndependentPrompt());
        targetApp.setIndustryField(sourceApp.getIndustryField());
        targetApp.setOwnerId(currentUserId);
        targetApp.setManagerIds(String.valueOf(currentUserId));
        targetApp.setCreateTime(DateUtils.getNowDate());
        targetApp.setRemark(sourceApp.getRemark());
        targetApp.setStatus("0");
        int rows = sysAppMapper.insertSysApp(targetApp);

        SysAppQuota sourceQuota = sysAppQuotaMapper.selectSysAppQuotaByAppId(sourceAppId);
        SysAppQuota targetQuota = new SysAppQuota();
        targetQuota.setQuotaId(Snowflake.getInstance().nextId());
        targetQuota.setAppId(targetApp.getAppId());
        targetQuota.setMaxTables(sourceQuota == null ? 50 : sourceQuota.getMaxTables());
        targetQuota.setMaxRowsPerTable(sourceQuota == null ? 10000 : sourceQuota.getMaxRowsPerTable());
        targetQuota.setMaxUsers(sourceQuota == null ? 100 : sourceQuota.getMaxUsers());
        targetQuota.setCreateBy(username);
        targetQuota.setCreateTime(DateUtils.getNowDate());
        sysAppQuotaMapper.insertSysAppQuota(targetQuota);

        Integer currentTables = redisCache.getCacheObject(
                "app_quota:" + sourceApp.getAppKey() + ":currentTables");
        cacheAppQuota(targetApp.getAppKey(), targetQuota, currentTables == null ? 0 : currentTables);

        Runnable copyTask = () -> threadPoolTaskExecutor.execute(
                () -> copyAppResources(sourceApp, targetApp));
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    copyTask.run();
                }
            });
        } else {
            copyTask.run();
        }
        return rows;
    }

    private void copyAppResources(SysApp sourceApp, SysApp targetApp) {
        boolean frontendArtifactsCloned = false;
        try {
            log.info("开始复制应用资源: [{}] -> [{}]", sourceApp.getAppKey(), targetApp.getAppKey());
            SysUser targetOwner = sysUserMapper.selectUserById(targetApp.getOwnerId());
            appDatabaseService.copyAndMountAppDatabase(sourceApp.getAppKey(), targetApp.getAppKey());
            JSONObject artifactResult = cloneFrontendArtifacts(sourceApp.getAppKey(), targetApp.getAppKey());
            frontendArtifactsCloned = true;

            DynamicDataSourceContextHolder.push(targetApp.getAppKey());
            try {
                updateCopiedFrontendPaths(sourceApp.getAppKey(), targetApp.getAppKey(), artifactResult);
                configService.updateConfigValueByKey("sys.index.title", targetApp.getAppName(), targetApp.getRemark());
                syncCopiedAppOwner(targetOwner, targetApp.getAppKey());
            } finally {
                DynamicDataSourceContextHolder.poll();
            }

            SysApp completedApp = new SysApp();
            completedApp.setAppId(targetApp.getAppId());
            completedApp.setStatus("1");
            sysAppMapper.updateSysApp(completedApp);
            resetAppCache();
            if (datasourceSyncPublisher != null) {
                datasourceSyncPublisher.publishLoad(targetApp.getAppKey(), targetApp.getAppId());
            }
            log.info("应用复制完成: [{}] -> [{}]", sourceApp.getAppKey(), targetApp.getAppKey());
        } catch (Exception e) {
            log.error("复制应用 [{}] 到 [{}] 失败", sourceApp.getAppKey(), targetApp.getAppKey(), e);
            if (frontendArtifactsCloned) {
                try {
                    cleanupFrontendArtifacts(targetApp.getAppKey());
                } catch (Exception cleanupException) {
                    log.warn("清理复制失败的前端产物 [{}] 失败: {}",
                            targetApp.getAppKey(), cleanupException.getMessage());
                }
            }
            SysApp failedApp = new SysApp();
            failedApp.setAppId(targetApp.getAppId());
            failedApp.setStatus("2");
            sysAppMapper.updateSysApp(failedApp);
            resetAppCache();
        }
    }

    private JSONObject cloneFrontendArtifacts(String sourceAppKey, String targetAppKey) throws Exception {
        String endpoint = resolveBuildServiceEndpoint("/clone-app-artifacts");
        JSONObject requestBody = new JSONObject();
        requestBody.put("sourceAppId", sourceAppKey);
        requestBody.put("targetAppId", targetAppKey);

        HttpURLConnection connection = (HttpURLConnection) new URL(endpoint).openConnection();
        connection.setDoOutput(true);
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/json;charset=utf-8");
        connection.setRequestProperty("x-build-token", buildServiceToken);
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(1800000);
        try {
            try (OutputStream outputStream = connection.getOutputStream()) {
                outputStream.write(requestBody.toJSONString().getBytes(StandardCharsets.UTF_8));
                outputStream.flush();
            }
            int responseCode = connection.getResponseCode();
            InputStream responseStream = responseCode >= 200 && responseCode < 300
                    ? connection.getInputStream()
                    : connection.getErrorStream();
            StringBuilder responseText = new StringBuilder();
            if (responseStream != null) {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(responseStream, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        responseText.append(line);
                    }
                }
            }
            JSONObject response = JSONObject.parseObject(responseText.toString());
            if (responseCode < 200 || responseCode >= 300
                    || response == null || !response.getBooleanValue("success")) {
                String error = response == null ? responseText.toString() : response.getString("error");
                throw new ServiceException("复制前端页面产物失败: " + error);
            }
            return response;
        } finally {
            connection.disconnect();
        }
    }

    private void cleanupFrontendArtifacts(String appKey) throws Exception {
        String endpoint = resolveBuildServiceEndpoint("/app-artifacts/" + appKey);
        HttpURLConnection connection = (HttpURLConnection) new URL(endpoint).openConnection();
        connection.setRequestMethod("DELETE");
        connection.setRequestProperty("x-build-token", buildServiceToken);
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(30000);
        try {
            int responseCode = connection.getResponseCode();
            if (responseCode < 200 || responseCode >= 300) {
                throw new ServiceException("构建服务返回状态码 " + responseCode);
            }
            try (InputStream inputStream = connection.getInputStream()) {
                inputStream.transferTo(OutputStream.nullOutputStream());
            }
        } finally {
            connection.disconnect();
        }
    }

    private String resolveBuildServiceEndpoint(String endpointPath) {
        String baseUrl = buildServiceUrl.endsWith("/build")
                ? buildServiceUrl.substring(0, buildServiceUrl.length() - "/build".length())
                : buildServiceUrl.replaceAll("/+$", "");
        return baseUrl + endpointPath;
    }

    /**
     * 幂等创建本应用的原型归档目录。
     *
     * 目录由构建服务落盘：输出根（`huidiandian-ui/public/modules`）归它持有，
     * 于是后端跑在容器里、前端工程在宿主机上时也能建到正确位置。失败只记日志，
     * 不阻断「应用开发」跳转——DSH 侧写原型时还会再兜底建一次。
     * 
     * @param appKey 应用标识，即工作区目录名与 `/app/{appKey}` 里的那一段
     */
    private void ensurePrototypeDir(String appKey) {
        String endpoint = resolveBuildServiceEndpoint("/prototype/init");
        HttpURLConnection connection = null;
        try {
            JSONObject requestBody = new JSONObject();
            requestBody.put("appId", appKey);

            connection = (HttpURLConnection) new URL(endpoint).openConnection();
            connection.setDoOutput(true);
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json;charset=utf-8");
            connection.setRequestProperty("x-build-token", buildServiceToken);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(15000);
            try (OutputStream outputStream = connection.getOutputStream()) {
                outputStream.write(requestBody.toJSONString().getBytes(StandardCharsets.UTF_8));
                outputStream.flush();
            }
            int responseCode = connection.getResponseCode();
            if (responseCode < 200 || responseCode >= 300) {
                log.warn("创建原型归档目录失败, appKey={}, endpoint={}, status={}", appKey, endpoint, responseCode);
                return;
            }
            try (InputStream inputStream = connection.getInputStream()) {
                inputStream.transferTo(OutputStream.nullOutputStream());
            }
            log.info("原型归档目录已就绪, appKey={}, dir={}", appKey, appKey + "-prototype");
        } catch (Exception e) {
            log.warn("创建原型归档目录异常, appKey=" + appKey + ", endpoint=" + endpoint, e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    @Override
    public String buildAppDevUrl(Long appId, String platformBaseUrl) {
        SysApp app = selectSysAppByAppId(appId);
        if (app == null || StringUtils.isEmpty(app.getAppKey())) {
            throw new ServiceException("应用不存在或缺少应用标识，无法打开应用开发工作台");
        }
        String dshSystemId = resolveDshSystemId();
        if (StringUtils.isEmpty(dshHmacSecret) || StringUtils.isEmpty(dshIntegrationToken)) {
            throw new ServiceException("应用开发工作台未配置 hmacSecret / integrationToken");
        }
        Long userId = SecurityUtils.getUserId();
        if (userId == null) {
            throw new ServiceException("请先登录后再打开应用开发工作台");
        }
        String externalUserId = String.valueOf(userId);
        // 原型归档目录先就绪：DSH 的原型步骤随后把系统原型与启动页写进
        // <构建输出根>/<appKey>/<appKey>-prototype/，该目录由前端工程静态托管，
        // 因此可以用 URL 直接打开。建目录失败只为日志，不阻断进入工作台。
        ensurePrototypeDir(app.getAppKey());
        // 多系统隔离 v2：systemId + externalUserId + ticket；appKey 仍用于一应用一目录
        JSONObject requestBody = new JSONObject();
        requestBody.put("systemId", dshSystemId);
        requestBody.put("externalUserId", externalUserId);
        requestBody.put("ticket", mintDshTicket(dshSystemId, externalUserId));
        requestBody.put("appKey", app.getAppKey());
        requestBody.put("appName", app.getAppName());
        requestBody.put("backUrl", platformBaseUrl + "/app/" + app.getAppKey() + "/index");
        putCurrentUserDisplayForDsh(requestBody);
        putCurrentUserRolesForDsh(requestBody);
        log.info("调用 DSH 应用开发接口, appKey={}, platformRoles={}, isSuperAdmin={}",
                app.getAppKey(), requestBody.getJSONArray("platformRoles"),
                requestBody.getBooleanValue("isSuperAdmin"));

        String endpoint = dshBaseUrl.replaceAll("/+$", "") + "/integration/launch";
        try {
            HttpURLConnection connection = (HttpURLConnection) new URL(endpoint).openConnection();
            connection.setDoOutput(true);
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json;charset=utf-8");
            connection.setRequestProperty("X-Integration-Token", dshIntegrationToken);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(30000);
            try {
                try (OutputStream outputStream = connection.getOutputStream()) {
                    outputStream.write(requestBody.toJSONString().getBytes(StandardCharsets.UTF_8));
                    outputStream.flush();
                }
                int responseCode = connection.getResponseCode();
                InputStream responseStream = responseCode >= 200 && responseCode < 300
                        ? connection.getInputStream() : connection.getErrorStream();
                StringBuilder responseText = new StringBuilder();
                if (responseStream != null) {
                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(responseStream, StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            responseText.append(line);
                        }
                    }
                }
                if (responseCode < 200 || responseCode >= 300) {
                    // 响应体可能含 DSH 内部细节，只落日志，不回传前端
                    log.error("调用 DSH 应用开发接口失败, appKey={}, status={}, body={}",
                            app.getAppKey(), responseCode, responseText);
                    throw new ServiceException(resolveDshLaunchError(responseCode));
                }
                JSONObject response = responseText.length() == 0
                        ? null : JSONObject.parseObject(responseText.toString());
                String url = response == null ? null : response.getString("url");
                if (StringUtils.isEmpty(url)) {
                    log.error("DSH 应用开发接口未返回跳转地址, appKey={}, body={}", app.getAppKey(), responseText);
                    throw new ServiceException("应用开发工作台未返回跳转地址，请检查 DSH 服务配置");
                }
                return url;
            } finally {
                connection.disconnect();
            }
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            // 连接失败、超时等：仅服务端日志保留异常，前端只看到中文提示
            log.error("调用 DSH 应用开发接口异常, appKey=" + app.getAppKey() + ", endpoint=" + endpoint, e);
            throw new ServiceException("无法连接应用开发工作台（DSH），请确认服务已启动");
        }
    }

    /**
     * 将 DSH 集成接口的状态码转为中文提示；不回传共享密钥与响应体原文。
     */
    private String resolveDshLaunchError(int responseCode) {
        switch (responseCode) {
            case 400:
                return "应用标识不合法，应用开发工作台拒绝注册";
            case 401:
                return "应用开发工作台鉴权失败，请检查 launchToken / ticket / hmacSecret 配置";
            case 405:
                return "应用开发工作台接口不支持该请求方式";
            case 413:
                return "应用信息超出应用开发工作台限制";
            case 500:
                return "应用开发工作台注册工作区失败";
            case 503:
                return "应用开发工作台未配置工作区根目录";
            default:
                return "应用开发工作台返回状态码 " + responseCode;
        }
    }

    @Override
    public String buildAppAiDevUrl(Long appId, String platformBaseUrl) {
        SysApp app = selectSysAppByAppId(appId);
        if (app == null || StringUtils.isEmpty(app.getAppKey())) {
            throw new ServiceException("应用不存在或缺少应用标识，无法打开 AI 开发工作台");
        }
        // Octop 通过 appKey 限定数据库（db_{appKey}），appId 供平台接口使用，
        // back 为开发完成后返回「我的应用」列表的地址。
        String backUrl = StringUtils.isNotEmpty(octopBackUrl)
                ? octopBackUrl
                : platformBaseUrl + "/app_manage/my_app";
        String sep = octopBaseUrl.contains("?") ? "&" : "?";
        return octopBaseUrl.replaceAll("/+$", "") + "/"
                + sep
                + "appKey=" + URLEncoder.encode(app.getAppKey(), StandardCharsets.UTF_8)
                + "&appId=" + URLEncoder.encode(String.valueOf(app.getAppId()), StandardCharsets.UTF_8)
                + "&back=" + URLEncoder.encode(backUrl, StandardCharsets.UTF_8);
    }

    /**
     * 业务系统标识取自配置 dsh.systemId，须与 DSH systems[].systemId 一致。
     */
    private String resolveDshSystemId() {
        String systemId = StringUtils.isEmpty(dshSystemId) ? "huidiandian" : dshSystemId.trim();
        if (!systemId.matches("^[A-Za-z0-9_-]{1,64}$")) {
            throw new ServiceException("dsh.systemId 配置不合法，仅允许字母、数字、下划线和短横线");
        }
        return systemId;
    }

    /**
     * 签发 DSH systems[].sso.type=jwt 所需的短期 HS256 ticket。
     * claims：sub=externalUserId、systemId、iat、jti、exp。
     */
    private String mintDshTicket(String systemId, String externalUserId) {
        long nowMs = System.currentTimeMillis();
        int ttl = dshTicketTtlSeconds > 0 ? dshTicketTtlSeconds : 120;
        return Jwts.builder()
                .setSubject(externalUserId)
                .claim("systemId", systemId)
                .claim("jti", UUID.randomUUID().toString().replace("-", ""))
                .setIssuedAt(new Date(nowMs))
                .setExpiration(new Date(nowMs + ttl * 1000L))
                .signWith(SignatureAlgorithm.HS256, dshHmacSecret.getBytes(StandardCharsets.UTF_8))
                .compact();
    }

    /**
     * 写入展示名与部门，供 DSH 影子账号与无痕 SSO（#auth=）。
     */
    private void putCurrentUserDisplayForDsh(JSONObject requestBody) {
        try {
            SysUser user = SecurityUtils.getLoginUser() != null
                    ? SecurityUtils.getLoginUser().getUser() : null;
            String displayName = user != null && StringUtils.isNotEmpty(user.getNickName())
                    ? user.getNickName()
                    : SecurityUtils.getUsername();
            if (StringUtils.isNotEmpty(displayName)) {
                requestBody.put("displayName", displayName);
            }
            Long deptId = SecurityUtils.getDeptId();
            if (deptId != null) {
                requestBody.put("departmentId", String.valueOf(deptId));
            }
        } catch (Exception e) {
            log.warn("组装 DSH 用户展示信息失败，将仅使用 externalUserId 打开工作台", e);
        }
    }

    /**
     * 写入当前登录用户的平台角色，供 DSH 判断是否授予超级管理员能力。
     * 角色实时取自服务端当前登录用户，不读取前端传参。
     */
    private void putCurrentUserRolesForDsh(JSONObject requestBody) {
        try {
            Long userId = SecurityUtils.getUserId();
            if (userId == null) {
                return;
            }
            List<SysRole> roles = sysRoleMapper.selectRolePermissionByUserId(userId);
            List<String> roleNames = new ArrayList<>();
            boolean isSuperAdmin = false;
            for (SysRole role : roles) {
                if (role == null || !UserConstants.ROLE_NORMAL.equals(role.getStatus())) {
                    continue;
                }
                if (StringUtils.isNotEmpty(role.getRoleName())) {
                    roleNames.add(role.getRoleName());
                }
                if ("超级管理员".equals(role.getRoleName())
                        || Constants.SUPER_ADMIN.equals(role.getRoleKey())
                        || "super_admin".equals(role.getRoleKey())) {
                    isSuperAdmin = true;
                }
            }
            requestBody.put("platformRoles", roleNames);
            requestBody.put("isSuperAdmin", isSuperAdmin);
        } catch (Exception e) {
            log.warn("组装 DSH 用户角色信息失败，将不带平台角色打开工作台", e);
        }
    }

    private void updateCopiedFrontendPaths(
            String sourceAppKey, String targetAppKey, JSONObject artifactResult) {
        if (!currentDatabaseTableExists("sys_lc_page_version")) {
            return;
        }

        JSONArray mappings = artifactResult.getJSONArray("mappings");
        if (mappings != null) {
            for (int i = 0; i < mappings.size(); i++) {
                JSONObject mapping = mappings.getJSONObject(i);
                jdbcTemplate.update(
                        "UPDATE sys_lc_page_version SET module_path = ? WHERE module_path = ?",
                        mapping.getString("targetModulePath"),
                        mapping.getString("sourceModulePath"));
            }
        }
        // 产物文件已被清理的历史版本没有映射可用，按应用前缀改写，避免残留指向源应用
        int rewritten = jdbcTemplate.update(
                "UPDATE sys_lc_page_version SET module_path = REPLACE(module_path, ?, ?) "
                        + "WHERE module_path LIKE ?",
                "/modules/" + sourceAppKey + "/",
                "/modules/" + targetAppKey + "/",
                "/modules/" + sourceAppKey + "/%");
        if (rewritten > 0) {
            log.warn("应用 [{}] -> [{}] 有 {} 个前端版本无对应产物文件，已按前缀改写路径",
                    sourceAppKey, targetAppKey, rewritten);
        }

        if (currentDatabaseTableExists("sys_lc_page_registry")) {
            jdbcTemplate.update(
                    "UPDATE sys_lc_page_registry SET route_path = REPLACE(route_path, ?, ?) "
                            + "WHERE route_path LIKE ?",
                    "/app/" + sourceAppKey + "/",
                    "/app/" + targetAppKey + "/",
                    "%/app/" + sourceAppKey + "/%");
        }
        if (currentDatabaseTableExists("sys_lc_build_artifact_cleanup")) {
            jdbcTemplate.update("DELETE FROM sys_lc_build_artifact_cleanup");
        }
    }

    private boolean currentDatabaseTableExists(String tableName) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.TABLES "
                        + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ?",
                Integer.class,
                tableName);
        return count != null && count > 0;
    }

    private void syncCopiedAppOwner(SysUser owner, String appKey) {
        if (owner == null) {
            return;
        }
        if (sysUserMapper.selectUserById(owner.getId()) == null) {
            sysUserMapper.insertUser(owner);
            log.info("已将复制操作人 [{}] 同步到目标应用 [{}]", owner.getUserName(), appKey);
        }
        sysUserRoleMapper.deleteUserRoleByUserId(owner.getId());
        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(owner.getId());
        userRole.setRoleId(1L);
        sysUserRoleMapper.batchUserRole(Collections.singletonList(userRole));
    }

    private void cacheAppQuota(String appKey, SysAppQuota quota, int currentTables) {
        redisCache.setCacheObject("app_quota:" + appKey + ":maxTables", quota.getMaxTables());
        redisCache.setCacheObject(
                "app_quota:" + appKey + ":maxRowsPerTable", quota.getMaxRowsPerTable());
        redisCache.setCacheObject("app_quota:" + appKey + ":maxUsers", quota.getMaxUsers());
        redisCache.setCacheObject("app_quota:" + appKey + ":currentTables", currentTables);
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
            log.info("RocketMQ 未启用，执行异步应用初始化: {}", appKey);
            threadPoolTaskExecutor.execute(() -> initAppDatabase(sysApp));
        }
        resetAppCache();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateSysApp(SysApp sysApp) {
        sysApp.setUpdateTime(DateUtils.getNowDate());
        int rows = sysAppMapper.updateSysApp(sysApp);
        if (rows > 0) {
            resetAppCache();
            // 事务提交前或提交中热重载，避免多进程读取未提交数据。
            // 在当前持久化上下文中查出包含所有必要属性（dbUrl, appKey等）的最完整应用数据
            SysApp currentApp = sysAppMapper.selectSysAppByAppId(sysApp.getAppId());
            if (currentApp != null) {
                try {
                    appDatabaseService.loadAppDatasource(currentApp);
                } catch (Exception e) {
                    log.error("应用 [{}] 动态热重载数据源失败: {}", currentApp.getAppKey(), e.getMessage());
                }
                syncSubAppSystemConfig(currentApp);
                if (datasourceSyncPublisher != null) {
                    datasourceSyncPublisher.publishLoad(currentApp.getAppKey(), currentApp.getAppId());
                }
            }
        }
        return rows;
    }

    /**
     * 同步子应用参数配置中"系统名称"（sys.index.title）的参数键值与备注。
     * 事务提交后切换到子库执行，避免事务内连接已绑定主库导致数据源切换失效。
     */
    private void syncSubAppSystemConfig(SysApp app) {
        if (StringUtils.isEmpty(app.getAppKey())) {
            return;
        }
        Runnable task = () -> {
            try {
                DynamicDataSourceContextHolder.push(app.getAppKey());
                configService.updateConfigValueByKey("sys.index.title", app.getAppName(), app.getRemark());
                log.info("已同步子库 [{}] 的系统名称与备注", app.getAppKey());
            } catch (Exception e) {
                log.error("同步子库 [{}] 系统名称失败: {}", app.getAppKey(), e.getMessage());
            } finally {
                DynamicDataSourceContextHolder.poll();
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    threadPoolTaskExecutor.execute(task);
                }
            });
        } else {
            threadPoolTaskExecutor.execute(task);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteSysAppByAppIds(Long[] appIds) {
        // 先收集需要卸载的 appKey 列表，以便在事务成功后广播全集群卸载
        List<String> delAppKeys = new ArrayList<>();
        if (appIds != null) {
            for (Long appId : appIds) {
                SysApp app = selectSysAppByAppId(appId);
                if (app != null && StringUtils.isNotEmpty(app.getAppKey())) {
                    delAppKeys.add(app.getAppKey());
                }
            }
        }

        // 调用 Mapper 进行逻辑删除（update del_flag = '2'）
        int rows = sysAppMapper.deleteSysAppByAppIds(appIds);
        if (rows > 0) {
            resetAppCache();
            if (datasourceSyncPublisher != null) {
                for (String delKey : delAppKeys) {
                    datasourceSyncPublisher.publishRemove(delKey);
                }
            }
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

    @Override
    public void loadingAppCache() {
        if (!sysAppTableExists) {
            return;
        }
        SysApp query = new SysApp();
        query.setDelFlag("0");
        List<SysApp> list = sysAppMapper.selectSysAppList(query);

        // 1. 缓存单个应用详情（按 appKey）
        for (SysApp app : list) {
            redisCache.setCacheObject(getCacheKey(app.getAppKey()), app);
        }

        // 2. 缓存状态为“1”的活跃列表
        List<SysApp> activeList = list.stream()
                .filter(app -> "1".equals(app.getStatus()))
                .collect(java.util.stream.Collectors.toList());
        redisCache.setCacheObject(SYS_APP_LIST_KEY, activeList);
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
        if (!sysAppTableExists) {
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

    @Override
    public List<SysApp> selectActiveAppList() {
        if (!sysAppTableExists) {
            return new ArrayList<>();
        }
        List<SysApp> list = redisCache.getCacheObject(SYS_APP_LIST_KEY);
        if (list == null) {
            SysApp sysApp = new SysApp();
            sysApp.setStatus("1");
            list = selectSysAppList(sysApp);
            redisCache.setCacheObject(SYS_APP_LIST_KEY, list);
        }
        return list;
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

    @Autowired
    private org.springframework.context.ApplicationContext applicationContext;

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
                configService.updateConfigValueByKey("sys.index.title", appName, sysApp.getRemark());
                // 新建应用时将应用名称同步到门户基础配置的「网站名称」，避免游客端沿用初始化模板的默认值
                configService.updateConfigValueByKey("sys.visitor.siteName", appName, null);
                log.info("已同步子库 [{}] 的系统标题与网站名称为: {}", appKey, appName);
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

            // 4. 同步 AI 提示词 (通过 MQ 解耦，也可通过本地事件 fallback)
            Map<String, Object> promptInitMsg = new HashMap<>();
            promptInitMsg.put("type", "init");
            promptInitMsg.put("targetAppKey", appKey);
            promptInitMsg.put("dataSource", "master");

            // 关键：在发布事件前，确保动态数据源已经加载了该应用，否则后续 push(appKey) 会因为找不到库而失效
            try {
                appDatabaseService.loadAppDatasource(sysApp);
                log.info("已显式加载应用 [{}] 的数据源到连接池", appKey);
            } catch (Exception e) {
                log.error("加载应用 [{}] 数据源出错: {}", appKey, e.getMessage());
            }

            if (mqEnabled && rocketMQTemplate != null) {
                try {
                    rocketMQTemplate.convertAndSend("ai_prompt_sync", promptInitMsg);
                    log.info("已成功发送子应用 [{}] 的提示词同步 MQ 消息", appKey);
                } catch (Exception e) {
                    log.warn("发送 AI 提示词同步 MQ 消息失败，将依赖本地事件执行: {}", e.getMessage());
                }
            }

            // 同时也发布一个本地 Spring 事件，供同进程内的模块（如 ai 模块）监听
            AppInitEvent event = new AppInitEvent("init", appKey, "master", appName);
            applicationContext.publishEvent(event);

            log.info("已成功发布子应用 [{}] 的初始化 Spring 事件: {}", appKey, event);

            // 5. 更新应用状态为正常
            SysApp okApp = new SysApp();
            okApp.setAppId(appId);
            okApp.setStatus("1"); // 1=正常
            sysAppMapper.updateSysApp(okApp);

            // 5. 重置应用缓存
            resetAppCache();

            // 6. 全集群广播热挂载数据源
            if (datasourceSyncPublisher != null) {
                datasourceSyncPublisher.publishLoad(appKey, appId);
            }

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

    @Override
    public void exportSysApp(Long appId, HttpServletResponse response) throws Exception {
        if (appId == null) {
            throw new ServiceException("应用ID不能为空");
        }
        SysApp app = selectSysAppByAppId(appId);
        if (app == null) {
            throw new ServiceException("应用不存在");
        }
        if (!"1".equals(app.getStatus())) {
            throw new ServiceException("仅正常状态的应用可以导出");
        }
        Long currentUserId = SecurityUtils.getUserId();
        if (!hasAppOperatePermission(app, currentUserId)) {
            throw new ServiceException("无权导出该应用，仅管理员或应用负责人允许操作");
        }

        String appName = app.getAppName();
        String safeFileName = StringUtils.isEmpty(appName) ? app.getAppKey() : appName.replaceAll("[\\\\/:*?\"<>|]", "_");
        String encodedFileName = URLEncoder.encode(safeFileName + ".zip", StandardCharsets.UTF_8.name()).replaceAll("\\+", "%20");
        response.setContentType("application/zip;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + encodedFileName + "\"; filename*=utf-8''" + encodedFileName);
        response.setHeader("Access-Control-Expose-Headers", "Content-Disposition");

        try (ZipOutputStream zos = new ZipOutputStream(response.getOutputStream(), StandardCharsets.UTF_8)) {
            // 1. 写入 manifest.json（注入 dbType 与 schemaVersion）
            JSONObject manifest = new JSONObject();
            manifest.put("appId", app.getAppId());
            manifest.put("appKey", app.getAppKey());
            manifest.put("appName", app.getAppName());
            manifest.put("industryField", app.getIndustryField());
            manifest.put("exportTime", DateUtils.getTime());
            manifest.put("dbType", "mysql");
            manifest.put("schemaVersion", "v1.4");
            zos.putNextEntry(new ZipEntry("app_manifest.json"));
            zos.write(manifest.toJSONString().getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();

            // 2. 导出数据库为 {appKey}.sql
            zos.putNextEntry(new ZipEntry(app.getAppKey() + ".sql"));
            exportDatabaseSql(app.getAppKey(), app.getAppName(), zos);
            zos.closeEntry();

            // 3. 导出前端文件夹
            exportAppFrontendFiles(app.getAppKey(), zos);

            zos.finish();
            zos.flush();
        }
    }

    private void exportDatabaseSql(String appKey, String appName, OutputStream out) throws Exception {
        String dbName = "db_" + appKey;
        String baseUrl = getBaseUrl(masterDbUrl);
        String targetDbUrl = baseUrl + dbName + "?useUnicode=true&characterEncoding=UTF-8&allowMultiQueries=true";

        BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8));
        writer.write("-- -------------------------------------------------------------\n");
        writer.write("-- 慧点点智能开发平台 应用数据库导出\n");
        writer.write("-- 应用名称: " + appName + "\n");
        writer.write("-- 应用标识: " + appKey + "\n");
        writer.write("-- 数据库名: " + dbName + "\n");
        writer.write("-- 导出时间: " + DateUtils.getTime() + "\n");
        writer.write("-- -------------------------------------------------------------\n\n");
        writer.write("SET NAMES utf8mb4;\n");
        writer.write("SET FOREIGN_KEY_CHECKS = 0;\n");
        writer.write("SET UNIQUE_CHECKS = 0;\n\n");
        writer.flush();

        try (Connection conn = DriverManager.getConnection(targetDbUrl, masterDbUsername, masterDbPassword)) {
            // 1. 导出表结构和数据
            List<String> tableNames = new ArrayList<>();
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SHOW FULL TABLES WHERE Table_type = 'BASE TABLE'")) {
                while (rs.next()) {
                    tableNames.add(rs.getString(1));
                }
            }

            for (String tableName : tableNames) {
                writer.write("-- ----------------------------\n");
                writer.write("-- Table structure for `" + tableName + "`\n");
                writer.write("-- ----------------------------\n");
                writer.write("DROP TABLE IF EXISTS `" + tableName + "`;\n");

                try (Statement stmt = conn.createStatement();
                     ResultSet rs = stmt.executeQuery("SHOW CREATE TABLE `" + tableName + "`")) {
                    if (rs.next()) {
                        String createTable = rs.getString(2);
                        writer.write(createTable + ";\n\n");
                    }
                }

                // 导出表数据
                writer.write("-- ----------------------------\n");
                writer.write("-- Records of `" + tableName + "`\n");
                writer.write("-- ----------------------------\n");
                writer.flush();

                exportTableData(conn, tableName, writer);
                writer.write("\n");
                writer.flush();
            }

            // 2. 导出视图
            List<String> viewNames = new ArrayList<>();
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SHOW FULL TABLES WHERE Table_type = 'VIEW'")) {
                while (rs.next()) {
                    viewNames.add(rs.getString(1));
                }
            }
            for (String viewName : viewNames) {
                writer.write("-- ----------------------------\n");
                writer.write("-- View structure for `" + viewName + "`\n");
                writer.write("-- ----------------------------\n");
                writer.write("DROP VIEW IF EXISTS `" + viewName + "`;\n");
                try (Statement stmt = conn.createStatement();
                     ResultSet rs = stmt.executeQuery("SHOW CREATE VIEW `" + viewName + "`")) {
                    if (rs.next()) {
                        String createView = rs.getString(2);
                        writer.write(createView + ";\n\n");
                    }
                }
                writer.flush();
            }

            // 3. 导出触发器
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SHOW TRIGGERS")) {
                while (rs.next()) {
                    String triggerName = rs.getString("Trigger");
                    try (Statement trigStmt = conn.createStatement();
                         ResultSet trigRs = trigStmt.executeQuery("SHOW CREATE TRIGGER `" + triggerName + "`")) {
                        if (trigRs.next()) {
                            String createTrig = trigRs.getString("SQL Original Statement");
                            writer.write("-- ----------------------------\n");
                            writer.write("-- Trigger structure for `" + triggerName + "`\n");
                            writer.write("-- ----------------------------\n");
                            writer.write(createTrig + ";\n\n");
                        }
                    }
                }
                writer.flush();
            }
        }

        writer.write("SET FOREIGN_KEY_CHECKS = 1;\n");
        writer.write("SET UNIQUE_CHECKS = 1;\n");
        writer.flush();
    }

    private void exportTableData(Connection conn, String tableName, BufferedWriter writer) throws Exception {
        String selectSql = "SELECT * FROM `" + tableName + "`";
        try (Statement stmt = conn.createStatement(ResultSet.TYPE_FORWARD_ONLY, ResultSet.CONCUR_READ_ONLY);
             ResultSet rs = stmt.executeQuery(selectSql)) {
            ResultSetMetaData meta = rs.getMetaData();
            int colCount = meta.getColumnCount();
            if (colCount == 0) {
                return;
            }

            StringBuilder colHeader = new StringBuilder();
            colHeader.append("INSERT INTO `").append(tableName).append("` (");
            for (int i = 1; i <= colCount; i++) {
                if (i > 1) {
                    colHeader.append(", ");
                }
                colHeader.append("`").append(meta.getColumnName(i)).append("`");
            }
            colHeader.append(") VALUES \n");

            int batchSize = 100;
            int count = 0;
            boolean hasData = false;
            StringBuilder batchSql = new StringBuilder();

            while (rs.next()) {
                hasData = true;
                if (count % batchSize == 0) {
                    if (count > 0) {
                        batchSql.append(";\n");
                        writer.write(batchSql.toString());
                        batchSql.setLength(0);
                    }
                    batchSql.append(colHeader);
                } else {
                    batchSql.append(",\n");
                }

                batchSql.append("(");
                for (int i = 1; i <= colCount; i++) {
                    if (i > 1) {
                        batchSql.append(", ");
                    }
                    Object val = rs.getObject(i);
                    if (val == null) {
                        batchSql.append("NULL");
                    } else if (val instanceof Number) {
                        batchSql.append(val);
                    } else if (val instanceof Boolean) {
                        batchSql.append((Boolean) val ? 1 : 0);
                    } else if (val instanceof byte[]) {
                        byte[] bytes = (byte[]) val;
                        batchSql.append("0x");
                        for (byte b : bytes) {
                            batchSql.append(String.format("%02x", b));
                        }
                    } else {
                        String strVal = rs.getString(i);
                        batchSql.append("'").append(escapeSql(strVal)).append("'");
                    }
                }
                batchSql.append(")");
                count++;
            }

            if (hasData) {
                batchSql.append(";\n");
                writer.write(batchSql.toString());
            }
        }
    }

    private String escapeSql(String val) {
        if (val == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(val.length() + 16);
        for (int i = 0; i < val.length(); i++) {
            char c = val.charAt(i);
            switch (c) {
                case 0:
                    sb.append("\\0");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\'':
                    sb.append("\\'");
                    break;
                case '\u001a':
                    sb.append("\\Z");
                    break;
                default:
                    sb.append(c);
            }
        }
        return sb.toString();
    }

    private void exportAppFrontendFiles(String appKey, ZipOutputStream zos) throws IOException {
        File projectRoot = resolveProjectRoot();
        // 1. 产物目录: huidiandian-ui/public/modules/{appKey}
        File modulesDir = new File(projectRoot, "huidiandian-ui/public/modules/" + appKey);
        if (modulesDir.exists() && modulesDir.isDirectory()) {
            addDirectoryToZip(modulesDir, "frontend/modules/" + appKey, zos);
        }
        // 2. 工作区目录: lowcode-build-service/workspace/{appKey}
        File workspaceDir = new File(projectRoot, "lowcode-build-service/workspace/" + appKey);
        if (workspaceDir.exists() && workspaceDir.isDirectory()) {
            addDirectoryToZip(workspaceDir, "frontend/workspace/" + appKey, zos);
        }
        // 3. PC 本地源码: huidiandian-ui/src/views/pc/dynamic/_local/{appKey}
        File pcLocalDir = new File(projectRoot, "huidiandian-ui/src/views/pc/dynamic/_local/" + appKey);
        if (pcLocalDir.exists() && pcLocalDir.isDirectory()) {
            addDirectoryToZip(pcLocalDir, "frontend/pc_local/" + appKey, zos);
        }
        // 4. 移动端本地源码: huidiandian-ui/src/views/mobile/dynamic/_local/{appKey}
        File mobileLocalDir = new File(projectRoot, "huidiandian-ui/src/views/mobile/dynamic/_local/" + appKey);
        if (mobileLocalDir.exists() && mobileLocalDir.isDirectory()) {
            addDirectoryToZip(mobileLocalDir, "frontend/mobile_local/" + appKey, zos);
        }

        boolean hasFrontendFiles = (modulesDir.exists() && modulesDir.isDirectory())
                || (workspaceDir.exists() && workspaceDir.isDirectory())
                || (pcLocalDir.exists() && pcLocalDir.isDirectory())
                || (mobileLocalDir.exists() && mobileLocalDir.isDirectory());
        if (!hasFrontendFiles) {
            log.warn("应用 [{}] 的页面资源目录不存在，导出包内将不包含前端页面资源（不阻断导出）", appKey);
        }
    }

    private void addDirectoryToZip(File dir, String baseEntryPath, ZipOutputStream zos) throws IOException {
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File file : files) {
            String entryPath = baseEntryPath + "/" + file.getName();
            if (file.isDirectory()) {
                zos.putNextEntry(new ZipEntry(entryPath + "/"));
                zos.closeEntry();
                addDirectoryToZip(file, entryPath, zos);
            } else {
                zos.putNextEntry(new ZipEntry(entryPath));
                Files.copy(file.toPath(), zos);
                zos.closeEntry();
            }
        }
    }

    private File resolveProjectRoot() {
        File userDir = new File(System.getProperty("user.dir"));
        if (new File(userDir, "huidiandian-ui").exists()) {
            return userDir;
        }
        if (userDir.getParentFile() != null && new File(userDir.getParentFile(), "huidiandian-ui").exists()) {
            return userDir.getParentFile();
        }
        return userDir;
    }

    @Override
    public Map<String, Object> preCheckImportApp(MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) {
            throw new ServiceException("上传的文件不能为空");
        }
        String originalFilename = file.getOriginalFilename();
        if (StringUtils.isEmpty(originalFilename) || !originalFilename.toLowerCase().endsWith(".zip")) {
            throw new ServiceException("仅支持上传 .zip 格式的应用压缩包");
        }

        File tempDir = Files.createTempDirectory("huidiandian_app_precheck_").toFile();
        try {
            unzip(file, tempDir);

            // J6 规则校验：检查必须包含 app_manifest.json 与 SQL 脚本
            File manifestFile = new File(tempDir, "app_manifest.json");
            if (!manifestFile.exists()) {
                throw new ServiceException("导入包不合法：缺少应用信息清单文件 app_manifest.json (J6 规则校验失败)");
            }
            List<File> sqlFiles = findFilesByExtension(tempDir, ".sql");
            if (sqlFiles.isEmpty()) {
                throw new ServiceException("导入包不合法：未找到数据库 SQL 脚本 (J6 规则校验失败)");
            }

            // 读取清单内容
            String manifestContent = Files.readString(manifestFile.toPath(), StandardCharsets.UTF_8);
            JSONObject manifest = JSONObject.parseObject(manifestContent);
            if (manifest == null) {
                throw new ServiceException("导入包不合法：app_manifest.json 格式错误");
            }

            String sourceAppKey = manifest.getString("appKey");
            String sourceAppName = manifest.getString("appName");
            String dbType = manifest.getString("dbType");

            // J7 规则校验：数据库类型匹配
            if (StringUtils.isNotEmpty(dbType) && !"mysql".equalsIgnoreCase(dbType.trim())) {
                throw new ServiceException("导入包数据库类型 (" + dbType + ") 与当前目标环境 (MySQL) 不一致，已拒绝导入 (J7 规则)");
            }

            if (StringUtils.isEmpty(sourceAppKey)) {
                sourceAppKey = inferSourceAppKey(sqlFiles.get(0), tempDir);
            }
            if (StringUtils.isEmpty(sourceAppKey)) {
                throw new ServiceException("导入包不合法：无法识别有效的应用标识 appKey");
            }
            if (StringUtils.isEmpty(sourceAppName)) {
                sourceAppName = sourceAppKey;
            }

            // J2 规则校验：检查标识是否为系统保留字
            validateAppKeyFormat(sourceAppKey);

            // J1 规则校验：检查应用标识或应用名称是否重复
            SysApp existKeyApp = sysAppMapper.checkAppKeyUnique(sourceAppKey);
            SysApp existNameApp = sysAppMapper.checkAppNameUnique(sourceAppName);
            boolean keyConflict = (existKeyApp != null);
            boolean nameConflict = (existNameApp != null);
            boolean hasConflict = (keyConflict || nameConflict);

            Map<String, Object> result = new HashMap<>();
            result.put("appKey", sourceAppKey);
            result.put("appName", sourceAppName);
            result.put("industryField", manifest.getString("industryField"));
            result.put("dbType", StringUtils.isNotEmpty(dbType) ? dbType : "mysql");
            result.put("hasConflict", hasConflict);
            result.put("keyConflict", keyConflict);
            result.put("nameConflict", nameConflict);
            result.put("existingAppName", existKeyApp != null ? existKeyApp.getAppName() : (existNameApp != null ? existNameApp.getAppName() : null));
            result.put("existingAppKey", existKeyApp != null ? existKeyApp.getAppKey() : (existNameApp != null ? existNameApp.getAppKey() : null));
            result.put("existingAppId", existKeyApp != null ? existKeyApp.getAppId() : (existNameApp != null ? existNameApp.getAppId() : null));

            return result;
        } finally {
            deleteDirectoryQuietly(tempDir);
        }
    }

    @Override
    public SysApp importSysApp(MultipartFile file) throws Exception {
        return importSysApp(file, null);
    }

    @Override
    public SysApp importSysApp(MultipartFile file, String importMode) throws Exception {
        if (file == null || file.isEmpty()) {
            throw new ServiceException("上传的文件不能为空");
        }
        String originalFilename = file.getOriginalFilename();
        if (StringUtils.isEmpty(originalFilename) || !originalFilename.toLowerCase().endsWith(".zip")) {
            throw new ServiceException("仅支持上传 .zip 格式的应用压缩包");
        }

        File tempDir = Files.createTempDirectory("huidiandian_app_import_").toFile();
        try {
            unzip(file, tempDir);

            // 1. J6 规则校验：校验清单文件与 SQL 脚本
            File manifestFile = new File(tempDir, "app_manifest.json");
            if (!manifestFile.exists()) {
                throw new ServiceException("导入包不合法：缺少应用信息清单文件 app_manifest.json (J6 规则校验失败)");
            }
            List<File> sqlFiles = findFilesByExtension(tempDir, ".sql");
            if (sqlFiles.isEmpty()) {
                throw new ServiceException("导入失败：压缩包内未找到数据库 SQL 文件 (J6 规则校验失败)");
            }

            // 2. 解析清单与参数
            String manifestContent = Files.readString(manifestFile.toPath(), StandardCharsets.UTF_8);
            JSONObject manifest = JSONObject.parseObject(manifestContent);
            if (manifest == null) {
                throw new ServiceException("导入包不合法：app_manifest.json 格式错误");
            }
            String sourceAppKey = manifest.getString("appKey");
            String sourceAppName = manifest.getString("appName");
            String dbType = manifest.getString("dbType");

            // J7 规则校验：数据库类型匹配
            if (StringUtils.isNotEmpty(dbType) && !"mysql".equalsIgnoreCase(dbType.trim())) {
                throw new ServiceException("导入包数据库类型 (" + dbType + ") 与当前目标环境 (MySQL) 不一致，已拒绝导入 (J7 规则)");
            }

            File sqlFile = sqlFiles.get(0);
            for (File f : sqlFiles) {
                if (sourceAppKey != null && f.getName().contains(sourceAppKey)) {
                    sqlFile = f;
                    break;
                }
                if (f.length() > sqlFile.length()) {
                    sqlFile = f;
                }
            }
            if (StringUtils.isEmpty(sourceAppKey)) {
                sourceAppKey = inferSourceAppKey(sqlFile, tempDir);
            }
            if (StringUtils.isEmpty(sourceAppKey)) {
                throw new ServiceException("导入失败：无法识别包内应用标识");
            }
            if (StringUtils.isEmpty(sourceAppName)) {
                sourceAppName = sourceAppKey;
            }

            // 3. J1 规则校验：检测应用标识或应用名称是否已存在
            SysApp existKeyApp = sysAppMapper.checkAppKeyUnique(sourceAppKey);
            SysApp existNameApp = sysAppMapper.checkAppNameUnique(sourceAppName);
            boolean hasConflict = (existKeyApp != null || existNameApp != null);

            String mode = StringUtils.isEmpty(importMode) ? "" : importMode.trim().toUpperCase();
            if (hasConflict && StringUtils.isEmpty(mode)) {
                throw new ServiceException("检测到系统中已存在相同应用标识或名称，请选择处理方式（取消导入 / 覆盖已有应用 / 创建新应用）");
            }
            if (!hasConflict && StringUtils.isEmpty(mode)) {
                mode = "DIRECT";
            }

            String targetAppKey;
            String targetAppName;
            boolean isOverwrite = "OVERWRITE".equals(mode);
            Long currentUserId = SecurityUtils.getUserId();
            SysApp overwriteTargetApp = null;

            if (isOverwrite) {
                // 覆盖已有应用：复用原应用标识，检查权限 J5
                overwriteTargetApp = existKeyApp != null ? existKeyApp : existNameApp;
                if (overwriteTargetApp == null) {
                    throw new ServiceException("未能匹配到要覆盖的目标应用");
                }
                if (!hasAppOperatePermission(overwriteTargetApp, currentUserId)) {
                    throw new ServiceException("无权覆盖应用 [" + overwriteTargetApp.getAppName() + "]，仅管理员或应用负责人允许操作 (J5 规则)");
                }
                targetAppKey = overwriteTargetApp.getAppKey();
                targetAppName = sourceAppName; // 覆盖后名称沿用本次导入的名称
                log.info("用户选择覆盖已有应用: appKey={}, appName={}", targetAppKey, targetAppName);
            } else if ("CREATE_NEW".equals(mode)) {
                // 创建新应用：生成新应用标识，应用名称追加新标识格式：应用名（新标识）
                targetAppKey = generateUniqueAppKey();
                targetAppName = sourceAppName + "（" + targetAppKey + "）";
                log.info("用户选择创建新应用: 新appKey={}, 新appName={}", targetAppKey, targetAppName);
            } else {
                // DIRECT 直接导入（不存在时沿用导出包中的应用标识与库名）
                validateAppKeyFormat(sourceAppKey);
                if (hasConflict) {
                    throw new ServiceException("应用标识或名称已存在，不能直接导入，请选择覆盖或创建新应用");
                }
                targetAppKey = sourceAppKey;
                targetAppName = sourceAppName;
                log.info("直接导入应用（沿用包内标识）: appKey={}, appName={}", targetAppKey, targetAppName);
            }

            // 4. J8 规则安全审计与 SQL 预清洗（前置防御：如含高危指令直接阻断，不产生任何脏数据）
            String sanitizedSql = auditAndPrepareImportSql(sqlFile, sourceAppKey, targetAppKey);

            SysApp targetApp;
            SysAppQuota quota = null;

            if (isOverwrite) {
                targetApp = overwriteTargetApp;
                targetApp.setAppName(targetAppName);
                targetApp.setOwnerId(currentUserId);
                targetApp.setManagerIds(String.valueOf(currentUserId));
                targetApp.setStatus("0"); // 置为创建/初始化中
                targetApp.setUpdateTime(DateUtils.getNowDate());
                sysAppMapper.updateSysApp(targetApp);
                resetAppCache();
            } else {
                targetApp = new SysApp();
                targetApp.setAppId(Snowflake.getInstance().nextId());
                targetApp.setAppKey(targetAppKey);
                targetApp.setAppName(targetAppName);
                targetApp.setIndustryField(manifest.getString("industryField"));
                targetApp.setDbUsername(masterDbUsername);
                targetApp.setDbPassword(masterDbPassword);
                targetApp.setDbUrl(getBaseUrl(masterDbUrl) + "db_" + targetAppKey
                        + "?useUnicode=true&characterEncoding=UTF-8&zeroDateTimeBehavior=convertToNull&useSSL=true&serverTimezone=GMT%2B8&allowMultiQueries=true");
                targetApp.setOwnerId(currentUserId);
                targetApp.setManagerIds(currentUserId != null ? String.valueOf(currentUserId) : null);
                targetApp.setCreateTime(DateUtils.getNowDate());
                targetApp.setStatus("0");

                quota = new SysAppQuota();
                quota.setQuotaId(Snowflake.getInstance().nextId());
                quota.setAppId(targetApp.getAppId());
                quota.setMaxTables(50);
                quota.setMaxRowsPerTable(10000);
                quota.setMaxUsers(100);
                quota.setCreateBy(SecurityUtils.getUsername());
                quota.setCreateTime(DateUtils.getNowDate());

                sysAppMapper.insertSysApp(targetApp);
                sysAppQuotaMapper.insertSysAppQuota(quota);
                cacheAppQuota(targetAppKey, quota, 0);
            }

            try {
                // 5. 创建/清空物理数据库并执行已安全审计的 SQL 脚本
                importDatabase(targetAppKey, sanitizedSql, isOverwrite);

                // 6. 导入并覆盖对应系统的前端文件夹
                importFrontendFiles(targetAppKey, sourceAppKey, tempDir);

                // 7. 挂载数据源并在库中做路径调整与租户初始化
                appDatabaseService.loadAppDatasource(targetApp);
                DynamicDataSourceContextHolder.push(targetAppKey);
                try {
                    if (StringUtils.isNotEmpty(sourceAppKey)) {
                        jdbcTemplate.update(
                                "UPDATE sys_lc_page_version SET module_path = REPLACE(module_path, ?, ?) WHERE module_path LIKE ?",
                                "/modules/" + sourceAppKey + "/",
                                "/modules/" + targetAppKey + "/",
                                "%/modules/" + sourceAppKey + "/%");
                        if (currentDatabaseTableExists("sys_lc_page_registry")) {
                            jdbcTemplate.update(
                                     "UPDATE sys_lc_page_registry SET route_path = REPLACE(route_path, ?, ?) WHERE route_path LIKE ?",
                                    "/app/" + sourceAppKey + "/",
                                    "/app/" + targetAppKey + "/",
                                    "%/app/" + sourceAppKey + "/%");
                        }
                    }
                    configService.updateConfigValueByKey("sys.index.title", targetApp.getAppName(), targetApp.getRemark());
                    SysUser currentOwner = sysUserMapper.selectUserById(targetApp.getOwnerId());
                    syncCopiedAppOwner(currentOwner, targetAppKey);
                } catch (Exception ex) {
                    log.warn("导入后初始化子应用配置异常: {}", ex.getMessage());
                } finally {
                    DynamicDataSourceContextHolder.poll();
                }

                // 8. 状态流转为正常(1)
                targetApp.setStatus("1");
                sysAppMapper.updateSysApp(targetApp);
                resetAppCache();
                if (datasourceSyncPublisher != null) {
                    datasourceSyncPublisher.publishLoad(targetAppKey, targetApp.getAppId());
                }
                log.info("应用 [{}] ({}) 导入成功！", targetAppName, targetAppKey);

                return targetApp;
            } catch (Exception e) {
                log.error("应用导入执行失败，启动安全清理/状态标记: {}", e.getMessage(), e);
                if (isOverwrite) {
                    // 覆盖导入失败：置为异常状态（2），记录日志供排查，不物理删除原应用记录
                    SysApp failApp = new SysApp();
                    failApp.setAppId(targetApp.getAppId());
                    failApp.setStatus("2");
                    sysAppMapper.updateSysApp(failApp);
                    resetAppCache();
                } else {
                    // 全新导入失败：完整物理回滚（J9 规则）
                    rollbackImport(targetAppKey, targetApp.getAppId(), quota != null ? quota.getQuotaId() : null);
                }
                throw e;
            }
        } finally {
            deleteDirectoryQuietly(tempDir);
        }
    }

    /**
     * 应用导入失败时的安全回滚与资源清理
     */
    private void rollbackImport(String targetAppKey, Long appId, Long quotaId) {
        try {
            if (appId != null) {
                sysAppMapper.deleteSysAppByAppId(appId);
            }
            if (quotaId != null) {
                sysAppQuotaMapper.deleteSysAppQuotaByQuotaId(quotaId);
            }
            // 物理删除新建的子数据库
            if (StringUtils.isNotEmpty(targetAppKey)) {
                String targetDbName = "db_" + targetAppKey;
                String baseUrl = getBaseUrl(masterDbUrl);
                try (Connection serverConn = DriverManager.getConnection(baseUrl, masterDbUsername, masterDbPassword);
                     Statement stmt = serverConn.createStatement()) {
                    stmt.executeUpdate("DROP DATABASE IF EXISTS `" + targetDbName + "`");
                    log.info("导入回滚：物理数据库 {} 已安全销毁", targetDbName);
                } catch (Exception ex) {
                    log.warn("导入回滚删除数据库失败: {}", ex.getMessage());
                }
                // 清理可能已写入的前端文件夹
                File projectRoot = resolveProjectRoot();
                deleteDirectoryQuietly(new File(projectRoot, "huidiandian-ui/public/modules/" + targetAppKey));
                deleteDirectoryQuietly(new File(projectRoot, "lowcode-build-service/workspace/" + targetAppKey));
                deleteDirectoryQuietly(new File(projectRoot, "huidiandian-ui/src/views/pc/dynamic/_local/" + targetAppKey));
                deleteDirectoryQuietly(new File(projectRoot, "huidiandian-ui/src/views/mobile/dynamic/_local/" + targetAppKey));
            }
            resetAppCache();
        } catch (Exception ex) {
            log.error("导入回滚清理异常: {}", ex.getMessage(), ex);
        }
    }

    /**
     * 对导入的 SQL 脚本进行安全限制审计与合法性校验
     *
     * @param sqlFile      SQL文件
     * @param sourceAppKey 旧应用标识
     * @param targetAppKey 新分配的目标应用标识
     * @return 经过安全脱敏、标识替换后的可执行 SQL 文本
     */
    private String auditAndPrepareImportSql(File sqlFile, String sourceAppKey, String targetAppKey) throws Exception {
        if (sqlFile == null || !sqlFile.exists()) {
            throw new ServiceException("应用导入失败：未找到数据库 SQL 文件");
        }
        // 单个 SQL 文件最大限制 150MB，防 Zip 炸弹 DoS
        long maxSqlFileSize = 150L * 1024 * 1024;
        if (sqlFile.length() > maxSqlFileSize) {
            throw new ServiceException("应用导入安全拦截：SQL 文件大小 (" + (sqlFile.length() / 1024 / 1024) + "MB) 超出系统安全限制 (150MB)");
        }

        String rawSql = Files.readString(sqlFile.toPath(), StandardCharsets.UTF_8);
        if (StringUtils.isEmpty(rawSql.trim())) {
            throw new ServiceException("应用导入失败：SQL 文件内容为空");
        }

        // 1. 替换旧应用标识为目标应用标识
        String targetDbName = "db_" + targetAppKey;
        if (StringUtils.isNotEmpty(sourceAppKey)) {
            rawSql = rawSql.replace("`db_" + sourceAppKey + "`", "`" + targetDbName + "`");
            rawSql = rawSql.replace("db_" + sourceAppKey + ".", targetDbName + ".");
            rawSql = rawSql.replace("/app/" + sourceAppKey + "/", "/app/" + targetAppKey + "/");
            rawSql = rawSql.replace("/modules/" + sourceAppKey + "/", "/modules/" + targetAppKey + "/");
        }

        // 2. 全局高危指令黑名单检测
        checkGlobalSqlBlacklist(rawSql, targetAppKey);

        // 3. 逐条语句白名单与语法结构审计
        List<String> statements = splitSqlStatements(rawSql);
        for (int i = 0; i < statements.size(); i++) {
            String stmt = statements.get(i).trim();
            if (StringUtils.isEmpty(stmt)) {
                continue;
            }
            auditSingleStatement(stmt, i + 1, targetAppKey);
        }

        log.info("SQL 脚本安全审计通过，共校验 {} 条有效语句，目标应用数据库: {}", statements.size(), targetDbName);
        return rawSql;
    }

    /**
     * 全局高危指令黑名单检测
     */
    private void checkGlobalSqlBlacklist(String sql, String targetAppKey) {
        String targetDbName = "db_" + targetAppKey;
        // 剥离字符串字面量与注释，避免业务数据值（如配置名 sys.index.skinName、驱动类名 com.mysql.jdbc.Driver）被误拦截
        String structuralSql = stripLiteralsAndComments(sql);

        // 1. 文件读写高危拦截（防 WebShell 导出与敏感文件泄露）
        if (Pattern.compile("(?is)\\bINTO\\s+(OUTFILE|DUMPFILE)\\b").matcher(structuralSql).find()) {
            throw new ServiceException("应用导入安全拦截：检测到文件写出高危指令 (INTO OUTFILE/DUMPFILE)，已拒绝执行！");
        }
        if (Pattern.compile("(?is)\\bLOAD_FILE\\s*\\(").matcher(structuralSql).find()) {
            throw new ServiceException("应用导入安全拦截：检测到读取服务器文件指令 (LOAD_FILE)，已拒绝执行！");
        }
        if (Pattern.compile("(?is)\\bLOAD\\s+DATA\\b").matcher(structuralSql).find()) {
            throw new ServiceException("应用导入安全拦截：检测到载入外部文件指令 (LOAD DATA)，已拒绝执行！");
        }

        // 2. 动态加载与提权拦截（防 UDF 注入与任意代码执行）
        if (Pattern.compile("(?is)\\bSONAME\\b").matcher(structuralSql).find()) {
            throw new ServiceException("应用导入安全拦截：检测到动态加载 UDF 提权指令 (SONAME)，已拒绝执行！");
        }
        if (Pattern.compile("(?is)\\b(INSTALL|UNINSTALL)\\s+PLUGIN\\b").matcher(structuralSql).find()) {
            throw new ServiceException("应用导入安全拦截：检测到插件管理指令 (PLUGIN)，已拒绝执行！");
        }
        if (Pattern.compile("(?is)\\bCREATE\\s+(OR\\s+REPLACE\\s+)?(AGGREGATE\\s+)?FUNCTION\\b").matcher(structuralSql).find()) {
            throw new ServiceException("应用导入安全拦截：禁止在导入脚本中创建自定义/外部函数 (CREATE FUNCTION)！");
        }
        if (Pattern.compile("(?is)\\bCREATE\\s+PROCEDURE\\b").matcher(structuralSql).find()) {
            throw new ServiceException("应用导入安全拦截：禁止在导入脚本中创建存储过程 (CREATE PROCEDURE)！");
        }

        // 3. 用户与权限控制拦截（防创建数据库后门账号与提权）
        if (Pattern.compile("(?is)\\b(GRANT|REVOKE)\\b").matcher(structuralSql).find()) {
            throw new ServiceException("应用导入安全拦截：检测到权限变更指令 (GRANT/REVOKE)，已拒绝执行！");
        }
        if (Pattern.compile("(?is)\\b(CREATE|DROP|ALTER)\\s+USER\\b").matcher(structuralSql).find()) {
            throw new ServiceException("应用导入安全拦截：检测到用户管理指令 (USER DDL)，已拒绝执行！");
        }
        if (Pattern.compile("(?is)\\bSET\\s+PASSWORD\\b").matcher(structuralSql).find()) {
            throw new ServiceException("应用导入安全拦截：检测到密码修改指令 (SET PASSWORD)，已拒绝执行！");
        }
        if (Pattern.compile("(?is)\\bFLUSH\\s+PRIVILEGES\\b").matcher(structuralSql).find()) {
            throw new ServiceException("应用导入安全拦截：检测到权限刷新指令 (FLUSH PRIVILEGES)，已拒绝执行！");
        }

        // 4. 数据库级生命周期破坏拦截
        if (Pattern.compile("(?is)\\bDROP\\s+DATABASE\\b").matcher(structuralSql).find()) {
            throw new ServiceException("应用导入安全拦截：禁止在导入脚本中执行删除数据库指令 (DROP DATABASE)！");
        }
        if (Pattern.compile("(?is)\\bALTER\\s+DATABASE\\b").matcher(structuralSql).find()) {
            throw new ServiceException("应用导入安全拦截：禁止在导入脚本中修改数据库定义 (ALTER DATABASE)！");
        }
        if (Pattern.compile("(?is)\\bCREATE\\s+DATABASE\\b").matcher(structuralSql).find()) {
            throw new ServiceException("应用导入安全拦截：禁止在导入脚本中自行创建数据库 (CREATE DATABASE)！");
        }

        // 5. 服务器管理与进程拦截
        if (Pattern.compile("(?is)\\bSHUTDOWN\\b").matcher(structuralSql).find()) {
            throw new ServiceException("应用导入安全拦截：检测到服务器关机指令 (SHUTDOWN)，已拒绝执行！");
        }
        if (Pattern.compile("(?is)\\bKILL\\s+(CONNECTION|QUERY|\\d+)\\b").matcher(structuralSql).find()) {
            throw new ServiceException("应用导入安全拦截：检测到进程杀死指令 (KILL)，已拒绝执行！");
        }
        if (Pattern.compile("(?is)\\bRESET\\s+(MASTER|SLAVE|REPLICA|QUERY)\\b").matcher(structuralSql).find()) {
            throw new ServiceException("应用导入安全拦截：检测到日志/复制重置指令 (RESET)，已拒绝执行！");
        }

        // 6. 跨库边界隔离拦截（严禁访问系统库、主库以及非本微应用的其它租户库）
        if (Pattern.compile("(?is)\\b`?(mysql|information_schema|performance_schema|sys|base-ry|base_pro)`?\\s*\\.").matcher(structuralSql).find()) {
            throw new ServiceException("应用导入安全拦截：禁止在脚本中跨库引用系统库或主应用库！");
        }

        Matcher otherDbMatcher = Pattern.compile("(?is)\\b`?(db_[a-zA-Z0-9_]+)`?\\s*\\.").matcher(structuralSql);
        while (otherDbMatcher.find()) {
            String dbName = otherDbMatcher.group(1);
            if (!dbName.equalsIgnoreCase(targetDbName)) {
                throw new ServiceException("应用导入安全拦截：禁止跨库引用其它微应用数据库 (" + dbName + ")！");
            }
        }
    }

    /**
     * 剥离 SQL 脚本中的字符串字面量与注释，保留纯 SQL 语法结构与库/表/列标识符
     * 用于安全审计，防止字符串字面量中的普通业务数据（如配置项名称 sys.index.skinName、驱动类名 com.mysql.jdbc.Driver）被误拦截
     */
    private String stripLiteralsAndComments(String sql) {
        if (StringUtils.isEmpty(sql)) {
            return "";
        }
        StringBuilder sb = new StringBuilder(sql.length() / 2);
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;
        int len = sql.length();

        for (int i = 0; i < len; i++) {
            char c = sql.charAt(i);
            char next = (i + 1 < len) ? sql.charAt(i + 1) : '\0';

            // 处理单行注释
            if (inLineComment) {
                if (c == '\n' || c == '\r') {
                    inLineComment = false;
                    sb.append(c);
                }
                continue;
            }

            // 处理多行注释
            if (inBlockComment) {
                if (c == '*' && next == '/') {
                    inBlockComment = false;
                    i++;
                    sb.append(' ');
                }
                continue;
            }

            // 处理单引号字符串
            if (inSingleQuote) {
                if (c == '\\' && i + 1 < len) {
                    i++; // 跳过转义字符
                } else if (c == '\'') {
                    if (next == '\'') {
                        i++; // 转义单引号 ''
                    } else {
                        inSingleQuote = false;
                        sb.append("''"); // 替换为空字面量
                    }
                }
                continue;
            }

            // 处理双引号字符串
            if (inDoubleQuote) {
                if (c == '\\' && i + 1 < len) {
                    i++;
                } else if (c == '"') {
                    if (next == '"') {
                        i++; // 转义双引号 ""
                    } else {
                        inDoubleQuote = false;
                        sb.append("\"\"");
                    }
                }
                continue;
            }

            // 识别进入单行注释
            if ((c == '-' && next == '-') || c == '#') {
                inLineComment = true;
                if (c == '-') {
                    i++;
                }
                continue;
            }

            // 识别进入多行注释
            if (c == '/' && next == '*') {
                inBlockComment = true;
                i++;
                continue;
            }

            // 识别进入字符串
            if (c == '\'') {
                inSingleQuote = true;
                continue;
            }
            if (c == '"') {
                inDoubleQuote = true;
                continue;
            }

            // 其它所有字符（关键字、反引号标识符、操作符等）保留
            sb.append(c);
        }
        return sb.toString();
    }

    /**
     * 逐条语句白名单与语法结构审计
     */
    private void auditSingleStatement(String stmt, int index, String targetAppKey) {
        String clean = extractEffectiveSql(stmt);
        if (clean.isEmpty()) {
            return;
        }

        String upper = clean.toUpperCase();
        // 允许的标准 DDL/DML 与配置语句白名单前缀
        boolean allowed = upper.startsWith("CREATE TABLE")
                || upper.startsWith("CREATE TEMPORARY TABLE")
                || upper.startsWith("ALTER TABLE")
                || upper.startsWith("DROP TABLE")
                || upper.startsWith("INSERT INTO")
                || upper.startsWith("INSERT IGNORE INTO")
                || upper.startsWith("INSERT ")
                || upper.startsWith("REPLACE INTO")
                || upper.startsWith("REPLACE ")
                || upper.startsWith("UPDATE ")
                || upper.startsWith("DELETE FROM")
                || upper.startsWith("DELETE ")
                || upper.startsWith("CREATE INDEX")
                || upper.startsWith("DROP INDEX")
                || upper.startsWith("CREATE VIEW")
                || upper.startsWith("CREATE OR REPLACE VIEW")
                || (upper.startsWith("CREATE ") && upper.contains(" VIEW "))
                || upper.startsWith("DROP VIEW")
                || (upper.startsWith("CREATE ") && upper.contains(" TRIGGER "))
                || upper.startsWith("DROP TRIGGER")
                || upper.startsWith("LOCK TABLES")
                || upper.startsWith("UNLOCK TABLES")
                || upper.startsWith("SET ")
                || upper.startsWith("USE ");

        if (!allowed) {
            String sample = clean.length() > 60 ? clean.substring(0, 60) + "..." : clean;
            log.warn("应用导入安全拦截：第 {} 条语句不符合合法操作白名单: [{}]", index, sample);
            throw new ServiceException("应用导入安全拦截：第 " + index + " 条语句包含未允许的操作类型 [" + sample + "]，已拒绝执行！");
        }

        // 针对 SET 语句的专项防护：仅允许会话级安全变量设置，禁止修改全局参数
        if (upper.startsWith("SET ")) {
            if (upper.contains("GLOBAL ") || upper.contains("@@GLOBAL.") || upper.contains("@@GLOBAL ")) {
                throw new ServiceException("应用导入安全拦截：禁止通过 SET GLOBAL 修改全局系统变量！");
            }
        }

        // 针对 USE 语句的专项防护：仅允许切换至当前 targetApp 库
        if (upper.startsWith("USE ")) {
            String targetDbName = "db_" + targetAppKey;
            String cleanDb = clean.substring(4).replaceAll("[`;]", "").trim();
            if (!cleanDb.equalsIgnoreCase(targetDbName)) {
                throw new ServiceException("应用导入安全拦截：禁止切换至非当前应用的数据库环境 (USE " + cleanDb + ")！");
            }
        }
    }

    /**
     * 剥离单行与多行注释，提取核心可执行 SQL
     */
    private String extractEffectiveSql(String stmt) {
        if (StringUtils.isEmpty(stmt)) {
            return "";
        }
        // 移除多行注释 /* ... */
        String s = stmt.replaceAll("/\\*.*?\\*/", " ");
        // 移除单行注释 -- 和 #
        s = s.replaceAll("(?m)^\\s*--.*$", " ");
        s = s.replaceAll("(?m)^\\s*#.*$", " ");
        return s.trim();
    }

    /**
     * 稳健的 SQL 分句器：正确识别单双引号字符串、反引号与注释，避免因字面量内部的分号产生误拆
     */
    private List<String> splitSqlStatements(String sql) {
        List<String> list = new ArrayList<>();
        if (StringUtils.isEmpty(sql)) {
            return list;
        }
        StringBuilder sb = new StringBuilder();
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        boolean inBacktick = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;
        int len = sql.length();

        for (int i = 0; i < len; i++) {
            char c = sql.charAt(i);
            char next = (i + 1 < len) ? sql.charAt(i + 1) : '\0';

            // 处理注释状态
            if (inLineComment) {
                if (c == '\n' || c == '\r') {
                    inLineComment = false;
                }
                sb.append(c);
                continue;
            }
            if (inBlockComment) {
                if (c == '*' && next == '/') {
                    inBlockComment = false;
                    sb.append("*/");
                    i++;
                    continue;
                }
                sb.append(c);
                continue;
            }

            // 处理引号及转义
            if (inSingleQuote) {
                sb.append(c);
                if (c == '\\' && i + 1 < len) {
                    sb.append(next);
                    i++;
                } else if (c == '\'') {
                    inSingleQuote = false;
                }
                continue;
            }
            if (inDoubleQuote) {
                sb.append(c);
                if (c == '\\' && i + 1 < len) {
                    sb.append(next);
                    i++;
                } else if (c == '"') {
                    inDoubleQuote = false;
                }
                continue;
            }
            if (inBacktick) {
                sb.append(c);
                if (c == '`') {
                    inBacktick = false;
                }
                continue;
            }

            // 识别进入注释
            if (c == '-' && next == '-') {
                inLineComment = true;
                sb.append("--");
                i++;
                continue;
            }
            if (c == '#') {
                inLineComment = true;
                sb.append(c);
                continue;
            }
            if (c == '/' && next == '*') {
                inBlockComment = true;
                sb.append("/*");
                i++;
                continue;
            }

            // 识别进入引号
            if (c == '\'') {
                inSingleQuote = true;
                sb.append(c);
                continue;
            }
            if (c == '"') {
                inDoubleQuote = true;
                sb.append(c);
                continue;
            }
            if (c == '`') {
                inBacktick = true;
                sb.append(c);
                continue;
            }

            // 分号作为语句结束符
            if (c == ';') {
                String stmt = sb.toString().trim();
                if (!stmt.isEmpty()) {
                    list.add(stmt);
                }
                sb.setLength(0);
                continue;
            }

            sb.append(c);
        }

        String remaining = sb.toString().trim();
        if (!remaining.isEmpty()) {
            list.add(remaining);
        }
        return list;
    }

    private void importDatabase(String targetAppKey, String sanitizedSql) throws Exception {
        importDatabase(targetAppKey, sanitizedSql, false);
    }

    private void importDatabase(String targetAppKey, String sanitizedSql, boolean overwrite) throws Exception {
        String targetDbName = "db_" + targetAppKey;
        String baseUrl = getBaseUrl(masterDbUrl);

        // 1. 创建物理数据库（覆盖场景下先 DROP 确保清除旧对象）
        try (Connection serverConn = DriverManager.getConnection(baseUrl, masterDbUsername, masterDbPassword);
             Statement stmt = serverConn.createStatement()) {
            if (overwrite) {
                stmt.executeUpdate("DROP DATABASE IF EXISTS `" + targetDbName + "`;");
                log.info("覆盖导入：已清除旧物理数据库 {}", targetDbName);
            }
            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + targetDbName
                    + "` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;");
            log.info("物理数据库 {} 创建成功！", targetDbName);
        }

        // 2. 执行已安全审计的 SQL 脚本
        String targetDbUrl = baseUrl + targetDbName
                + "?useUnicode=true&characterEncoding=UTF-8&zeroDateTimeBehavior=convertToNull&useSSL=true&serverTimezone=GMT%2B8&allowMultiQueries=true";
        try (Connection targetConn = DriverManager.getConnection(targetDbUrl, masterDbUsername, masterDbPassword)) {
            try (Statement stmt = targetConn.createStatement()) {
                stmt.execute(sanitizedSql);
            } catch (Exception ex) {
                log.warn("原生批量执行导入 SQL 失败 ([{}]), 降级切入 Spring ScriptUtils 逐行执行...", ex.getMessage());
                ByteArrayInputStream bais = new ByteArrayInputStream(sanitizedSql.getBytes(StandardCharsets.UTF_8));
                ScriptUtils.executeSqlScript(targetConn, new InputStreamResource(bais));
            }
        }
        log.info("数据库 {} 数据恢复完成！", targetDbName);
    }

    private void importFrontendFiles(String targetAppKey, String sourceAppKey, File tempDir) throws IOException {
        File projectRoot = resolveProjectRoot();

        // 1. 对应系统的前端产物文件夹：huidiandian-ui/public/modules/{targetAppKey}
        File targetModulesDir = new File(projectRoot, "huidiandian-ui/public/modules/" + targetAppKey);
        if (targetModulesDir.exists()) {
            deleteDirectoryQuietly(targetModulesDir);
        }
        targetModulesDir.mkdirs();

        // 寻找压缩包内的 modules 目录
        File srcModulesDir = null;
        if (sourceAppKey != null && new File(tempDir, "frontend/modules/" + sourceAppKey).exists()) {
            srcModulesDir = new File(tempDir, "frontend/modules/" + sourceAppKey);
        } else if (new File(tempDir, "frontend/modules").exists()) {
            File[] subs = new File(tempDir, "frontend/modules").listFiles(File::isDirectory);
            if (subs != null && subs.length > 0) {
                srcModulesDir = subs[0];
            } else {
                srcModulesDir = new File(tempDir, "frontend/modules");
            }
        } else if (new File(tempDir, "frontend").exists()) {
            srcModulesDir = new File(tempDir, "frontend");
        } else {
            File[] candidates = tempDir.listFiles(f -> f.isDirectory() && !f.getName().startsWith("."));
            if (candidates != null && candidates.length > 0) {
                srcModulesDir = candidates[0];
            }
        }

        if (srcModulesDir != null && srcModulesDir.exists() && srcModulesDir.isDirectory()) {
            copyDirectory(srcModulesDir, targetModulesDir);
            log.info("已成功用压缩包内的前端文件夹覆盖目标系统前端文件夹: {}", targetModulesDir.getAbsolutePath());
        }

        // 2. 如果存在 workspace、pc_local、mobile_local，也对应覆盖
        File srcWorkspace = sourceAppKey != null && new File(tempDir, "frontend/workspace/" + sourceAppKey).exists()
                ? new File(tempDir, "frontend/workspace/" + sourceAppKey)
                : new File(tempDir, "frontend/workspace");
        if (srcWorkspace.exists() && srcWorkspace.isDirectory()) {
            File targetWs = new File(projectRoot, "lowcode-build-service/workspace/" + targetAppKey);
            deleteDirectoryQuietly(targetWs);
            targetWs.mkdirs();
            copyDirectory(srcWorkspace, targetWs);
        }

        File srcPcLocal = sourceAppKey != null && new File(tempDir, "frontend/pc_local/" + sourceAppKey).exists()
                ? new File(tempDir, "frontend/pc_local/" + sourceAppKey)
                : new File(tempDir, "frontend/pc_local");
        if (srcPcLocal.exists() && srcPcLocal.isDirectory()) {
            File targetPcLocal = new File(projectRoot, "huidiandian-ui/src/views/pc/dynamic/_local/" + targetAppKey);
            deleteDirectoryQuietly(targetPcLocal);
            targetPcLocal.mkdirs();
            copyDirectory(srcPcLocal, targetPcLocal);
        }

        File srcMobileLocal = sourceAppKey != null && new File(tempDir, "frontend/mobile_local/" + sourceAppKey).exists()
                ? new File(tempDir, "frontend/mobile_local/" + sourceAppKey)
                : new File(tempDir, "frontend/mobile_local");
        if (srcMobileLocal.exists() && srcMobileLocal.isDirectory()) {
            File targetMobileLocal = new File(projectRoot, "huidiandian-ui/src/views/mobile/dynamic/_local/" + targetAppKey);
            deleteDirectoryQuietly(targetMobileLocal);
            targetMobileLocal.mkdirs();
            copyDirectory(srcMobileLocal, targetMobileLocal);
        }
    }

    private void unzip(MultipartFile file, File destDir) throws IOException {
        byte[] buffer = new byte[8192];
        try (ZipInputStream zis = new ZipInputStream(file.getInputStream(), StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                File newFile = new File(destDir, entry.getName());
                String destDirPath = destDir.getCanonicalPath();
                String newFilePath = newFile.getCanonicalPath();
                if (!newFilePath.startsWith(destDirPath + File.separator) && !newFilePath.equals(destDirPath)) {
                    throw new IOException("Zip entry 路径不合法: " + entry.getName());
                }

                if (entry.isDirectory()) {
                    newFile.mkdirs();
                } else {
                    File parent = newFile.getParentFile();
                    if (parent != null && !parent.exists()) {
                        parent.mkdirs();
                    }
                    try (FileOutputStream fos = new FileOutputStream(newFile)) {
                        int len;
                        while ((len = zis.read(buffer)) > 0) {
                            fos.write(buffer, 0, len);
                        }
                    }
                }
                zis.closeEntry();
            }
        }
    }

    private List<File> findFilesByExtension(File dir, String extension) {
        List<File> result = new ArrayList<>();
        File[] files = dir.listFiles();
        if (files == null) {
            return result;
        }
        for (File f : files) {
            if (f.isDirectory()) {
                result.addAll(findFilesByExtension(f, extension));
            } else if (f.getName().toLowerCase().endsWith(extension.toLowerCase())) {
                result.add(f);
            }
        }
        return result;
    }

    private String inferSourceAppKey(File sqlFile, File tempDir) {
        String name = sqlFile.getName();
        if (name.endsWith(".sql")) {
            name = name.substring(0, name.length() - 4);
        }
        if (name.startsWith("db_")) {
            name = name.substring(3);
        }
        if (name.matches("^[a-z0-9]{6}$")) {
            return name;
        }

        try {
            String content = Files.readString(sqlFile.toPath(), StandardCharsets.UTF_8);
            Pattern pattern = Pattern.compile("/(?:modules|app)/([a-z0-9]{6})/");
            Matcher matcher = pattern.matcher(content);
            if (matcher.find()) {
                return matcher.group(1);
            }
            Pattern dbPattern = Pattern.compile("`?db_([a-z0-9]{6})`?");
            Matcher dbMatcher = dbPattern.matcher(content);
            if (dbMatcher.find()) {
                return dbMatcher.group(1);
            }
        } catch (Exception ignored) {
        }

        File modulesDir = new File(tempDir, "frontend/modules");
        if (modulesDir.exists() && modulesDir.isDirectory()) {
            File[] subs = modulesDir.listFiles(File::isDirectory);
            if (subs != null && subs.length > 0 && subs[0].getName().matches("^[a-z0-9]{6}$")) {
                return subs[0].getName();
            }
        }
        return null;
    }

    private void copyDirectory(File source, File target) throws IOException {
        if (!source.exists()) {
            return;
        }
        if (source.isDirectory()) {
            if (!target.exists()) {
                target.mkdirs();
            }
            String[] children = source.list();
            if (children != null) {
                for (String child : children) {
                    copyDirectory(new File(source, child), new File(target, child));
                }
            }
        } else {
            File parent = target.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            Files.copy(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void deleteDirectoryQuietly(File dir) {
        if (dir == null || !dir.exists()) {
            return;
        }
        if (dir.isDirectory()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File f : files) {
                    deleteDirectoryQuietly(f);
                }
            }
        }
        dir.delete();
    }
}
