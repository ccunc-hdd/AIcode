package com.huidiandian.lowcode.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.huidiandian.common.config.Config;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.*;
import com.huidiandian.lowcode.mapper.*;
import com.huidiandian.lowcode.domain.event.SuitePublishedEvent;
import com.huidiandian.lowcode.service.ISysSuiteService;
import com.huidiandian.lowcode.validator.SuitePackValidator;
import org.springframework.context.ApplicationEventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * 应用套件生命周期及核心管理服务实现类
 * 遵守《阿里巴巴 Java 开发手册》规范，实现了无损升级保护、级联强校验和多租户内存缓存隔离
 */
@Service
public class SysSuiteServiceImpl implements ISysSuiteService, InitializingBean {

    private static final Logger log = LoggerFactory.getLogger(SysSuiteServiceImpl.class);

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Autowired
    private SysSuiteMapper sysSuiteMapper;

    @Autowired
    private SysSuiteVersionMapper sysSuiteVersionMapper;

    @Autowired
    private SysSuiteSubAppMapper sysSuiteSubAppMapper;

    @Autowired
    private SysSuiteAllowedAppsMapper sysSuiteAllowedAppsMapper;

    @Autowired
    private SuitePackValidator suitePackValidator;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override
    public void afterPropertiesSet() throws Exception {
        initTables();
    }

