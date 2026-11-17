package com.huidiandian.system.service.impl;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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

    @Autowired(required = false)
    private RocketMQTemplate rocketMQTemplate;

    @Value("${huidiandian.mq.topic}")
    private String appTopic;

    @Value("${huidiandian.mq.tag}")
    private String appTag;

    private boolean sysAppTableExists = false;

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
        // 1. 如果 appKey 为空，则自动在后端生成
        if (sysApp.getAppKey() == null || sysApp.getAppKey().trim().isEmpty()) {
            sysApp.setAppKey(generateUniqueAppKey());
        }
        sysApp.setAppId(Snowflake.getInstance().nextId());
        sysApp.setOwnerId(SecurityUtils.getUserId());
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
        if (!SecurityUtils.isAdmin(currentUserId) && !currentUserId.equals(sourceApp.getOwnerId())) {
            throw new ServiceException("无权复制该应用");
        }

        String username = SecurityUtils.getUsername();
        SysApp targetApp = new SysApp();
        targetApp.setAppId(Snowflake.getInstance().nextId());
        targetApp.setAppKey(generateUniqueAppKey());
        targetApp.setAppName(targetAppName.trim());
        targetApp.setDbUrl(getBaseUrl(masterDbUrl) + "db_" + targetApp.getAppKey()
                + "?useUnicode=true&characterEncoding=UTF-8&zeroDateTimeBehavior=convertToNull"
                + "&useSSL=true&serverTimezone=GMT%2B8&allowMultiQueries=true");
        targetApp.setDbUsername(masterDbUsername);
        targetApp.setDbPassword(masterDbPassword);
        targetApp.setFrontendUrl(sourceApp.getFrontendUrl());
        targetApp.setIsIndependentPrompt(sourceApp.getIsIndependentPrompt());
        targetApp.setIndustryField(sourceApp.getIndustryField());
        targetApp.setOwnerId(currentUserId);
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
            log.info("RocketMQ 未启用，执行同步应用初始化: {}", appKey);
            new Thread(() -> initAppDatabase(sysApp)).start();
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
                    new Thread(task).start();
                }
            });
        } else {
            new Thread(task).start();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteSysAppByAppIds(Long[] appIds) {
        // 调用 Mapper 进行逻辑删除（update del_flag = '2'）
        int rows = sysAppMapper.deleteSysAppByAppIds(appIds);
        if (rows > 0) {
            resetAppCache();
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
