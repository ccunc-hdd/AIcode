package com.huidiandian.lowcode.service.impl.helper;

import com.fasterxml.jackson.core.type.TypeReference;
import com.huidiandian.common.annotation.DataSource;
import com.huidiandian.common.config.Config;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.enums.DataSourceType;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.domain.*;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.helper.SuiteCacheHelper;
import com.huidiandian.lowcode.helper.SuiteNameHelper;
import com.huidiandian.lowcode.helper.SuiteSqlHelper;
import com.huidiandian.lowcode.mapper.SysSuiteMapper;
import com.huidiandian.lowcode.mapper.SysSuiteSubAppMapper;
import com.huidiandian.lowcode.mapper.SysSuiteVersionMapper;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import com.huidiandian.lowcode.utils.LowCodeJsonUtils;
import com.huidiandian.system.service.ISysCategoryTreeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

/**
 * 低代码套件前置校验与安装/卸载流水线托管组件
 * <p>元数据统一按原主键 REPLACE INTO 导入，模型、页面、数据服务与资源分配配置行的 id 关系安装后保持不变；
 * 资源分配表由套件 DDL 建表（只建表结构，不含源应用已发生的分配关系与使用数据）。</p>
 * 遵循《阿里巴巴 Java 开发手册》规范
 *
 * @author antigravity
 */
@Component
public class SuiteInstaller {

    private static final Logger log = LoggerFactory.getLogger(SuiteInstaller.class);

    @Autowired
    private SysSuiteMapper sysSuiteMapper;

    @Autowired
    private SysSuiteVersionMapper sysSuiteVersionMapper;

    @Autowired
    private SysSuiteSubAppMapper sysSuiteSubAppMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private SysLcDynamicPageService dynamicPageService;

    @Autowired
    private ISysCategoryTreeService sysCategoryTreeService;

    private TransactionTemplate metadataTxTemplate() {
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        template.setIsolationLevel(TransactionDefinition.ISOLATION_DEFAULT);
        return template;
    }