    /**
     * 自动初始化套件管理所需的数据库表结构与菜单配置
     */
    private void initTables() {
        try {
            // 1. 检查并创建新表
            checkAndCreateTable("sys_suite", 
                "CREATE TABLE `sys_suite` (\n" +
                "  `id` bigint(20) NOT NULL COMMENT '套件ID，雪花ID',\n" +
                "  `suite_code` varchar(64) NOT NULL COMMENT '套件唯一编码',\n" +
                "  `suite_name` varchar(128) NOT NULL COMMENT '套件名称',\n" +
                "  `suite_type` char(1) DEFAULT '0' COMMENT '套件类型：0混合型',\n" +
                "  `description` varchar(512) DEFAULT NULL COMMENT '套件描述',\n" +
                "  `icon` varchar(255) DEFAULT NULL COMMENT '展示图标',\n" +
                "  `owner_sub_app` varchar(64) DEFAULT NULL COMMENT '最初研发子应用ID',\n" +
                "  `visibility` char(1) DEFAULT '0' COMMENT '可见范围：0公开，1私有，2白名单',\n" +
                "  `status` char(1) DEFAULT '0' COMMENT '套件状态：0草稿，1已发布，2下线',\n" +
                "  `del_flag` char(1) DEFAULT '0' COMMENT '删除标识：0正常，2删除',\n" +
                "  `create_by` varchar(64) DEFAULT NULL,\n" +
                "  `create_time` datetime DEFAULT NULL,\n" +
                "  `update_by` varchar(64) DEFAULT NULL,\n" +
                "  `update_time` datetime DEFAULT NULL,\n" +
                "  PRIMARY KEY (`id`),\n" +
                "  UNIQUE KEY `uni_suite_code` (`suite_code`)\n" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='应用套件主表';");

            checkAndCreateTable("sys_suite_version", 
                "CREATE TABLE `sys_suite_version` (\n" +
                "  `id` bigint(20) NOT NULL COMMENT '版本ID，雪花ID',\n" +
                "  `suite_id` bigint(20) NOT NULL COMMENT '关联套件表ID',\n" +
                "  `version_num` varchar(32) NOT NULL COMMENT '版本号',\n" +
                "  `front_package_path` varchar(512) DEFAULT NULL COMMENT '前端Vue源码包存储路径',\n" +
                "  `db_script_path` varchar(512) NOT NULL COMMENT '数据库SQL脚本存储路径',\n" +
                "  `metadata_path` varchar(512) DEFAULT NULL COMMENT '低代码元数据大JSON文件存储路径',\n" +
                "  `suite_metadata` varchar(2048) DEFAULT NULL COMMENT '轻量结构描述',\n" +
                "  `dependencies` varchar(512) DEFAULT NULL COMMENT '存储依赖的套件编码列表',\n" +
                "  `release_note` varchar(1024) DEFAULT NULL COMMENT '更新日志说明',\n" +
                "  `status` char(1) DEFAULT '0' COMMENT '状态：0正常可用，1已失效',\n" +
                "  `create_by` varchar(64) DEFAULT NULL,\n" +
                "  `create_time` datetime DEFAULT NULL,\n" +
                "  PRIMARY KEY (`id`),\n" +
                "  UNIQUE KEY `uni_suite_ver` (`suite_id`, `version_num`)\n" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='套件版本明细表';");

            checkAndCreateTable("sys_suite_sub_app", 
                "CREATE TABLE `sys_suite_sub_app` (\n" +
                "  `id` bigint(20) NOT NULL COMMENT '安装ID，雪花ID',\n" +
                "  `sub_app_id` varchar(64) NOT NULL COMMENT '子应用唯一标识',\n" +
                "  `suite_id` bigint(20) NOT NULL COMMENT '关联套件ID',\n" +
                "  `current_version` varchar(32) NOT NULL COMMENT '当前正在运行的版本号',\n" +
                "  `install_status` char(1) DEFAULT '0' COMMENT '安装状态：0未安装，1安装中，2已安装，3安装失败',\n" +
                "  `error_message` text DEFAULT NULL COMMENT '物理安装/执行SQL报错时的异常堆栈记录',\n" +
                "  `install_time` datetime DEFAULT NULL,\n" +
                "  `update_time` datetime DEFAULT NULL,\n" +
                "  PRIMARY KEY (`id`),\n" +
                "  UNIQUE KEY `uni_sub_suite` (`sub_app_id`, `suite_id`)\n" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='子应用套件关联安装表';");

            checkAndCreateTable("sys_suite_allowed_apps", 
                "CREATE TABLE `sys_suite_allowed_apps` (\n" +
                "  `id` bigint(20) NOT NULL COMMENT '主键ID，雪花ID',\n" +
                "  `suite_id` bigint(20) NOT NULL COMMENT '关联套件ID',\n" +
                "  `sub_app_id` varchar(64) NOT NULL COMMENT '可见子应用ID',\n" +
                "  PRIMARY KEY (`id`),\n" +
                "  UNIQUE KEY `uni_suite_app` (`suite_id`, `sub_app_id`)\n" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='套件白名单允许访问的子应用表';");

            // 2. 检查并添加 is_customized 字段
            Integer hasColumn = jdbcTemplate.queryForObject(
                "SELECT count(1) FROM information_schema.columns " +
                "WHERE table_schema = database() AND table_name = 'sys_lc_page_source' AND column_name = 'is_customized'",
                Integer.class);
            if (hasColumn == null || hasColumn == 0) {
                log.info("开始增量添加 sys_lc_page_source.is_customized 字段...");
                jdbcTemplate.execute("ALTER TABLE `sys_lc_page_source` ADD COLUMN `is_customized` char(1) DEFAULT '0' " +
                        "COMMENT '是否已被子应用定制：0随套件升级覆盖，1已定制不自动覆盖' AFTER `vue_source` ");
                log.info("增量添加字段成功");
            }

            // 3. 检查并初始化套件管理菜单
            Integer hasMenu = jdbcTemplate.queryForObject(
                "SELECT count(1) FROM sys_menu WHERE id = 2080", Integer.class);
            if (hasMenu == null || hasMenu == 0) {
                log.info("开始初始化应用套件相关系统权限菜单...");
                // 挂载在“低代码”(ID=5)下方，order_num=4
                jdbcTemplate.execute("INSERT INTO `sys_menu` VALUES (2080, '套件管理', 5, 4, 'suiteManage', 'lowCode/suite/manage', NULL, '', 1, 0, 'C', '0', '0', 'lowcode:suite:manage', 'build', 'admin', NOW(), 'admin', NOW(), '应用套件管理后台', '0')");
                jdbcTemplate.execute("INSERT INTO `sys_menu` VALUES (2082, '套件新增', 2080, 1, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:add', '#', 'admin', NOW(), '', NULL, '', '0')");
                jdbcTemplate.execute("INSERT INTO `sys_menu` VALUES (2083, '套件修改', 2080, 2, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:edit', '#', 'admin', NOW(), '', NULL, '', '0')");
                jdbcTemplate.execute("INSERT INTO `sys_menu` VALUES (2084, '套件删除', 2080, 3, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:remove', '#', 'admin', NOW(), '', NULL, '', '0')");
                jdbcTemplate.execute("INSERT INTO `sys_menu` VALUES (2085, '套件发布', 2080, 4, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:publish', '#', 'admin', NOW(), '', NULL, '', '0')");

                jdbcTemplate.execute("INSERT INTO `sys_menu` VALUES (2081, '套件市场', 5, 5, 'suiteMarket', 'lowCode/suite/market', NULL, '', 1, 0, 'C', '0', '0', 'lowcode:suite:market', 'shopping', 'admin', NOW(), 'admin', NOW(), '应用套件市场', '0')");
                jdbcTemplate.execute("INSERT INTO `sys_menu` VALUES (2086, '套件安装', 2081, 1, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:install', '#', 'admin', NOW(), '', NULL, '', '0')");
                jdbcTemplate.execute("INSERT INTO `sys_menu` VALUES (2087, '套件升级', 2081, 2, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:upgrade', '#', 'admin', NOW(), '', NULL, '', '0')");
                jdbcTemplate.execute("INSERT INTO `sys_menu` VALUES (2088, '套件卸载', 2081, 3, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:uninstall', '#', 'admin', NOW(), '', NULL, '', '0')");
                jdbcTemplate.execute("INSERT INTO `sys_menu` VALUES (2089, '功能重构', 2081, 4, '', NULL, NULL, '', 1, 0, 'F', '0', '0', 'lowcode:suite:refactor', '#', 'admin', NOW(), '', NULL, '', '0')");
                log.info("套件管理菜单初始化成功");
            }
        } catch (Exception e) {
            log.error("自动初始化套件管理数据表或菜单异常: {}", e.getMessage(), e);
        }
    }

    private void checkAndCreateTable(String tableName, String createSql) {
        Integer count = jdbcTemplate.queryForObject(
            "SELECT count(1) FROM information_schema.tables WHERE table_schema = database() AND table_name = ?",
            Integer.class, tableName);
        if (count == null || count == 0) {
            log.info("检测到表 [{}] 不存在，开始自动创建...", tableName);
            jdbcTemplate.execute(createSql);
            log.info("表 [{}] 创建成功", tableName);
        }
    }

    @Override
    public SysSuite selectById(Long id) {
        return sysSuiteMapper.selectById(id);
    }

    @Override
    public SysSuite selectByCode(String suiteCode) {
        return sysSuiteMapper.selectByCode(suiteCode);
    }

    @Override
    public List<SysSuite> selectList(SysSuite sysSuite) {
        return sysSuiteMapper.selectList(sysSuite);
    }

    @Override
    public List<SysSuite> selectMarketList(String subAppId, String suiteName, String suiteCode) {
        return sysSuiteMapper.selectMarketList(subAppId, suiteName, suiteCode);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysSuiteVersion applyUpload(String suiteCode, String suiteName, String description, String icon,
                                       List<String> dependencies, String versionNum, String releaseNote,
                                       List<Long> modelTableIds) {
        if (suiteCode == null || suiteCode.trim().isEmpty()) {
            throw new ServiceException("套件编码不能为空");
        }
        if (modelTableIds == null || modelTableIds.isEmpty()) {
            throw new ServiceException("打包套件必须包含至少一个低代码模型");
        }

        log.info("开始对应用套件 [{}] 进行打包自检，版本: {}", suiteCode, versionNum);

        // 1. 级联拉取元数据
        List<SysLcModelTable> modelTables = new ArrayList<>();
        List<SysLcModelColumn> columns = new ArrayList<>();
        List<SysLcPageSource> pages = new ArrayList<>();
        List<SysLcPageRegistry> registries = new ArrayList<>();
        List<SysLcDataService> dataServices = new ArrayList<>();

        for (Long tableId : modelTableIds) {
            Map<String, Object> tableMap = jdbcTemplate.queryForMap("SELECT * FROM sys_lc_model_table WHERE id = ?", tableId);
            SysLcModelTable table = mapToEntity(tableMap, SysLcModelTable.class);
            modelTables.add(table);

            List<Map<String, Object>> colList = jdbcTemplate.queryForList("SELECT * FROM sys_lc_model_column WHERE table_id = ?", tableId);
            for (Map<String, Object> cMap : colList) {
                columns.add(mapToEntity(cMap, SysLcModelColumn.class));
            }

            List<Map<String, Object>> pList = jdbcTemplate.queryForList("SELECT * FROM sys_lc_page_source WHERE model_id = ?", tableId);
            for (Map<String, Object> pMap : pList) {
                pages.add(mapToEntity(pMap, SysLcPageSource.class));
            }

            List<Map<String, Object>> rList = jdbcTemplate.queryForList("SELECT * FROM sys_lc_page_registry WHERE model_id = ?", tableId);
            for (Map<String, Object> rMap : rList) {
                registries.add(mapToEntity(rMap, SysLcPageRegistry.class));
            }

            List<Map<String, Object>> dsList = jdbcTemplate.queryForList("SELECT * FROM sys_lc_data_service WHERE model_id = ?", tableId);
            for (Map<String, Object> dsMap : dsList) {
                dataServices.add(mapToEntity(dsMap, SysLcDataService.class));
            }
        }

        // 2. 调用打包强校验引擎
        suitePackValidator.validatePackScope(suiteCode, dependencies, modelTables, columns, dataServices);

        // 3. 构建元数据大 JSON
        Map<String, Object> bigMetadata = new HashMap<>();
        bigMetadata.put("sys_lc_model_table", jdbcTemplate.queryForList("SELECT * FROM sys_lc_model_table WHERE id IN (" + listToCsv(modelTableIds) + ")"));
        bigMetadata.put("sys_lc_model_column", jdbcTemplate.queryForList("SELECT * FROM sys_lc_model_column WHERE table_id IN (" + listToCsv(modelTableIds) + ")"));
        bigMetadata.put("sys_lc_page_source", jdbcTemplate.queryForList("SELECT * FROM sys_lc_page_source WHERE model_id IN (" + listToCsv(modelTableIds) + ")"));
        bigMetadata.put("sys_lc_page_registry", jdbcTemplate.queryForList("SELECT * FROM sys_lc_page_registry WHERE model_id IN (" + listToCsv(modelTableIds) + ")"));
        bigMetadata.put("sys_lc_data_service", jdbcTemplate.queryForList("SELECT * FROM sys_lc_data_service WHERE model_id IN (" + listToCsv(modelTableIds) + ")"));

        // 级联查询树分类
        List<Map<String, Object>> categoryTrees = jdbcTemplate.queryForList(
                "SELECT * FROM sys_category_tree WHERE category_type LIKE ?", "lc_" + suiteCode + "_%");
        bigMetadata.put("sys_category_tree", categoryTrees);

        // 4. 将大 JSON 保存为物理文件
        String uploadPath = Config.getUploadPath();
        File metaDir = new File(uploadPath + File.separator + "suite" + File.separator + "metadata");
        if (!metaDir.exists()) {
            metaDir.mkdirs();
        }
        String metaFilename = suiteCode + "_" + versionNum + "_metadata.json";
        File metaFile = new File(metaDir, metaFilename);
        try {
            OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValue(metaFile, bigMetadata);
        } catch (IOException e) {
            throw new ServiceException("生成元数据大JSON物理文件失败: " + e.getMessage());
        }

        // 5. 抓取 SHOW CREATE TABLE 生成物理 DDL SQL
        File dbDir = new File(uploadPath + File.separator + "suite" + File.separator + "db");
        if (!dbDir.exists()) {
            dbDir.mkdirs();
        }
        String dbFilename = suiteCode + "_" + versionNum + "_db.sql";
        File dbFile = new File(dbDir, dbFilename);
        StringBuilder ddlBuilder = new StringBuilder();
        ddlBuilder.append("-- 应用套件物理建表脚本: ").append(suiteCode).append(" v").append(versionNum).append("\n\n");
        for (SysLcModelTable table : modelTables) {
            try {
                Map<String, Object> createMap = jdbcTemplate.queryForMap("SHOW CREATE TABLE `" + table.getTableName() + "`");
                String createSql = (String) createMap.get("Create Table");
                // 将 CREATE TABLE 替换为 CREATE TABLE IF NOT EXISTS 以保证幂等性
                createSql = createSql.replace("CREATE TABLE", "CREATE TABLE IF NOT EXISTS");
                ddlBuilder.append(createSql).append(";\n\n");
            } catch (Exception e) {
                log.warn("获取表 [{}] 建表 DDL 失败, 使用降级建表逻辑: {}", table.getTableName(), e.getMessage());
                ddlBuilder.append("CREATE TABLE IF NOT EXISTS `").append(table.getTableName()).append("` (\n")
                        .append("  `id` BIGINT NOT NULL PRIMARY KEY,\n")
                        .append("  `del_flag` CHAR(1) DEFAULT '0'\n")
                        .append(") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;\n\n");
            }
        }
        try {
            Files.write(dbFile.toPath(), ddlBuilder.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new ServiceException("生成物理建表 DDL 文件失败: " + e.getMessage());
        }

        // 6. 保存套件元数据记录
        SysSuite suite = sysSuiteMapper.selectByCode(suiteCode);
        boolean isNewSuite = (suite == null);
        if (isNewSuite) {
            suite = new SysSuite();
            suite.setId(IdUtils.getSnowflakeId());
            suite.setSuiteCode(suiteCode);
            suite.setSuiteName(suiteName);
            suite.setDescription(description);
            suite.setIcon(icon);
            suite.setOwnerSubApp(SecurityUtils.getLoginUser() != null ? SecurityUtils.getLoginUser().getAppId() : "main");
            suite.setVisibility("0"); // 默认公开
            suite.setStatus("0"); // 待审核
            suite.setDelFlag("0");
            suite.setCreateBy(SecurityUtils.getUsername());
            suite.setCreateTime(new Date());
            sysSuiteMapper.insert(suite);
        } else {
            suite.setSuiteName(suiteName);
            suite.setDescription(description);
            suite.setIcon(icon);
            suite.setStatus("0"); // 重新打包需要重新审核
            suite.setUpdateBy(SecurityUtils.getUsername());
            suite.setUpdateTime(new Date());
            sysSuiteMapper.update(suite);
        }

        // 插入新版本记录
        SysSuiteVersion ver = sysSuiteVersionMapper.selectBySuiteIdAndVersion(suite.getId(), versionNum);
        if (ver != null) {
            sysSuiteVersionMapper.deleteById(ver.getId());
        }
        ver = new SysSuiteVersion();
        ver.setId(IdUtils.getSnowflakeId());
        ver.setSuiteId(suite.getId());
        ver.setVersionNum(versionNum);
        ver.setFrontPackagePath(null);
        ver.setDbScriptPath("/profile/suite/db/" + dbFilename);
        ver.setMetadataPath("/profile/suite/metadata/" + metaFilename);
        // 轻量描述
        Map<String, Object> briefDesc = new HashMap<>();
        briefDesc.put("modelCount", modelTables.size());
        briefDesc.put("pageCount", pages.size());
        briefDesc.put("dataServiceCount", dataServices.size());
        try {
            ver.setSuiteMetadata(OBJECT_MAPPER.writeValueAsString(briefDesc));
            ver.setDependencies(OBJECT_MAPPER.writeValueAsString(dependencies));
        } catch (Exception e) {
            ver.setSuiteMetadata("{}");
            ver.setDependencies("[]");
        }
        ver.setReleaseNote(releaseNote);
        ver.setStatus("0");
        ver.setCreateBy(SecurityUtils.getUsername());
        ver.setCreateTime(new Date());
        sysSuiteVersionMapper.insert(ver);

        log.info("套件打包上架申请提交成功: {} v{}", suiteCode, versionNum);
        return ver;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publish(Long suiteId) {
        SysSuite suite = sysSuiteMapper.selectById(suiteId);
        if (suite == null) {
            throw new ServiceException("套件不存在");
        }
        // 先置为 '3'（AI 编译中），等 AI 编译完成后改为 '1'（已发布）
        suite.setStatus("3");
        suite.setUpdateTime(new Date());
        sysSuiteMapper.update(suite);
        log.info("套件 [{}] 审核通过，触发 AI 静默编译...", suite.getSuiteCode());
        // 通过事件解耦，避免 lowcode 模块反向依赖 ai 模块
        eventPublisher.publishEvent(new SuitePublishedEvent(this, suiteId));
    }

    @Override
    public void preCheck(String subAppId, Long suiteId, String versionNum) {
        SysSuite suite = sysSuiteMapper.selectById(suiteId);
        SysSuiteVersion ver = sysSuiteVersionMapper.selectBySuiteIdAndVersion(suiteId, versionNum);
        if (suite == null || ver == null) {
            throw new ServiceException("套件或对应版本记录不存在");
        }

        log.info("开始对子应用 [{}] 安装套件 [{}] 执行冲突与依赖前置校验", subAppId, suite.getSuiteCode());

        // 1. 校验物理表名冲突
        try {
            // 解析大JSON获取将要安装的所有物理表名
            String metaPath = ver.getMetadataPath();
            File metaFile = new File(Config.getUploadPath() + metaPath.replace("/profile", ""));
            if (!metaFile.exists()) {
                throw new ServiceException("元数据大JSON文件丢失，无法进行前置校验");
            }
            Map<String, Object> metaData = OBJECT_MAPPER.readValue(metaFile, new TypeReference<Map<String, Object>>() {});
            List<Map<String, Object>> modelTables = (List<Map<String, Object>>) metaData.get("sys_lc_model_table");

            if (modelTables != null) {
                // 切换到目标子数据源
                DynamicDataSourceContextHolder.push(subAppId);
                try {
                    for (Map<String, Object> table : modelTables) {
                        String tableName = (String) table.get("table_name");
                        Integer count = jdbcTemplate.queryForObject(
                            "SELECT count(1) FROM information_schema.tables WHERE table_schema = (SELECT database()) AND table_name = ?",
                            Integer.class, tableName);
                        if (count != null && count > 0) {
                            // 表已经存在，如果是首次安装该套件，则是他人建的冲突表
                            SysSuiteSubApp installRecord = sysSuiteSubAppMapper.selectBySubAppAndSuite(subAppId, suiteId);
                            if (installRecord == null || !"2".equals(installRecord.getInstallStatus())) {
                                throw new ServiceException(String.format("物理冲突！物理表名 [%s] 在子数据源中已存在，不可被覆盖！", tableName));
                            }
                        }
                    }
                } finally {
                    DynamicDataSourceContextHolder.poll();
                }
            }
        } catch (IOException e) {
            throw new ServiceException("解析元数据进行表名校验失败: " + e.getMessage());
        }

        // 2. 校验前置依赖项
        String depsJson = ver.getDependencies();
        if (depsJson != null && !depsJson.trim().isEmpty() && !"[]".equals(depsJson)) {
            try {
                List<String> depCodes = OBJECT_MAPPER.readValue(depsJson, new TypeReference<List<String>>() {});
                for (String depCode : depCodes) {
                    SysSuite depSuite = sysSuiteMapper.selectByCode(depCode);
                    if (depSuite == null) {
                        throw new ServiceException(String.format("缺失依赖！当前系统尚未上架所依赖的 [%s] 套件！", depCode));
                    }
                    SysSuiteSubApp depInstall = sysSuiteSubAppMapper.selectBySubAppAndSuite(subAppId, depSuite.getId());
                    if (depInstall == null || !"2".equals(depInstall.getInstallStatus())) {
                        throw new ServiceException(String.format("依赖未满足！请先安装所依赖的 [%s] 套件！", depSuite.getSuiteName()));
                    }
                }
            } catch (IOException e) {
                throw new ServiceException("解析依赖编码异常: " + e.getMessage());
            }
        }
        log.info("冲突与依赖前置校验成功通过");
    }

    @Override
    public void install(String subAppId, Long suiteId, String versionNum) {
        executeInstallPipeline(subAppId, suiteId, versionNum, false);
    }

    @Override
    public void upgrade(String subAppId, Long suiteId, String versionNum) {
        executeInstallPipeline(subAppId, suiteId, versionNum, true);
    }

    /**
     * 核心物理安装/升级流水线
     * 具备幂等性与软回滚事务管理
     */
    private void executeInstallPipeline(String subAppId, Long suiteId, String versionNum, boolean isUpgrade) {
        SysSuite suite = sysSuiteMapper.selectById(suiteId);
        SysSuiteVersion ver = sysSuiteVersionMapper.selectBySuiteIdAndVersion(suiteId, versionNum);
        if (suite == null || ver == null) {
            throw new ServiceException("套件或对应版本不存在");
        }

        // 1. 获取/生成本地安装关联表记录，更改状态为 '1'（安装中）进行幂等置灰
        SysSuiteSubApp installRecord = sysSuiteSubAppMapper.selectBySubAppAndSuite(subAppId, suiteId);
        if (installRecord == null) {
            installRecord = new SysSuiteSubApp();
            installRecord.setId(IdUtils.getSnowflakeId());
            installRecord.setSubAppId(subAppId);
            installRecord.setSuiteId(suiteId);
            installRecord.setCurrentVersion(versionNum);
            installRecord.setInstallStatus("1"); // 安装中
            sysSuiteSubAppMapper.insert(installRecord);
        } else {
            installRecord.setInstallStatus("1");
            installRecord.setErrorMessage(null);
            sysSuiteSubAppMapper.update(installRecord);
        }

        log.info("启动套件物理安装流水线：AppId: {}, SuiteCode: {}, VersionNum: {}", subAppId, suite.getSuiteCode(), versionNum);

        File frontBakFolder = null;
        File frontTargetFolder = null;
        boolean isSuccess = false;
        String errorMessage = null;

        try {
            // 2. 前置冲突校验
            preCheck(subAppId, suiteId, versionNum);

            // 3. 读取元数据大 JSON
            String metaPath = ver.getMetadataPath();
            File metaFile = new File(Config.getUploadPath() + metaPath.replace("/profile", ""));
            if (!metaFile.exists()) {
                throw new FileNotFoundException("元数据大JSON物理文件丢失");
            }
            Map<String, Object> metaData = OBJECT_MAPPER.readValue(metaFile, new TypeReference<Map<String, Object>>() {});

            // 4. 读取 DDL SQL 脚本并切换数据源在租户下建表
            String dbScriptPath = ver.getDbScriptPath();
            File dbFile = new File(Config.getUploadPath() + dbScriptPath.replace("/profile", ""));
            if (!dbFile.exists()) {
                throw new FileNotFoundException("物理建表DDL文件丢失");
            }
            String ddlSql = new String(Files.readAllBytes(dbFile.toPath()), StandardCharsets.UTF_8);

            log.info("切换数据源至 [{}]，执行物理建表...", subAppId);
            DynamicDataSourceContextHolder.push(subAppId);
            try {
                // 逐条执行 DDL 语句
                String[] sqlStatements = ddlSql.split(";");
                for (String sql : sqlStatements) {
                    if (sql != null && !sql.trim().isEmpty()) {
                        jdbcTemplate.execute(sql.trim());
                    }
                }

                // 5. 导入元数据 (使用 REPLACE INTO 幂等写入)
                log.info("开始在租户下导入套件元数据...");
                
                // 定制化升级保护：如果是升级，先获取当前已被用户定制的页面编码列表
                Set<String> customizedPages = new HashSet<>();
                if (isUpgrade) {
                    List<String> list = jdbcTemplate.query(
                        "SELECT page_code FROM sys_lc_page_source WHERE is_customized = '1'",
                        (rs, rowNum) -> rs.getString("page_code")
                    );
                    customizedPages.addAll(list);
                }

                replaceIntoTable("sys_lc_model_table", (List<Map<String, Object>>) metaData.get("sys_lc_model_table"));
                replaceIntoTable("sys_lc_model_column", (List<Map<String, Object>>) metaData.get("sys_lc_model_column"));
                
                // 页面特殊导入（应用定制保护）
                List<Map<String, Object>> pageSources = (List<Map<String, Object>>) metaData.get("sys_lc_page_source");
                if (pageSources != null) {
                    List<Map<String, Object>> filteredPages = new ArrayList<>();
                    for (Map<String, Object> page : pageSources) {
                        String pageCode = (String) page.get("page_code");
                        if (customizedPages.contains(pageCode)) {
                            log.info("检测到页面 [{}] 已被子应用定制，升级时自动跳过覆盖", pageCode);
                            continue;
                        }
                        filteredPages.add(page);
                    }
                    replaceIntoTable("sys_lc_page_source", filteredPages);
                }

                replaceIntoTable("sys_lc_page_registry", (List<Map<String, Object>>) metaData.get("sys_lc_page_registry"));
                replaceIntoTable("sys_lc_data_service", (List<Map<String, Object>>) metaData.get("sys_lc_data_service"));
                replaceIntoTable("sys_category_tree", (List<Map<String, Object>>) metaData.get("sys_category_tree"));

            } finally {
                DynamicDataSourceContextHolder.poll();
            }

            // 6. 前端物理包复制及覆盖备份
            String zipRelPath = ver.getFrontPackagePath();
            if (zipRelPath != null && !zipRelPath.trim().isEmpty()) {
                File zipFile = new File(Config.getUploadPath() + zipRelPath.replace("/profile", ""));
                if (zipFile.exists()) {
                    // 从 sys_config 中读取前端根路径，如果找不到则使用默认路径
                    String frontendRoot = getFrontendRootPath();
                    frontTargetFolder = new File(frontendRoot + File.separator + suite.getSuiteCode());
                    
                    // 覆盖前重命名原视图文件夹进行时间戳备份
                    if (frontTargetFolder.exists()) {
                        long timestamp = System.currentTimeMillis();
                        frontBakFolder = new File(frontendRoot + File.separator + suite.getSuiteCode() + "_bak_" + timestamp);
                        if (!frontTargetFolder.renameTo(frontBakFolder)) {
                            log.warn("前端原目录备份重命名失败");
                        }
                    }
                    
                    // 解压覆盖
                    frontTargetFolder.mkdirs();
                    try (ZipInputStream zis = new ZipInputStream(new FileInputStream(zipFile))) {
                        unzip(zis, frontTargetFolder);
                    }
                }
            }

            // 7. 清空/刷新对应数据源的菜单、路由及元数据缓存
            refreshCache(subAppId);

            isSuccess = true;
            log.info("套件物理安装成功: {} v{}", suite.getSuiteCode(), versionNum);

        } catch (Exception e) {
            errorMessage = e.getMessage() != null ? e.getMessage() : e.toString();
            log.error("套件物理安装流水线异常！触发软回滚恢复: {}", errorMessage, e);
            
            // 执行软回滚恢复：如果前端复制出错，自动恢复原视图目录备份
            if (frontBakFolder != null && frontBakFolder.exists() && frontTargetFolder != null) {
                try {
                    deleteDirectory(frontTargetFolder);
                    frontBakFolder.renameTo(frontTargetFolder);
                    log.info("前端软回滚：原备份前端视图目录已成功恢复");
                } catch (Exception ex) {
                    log.error("前端回滚恢复失败: {}", ex.getMessage());
                }
            }
        } finally {
            // 8. 更新本地安装状态与时间
            installRecord.setInstallStatus(isSuccess ? "2" : "3");
            if (isSuccess) {
                installRecord.setCurrentVersion(versionNum);
                if (installRecord.getInstallTime() == null) {
                    installRecord.setInstallTime(new Date());
                }
                installRecord.setUpdateTime(new Date());
            } else {
                installRecord.setErrorMessage(errorMessage);
            }
            sysSuiteSubAppMapper.update(installRecord);
            
            // 彻底清理前端原备份目录
            if (isSuccess && frontBakFolder != null && frontBakFolder.exists()) {
                deleteDirectory(frontBakFolder);
            }
        }

        if (!isSuccess) {
            throw new ServiceException("安装套件失败: " + errorMessage);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void uninstall(String subAppId, Long suiteId, boolean isHard) {
        SysSuite suite = sysSuiteMapper.selectById(suiteId);
        SysSuiteSubApp installRecord = sysSuiteSubAppMapper.selectBySubAppAndSuite(subAppId, suiteId);
        if (suite == null || installRecord == null || !"2".equals(installRecord.getInstallStatus())) {
            throw new ServiceException("该套件尚未在此应用安装，无法执行卸载");
        }

        log.info("开始在应用 [{}] 卸载套件 [{}], 模式: {}", subAppId, suite.getSuiteCode(), isHard ? "硬卸载" : "软卸载");

        // 1. 切换到租户执行卸载
        DynamicDataSourceContextHolder.push(subAppId);
        try {
            // 获取该套件所拥有的所有物理表名
            List<String> tableNames = jdbcTemplate.query(
                "SELECT table_name FROM sys_lc_model_table WHERE table_name LIKE ?",
                (rs, rowNum) -> rs.getString("table_name"),
                "lc_" + suite.getSuiteCode() + "_%"
            );

            if (isHard) {
                // 硬卸载：物理 DROP TABLE 并彻底清理
                for (String tName : tableNames) {
                    jdbcTemplate.execute("DROP TABLE IF EXISTS `" + tName + "`");
                }
                // 清理低代码系统库中的元数据记录
                jdbcTemplate.update("DELETE FROM sys_lc_model_column WHERE table_id IN (SELECT id FROM sys_lc_model_table WHERE table_name LIKE ?)", "lc_" + suite.getSuiteCode() + "_%");
                jdbcTemplate.update("DELETE FROM sys_lc_page_source WHERE model_id IN (SELECT id FROM sys_lc_model_table WHERE table_name LIKE ?)", "lc_" + suite.getSuiteCode() + "_%");
                jdbcTemplate.update("DELETE FROM sys_lc_page_registry WHERE model_id IN (SELECT id FROM sys_lc_model_table WHERE table_name LIKE ?)", "lc_" + suite.getSuiteCode() + "_%");
                jdbcTemplate.update("DELETE FROM sys_lc_data_service WHERE model_id IN (SELECT id FROM sys_lc_model_table WHERE table_name LIKE ?)", "lc_" + suite.getSuiteCode() + "_%");
                jdbcTemplate.update("DELETE FROM sys_lc_model_table WHERE table_name LIKE ?", "lc_" + suite.getSuiteCode() + "_%");
                jdbcTemplate.update("DELETE FROM sys_category_tree WHERE category_type LIKE ?", "lc_" + suite.getSuiteCode() + "_%");
            } else {
                // 软卸载：逻辑隐藏菜单，删除动态路由，停用模型
                jdbcTemplate.update("UPDATE sys_lc_model_table SET del_flag = '2' WHERE table_name LIKE ?", "lc_" + suite.getSuiteCode() + "_%");
                jdbcTemplate.update("UPDATE sys_lc_page_source SET status = '1' WHERE model_id IN (SELECT id FROM sys_lc_model_table WHERE table_name LIKE ?)", "lc_" + suite.getSuiteCode() + "_%");
                jdbcTemplate.update("DELETE FROM sys_lc_page_registry WHERE model_id IN (SELECT id FROM sys_lc_model_table WHERE table_name LIKE ?)", "lc_" + suite.getSuiteCode() + "_%");
            }
        } finally {
            DynamicDataSourceContextHolder.poll();
        }

        // 2. 如果是硬卸载，也需要清理物理前端文件
        if (isHard) {
            String frontendRoot = getFrontendRootPath();
            File frontFolder = new File(frontendRoot + File.separator + suite.getSuiteCode());
            if (frontFolder.exists()) {
                deleteDirectory(frontFolder);
            }
        }

        // 3. 刷新缓存并更新本地安装状态
        refreshCache(subAppId);

        if (isHard) {
            sysSuiteSubAppMapper.deleteById(installRecord.getId());
        } else {
            installRecord.setInstallStatus("0"); // 未安装
            installRecord.setCurrentVersion("");
            sysSuiteSubAppMapper.update(installRecord);
        }

        log.info("卸载套件 [{}] 完成", suite.getSuiteCode());
    }

    @Override
    public void refactor(String subAppId, String oldTableName, String suiteCode, String suiteName) {
        if (oldTableName == null || oldTableName.trim().isEmpty() || suiteCode == null || suiteCode.trim().isEmpty()) {
            throw new ServiceException("表名和套件编码不能为空");
        }

        String expectedPrefix = "lc_" + suiteCode + "_";
        if (oldTableName.startsWith(expectedPrefix)) {
            throw new ServiceException("该表已经具有合规的套件前缀，无需重构");
        }

        String newTableName = expectedPrefix + oldTableName.replaceFirst("^lc_", "");
        log.info("启动低代码功能重构向导：AppId: {}, 旧表: {}, 新表: {}", subAppId, oldTableName, newTableName);

        // 1. 切换到租户数据源执行物理表重命名与全链路更新
        DynamicDataSourceContextHolder.push(subAppId);
        try {
            // 物理重命名表
            jdbcTemplate.execute(String.format("RENAME TABLE `%s` TO `%s` ", oldTableName, newTableName));

            // 更新模型表元数据表名
            jdbcTemplate.update("UPDATE sys_lc_model_table SET table_name = ? WHERE table_name = ?", newTableName, oldTableName);

            // 更新字段列的 relate 外键引用指向
            jdbcTemplate.update("UPDATE sys_lc_model_column SET relate = ? WHERE relate = ?", newTableName, oldTableName);

            // 更新树分类的 category_type 前缀标识
            jdbcTemplate.update("UPDATE sys_category_tree SET category_type = REPLACE(category_type, ?, ?) WHERE category_type LIKE ?",
                    oldTableName + "_", newTableName + "_", oldTableName + "_%");

            // 精准正则全文替换页面 Vue 源码中的表名属性引用
            List<Map<String, Object>> pages = jdbcTemplate.queryForList("SELECT id, vue_source FROM sys_lc_page_source");
            for (Map<String, Object> page : pages) {
                Long pageId = ((Number) page.get("id")).longValue();
                String vueSource = (String) page.get("vue_source");
                if (vueSource != null && vueSource.contains(oldTableName)) {
                    // 正则一：替换 :table-name="lc_xxx"
                    String newSource = vueSource.replaceAll("(?<=\\b(table-name|model-name|tableName|modelName|relate)\\s*[:=]\\s*['\"])" + oldTableName + "(?=['\"])", newTableName);
                    // 正则二：无冒号 attribute 属性
                    newSource = newSource.replaceAll("(?<=\\b(table-name|model-name|tableName|modelName|relate)=\")" + oldTableName + "(?=\")", newTableName);
                    
                    jdbcTemplate.update("UPDATE sys_lc_page_source SET vue_source = ? WHERE id = ?", newSource, pageId);
                }
            }

            // 更新数据服务中的 SQL 表名引用 (边界词匹配)
            List<Map<String, Object>> dataServices = jdbcTemplate.queryForList("SELECT id, execute_sql FROM sys_lc_data_service");
            for (Map<String, Object> ds : dataServices) {
                Long dsId = ((Number) ds.get("id")).longValue();
                String sql = (String) ds.get("execute_sql");
                if (sql != null && sql.toLowerCase().contains(oldTableName.toLowerCase())) {
                    String newSql = sql.replaceAll("(?i)\\b" + oldTableName + "\\b", newTableName);
                    jdbcTemplate.update("UPDATE sys_lc_data_service SET execute_sql = ? WHERE id = ?", newSql, dsId);
                }
            }
        } finally {
            DynamicDataSourceContextHolder.poll();
        }

        // 2. 刷新对应子应用的缓存
        refreshCache(subAppId);

        // 3. 本地生命周期绑定：生成套件并标记为已安装凭证
        SysSuite suite = sysSuiteMapper.selectByCode(suiteCode);
        if (suite == null) {
            suite = new SysSuite();
            suite.setId(IdUtils.getSnowflakeId());
            suite.setSuiteCode(suiteCode);
            suite.setSuiteName(suiteName);
            suite.setOwnerSubApp(subAppId);
            suite.setVisibility("1"); // 研发功能重构默认为该应用私有可见
            suite.setStatus("1"); // 标记为已发布
            suite.setDelFlag("0");
            suite.setCreateBy(SecurityUtils.getUsername());
            suite.setCreateTime(new Date());
            sysSuiteMapper.insert(suite);

            SysSuiteVersion ver = new SysSuiteVersion();
            ver.setId(IdUtils.getSnowflakeId());
            ver.setSuiteId(suite.getId());
            ver.setVersionNum("v1.0.0");
            ver.setDbScriptPath("");
            ver.setStatus("0");
            ver.setCreateBy(SecurityUtils.getUsername());
            ver.setCreateTime(new Date());
            sysSuiteVersionMapper.insert(ver);
        }

        SysSuiteSubApp install = sysSuiteSubAppMapper.selectBySubAppAndSuite(subAppId, suite.getId());
        if (install == null) {
            install = new SysSuiteSubApp();
            install.setId(IdUtils.getSnowflakeId());
            install.setSubAppId(subAppId);
            install.setSuiteId(suite.getId());
            install.setCurrentVersion("v1.0.0");
            install.setInstallStatus("2"); // 已安装
            install.setInstallTime(new Date());
            install.setUpdateTime(new Date());
            sysSuiteSubAppMapper.insert(install);
        } else {
            install.setInstallStatus("2");
            install.setCurrentVersion("v1.0.0");
            install.setUpdateTime(new Date());
            sysSuiteSubAppMapper.update(install);
        }

        log.info("低代码功能重构成功，本地生命周期已绑定 v1.0.0");
    }

    @Override
    public List<SysSuiteSubApp> selectInstallList(SysSuiteSubApp query) {
        return sysSuiteSubAppMapper.selectList(query);
    }

    @Override
    public List<SysSuiteVersion> selectVersionList(Long suiteId) {
        return sysSuiteVersionMapper.selectListBySuiteId(suiteId);
    }

    /**
     * 辅助方法：动态 Map 注入转换 Entity
     */
    private <T> T mapToEntity(Map<String, Object> map, Class<T> clazz) {
        try {
            String json = OBJECT_MAPPER.writeValueAsString(map);
            return OBJECT_MAPPER.readValue(json, clazz);
        } catch (Exception e) {
            throw new ServiceException("元数据序列化映射实体失败: " + e.getMessage());
        }
    }

    /**
     * 辅助方法：把 ID 列表转为逗号分隔字符串
     */
    private String listToCsv(List<Long> list) {
        if (list == null || list.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(list.get(i));
        }
        return sb.toString();
    }

    /**
     * 通用批量 REPLACE INTO 写入数据库元数据
     */
    private void replaceIntoTable(String tableName, List<Map<String, Object>> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        for (Map<String, Object> row : rows) {
            StringBuilder sql = new StringBuilder("REPLACE INTO `").append(tableName).append("` (");
            StringBuilder values = new StringBuilder("VALUES (");
            List<Object> args = new ArrayList<>();
            int i = 0;
            for (Map.Entry<String, Object> entry : row.entrySet()) {
                if (i > 0) {
                    sql.append(", ");
                    values.append(", ");
                }
                sql.append("`").append(entry.getKey()).append("`");
                values.append("?");
                args.add(entry.getValue());
                i++;
            }
            sql.append(") ").append(values).append(")");
            jdbcTemplate.update(sql.toString(), args.toArray());
        }
    }

    /**
     * 递归压缩目录到 Zip 文件里
     */
    private void zipDirectory(File rootFolder, File currentFolder, ZipOutputStream zos) throws IOException {
        File[] files = currentFolder.listFiles();
        if (files == null) return;
        byte[] buffer = new byte[4096];
        for (File file : files) {
            if (file.isDirectory()) {
                zipDirectory(rootFolder, file, zos);
            } else {
                // 计算相对路径
                String relPath = rootFolder.toPath().relativize(file.toPath()).toString().replace("\\", "/");
                ZipEntry ze = new ZipEntry(relPath);
                zos.putNextEntry(ze);
                try (FileInputStream fis = new FileInputStream(file)) {
                    int len;
                    while ((len = fis.read(buffer)) > 0) {
                        zos.write(buffer, 0, len);
                    }
                }
                zos.closeEntry();
            }
        }
    }

    /**
     * 解压 zip 流到目标文件夹中
     */
    private void unzip(ZipInputStream zis, File destFolder) throws IOException {
        ZipEntry entry;
        byte[] buffer = new byte[4096];
        while ((entry = zis.getNextEntry()) != null) {
            File newFile = new File(destFolder, entry.getName());
            if (entry.isDirectory()) {
                newFile.mkdirs();
            } else {
                // 确保父目录存在
                new File(newFile.getParent()).mkdirs();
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

    private void deleteDirectory(File folder) {
        File[] files = folder.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isDirectory()) {
                    deleteDirectory(f);
                } else {
                    f.delete();
                }
            }
        }
        folder.delete();
    }

    /**
     * 从参数系统参数表获取前端根物理路径
     */
    private String getFrontendRootPath() {
        try {
            // 首先查询租户独立的系统配置
            String path = jdbcTemplate.queryForObject(
                "SELECT config_value FROM sys_config WHERE config_key = 'suite.frontend.root.path'",
                String.class);
            if (path != null && !path.trim().isEmpty()) {
                return path.trim();
            }
        } catch (Exception e) {
            log.warn("无法从配置表读取 suite.frontend.root.path: {}, 使用系统默认兜底路径", e.getMessage());
        }
        
        // 默认兜底路径
        return "c:/projects/base-ry/huidiandian-ui/src/views/pc";
    }

    /**
     * 刷新特定数据源下低代码缓存 (清空Spring Cache缓存管理器中对应 isolatedName 的数据)
     */
    private void refreshCache(String subAppId) {
        log.info("开始刷新租户 [{}] 的低代码系统路由与页面缓存...", subAppId);
        try {
            org.springframework.cache.CacheManager cacheManager = 
                com.huidiandian.common.utils.spring.SpringUtils.getBean(org.springframework.cache.CacheManager.class);
            if (cacheManager != null) {
                // 获取当前多租户隔离后的各元数据 Cache 实例并清空
                // 隔离名字例如：lcModelTable 对应 subAppId:lcModelTable
                String[] cacheNames = {"lcModelTable", "lcModelColumn", "lcModelTableByName", "lcDataServiceCode"};
                for (String name : cacheNames) {
                    org.springframework.cache.Cache cache = cacheManager.getCache(name);
                    if (cache != null) {
                        cache.clear();
                    }
                }
                log.info("缓存清理刷新成功");
            }
        } catch (Exception e) {
            log.error("清空低代码缓存失败: {}", e.getMessage());
        }
    }
}
