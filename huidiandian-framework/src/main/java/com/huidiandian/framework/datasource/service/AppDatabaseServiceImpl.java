package com.huidiandian.framework.datasource.service;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.util.StreamUtils;

import com.alibaba.druid.pool.DruidDataSource;
import com.huidiandian.framework.datasource.DynamicDataSource;
import com.huidiandian.system.service.IAppDatabaseService;
import org.springframework.core.io.InputStreamResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import com.huidiandian.system.domain.SysApp;
import com.huidiandian.system.mapper.SysAppMapper;
import com.huidiandian.common.utils.StringUtils;

/**
 * 子应用数据库核心管理实现类
 * 包含物理建库、脚本初始化、运行时动态挂载等核心逻辑
 * 位于 framework 模块以解决依赖问题
 *
 * @author huidiandian
 */
@Service
public class AppDatabaseServiceImpl implements IAppDatabaseService {
    private static final Logger log = LoggerFactory.getLogger(AppDatabaseServiceImpl.class);

    // SQL 文件内容缓存：避免每次初始化新应用时重复读取文件导致的磁盘 IO 开销
    private static final ConcurrentHashMap<String, String> SQL_STRING_CACHE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, byte[]> SQL_BYTE_CACHE = new ConcurrentHashMap<>();

    // 全局防并发建库锁，采用公平锁机制让并发请求排队，防止大量 DDL 和 IO 操作瞬间压垮 MySQL 与 JVM
    private static final ReentrantLock PROVISION_LOCK = new ReentrantLock(true);

    // 数据库可用性检测缓存：避免启动预热、定时任务等高频调用反复查询 information_schema
    private static final long DB_AVAILABILITY_CACHE_MILLIS = 60_000L;
    private final ConcurrentHashMap<String, Boolean> dbAvailabilityCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> dbAvailabilityCheckedAt = new ConcurrentHashMap<>();

    @Autowired
    private DynamicDataSource dynamicDataSource;

    @Autowired
    private SysAppMapper sysAppMapper;

    @Autowired
    private ResourceLoader resourceLoader;

    // 获取当前主库的一些基本配置（例如 host, port, username, pwd），用于连接 mysql 服务器执行 CREATE DATABASE
    // 假设这些值在 application.yml 中配置，或者直接通过传递的参数获取
    @Value("${spring.datasource.druid.master.url}")
    private String masterDbUrl;

    @Value("${spring.datasource.druid.master.username}")
    private String masterDbUsername;

    @Value("${spring.datasource.druid.master.password}")
    private String masterDbPassword;

    @Value("${huidiandian.mysqlHost:localhost}")
    private String confMysqlHost;

    @Value("${huidiandian.mysqlPort:3306}")
    private String confMysqlPort;

    /**
     * 从 masterDbUrl 动态提取 MySQL 服务端基础连接串（如 jdbc:mysql://192.168.1.4:3306/）
     * 消除集群与分离部署下配置分裂导致的连接错误
     */
    private String getBaseJdbcUrl() {
        if (StringUtils.isEmpty(masterDbUrl)) {
            throw new IllegalStateException("主数据源 masterDbUrl 未配置");
        }
        int protoIndex = masterDbUrl.indexOf("//");
        if (protoIndex == -1) {
            return masterDbUrl.endsWith("/") ? masterDbUrl : masterDbUrl + "/";
        }
        int slashIndex = masterDbUrl.indexOf("/", protoIndex + 2);
        if (slashIndex > -1) {
            return masterDbUrl.substring(0, slashIndex + 1);
        }
        return masterDbUrl.endsWith("/") ? masterDbUrl : masterDbUrl + "/";
    }