    /**
     * 核心前置依赖及物理表冲突校验
     */
    public void preCheck(String subAppId, Long suiteId, String versionNum, boolean isUpgrade) {
        SysSuite suite;
        SysSuiteVersion ver;
        DynamicDataSourceContextHolder.push("MASTER");
        try {
            suite = sysSuiteMapper.selectById(suiteId);
            ver = sysSuiteVersionMapper.selectBySuiteIdAndVersion(suiteId, versionNum);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
        if (suite == null || ver == null) {
            throw new ServiceException("套件或对应版本记录不存在");
        }
        if (StringUtils.isNotEmpty(subAppId) && subAppId.equals(suite.getOwnerSubApp())) {
            throw new ServiceException("不能在研发套件的源子应用中安装或校验该套件");
        }

        log.info("开始对子应用 [{}] 安装套件 [{}] 执行冲突与依赖前置校验, isUpgrade={}", subAppId, suite.getSuiteCode(), isUpgrade);

        // 1. 校验物理表名冲突
        try {
            String metaPath = ver.getMetadataPath();
            String ownerSubApp = suite.getOwnerSubApp();
            DynamicDataSourceContextHolder.push(ownerSubApp);
            File metaFile;
            try {
                metaFile = new File(Config.getUploadPath() + metaPath.replace("/profile", ""));
            } finally {
                DynamicDataSourceContextHolder.poll();
            }
            if (!metaFile.exists()) {
                throw new ServiceException("元数据大JSON文件丢失，无法进行前置校验，路径: " + metaFile.getAbsolutePath());
            }
            Map<String, Object> metaData = LowCodeJsonUtils.getObjectMapper().readValue(metaFile, new TypeReference<Map<String, Object>>() {});
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> modelTables = (List<Map<String, Object>>) metaData.get("sys_lc_model_table");

            if (!isUpgrade && modelTables != null) {
                log.info("[SuitePreCheck] 安装场景，执行表冲突检查");
                DynamicDataSourceContextHolder.push(subAppId);
                try {
                    for (Map<String, Object> table : modelTables) {
                        checkPhysicalTableConflict(subAppId, suiteId, (String) table.get("table_name"));
                    }
                    // 资源分配表不由 sys_lc_model_table 声明，但同样使用 CREATE TABLE IF NOT EXISTS 建表，
                    // 冲突时必须与模型表一样拦截，避免静默复用目标库里结构不同的同名表
                    for (String allocTable : collectResourceAllocTableNames(metaData)) {
                        checkPhysicalTableConflict(subAppId, suiteId, allocTable);
                    }
                } finally {
                    DynamicDataSourceContextHolder.poll();
                }
            } else if (isUpgrade) {
                log.info("[SuitePreCheck] 升级场景，跳过表冲突检查");
            }
        } catch (IOException e) {
            throw new ServiceException("解析元数据进行表名校验失败: " + e.getMessage());
        }

        // 2. 校验前置依赖项
        String depsJson = ver.getDependencies();
        if (depsJson != null && !depsJson.trim().isEmpty() && !"[]".equals(depsJson)) {
            try {
                List<String> depCodes = LowCodeJsonUtils.getObjectMapper().readValue(depsJson, new TypeReference<List<String>>() {});
                for (String depCode : depCodes) {
                    SysSuite depSuite;
                    SysSuiteSubApp depInstall;
                    DynamicDataSourceContextHolder.push("MASTER");
                    try {
                        depSuite = sysSuiteMapper.selectByCode(depCode);
                        if (depSuite != null) {
                            depInstall = sysSuiteSubAppMapper.selectBySubAppAndSuite(subAppId, depSuite.getId());
                        } else {
                            depInstall = null;
                        }
                    } finally {
                        DynamicDataSourceContextHolder.poll();
                    }
                    if (depSuite == null) {
                        throw new ServiceException(String.format("缺失依赖！当前系统尚未上架所依赖 of [%s] 套件！", depCode));
                    }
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

    public void install(String subAppId, Long suiteId, String versionNum) {
        executeInstallPipeline(subAppId, suiteId, versionNum, false);
    }

    public void upgrade(String subAppId, Long suiteId, String versionNum) {
        executeInstallPipeline(subAppId, suiteId, versionNum, true);
    }

    /**
     * 校验目标子应用库中是否已存在同名物理表（未安装过该套件时视为冲突，禁止覆盖）
     *
     * @param subAppId  目标子应用 ID（当前数据源）
     * @param suiteId   套件 ID
     * @param tableName 待校验的物理表名
     */
    private void checkPhysicalTableConflict(String subAppId, Long suiteId, String tableName) {
        if (StringUtils.isEmpty(tableName)) {
            return;
        }
        Integer count = jdbcTemplate.queryForObject(
                "SELECT count(1) FROM information_schema.tables WHERE table_schema = (SELECT database()) AND table_name = ?",
                Integer.class, tableName);
        if (count != null && count > 0) {
            SysSuiteSubApp installRecord;
            DynamicDataSourceContextHolder.push("MASTER");
            try {
                installRecord = sysSuiteSubAppMapper.selectBySubAppAndSuite(subAppId, suiteId);
            } finally {
                DynamicDataSourceContextHolder.poll();
            }
            if (installRecord == null) {
                throw new ServiceException(String.format("物理冲突！物理表名 [%s] 在子数据源中已存在，不可被覆盖！", tableName));
            }
        }
    }

    /**
     * 确保目标子库存在资源分配配置表：早期子应用库在资源分配功能上线前创建，可能缺这张表。
     * <p>参照 {@code sys_lc_component} 的做法从主库复制表结构，失败时仅告警，由后续 REPLACE INTO 给出真实错误。</p>
     */
    private void ensureResourceAllocConfigTable() {
        try {
            jdbcTemplate.execute(
                    "CREATE TABLE IF NOT EXISTS sys_lc_resource_alloc_config LIKE `base-ry`.sys_lc_resource_alloc_config");
        } catch (Exception e) {
            log.warn("子库中 sys_lc_resource_alloc_config 表创建失败（可能已存在）: {}", e.getMessage());
        }
    }

    /**
     * 读取元数据大 JSON 中资源分配配置引用的分配表名
     *
     * @param metaData 元数据大 JSON
     * @return 分配表名列表
     */
    @SuppressWarnings("unchecked")
    private List<String> collectResourceAllocTableNames(Map<String, Object> metaData) {
        List<String> tableNames = new ArrayList<>();
        List<Map<String, Object>> allocConfigs =
                (List<Map<String, Object>>) metaData.get("sys_lc_resource_alloc_config");
        if (allocConfigs == null || allocConfigs.isEmpty()) {
            return tableNames;
        }
        for (Map<String, Object> config : allocConfigs) {
            for (String column : LowCodeConstants.ResourceAlloc.TABLE_COLUMNS) {
                Object tableNameObj = config.get(column);
                if (tableNameObj != null && !tableNameObj.toString().trim().isEmpty()) {
                    tableNames.add(tableNameObj.toString().trim());
                }
            }
        }
        return tableNames;
    }

    /**
     * 核心物理安装/升级流水线，具备幂等性与软回滚管理
     */
    @SuppressWarnings("unchecked")
    private void executeInstallPipeline(String subAppId, Long suiteId, String versionNum, boolean isUpgrade) {
        SysSuite suite;
        SysSuiteVersion ver;
        SysSuiteSubApp installRecord;
        DynamicDataSourceContextHolder.push("MASTER");
        try {
            suite = sysSuiteMapper.selectById(suiteId);
            ver = sysSuiteVersionMapper.selectBySuiteIdAndVersion(suiteId, versionNum);
            if (suite == null || ver == null) {
                throw new ServiceException("套件或对应版本不存在");
            }

            installRecord = sysSuiteSubAppMapper.selectBySubAppAndSuite(subAppId, suiteId);
            if (installRecord == null) {
                installRecord = new SysSuiteSubApp();
                installRecord.setId(IdUtils.getSnowflakeId());
                installRecord.setSubAppId(subAppId);
                installRecord.setSuiteId(suiteId);
                installRecord.setCurrentVersion(versionNum);
                installRecord.setInstallStatus("1");
                sysSuiteSubAppMapper.insert(installRecord);
            } else {
                installRecord.setInstallStatus("1");
                installRecord.setErrorMessage(null);
                sysSuiteSubAppMapper.update(installRecord);
            }
        } finally {
            DynamicDataSourceContextHolder.poll();
        }

        log.info("启动套件物理安装流水线：AppId: {}, SuiteCode: {}, VersionNum: {}", subAppId, suite.getSuiteCode(), versionNum);

        boolean isSuccess = false;
        String errorMessage = null;
        List<String> createdTables = new ArrayList<>();

        try {
            preCheck(subAppId, suiteId, versionNum, isUpgrade);

            String ownerSubApp = suite.getOwnerSubApp();

            String metaPath = ver.getMetadataPath();
            DynamicDataSourceContextHolder.push(ownerSubApp);
            File metaFile;
            try {
                metaFile = new File(Config.getUploadPath() + metaPath.replace("/profile", ""));
            } finally {
                DynamicDataSourceContextHolder.poll();
            }
            if (!metaFile.exists()) {
                throw new FileNotFoundException("元数据大JSON物理文件丢失，路径: " + metaFile.getAbsolutePath());
            }
            log.info("[SuiteInstall] 读取元数据文件: {} (大小: {} bytes)", metaFile.getAbsolutePath(), metaFile.length());
            Map<String, Object> metaData = LowCodeJsonUtils.getObjectMapper().readValue(metaFile, new TypeReference<Map<String, Object>>() {});

            String dbScriptPath = ver.getDbScriptPath();
            DynamicDataSourceContextHolder.push(ownerSubApp);
            File dbFile;
            try {
                dbFile = new File(Config.getUploadPath() + dbScriptPath.replace("/profile", ""));
            } finally {
                DynamicDataSourceContextHolder.poll();
            }
            if (!dbFile.exists()) {
                throw new FileNotFoundException("物理建表DDL文件丢失，路径: " + dbFile.getAbsolutePath());
            }
            log.info("[SuiteInstall] 读取DDL脚本: {} (大小: {} bytes)", dbFile.getAbsolutePath(), dbFile.length());
            String ddlSql = new String(Files.readAllBytes(dbFile.toPath()), StandardCharsets.UTF_8);

            List<Map<String, Object>> modelTablesInMeta = (List<Map<String, Object>>) metaData.get("sys_lc_model_table");
            Map<String, String> tableNameMapping = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            String suiteCode = suite.getSuiteCode();
            String expectedSuffix = "_" + suiteCode.toLowerCase();
            if (modelTablesInMeta != null) {
                for (Map<String, Object> tableMap : modelTablesInMeta) {
                    String tableCategory = (String) tableMap.get("table_category");
                    if ("system".equalsIgnoreCase(tableCategory)) {
                        continue;
                    }
                    String oldTableName = (String) tableMap.get("table_name");
                    if (oldTableName != null) {
                        String lowerName = oldTableName.toLowerCase();
                        boolean needsRename;
                        String baseTableName = null;
                        if (lowerName.endsWith(expectedSuffix)) {
                            String prefixPart = oldTableName.substring(0, oldTableName.length() - expectedSuffix.length());
                            needsRename = prefixPart.length() < 3;
                            if (!needsRename) {
                                baseTableName = prefixPart;
                            }
                        } else {
                            needsRename = true;
                        }
                        if (needsRename) {
                            String newTableName = oldTableName + "_" + suiteCode.toLowerCase();
                            tableNameMapping.put(oldTableName, newTableName);
                        } else if (baseTableName != null) {
                            tableNameMapping.put(baseTableName, oldTableName);
                        }
                    }
                }
            }

            if (!tableNameMapping.isEmpty()) {
                log.info("检测到套件内表名不符合规范，在安装时自动执行重命名映射: {}", tableNameMapping);
                List<Map.Entry<String, String>> sortedMapping = new ArrayList<>(tableNameMapping.entrySet());
                sortedMapping.sort((o1, o2) -> Integer.compare(o2.getKey().length(), o1.getKey().length()));

                // A. 替换 DDL 语句中的表名
                ddlSql = SuiteNameHelper.safeReplaceTableNames(ddlSql, tableNameMapping);

                // B. 替换 model_table 中的表名和category_type
                for (Map<String, Object> tableMap : modelTablesInMeta) {
                    String oldTableName = (String) tableMap.get("table_name");
                    if (StringUtils.isNotEmpty(oldTableName) && tableNameMapping.containsKey(oldTableName)) {
                        tableMap.put("table_name", tableNameMapping.get(oldTableName));
                    }
                    String categoryType = (String) tableMap.get("category_type");
                    if (StringUtils.isNotEmpty(categoryType)) {
                        for (Map.Entry<String, String> entry : sortedMapping) {
                            String oldT = entry.getKey();
                            String newT = entry.getValue();
                            if (categoryType.equals(oldT)) {
                                tableMap.put("category_type", newT);
                                categoryType = newT;
                            } else if (categoryType.startsWith(oldT + "_")) {
                                String replaced = categoryType.replaceFirst("^" + oldT + "_", newT + "_");
                                tableMap.put("category_type", replaced);
                                categoryType = replaced;
                            }
                        }
                    }
                }

                // C. 替换 model_column 中的 table_name 和 relate
                List<Map<String, Object>> columnsList = (List<Map<String, Object>>) metaData.get("sys_lc_model_column");
                if (columnsList != null) {
                    for (Map<String, Object> colMap : columnsList) {
                        String oldTableName = (String) colMap.get("table_name");
                        if (StringUtils.isNotEmpty(oldTableName) && tableNameMapping.containsKey(oldTableName)) {
                            colMap.put("table_name", tableNameMapping.get(oldTableName));
                        }
                        String relate = (String) colMap.get("relate");
                        if (StringUtils.isNotEmpty(relate)) {
                            String[] rels = relate.split(",");
                            boolean replaced = false;
                            for (int k = 0; k < rels.length; k++) {
                                String r = rels[k].trim();
                                for (Map.Entry<String, String> entry : sortedMapping) {
                                    String oldT = entry.getKey();
                                    String newT = entry.getValue();
                                    if (r.equals(oldT)) {
                                        rels[k] = newT;
                                        replaced = true;
                                        break;
                                    } else if (r.startsWith(oldT + "_")) {
                                        rels[k] = r.replaceFirst("^" + oldT + "_", newT + "_");
                                        replaced = true;
                                        break;
                                    }
                                }
                            }
                            if (replaced) {
                                colMap.put("relate", String.join(",", rels));
                            }
                        }
                    }
                }

                // D. 替换 page_source 中的 vue_source 和 model_table_name
                List<Map<String, Object>> pagesList = (List<Map<String, Object>>) metaData.get("sys_lc_page_source");
                if (pagesList != null) {
                    for (Map<String, Object> pageMap : pagesList) {
                        String vueSource = (String) pageMap.get("vue_source");
                        if (StringUtils.isNotEmpty(vueSource)) {
                            vueSource = SuiteNameHelper.safeReplaceTableNames(vueSource, tableNameMapping);
                            pageMap.put("vue_source", vueSource);
                        }
                        String modelTableName = (String) pageMap.get("model_table_name");
                        if (StringUtils.isNotEmpty(modelTableName)) {
                            for (Map.Entry<String, String> entry : sortedMapping) {
                                String oldT = entry.getKey();
                                String newT = entry.getValue();
                                if (modelTableName.equals(oldT)) {
                                    pageMap.put("model_table_name", newT);
                                    modelTableName = newT;
                                }
                            }
                        }
                    }
                }

                // E. 替换 data_service 中的 execute_sql
                List<Map<String, Object>> dsList = (List<Map<String, Object>>) metaData.get("sys_lc_data_service");
                if (dsList != null) {
                    for (Map<String, Object> dsMap : dsList) {
                        String executeSql = (String) dsMap.get("execute_sql");
                        if (StringUtils.isNotEmpty(executeSql)) {
                            executeSql = SuiteNameHelper.safeReplaceTableNames(executeSql, tableNameMapping);
                            dsMap.put("execute_sql", executeSql);
                        }
                    }
                }

                // F. 替换 page_registry 中的 route_path
                List<Map<String, Object>> registriesList = (List<Map<String, Object>>) metaData.get("sys_lc_page_registry");
                if (registriesList != null) {
                    for (Map<String, Object> regMap : registriesList) {
                        String routePath = (String) regMap.get("route_path");
                        if (StringUtils.isNotEmpty(routePath)) {
                            regMap.put("route_path", SuiteNameHelper.safeReplaceTableNames(routePath, tableNameMapping));
                        }
                    }
                }

                // G. 替换 sys_menu 中的 path 和 component
                List<Map<String, Object>> menusList = (List<Map<String, Object>>) metaData.get("sys_menu");
                if (menusList != null) {
                    for (Map<String, Object> menuMap : menusList) {
                        String mPath = (String) menuMap.get("path");
                        if (StringUtils.isNotEmpty(mPath)) {
                            menuMap.put("path", SuiteNameHelper.safeReplaceTableNames(mPath, tableNameMapping));
                        }
                        String mComponent = (String) menuMap.get("component");
                        if (StringUtils.isNotEmpty(mComponent)) {
                            menuMap.put("component", SuiteNameHelper.safeReplaceTableNames(mComponent, tableNameMapping));
                        }
                    }
                }

                // H. 替换 sys_category_tree 中的 category_type, node_value 和 ext_data
                List<Map<String, Object>> catTrees = (List<Map<String, Object>>) metaData.get("sys_category_tree");
                if (catTrees != null) {
                    for (Map<String, Object> catMap : catTrees) {
                        String categoryType = (String) catMap.get("category_type");
                        if (StringUtils.isNotEmpty(categoryType)) {
                            catMap.put("category_type", SuiteNameHelper.safeReplaceTableNames(categoryType, tableNameMapping));
                        }
                        String nodeValue = (String) catMap.get("node_value");
                        if (StringUtils.isNotEmpty(nodeValue)) {
                            catMap.put("node_value", SuiteNameHelper.safeReplaceTableNames(nodeValue, tableNameMapping));
                        }
                        String extData = (String) catMap.get("ext_data");
                        if (StringUtils.isNotEmpty(extData)) {
                            catMap.put("ext_data", SuiteNameHelper.safeReplaceTableNames(extData, tableNameMapping));
                        }
                    }
                }
            }

            log.info("切换数据源至 [{}]，执行物理建表...", subAppId);
            DynamicDataSourceContextHolder.push(subAppId);
            try {
                // 阶段一：执行 DDL 建表
                createdTables = SuiteSqlHelper.executeDdlWithRollback(ddlSql, jdbcTemplate);
                log.info("物理建表成功，共创建/确认表 [{}] 张: {}", createdTables.size(), createdTables);

                // 阶段二：导入元数据（独立事务内）
                try {
                    final Map<String, Object> finalMeta = metaData;
                    metadataTxTemplate().executeWithoutResult(status -> doImportMetadataAndPublish(finalMeta, isUpgrade, subAppId));
                } catch (Exception importEx) {
                    log.error("套件元数据导入失败，开始回滚已建物理表", importEx);
                    SuiteSqlHelper.rollbackCreatedTables(createdTables, jdbcTemplate);
                    throw importEx;
                }
            } finally {
                DynamicDataSourceContextHolder.poll();
            }

            SuiteCacheHelper.refreshCache(subAppId, sysCategoryTreeService);

            isSuccess = true;
            log.info("套件物理安装成功: {} v{}", suite.getSuiteCode(), versionNum);

        } catch (Exception e) {
            errorMessage = e.getMessage() != null ? e.getMessage() : e.toString();
            log.error("套件物理安装流水线异常！触发软回滚恢复: {}", errorMessage, e);
            try {
                DynamicDataSourceContextHolder.push(subAppId);
                if (createdTables != null && !createdTables.isEmpty()) {
                    Set<String> failedRollbackTables = SuiteSqlHelper.rollbackCreatedTables(createdTables, jdbcTemplate);
                    if (!failedRollbackTables.isEmpty()) {
                        log.error("严重警告：安装流水线回滚时以下物理表清理失败，需人工处理: {}", failedRollbackTables);
                        errorMessage = errorMessage + String.format("。【残留表需人工清理: %s】", String.join(",", failedRollbackTables));
                    }
                }
            } catch (Exception rollbackEx) {
                log.error("DDL 回滚清理失败: {}", rollbackEx.getMessage(), rollbackEx);
            } finally {
                DynamicDataSourceContextHolder.poll();
            }
        } finally {
            DynamicDataSourceContextHolder.push("MASTER");
            try {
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
            } finally {
                DynamicDataSourceContextHolder.poll();
            }
        }

        if (!isSuccess) {
            throw new ServiceException("安装套件失败: " + errorMessage);
        }
    }

    /**
     * 阶段二事务内逻辑：导入元数据与页面自动编译发布
     */
    @SuppressWarnings("unchecked")
    public void doImportMetadataAndPublish(Map<String, Object> metaData, boolean isUpgrade, String subAppId) {
        int modelCount = metaData.get("sys_lc_model_table") == null ? 0 : ((List<?>) metaData.get("sys_lc_model_table")).size();
        int pageCount = metaData.get("sys_lc_page_source") == null ? 0 : ((List<?>) metaData.get("sys_lc_page_source")).size();
        int dsCount = metaData.get("sys_lc_data_service") == null ? 0 : ((List<?>) metaData.get("sys_lc_data_service")).size();
        int allocConfigCount = metaData.get("sys_lc_resource_alloc_config") == null ? 0
                : ((List<?>) metaData.get("sys_lc_resource_alloc_config")).size();
        log.info("[SuiteInstall] 开始在租户 [{}] 下导入套件元数据 (模型表: {} / 页面: {} / 数据服务: {} / 资源分配配置: {})，升级模式: {}",
                subAppId, modelCount, pageCount, dsCount, allocConfigCount, isUpgrade);

        Set<String> customizedPages = new HashSet<>();
        if (isUpgrade) {
            List<String> list = jdbcTemplate.query(
                    "SELECT page_code FROM sys_lc_page_source WHERE is_customized = '1'",
                    (rs, rowNum) -> rs.getString("page_code")
            );
            customizedPages.addAll(list);
        }

        SuiteSqlHelper.replaceIntoTable("sys_lc_model_table", (List<Map<String, Object>>) metaData.get("sys_lc_model_table"), jdbcTemplate);
        SuiteSqlHelper.replaceIntoTable("sys_lc_model_column", (List<Map<String, Object>>) metaData.get("sys_lc_model_column"), jdbcTemplate);

        List<Map<String, Object>> pageSources = (List<Map<String, Object>>) metaData.get("sys_lc_page_source");
        List<Map<String, Object>> filteredPages = new ArrayList<>();
        if (pageSources != null) {
            for (Map<String, Object> page : pageSources) {
                String pageCode = (String) page.get("page_code");
                if (customizedPages.contains(pageCode)) {
                    log.info("检测到页面 [{}] 已被子应用定制，升级时自动跳过覆盖", pageCode);
                    continue;
                }
                filteredPages.add(page);
            }
            SuiteSqlHelper.replaceIntoTable("sys_lc_page_source", filteredPages, jdbcTemplate);
        }

        SuiteSqlHelper.replaceIntoTable("sys_lc_page_registry", (List<Map<String, Object>>) metaData.get("sys_lc_page_registry"), jdbcTemplate);
        SuiteSqlHelper.replaceIntoTable("sys_lc_data_service", (List<Map<String, Object>>) metaData.get("sys_lc_data_service"), jdbcTemplate);
        SuiteSqlHelper.replaceIntoTable("sys_category_tree", (List<Map<String, Object>>) metaData.get("sys_category_tree"), jdbcTemplate);

        // 资源分配业务模型：配置行按原主键 REPLACE INTO，其引用的模型、页面、数据服务同样保留原主键，
        // 因此 main_model_id / sub_model_id 与四个页面 id 安装后依旧能解析到套件内的记录。
        List<Map<String, Object>> allocConfigs = (List<Map<String, Object>>) metaData.get("sys_lc_resource_alloc_config");
        if (allocConfigs != null && !allocConfigs.isEmpty()) {
            ensureResourceAllocConfigTable();
            SuiteSqlHelper.replaceIntoTable("sys_lc_resource_alloc_config", allocConfigs, jdbcTemplate);
            log.info("成功在租户下导入资源分配配置条数: {}", allocConfigs.size());
        }

        List<Map<String, Object>> menusInMeta = (List<Map<String, Object>>) metaData.get("sys_menu");
        if (menusInMeta != null && !menusInMeta.isEmpty()) {
            for (Map<String, Object> menuMap : menusInMeta) {
                Object menuNameObj = menuMap.get("menu_name");
                if (menuNameObj instanceof String) {
                    menuMap.put("menu_name", SuiteNameHelper.truncateMenuName((String) menuNameObj));
                }
            }
            SuiteSqlHelper.replaceIntoTable("sys_menu", menusInMeta, jdbcTemplate);
            log.info("成功在租户下导入菜单元数据条数: {}", menusInMeta.size());
        }

        // 导入自定义组件（sys_lc_component），确保组件在子库中可用
        List<Map<String, Object>> components = (List<Map<String, Object>>) metaData.get("components");
        if (components != null && !components.isEmpty()) {
            try {
                jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS sys_lc_component LIKE `base-ry`.sys_lc_component");
            } catch (Exception e) {
                log.warn("子库中 sys_lc_component 表创建失败（可能已存在）: {}", e.getMessage());
            }
            for (Map<String, Object> comp : components) {
                // 避免元数据里同时带 ownerApp / owner_app 导致 REPLACE 列名非法
                comp.remove("ownerApp");
                comp.put("owner_app", subAppId);
            }
            SuiteSqlHelper.replaceIntoTable("sys_lc_component", components, jdbcTemplate);
            enableInstalledComponents(components, subAppId);
            log.info("成功在租户下导入自定义组件条数: {}", components.size());
        }

        List<Map<String, Object>> pageRegistries = (List<Map<String, Object>>) metaData.get("sys_lc_page_registry");
        if (filteredPages != null && !filteredPages.isEmpty()) {
            log.info("开始在租户 [{}] 下对套件动态页面执行物理发布编译...", subAppId);
            for (Map<String, Object> pageMap : filteredPages) {
                String pageCode = (String) pageMap.get("page_code");
                if (pageCode == null) {
                    continue;
                }
                String terminalType = (String) pageMap.get("terminal_type");
                Object modelIdObj = pageMap.get("model_id");
                Long modelId = (modelIdObj != null) ? Long.valueOf(modelIdObj.toString()) : null;

                String routePath = null;
                String currentVersion = "v1.0.0";
                if (pageRegistries != null) {
                    for (Map<String, Object> reg : pageRegistries) {
                        String rCode = (String) reg.get("page_code");
                        String rTerminal = (String) reg.get("terminal_type");
                        if (rCode == null) {
                            continue;
                        }
                        Object rModelIdObj = reg.get("model_id");
                        Long rModelId = (rModelIdObj != null) ? Long.valueOf(rModelIdObj.toString()) : null;

                        if (Objects.equals(pageCode, rCode) && Objects.equals(terminalType, rTerminal)
                                && ((modelId == null && rModelId == null) || (modelId != null && modelId.equals(rModelId)))) {
                            routePath = (String) reg.get("route_path");
                            if (reg.get("current_version") != null && !reg.get("current_version").toString().isEmpty()) {
                                currentVersion = reg.get("current_version").toString();
                            }
                            break;
                        }
                    }
                }

                String vueSource = (String) pageMap.get("vue_source");
                if (StringUtils.isEmpty(vueSource)) {
                    log.warn("[SuiteInstall] 页面 [{}] vue_source 为空，跳过编译（请先在源应用执行「生成默认页面」并保存源码）", pageCode);
                    continue;
                }

                if (StringUtils.isEmpty(routePath)) {
                    routePath = resolveInstallRoutePath(pageMap, pageCode, terminalType, modelId, metaData);
                    log.warn("[SuiteInstall] 页面 [{}] 缺少 page_registry 记录，自动推导路由: {}", pageCode, routePath);
                }

                try {
                    PagePublishDTO publishDTO = new PagePublishDTO();
                    publishDTO.setPageCode(pageCode);
                    publishDTO.setVersionNum(currentVersion);
                    publishDTO.setRoutePath(routePath);
                    publishDTO.setTerminalType(terminalType);
                    publishDTO.setModelId(modelId);
                    // 与 UI 手动发布保持一致，避免因 page_category 不一致导致 registry 查重失败
                    publishDTO.setPageCategory(null);

                    dynamicPageService.executePublish(publishDTO);
                    log.info("成功在租户 [{}] 下对页面 [{}] 执行发布编译", subAppId, pageCode);
                } catch (Exception pubEx) {
                    log.error("在租户 [{}] 下对页面 [{}] 执行物理编译发布失败，触发保底菜单生成: {}", subAppId, pageCode, pubEx.getMessage());
                    try {
                        SysLcPageSource sourceEntity = LowCodeJsonUtils.mapToEntity(pageMap, SysLcPageSource.class);
                        final String finalRoutePath = routePath;
                        dynamicPageService.autoCreateMenu(sourceEntity, finalRoutePath, null);
                        log.info("已在租户 [{}] 下为页面 [{}] 自动执行菜单保底生成", subAppId, pageCode);
                    } catch (Exception menuEx) {
                        throw new ServiceException("页面 [" + pageCode + "] 发布与保底菜单生成均失败: " + menuEx.getMessage()).setDetailMessage(menuEx.getMessage());
                    }
                }
            }
        }
    }

    /**
     * 套件安装时 page_registry 缺失，按模型表名推导默认路由（与动态页面「编译发布」规则一致）。
     */
    private String resolveInstallRoutePath(Map<String, Object> pageMap, String pageCode,
            String terminalType, Long modelId, Map<String, Object> metaData) {
        String modelTableName = null;
        if (modelId != null) {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> modelTables = (List<Map<String, Object>>) metaData.get("sys_lc_model_table");
            if (modelTables != null) {
                for (Map<String, Object> tableMap : modelTables) {
                    Object idObj = tableMap.get("id");
                    if (idObj != null && modelId.equals(Long.valueOf(idObj.toString()))) {
                        modelTableName = (String) tableMap.get("table_name");
                        break;
                    }
                }
            }
            if (StringUtils.isEmpty(modelTableName)) {
                try {
                    modelTableName = jdbcTemplate.queryForObject(
                            "SELECT table_name FROM sys_lc_model_table WHERE id = ?", String.class, modelId);
                } catch (Exception e) {
                    log.warn("[SuiteInstall] 查询模型表名失败 modelId={}: {}", modelId, e.getMessage());
                }
            }
        }
        String subCat = StringUtils.isNotEmpty(modelTableName)
                ? modelTableName
                : (pageMap.get("page_category") != null ? pageMap.get("page_category").toString() : "common");
        String termPart = LowCodeConstants.TERMINAL_MOBILE.equals(terminalType) ? "/mobile" : "";
        return termPart + "/dynamic/" + subCat + "/" + pageCode;
    }

    /**
     * 卸载套件逻辑（支持逻辑软卸载或物理硬删除）
     */
    public void uninstall(String subAppId, Long suiteId, boolean isHard) {
        SysSuite suite;
        SysSuiteSubApp installRecord;
        DynamicDataSourceContextHolder.push("MASTER");
        try {
            suite = sysSuiteMapper.selectById(suiteId);
            installRecord = sysSuiteSubAppMapper.selectBySubAppAndSuite(subAppId, suiteId);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
        if (suite == null || installRecord == null || !"2".equals(installRecord.getInstallStatus())) {
            throw new ServiceException("该套件尚未在此应用安装，无法执行卸载");
        }

        log.info("开始在应用 [{}] 卸载套件 [{}], 模式: {}", subAppId, suite.getSuiteCode(), isHard ? "硬卸载" : "软卸载");

        DynamicDataSourceContextHolder.push(subAppId);
        try {
            List<String> tableNames = jdbcTemplate.query(
                    "SELECT table_name FROM sys_lc_model_table WHERE table_name LIKE ?",
                    (rs, rowNum) -> rs.getString("table_name"),
                    "%_" + suite.getSuiteCode().toLowerCase()
            );

            List<Long> modelIds = jdbcTemplate.query(
                    "SELECT id FROM sys_lc_model_table WHERE table_name LIKE ?",
                    (rs, rowNum) -> rs.getLong("id"),
                    "%_" + suite.getSuiteCode().toLowerCase()
            );
            List<Long> catIds = jdbcTemplate.query(
                    "SELECT id FROM sys_category_tree WHERE category_type LIKE ?",
                    (rs, rowNum) -> rs.getLong("id"),
                    "%_" + suite.getSuiteCode().toLowerCase() + "%"
            );

            if (isHard) {
                // 资源分配表与配置行不由 sys_lc_model_table 声明，需在删除模型元数据之前按配置行单独清理
                cleanupResourceAllocAssets(modelIds);
                for (String tName : tableNames) {
                    jdbcTemplate.execute("DROP TABLE IF EXISTS `" + tName + "`");
                }
                jdbcTemplate.update("DELETE FROM sys_lc_model_column WHERE table_id IN (SELECT id FROM sys_lc_model_table WHERE table_name LIKE ?)", "%_" + suite.getSuiteCode().toLowerCase());
                jdbcTemplate.update("DELETE FROM sys_lc_page_source WHERE model_id IN (SELECT id FROM sys_lc_model_table WHERE table_name LIKE ?)", "%_" + suite.getSuiteCode().toLowerCase());
                jdbcTemplate.update("DELETE FROM sys_lc_page_registry WHERE model_id IN (SELECT id FROM sys_lc_model_table WHERE table_name LIKE ?)", "%_" + suite.getSuiteCode().toLowerCase());
                jdbcTemplate.update("DELETE FROM sys_lc_data_service WHERE model_id IN (SELECT id FROM sys_lc_model_table WHERE table_name LIKE ?)", "%_" + suite.getSuiteCode().toLowerCase());
                jdbcTemplate.update("DELETE FROM sys_lc_model_table WHERE table_name LIKE ?", "%_" + suite.getSuiteCode().toLowerCase());
                jdbcTemplate.update("DELETE FROM sys_category_tree WHERE category_type LIKE ?", "%_" + suite.getSuiteCode().toLowerCase() + "%");

                if (modelIds != null && !modelIds.isEmpty()) {
                    for (Long mId : modelIds) {
                        jdbcTemplate.update("DELETE FROM sys_menu WHERE perms LIKE ?", "lowcode:page:" + mId + ":%");
                    }
                }
                if (catIds != null && !catIds.isEmpty()) {
                    for (Long cId : catIds) {
                        jdbcTemplate.update("DELETE FROM sys_menu WHERE perms = ?", "lowcode:cat:" + cId);
                    }
                }
            } else {
                jdbcTemplate.update("UPDATE sys_lc_model_table SET del_flag = '2' WHERE table_name LIKE ?", "%_" + suite.getSuiteCode().toLowerCase());
                jdbcTemplate.update("UPDATE sys_lc_page_source SET status = '1' WHERE model_id IN (SELECT id FROM sys_lc_model_table WHERE table_name LIKE ?)", "%_" + suite.getSuiteCode().toLowerCase());
                jdbcTemplate.update("DELETE FROM sys_lc_page_registry WHERE model_id IN (SELECT id FROM sys_lc_model_table WHERE table_name LIKE ?)", "%_" + suite.getSuiteCode().toLowerCase());

                if (modelIds != null && !modelIds.isEmpty()) {
                    for (Long mId : modelIds) {
                        jdbcTemplate.update("UPDATE sys_menu SET status = '1' WHERE perms LIKE ?", "lowcode:page:" + mId + ":%");
                    }
                }
                if (catIds != null && !catIds.isEmpty()) {
                    for (Long cId : catIds) {
                        jdbcTemplate.update("UPDATE sys_menu SET status = '1' WHERE perms = ?", "lowcode:cat:" + cId);
                    }
                }
            }
        } finally {
            DynamicDataSourceContextHolder.poll();
        }

        SuiteCacheHelper.refreshCache(subAppId, sysCategoryTreeService);

        DynamicDataSourceContextHolder.push("MASTER");
        try {
            if (isHard) {
                sysSuiteSubAppMapper.deleteById(installRecord.getId());
            } else {
                installRecord.setInstallStatus("0");
                installRecord.setCurrentVersion("");
                sysSuiteSubAppMapper.update(installRecord);
            }
        } finally {
            DynamicDataSourceContextHolder.poll();
        }

        log.info("卸载套件 [{}] 完成", suite.getSuiteCode());
    }

    /**
     * 硬卸载时清理套件带来的资源分配资产：先删分配表，再删配置行。
     * <p>配置行按主/子模块归属匹配；配置行删除必须早于模型元数据删除，否则子查询将取不到模型 ID。
     * 早期子应用库可能没有配置表，此时仅告警跳过。</p>
     *
     * @param modelIds 套件在目标库中的模型 ID 列表
     */
    private void cleanupResourceAllocAssets(List<Long> modelIds) {
        if (modelIds == null || modelIds.isEmpty()) {
            return;
        }
        try {
            String modelCsv = SuiteSqlHelper.listToCsv(modelIds);
            List<Map<String, Object>> allocConfigs = jdbcTemplate.queryForList(
                    "SELECT * FROM sys_lc_resource_alloc_config WHERE main_model_id IN (" + modelCsv
                            + ") OR sub_model_id IN (" + modelCsv + ")");
            for (Map<String, Object> config : allocConfigs) {
                for (String column : LowCodeConstants.ResourceAlloc.TABLE_COLUMNS) {
                    Object tableNameObj = config.get(column);
                    if (tableNameObj == null || tableNameObj.toString().trim().isEmpty()) {
                        continue;
                    }
                    String tableName = tableNameObj.toString().trim().replace("`", "");
                    jdbcTemplate.execute("DROP TABLE IF EXISTS `" + tableName + "`");
                    log.info("[SuiteUninstall] 已清理资源分配表: {}", tableName);
                }
            }
            jdbcTemplate.update("DELETE FROM sys_lc_resource_alloc_config WHERE main_model_id IN (" + modelCsv
                    + ") OR sub_model_id IN (" + modelCsv + ")");
        } catch (Exception e) {
            log.warn("清理资源分配配置与分配表失败（该子库可能未启用资源分配业务模型）: {}", e.getMessage());
        }
    }

    /**
     * 套件安装后为当前子应用启用自定义组件：子库与主库均写入启用关系，
     * 避免执行网关按源应用 owner_app 拦截。
     */
    private void enableInstalledComponents(List<Map<String, Object>> components, String subAppId) {
        try {
            jdbcTemplate.execute(
                    "CREATE TABLE IF NOT EXISTS sys_lc_component_sub_app LIKE `base-ry`.sys_lc_component_sub_app");
        } catch (Exception e) {
            log.warn("子库中 sys_lc_component_sub_app 表创建失败（可能已存在）: {}", e.getMessage());
        }
        upsertComponentEnableRelations(components, subAppId);

        DynamicDataSourceContextHolder.push("MASTER");
        try {
            upsertComponentEnableRelations(components, subAppId);
        } catch (Exception e) {
            log.warn("主库写入套件组件启用关系失败: {}", e.getMessage());
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    private void upsertComponentEnableRelations(List<Map<String, Object>> components, String subAppId) {
        for (Map<String, Object> comp : components) {
            Object codeObj = comp.get("component_code");
            if (codeObj == null) {
                codeObj = comp.get("componentCode");
            }
            if (codeObj == null || StringUtils.isEmpty(codeObj.toString())) {
                continue;
            }
            jdbcTemplate.update(
                    "REPLACE INTO sys_lc_component_sub_app (id, component_code, sub_app_id, status, create_time) "
                            + "VALUES (?, ?, ?, '1', NOW())",
                    IdUtils.getSnowflakeId(), codeObj.toString(), subAppId);
        }
    }
}