    /**
     * 核心方法：构建子应用数据库并挂载
     *
     * @param appKey      子应用标识（例如 app_a），将作为数据库名
     * @param appName     子应用名称
     * @param initSqlPath 初始化脚本路径(例如 sql/init.sql 或 classpath:sql/init.sql)
     */
    @Override
    public void createAndMountAppDatabase(String appKey, String appName, String initSqlPath) throws Exception {
        // 采用显式锁进行排队：由于创建物理库+大量SQL写入+初始化Druid是极其繁重的操作，
        // 多个同时进入极易造成 JVM 内存打满、Druid 线程竞争等待，以及 MySQL 层面的元数据锁（MDL）冲突。
        PROVISION_LOCK.lock();
        try {
            // 1. 获取 MySQL 服务器的基础连接信息（统一从 masterDbUrl 提取，确保集群与主库代理一致）
            String baseUrl = getBaseJdbcUrl();
            String dbName = "db_" + appKey;

            // 2. 通过 JDBC 原生方式连接数据库，执行 CREATE DATABASE
            try (Connection conn = DriverManager.getConnection(baseUrl, masterDbUsername, masterDbPassword);
                    Statement stmt = conn.createStatement()) {
                log.info("开始为微应用 {} 创建物理数据库 {}...", appKey, dbName);
                // 使用 MySQL 5.7/8.0 都支持的排序规则，避免低版本实例报 Unknown collation
                stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + dbName
                        + "` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;");
                log.info("物理数据库 {} 创建成功！", dbName);
            }

            // 3. 构建该子引用的专属 URL（统一使用 utf8mb4 规范）
            String newDbUrl = baseUrl + dbName
                    + "?useUnicode=true&characterEncoding=UTF-8&zeroDateTimeBehavior=convertToNull&useSSL=true&serverTimezone=GMT%2B8&allowMultiQueries=true";

            // 4. 构建新的 DruidDataSource
            // 优化：在此阶段将 initialSize 设置较小，避免建立太多空闲连接阻塞初始化流程，后续按需自增
            DruidDataSource dataSource = new DruidDataSource();
            dataSource.setUrl(newDbUrl);
            dataSource.setUsername(masterDbUsername);
            dataSource.setPassword(masterDbPassword);
            dataSource.setInitialSize(2); // 由 5 改为 2
            dataSource.setMaxActive(20);
            dataSource.setMinIdle(2); // 保持和 initialSize 一致
            dataSource.setMaxWait(60000);

            // 5. 初始化 DataSource 并在数据库中执行 init.sql 脚本
            log.info("正在初始化微应用 {} 的连接池...", appKey);
            dataSource.init();

            log.info("开始执行数据库 {} 的初始化脚本: {}...", dbName, initSqlPath);
            Resource sqlResource = resourceLoader.getResource(initSqlPath);
            if (!sqlResource.exists()) {
                dataSource.close();
                throw new java.io.FileNotFoundException("初始化脚本不存在: " + initSqlPath);
            }

            try (Connection initConn = dataSource.getConnection()) {
                // 极致优化：利用 allowMultiQueries=true，将整个脚本作为一条字符串发送，极大减少网络开销
                // 并发优化：使用 computeIfAbsent 防止高并发瞬间缓存击穿导致大量线程同时去读取本地文件并生成巨大 String 对象（内存爆满/进程假死）
                String initSqlStr = SQL_STRING_CACHE.computeIfAbsent(initSqlPath, path -> {
                    try {
                        Resource res = resourceLoader.getResource(path);
                        try (InputStream is = res.getInputStream()) {
                            String rawSql = StreamUtils.copyToString(is, StandardCharsets.UTF_8);
                            return "SET NAMES utf8mb4;\nSET FOREIGN_KEY_CHECKS = 0;\nSET UNIQUE_CHECKS = 0;\nSET AUTOCOMMIT = 0;\n"
                                    + rawSql
                                    + "\nCOMMIT;\nSET AUTOCOMMIT = 1;\nSET UNIQUE_CHECKS = 1;\nSET FOREIGN_KEY_CHECKS = 1;\n";
                        }
                    } catch (Exception ex) {
                        throw new RuntimeException("读取初始化 SQL 文件失败: " + path, ex);
                    }
                });

                try (Statement sqlStmt = initConn.createStatement()) {
                    // 执行这整段 SQL
                    sqlStmt.execute(initSqlStr);
                } catch (Exception nativeEx) {
                    log.warn("原生 API 批量执行脚本失败 ([{}]), 正在切入 Spring ScriptUtils 逐行执行防御逻辑...", nativeEx.getMessage());
                    // 后备方案降级：应对带客户端特殊指令(如 DELIMITER) 原生执行不支持的情况，引入 byte[] 级别缓存避免磁盘IO
                    byte[] sqlBytes = SQL_BYTE_CACHE.computeIfAbsent(initSqlPath, path -> {
                        try {
                            Resource res = resourceLoader.getResource(path);
                            try (InputStream is = res.getInputStream()) {
                                return StreamUtils.copyToByteArray(is);
                            }
                        } catch (Exception ex) {
                            throw new RuntimeException("读取初始化 fallback byte 失败: " + path, ex);
                        }
                    });
                    try (ByteArrayInputStream is = new ByteArrayInputStream(sqlBytes)) {
                        ScriptUtils.executeSqlScript(initConn, new InputStreamResource(is));
                    }
                }
                log.info("数据库 {} 初始化脚本执行完毕！", dbName);
            } catch (Exception e) {
                log.error("执行数据库初始化过程发生致命异常：", e);
                dataSource.close();
                throw new RuntimeException("初始化脚本执行失败: " + e.getMessage(), e);
            }

            // 6. 挂载到动态数据源的 TargetDataSources 中
            log.info("正在将数据库 {} 挂载到动态数据源配置池中...", appKey);
            dynamicDataSource.addDataSource(appKey, dataSource);
            markDatabaseAvailability(appKey, true);
            log.info("微应用 {} 环境全部拉起完成！", appKey);

        } finally {
            PROVISION_LOCK.unlock();
        }
    }

    @Override
    public void copyAndMountAppDatabase(String sourceAppKey, String targetAppKey) throws Exception {
        validateAppKey(sourceAppKey);
        validateAppKey(targetAppKey);
        if (sourceAppKey.equals(targetAppKey)) {
            throw new IllegalArgumentException("源应用和目标应用不能相同");
        }

        PROVISION_LOCK.lock();
        String sourceDbName = "db_" + sourceAppKey;
        String targetDbName = "db_" + targetAppKey;
        String baseUrl = getBaseJdbcUrl();
        boolean targetDatabaseCreated = false;
        try (Connection serverConnection = DriverManager.getConnection(
                baseUrl, masterDbUsername, masterDbPassword)) {
            if (!databaseExists(serverConnection, sourceDbName)) {
                throw new IllegalStateException("源应用数据库不存在: " + sourceDbName);
            }
            if (databaseExists(serverConnection, targetDbName)) {
                throw new IllegalStateException("目标应用数据库已存在: " + targetDbName);
            }

            try (Statement statement = serverConnection.createStatement()) {
                statement.executeUpdate("CREATE DATABASE `" + targetDbName
                        + "` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci");
                targetDatabaseCreated = true;
            }

            List<String> tableNames = selectObjectNames(serverConnection, sourceDbName, "BASE TABLE");
            List<String> viewNames = selectObjectNames(serverConnection, sourceDbName, "VIEW");
            List<String> triggerNames = selectTriggerNames(serverConnection, sourceDbName);
            copyTableStructures(serverConnection, sourceDbName, targetDbName, tableNames);
            copyTableData(serverConnection, sourceDbName, targetDbName, tableNames);
            copyViews(serverConnection, sourceDbName, targetDbName, viewNames);
            copyTriggers(serverConnection, sourceDbName, targetDbName, triggerNames);

            String targetDbUrl = baseUrl + targetDbName
                    + "?useUnicode=true&characterEncoding=UTF-8&zeroDateTimeBehavior=convertToNull"
                    + "&useSSL=true&serverTimezone=GMT%2B8&allowMultiQueries=true";
            DruidDataSource dataSource = buildDataSource(targetDbUrl);
            dynamicDataSource.addDataSource(targetAppKey, dataSource);
            markDatabaseAvailability(targetAppKey, true);
            log.info("应用数据库复制完成并已挂载数据源: {} -> {}", sourceDbName, targetDbName);
        } catch (Exception e) {
            if (targetDatabaseCreated) {
                try (Connection cleanupConnection = DriverManager.getConnection(
                        baseUrl, masterDbUsername, masterDbPassword);
                     Statement cleanupStatement = cleanupConnection.createStatement()) {
                    cleanupStatement.executeUpdate("DROP DATABASE IF EXISTS `" + targetDbName + "`");
                } catch (Exception cleanupException) {
                    log.error("清理复制失败的目标数据库 [{}] 失败", targetDbName, cleanupException);
                }
            }
            throw e;
        } finally {
            PROVISION_LOCK.unlock();
        }
    }

    private boolean databaseExists(Connection connection, String databaseName) throws Exception {
        String sql = "SELECT COUNT(*) FROM information_schema.SCHEMATA WHERE SCHEMA_NAME = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, databaseName);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() && resultSet.getInt(1) > 0;
            }
        }
    }

    private List<String> selectObjectNames(
            Connection connection, String databaseName, String tableType) throws Exception {
        String sql = "SELECT TABLE_NAME FROM information_schema.TABLES "
                + "WHERE TABLE_SCHEMA = ? AND TABLE_TYPE = ? ORDER BY TABLE_NAME";
        List<String> names = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, databaseName);
            statement.setString(2, tableType);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    names.add(resultSet.getString(1));
                }
            }
        }
        return names;
    }

    private List<String> selectTriggerNames(Connection connection, String databaseName) throws Exception {
        String sql = "SELECT TRIGGER_NAME FROM information_schema.TRIGGERS "
                + "WHERE TRIGGER_SCHEMA = ? ORDER BY TRIGGER_NAME";
        List<String> names = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, databaseName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    names.add(resultSet.getString(1));
                }
            }
        }
        return names;
    }

    private void copyTableStructures(
            Connection connection,
            String sourceDbName,
            String targetDbName,
            List<String> tableNames) throws Exception {
        String targetDbUrl = getBaseJdbcUrl() + targetDbName;
        try (Connection targetConnection = DriverManager.getConnection(
                targetDbUrl, masterDbUsername, masterDbPassword);
             Statement targetStatement = targetConnection.createStatement()) {
            targetStatement.execute("SET FOREIGN_KEY_CHECKS = 0");
            for (String tableName : tableNames) {
                try (Statement sourceStatement = connection.createStatement();
                     ResultSet resultSet = sourceStatement.executeQuery(
                             "SHOW CREATE TABLE `" + sourceDbName + "`.`" + tableName + "`")) {
                    if (resultSet.next()) {
                        String createTableSql = resultSet.getString("Create Table")
                                .replace("`" + sourceDbName + "`.", "`" + targetDbName + "`.");
                        targetStatement.execute(createTableSql);
                    }
                }
            }
        }
    }

    private void copyTableData(
            Connection connection,
            String sourceDbName,
            String targetDbName,
            List<String> tableNames) throws Exception {
        connection.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
        connection.setAutoCommit(false);
        try (Statement statement = connection.createStatement()) {
            statement.execute("SET FOREIGN_KEY_CHECKS = 0");
            statement.execute("SET UNIQUE_CHECKS = 0");
            for (String tableName : tableNames) {
                String columnList = selectInsertableColumnList(connection, sourceDbName, tableName);
                if (!columnList.isEmpty()) {
                    statement.executeUpdate("INSERT INTO `" + targetDbName + "`.`" + tableName
                            + "` (" + columnList + ") SELECT " + columnList
                            + " FROM `" + sourceDbName + "`.`" + tableName + "`");
                }
            }
            connection.commit();
        } catch (Exception e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    private String selectInsertableColumnList(
            Connection connection, String databaseName, String tableName) throws Exception {
        String sql = "SELECT COLUMN_NAME FROM information_schema.COLUMNS "
                + "WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ? "
                + "AND (GENERATION_EXPRESSION IS NULL OR GENERATION_EXPRESSION = '') "
                + "ORDER BY ORDINAL_POSITION";
        List<String> columnNames = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, databaseName);
            statement.setString(2, tableName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    columnNames.add("`" + resultSet.getString(1).replace("`", "``") + "`");
                }
            }
        }
        return String.join(", ", columnNames);
    }

    private void copyViews(
            Connection connection,
            String sourceDbName,
            String targetDbName,
            List<String> viewNames) throws Exception {
        String targetDbUrl = getBaseJdbcUrl() + targetDbName;
        try (Connection targetConnection = DriverManager.getConnection(
                targetDbUrl, masterDbUsername, masterDbPassword);
             Statement targetStatement = targetConnection.createStatement()) {
            for (String viewName : viewNames) {
                try (Statement sourceStatement = connection.createStatement();
                     ResultSet resultSet = sourceStatement.executeQuery(
                             "SHOW CREATE VIEW `" + sourceDbName + "`.`" + viewName + "`")) {
                    if (resultSet.next()) {
                        String createViewSql = resultSet.getString("Create View")
                                .replace("`" + sourceDbName + "`.", "`" + targetDbName + "`.");
                        targetStatement.execute(createViewSql);
                    }
                }
            }
        }
    }

    private void copyTriggers(
            Connection connection,
            String sourceDbName,
            String targetDbName,
            List<String> triggerNames) throws Exception {
        String targetDbUrl = getBaseJdbcUrl() + targetDbName;
        try (Connection targetConnection = DriverManager.getConnection(
                targetDbUrl, masterDbUsername, masterDbPassword);
             Statement targetStatement = targetConnection.createStatement()) {
            for (String triggerName : triggerNames) {
                try (Statement sourceStatement = connection.createStatement();
                     ResultSet resultSet = sourceStatement.executeQuery(
                             "SHOW CREATE TRIGGER `" + sourceDbName + "`.`" + triggerName + "`")) {
                    if (resultSet.next()) {
                        String createTriggerSql = resultSet.getString("SQL Original Statement")
                                .replace("`" + sourceDbName + "`.", "`" + targetDbName + "`.");
                        targetStatement.execute(createTriggerSql);
                    }
                }
            }
        }
    }

    private DruidDataSource buildDataSource(String url) throws Exception {
        DruidDataSource dataSource = new DruidDataSource();
        dataSource.setUrl(url);
        dataSource.setUsername(masterDbUsername);
        dataSource.setPassword(masterDbPassword);
        dataSource.setInitialSize(1);
        dataSource.setMaxActive(20);
        dataSource.setMinIdle(1);
        dataSource.setMaxWait(60000);
        dataSource.init();
        return dataSource;
    }

    private void validateAppKey(String appKey) {
        if (StringUtils.isEmpty(appKey) || !appKey.matches("[a-zA-Z0-9_-]+")) {
            throw new IllegalArgumentException("应用标识不合法");
        }
    }

    /**
     * 清理应用物理数据库、卸载数据源上下文
     *
     * @param appKey 子应用标识
     */
    @Override
    public void dropAppDatabase(String appKey) throws Exception {
        log.info("准备清理微应用 {} 的物理环境...", appKey);

        // 1. 先卸载从库数据源（若存在），再卸载主库
        String slaveKey = appKey + "_slave";
        if (dynamicDataSource.containsDataSource(slaveKey)) {
            dynamicDataSource.removeDataSource(slaveKey);
            log.info("已从系统上下文动态卸载微应用 [{}] 从库数据源", appKey);
        }

        // 2. 从系统动态数据源中卸载该子系统的主数据源
        if (dynamicDataSource.containsDataSource(appKey)) {
            dynamicDataSource.removeDataSource(appKey);
            log.info("已从系统上下文动态卸载微应用 {} 数据源", appKey);
        }

        // 2. 物理删除 MySQL 库
        String baseUrl = getBaseJdbcUrl();
        String dbName = "db_" + appKey;

        try (Connection conn = DriverManager.getConnection(baseUrl, masterDbUsername, masterDbPassword);
                Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("DROP DATABASE IF EXISTS `" + dbName + "`;");
            markDatabaseAvailability(appKey, false);
            log.info("物理数据库 {} 已被成功删除！", dbName);
        } catch (Exception e) {
            log.error("删除微应用 {} 物理数据库 {} 时发生异常：", appKey, dbName, e);
            throw e;
        }
    }

    @Override
    public void loadAllAppDatasources() {
        log.info("开始预加载子应用动态数据源...");
        
        // 探测 sys_app 表是否存在，若不存在则跳过加载，防止子应用数据库环境报错导致启动失败
        try (Connection conn = DriverManager.getConnection(masterDbUrl, masterDbUsername, masterDbPassword);
             Statement stmt = conn.createStatement()) {
            stmt.executeQuery("SELECT 1 FROM sys_app LIMIT 1");
        } catch (Exception e) {
            log.warn("[多应用] 监测到当前数据库中不存在 sys_app 表，跳过预加载子应用数据源");
            return;
        }

        List<SysApp> apps = sysAppMapper.selectSysAppList(new SysApp());
        int count = 0;
        List<String> skippedApps = new ArrayList<>();
        for (SysApp app : apps) {
            // 只有状态为正常(1)且 URL 不为空的应用才参与同步加载
            if ("1".equals(app.getStatus()) && StringUtils.isNotEmpty(app.getDbUrl())) {
                // 数据库不存在或不可连接时跳过挂载，避免后续预热/定时任务反复报错
                if (!isAppDatabaseAvailable(app)) {
                    skippedApps.add(app.getAppKey());
                    continue;
                }
                try {
                    // 如果已经手动挂载过（或在并发环境下），则跳过
                    if (dynamicDataSource.containsDataSource(app.getAppKey())) {
                        continue;
                    }

                    DruidDataSource dataSource = new DruidDataSource();
                    dataSource.setUrl(app.getDbUrl());
                    dataSource.setUsername(masterDbUsername); // 子应用目前共用主库账号
                    dataSource.setPassword(masterDbPassword);
                    // 极致优化：启动时不立即创建大量连接，设为 1，按需增加
                    dataSource.setInitialSize(1);
                    dataSource.setMaxActive(20);
                    dataSource.setMinIdle(1);
                    dataSource.setMaxWait(5000);
                dataSource.setTimeBetweenConnectErrorMillis(60000);
                dataSource.setBreakAfterAcquireFailure(true);
                dataSource.setConnectionErrorRetryAttempts(1);

                    // 挂载到动态数据源
                    dynamicDataSource.addDataSource(app.getAppKey(), dataSource);
                    count++;

                    // 若配置了从库，同步注册从库连接池
                    if (StringUtils.isNotEmpty(app.getDbSlaveUrl())) {
                        String slaveKey = app.getAppKey() + "_slave";
                        if (!dynamicDataSource.containsDataSource(slaveKey)) {
                            try {
                                DruidDataSource slaveDs = buildSlaveDataSource(app);
                                dynamicDataSource.addDataSource(slaveKey, slaveDs);
                                log.info("预加载应用 [{}] 从库数据源成功", app.getAppKey());
                            } catch (Exception slaveEx) {
                                log.error("预加载应用 [{}] 从库数据源失败: {}", app.getAppKey(), slaveEx.getMessage());
                            }
                        }
                    }
                } catch (Exception e) {
                    log.error("预加载应用 [{}] 数据源失败: {}", app.getAppKey(), e.getMessage());
                }
            }
        }
        if (!skippedApps.isEmpty()) {
            log.warn("[多应用] 以下应用数据库不存在或不可连接，已跳过数据源预加载: {}", skippedApps);
        }
        log.info("子应用动态数据源预加载完成，共挂载 {} 个数据源", count);
    }

    @Override
    public void loadAppDatasource(SysApp app) {
        if (app == null || StringUtils.isEmpty(app.getAppKey()) || StringUtils.isEmpty(app.getDbUrl())) {
            return;
        }

        String appKey = app.getAppKey();
        if (!isAppDatabaseAvailable(app)) {
            log.warn("[多应用] 应用 [{}] 数据库不存在或不可连接，跳过数据源加载", appKey);
            return;
        }
        try {
            // 1. 加载或挂载主库连接池（若已存在，跳过，保证核心业务不中断）
            if (!dynamicDataSource.containsDataSource(appKey)) {
                DruidDataSource dataSource = new DruidDataSource();
                dataSource.setUrl(app.getDbUrl());
                dataSource.setUsername(masterDbUsername); 
                dataSource.setPassword(masterDbPassword);
                dataSource.setInitialSize(1);
                dataSource.setMaxActive(20);
                dataSource.setMinIdle(1);
                dataSource.setMaxWait(5000);
                dataSource.setTimeBetweenConnectErrorMillis(60000);
                dataSource.setBreakAfterAcquireFailure(true);
                dataSource.setConnectionErrorRetryAttempts(1);

                dynamicDataSource.addDataSource(appKey, dataSource);
                log.info("手动加载应用 [{}] 主库数据源成功", appKey);
            }

            // 2. 动态热重载从库连接池
            String slaveKey = appKey + "_slave";
            // 不管之前有没有，只要配置了新从库，我们就先安全释放旧连接池并热重载
            if (dynamicDataSource.containsDataSource(slaveKey)) {
                log.info("检测到应用 [{}] 的从库连接池已存在，正在安全注销以准备热重载...", appKey);
                dynamicDataSource.removeDataSource(slaveKey); // 内部会自动关闭 DruidDataSource 物理连接
            }

            // 若配置了新的从库，重新初始化并挂载
            if (StringUtils.isNotEmpty(app.getDbSlaveUrl())) {
                try {
                    log.info("正在为应用 [{}] 初始化并热挂载全新的只读从库连接池...", appKey);
                    DruidDataSource slaveDs = buildSlaveDataSource(app);
                    dynamicDataSource.addDataSource(slaveKey, slaveDs);
                    log.info("应用 [{}] 从库数据源热挂载成功", appKey);
                } catch (Exception slaveEx) {
                    log.error("应用 [{}] 从库数据源挂载失败: {}", appKey, slaveEx.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("手动加载应用 [{}] 数据源失败: {}", appKey, e.getMessage());
        }
    }

    /**
     * 构建从库 DruidDataSource
     * 从库用户名/密码若为空则复用主库账号
     */
    private DruidDataSource buildSlaveDataSource(SysApp app) throws Exception {
        DruidDataSource ds = new DruidDataSource();
        ds.setUrl(app.getDbSlaveUrl());
        ds.setUsername(StringUtils.isNotEmpty(app.getDbSlaveUsername())
                ? app.getDbSlaveUsername() : masterDbUsername);
        ds.setPassword(StringUtils.isNotEmpty(app.getDbSlavePassword())
                ? app.getDbSlavePassword() : masterDbPassword);
        ds.setInitialSize(1);
        ds.setMaxActive(15);
        ds.setMinIdle(1);
        ds.setMaxWait(10000);
        ds.init();
        return ds;
    }

    @Override
    public boolean isAppDatabaseAvailable(SysApp app) {
        if (app == null || StringUtils.isEmpty(app.getAppKey())) {
            return false;
        }
        String appKey = app.getAppKey();
        long now = System.currentTimeMillis();
        Long checkedAt = dbAvailabilityCheckedAt.get(appKey);
        if (checkedAt != null && now - checkedAt < DB_AVAILABILITY_CACHE_MILLIS) {
            return Boolean.TRUE.equals(dbAvailabilityCache.get(appKey));
        }
        String databaseName = resolveDatabaseName(app);
        boolean available = databaseExistsByName(databaseName);
        dbAvailabilityCache.put(appKey, available);
        dbAvailabilityCheckedAt.put(appKey, now);
        if (!available) {
            log.debug("[多应用] 应用 [{}] 的物理数据库 [{}] 不存在或不可连接", appKey, databaseName);
        }
        return available;
    }

    /**
     * 从应用 dbUrl 中解析数据库名，解析失败时回退到 db_{appKey} 约定
     */
    private String resolveDatabaseName(SysApp app) {
        String dbUrl = app.getDbUrl();
        if (StringUtils.isNotEmpty(dbUrl)) {
            int protocolIndex = dbUrl.indexOf("//");
            int slashIndex = protocolIndex > -1 ? dbUrl.indexOf('/', protocolIndex + 2) : -1;
            if (slashIndex > -1) {
                String dbName = dbUrl.substring(slashIndex + 1);
                int paramIndex = dbName.indexOf('?');
                if (paramIndex > -1) {
                    dbName = dbName.substring(0, paramIndex);
                }
                if (StringUtils.isNotEmpty(dbName)) {
                    return dbName;
                }
            }
        }
        return StringUtils.isEmpty(app.getAppKey()) ? null : "db_" + app.getAppKey();
    }

    private boolean databaseExistsByName(String databaseName) {
        if (StringUtils.isEmpty(databaseName)) {
            return false;
        }
        try (Connection conn = DriverManager.getConnection(getBaseJdbcUrl(), masterDbUsername, masterDbPassword);
             PreparedStatement statement = conn.prepareStatement(
                     "SELECT COUNT(*) FROM information_schema.SCHEMATA WHERE SCHEMA_NAME = ?")) {
            statement.setString(1, databaseName);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() && resultSet.getInt(1) > 0;
            }
        } catch (Exception e) {
            log.warn("[多应用] 检测数据库 [{}] 可用性失败: {}", databaseName, e.getMessage());
            return false;
        }
    }

    private void markDatabaseAvailability(String appKey, boolean available) {
        if (StringUtils.isEmpty(appKey)) {
            return;
        }
        dbAvailabilityCache.put(appKey, available);
        dbAvailabilityCheckedAt.put(appKey, System.currentTimeMillis());
    }
}
