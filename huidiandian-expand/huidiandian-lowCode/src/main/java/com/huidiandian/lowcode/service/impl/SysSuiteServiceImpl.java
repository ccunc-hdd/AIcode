package com.huidiandian.lowcode.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.huidiandian.common.config.Config;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.*;
import com.huidiandian.lowcode.mapper.*;
import com.huidiandian.lowcode.domain.event.SuitePublishedEvent;
import com.huidiandian.lowcode.service.ISysSuiteService;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import com.huidiandian.lowcode.validator.SuitePackValidator;
import org.springframework.context.ApplicationEventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.huidiandian.common.annotation.DataSource;
import com.huidiandian.common.enums.DataSourceType;
import org.springframework.context.annotation.Lazy;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.deser.ContextualDeserializer;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.BeanProperty;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.core.JsonParser;
import java.text.SimpleDateFormat;
import java.text.ParseException;

/**
 * 应用套件生命周期及核心管理服务实现类
 * 遵守《阿里巴巴 Java 开发手册》规范，实现了无损升级保护、级联强校验和多租户内存缓存隔离
 */
@Service
public class SysSuiteServiceImpl implements ISysSuiteService {

    private static final Logger log = LoggerFactory.getLogger(SysSuiteServiceImpl.class);

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .setPropertyNamingStrategy(com.fasterxml.jackson.databind.PropertyNamingStrategies.SNAKE_CASE)
            .configure(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            .disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    static {
        com.fasterxml.jackson.databind.module.SimpleModule module = new com.fasterxml.jackson.databind.module.SimpleModule();
        module.addDeserializer(Integer.class, new com.fasterxml.jackson.databind.JsonDeserializer<Integer>() {
            @Override
            public Integer deserialize(com.fasterxml.jackson.core.JsonParser p, com.fasterxml.jackson.databind.DeserializationContext ctxt) throws java.io.IOException {
                if (p.hasToken(com.fasterxml.jackson.core.JsonToken.VALUE_TRUE)) {
                    return 1;
                }
                if (p.hasToken(com.fasterxml.jackson.core.JsonToken.VALUE_FALSE)) {
                    return 0;
                }
                if (p.hasToken(com.fasterxml.jackson.core.JsonToken.VALUE_NUMBER_INT)) {
                    return p.getIntValue();
                }
                if (p.hasToken(com.fasterxml.jackson.core.JsonToken.VALUE_STRING)) {
                    String text = p.getText().trim();
                    if ("true".equalsIgnoreCase(text)) {
                        return 1;
                    }
                    if ("false".equalsIgnoreCase(text)) {
                        return 0;
                    }
                    if (text.isEmpty()) {
                        return null;
                    }
                    try {
                        return Integer.parseInt(text);
                    } catch (NumberFormatException e) {
                        return (Integer) ctxt.handleWeirdStringValue(Integer.class, text, "not a valid Integer value");
                    }
                }
                if (p.hasToken(com.fasterxml.jackson.core.JsonToken.VALUE_NULL)) {
                    return null;
                }
                return (Integer) ctxt.handleUnexpectedToken(Integer.class, p);
            }
        });
        module.addDeserializer(int.class, new com.fasterxml.jackson.databind.JsonDeserializer<Integer>() {
            @Override
            public Integer deserialize(com.fasterxml.jackson.core.JsonParser p, com.fasterxml.jackson.databind.DeserializationContext ctxt) throws java.io.IOException {
                if (p.hasToken(com.fasterxml.jackson.core.JsonToken.VALUE_TRUE)) {
                    return 1;
                }
                if (p.hasToken(com.fasterxml.jackson.core.JsonToken.VALUE_FALSE)) {
                    return 0;
                }
                if (p.hasToken(com.fasterxml.jackson.core.JsonToken.VALUE_NUMBER_INT)) {
                    return p.getIntValue();
                }
                if (p.hasToken(com.fasterxml.jackson.core.JsonToken.VALUE_STRING)) {
                    String text = p.getText().trim();
                    if ("true".equalsIgnoreCase(text)) {
                        return 1;
                    }
                    if ("false".equalsIgnoreCase(text)) {
                        return 0;
                    }
                    try {
                        return Integer.parseInt(text);
                    } catch (NumberFormatException e) {
                        return (Integer) ctxt.handleWeirdStringValue(int.class, text, "not a valid int value");
                    }
                }
                return (Integer) ctxt.handleUnexpectedToken(int.class, p);
            }
        });
        module.addDeserializer(Date.class, new FlexibleDateDeserializer());
        OBJECT_MAPPER.registerModule(module);
    }

    @Autowired
    @Lazy
    private SysSuiteServiceImpl self;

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

    @Autowired
    private SysLcDynamicPageService dynamicPageService;



    @Override
    @DataSource(DataSourceType.MASTER)
    public SysSuite selectById(Long id) {
        return sysSuiteMapper.selectById(id);
    }

    @Override
    @DataSource(DataSourceType.MASTER)
    public SysSuite selectByCode(String suiteCode) {
        return sysSuiteMapper.selectByCode(suiteCode);
    }

    @Override
    @DataSource(DataSourceType.MASTER)
    public List<SysSuite> selectList(SysSuite sysSuite) {
        return sysSuiteMapper.selectList(sysSuite);
    }

    @Override
    @DataSource(DataSourceType.MASTER)
    public List<SysSuite> selectMarketList(String subAppId, String suiteName, String suiteCode) {
        return sysSuiteMapper.selectMarketList(subAppId, suiteName, suiteCode);
    }

    @Override
    public SysSuiteVersion applyUpload(String suiteCode, String suiteName, String description, String icon,
                                       List<String> dependencies, String versionNum, String releaseNote,
                                       List<Long> modelTableIds, List<Long> pageIds) {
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

        // 处理额外指定的页面 ID 列表 pageIds
        if (pageIds != null && !pageIds.isEmpty()) {
            for (Long pageId : pageIds) {
                boolean exists = false;
                for (SysLcPageSource p : pages) {
                    if (p.getId() != null && p.getId().equals(pageId)) {
                        exists = true;
                        break;
                    }
                }
                if (!exists) {
                    try {
                        List<Map<String, Object>> pageMapList = jdbcTemplate.queryForList("SELECT * FROM sys_lc_page_source WHERE id = ?", pageId);
                        if (pageMapList != null && !pageMapList.isEmpty()) {
                            Map<String, Object> pMap = pageMapList.get(0);
                            SysLcPageSource pageSource = mapToEntity(pMap, SysLcPageSource.class);
                            pages.add(pageSource);

                            String pageCode = pageSource.getPageCode();
                            String terminalType = pageSource.getTerminalType();
                            Long mId = pageSource.getModelId();

                            List<Map<String, Object>> rList;
                            if (mId != null) {
                                rList = jdbcTemplate.queryForList("SELECT * FROM sys_lc_page_registry WHERE page_code = ? AND terminal_type = ? AND model_id = ?", pageCode, terminalType, mId);
                            } else {
                                rList = jdbcTemplate.queryForList("SELECT * FROM sys_lc_page_registry WHERE page_code = ? AND terminal_type = ? AND model_id IS NULL", pageCode, terminalType);
                            }

                            for (Map<String, Object> rMap : rList) {
                                SysLcPageRegistry registry = mapToEntity(rMap, SysLcPageRegistry.class);
                                boolean regExists = false;
                                for (SysLcPageRegistry r : registries) {
                                    if (r.getId() != null && r.getId().equals(registry.getId())) {
                                        regExists = true;
                                        break;
                                    }
                                }
                                if (!regExists) {
                                    registries.add(registry);
                                }
                            }
                        }
                    } catch (Exception e) {
                        log.warn("拉取独立页面 [{}] 或其注册记录失败: {}", pageId, e.getMessage());
                    }
                }
            }
        }

        // 2. 调用打包强校验引擎
        suitePackValidator.validatePackScope(suiteCode, dependencies, modelTables, columns, dataServices);

        // 3. 构建元数据大 JSON
        Map<String, Object> bigMetadata = new HashMap<>();
        bigMetadata.put("sys_lc_model_table", jdbcTemplate.queryForList("SELECT * FROM sys_lc_model_table WHERE id IN (" + listToCsv(modelTableIds) + ")"));
        bigMetadata.put("sys_lc_model_column", jdbcTemplate.queryForList("SELECT * FROM sys_lc_model_column WHERE table_id IN (" + listToCsv(modelTableIds) + ")"));

        List<Long> allPageIds = new ArrayList<>();
        for (SysLcPageSource p : pages) {
            if (p.getId() != null) {
                allPageIds.add(p.getId());
            }
        }

        List<Long> allRegistryIds = new ArrayList<>();
        for (SysLcPageRegistry r : registries) {
            if (r.getId() != null) {
                allRegistryIds.add(r.getId());
            }
        }

        if (allPageIds.isEmpty()) {
            bigMetadata.put("sys_lc_page_source", new ArrayList<>());
        } else {
            bigMetadata.put("sys_lc_page_source", jdbcTemplate.queryForList("SELECT * FROM sys_lc_page_source WHERE id IN (" + listToCsv(allPageIds) + ")"));
        }

        if (allRegistryIds.isEmpty()) {
            bigMetadata.put("sys_lc_page_registry", new ArrayList<>());
        } else {
            bigMetadata.put("sys_lc_page_registry", jdbcTemplate.queryForList("SELECT * FROM sys_lc_page_registry WHERE id IN (" + listToCsv(allRegistryIds) + ")"));
        }

        bigMetadata.put("sys_lc_data_service", jdbcTemplate.queryForList("SELECT * FROM sys_lc_data_service WHERE model_id IN (" + listToCsv(modelTableIds) + ")"));

        // 级联查询树分类
        // 1. 优先查出带有前缀规范的分类树节点
        List<Map<String, Object>> categoryTrees = jdbcTemplate.queryForList(
                "SELECT * FROM sys_category_tree WHERE category_type LIKE ?", "lc_" + suiteCode + "_%");
        
        // 2. 补充查出本套件中低代码模型字段关联的任何分类树编码的节点（防止有没有重构前缀的分类）
        Set<String> relateCatTypes = new java.util.HashSet<>();
        if (columns != null) {
            for (SysLcModelColumn col : columns) {
                String relate = col.getRelate();
                if (StringUtils.isNotEmpty(relate)) {
                    relateCatTypes.add(relate);
                }
            }
        }
        
        if (!relateCatTypes.isEmpty()) {
            for (String catType : relateCatTypes) {
                List<Map<String, Object>> catList = jdbcTemplate.queryForList(
                        "SELECT * FROM sys_category_tree WHERE category_type = ?", catType);
                if (catList != null && !catList.isEmpty()) {
                    Set<Long> existsIds = categoryTrees.stream()
                            .map(c -> Long.valueOf(c.get("id").toString()))
                            .collect(java.util.stream.Collectors.toSet());
                    for (Map<String, Object> cat : catList) {
                        Long catId = Long.valueOf(cat.get("id").toString());
                        if (!existsIds.contains(catId)) {
                            categoryTrees.add(cat);
                        }
                    }
                }
            }
        }

        // 3. 递归补全分类的祖先父节点，确保安装时层级菜单可以完整同步
        if (categoryTrees != null && !categoryTrees.isEmpty()) {
            Set<Long> existsIds = new java.util.HashSet<>();
            for (Map<String, Object> cat : categoryTrees) {
                Object idVal = cat.get("id");
                if (idVal != null) {
                    existsIds.add(Long.valueOf(idVal.toString()));
                }
            }
            List<Map<String, Object>> parentCats = new java.util.ArrayList<>();
            for (Map<String, Object> cat : categoryTrees) {
                fetchParentCategories(cat, existsIds, parentCats);
            }
            categoryTrees.addAll(parentCats);
        }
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
        String currentSubAppId = DynamicDataSourceContextHolder.getDataSourceType();
        if (StringUtils.isEmpty(currentSubAppId) || "master".equals(currentSubAppId)) {
            currentSubAppId = "main";
        }
        SysSuiteVersion ver = self.saveSuiteMetadataInMaster(
                suiteCode, suiteName, description, icon, dependencies, versionNum, releaseNote,
                dbFilename, metaFilename, modelTables.size(), pages.size(), dataServices.size(),
                currentSubAppId);

        log.info("套件打包上架申请提交成功: {} v{}", suiteCode, versionNum);
        return ver;
    }

    @Transactional(rollbackFor = Exception.class)
    @DataSource(DataSourceType.MASTER)
    public SysSuiteVersion saveSuiteMetadataInMaster(String suiteCode, String suiteName, String description,
                                                     String icon, List<String> dependencies, String versionNum,
                                                     String releaseNote, String dbFilename, String metaFilename,
                                                     int modelCount, int pageCount, int dataServiceCount,
                                                     String ownerSubApp) {
        // 保存套件元数据记录
        SysSuite suite = sysSuiteMapper.selectByCode(suiteCode);
        boolean isNewSuite = (suite == null);
        if (isNewSuite) {
            suite = new SysSuite();
            suite.setId(IdUtils.getSnowflakeId());
            suite.setSuiteCode(suiteCode);
            suite.setSuiteName(suiteName);
            suite.setDescription(description);
            suite.setIcon(icon);
            suite.setOwnerSubApp(ownerSubApp);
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
            suite.setOwnerSubApp(ownerSubApp);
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
        briefDesc.put("modelCount", modelCount);
        briefDesc.put("pageCount", pageCount);
        briefDesc.put("dataServiceCount", dataServiceCount);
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

        return ver;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @DataSource(DataSourceType.MASTER)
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

        log.info("开始对子应用 [{}] 安装套件 [{}] 执行冲突与依赖前置校验", subAppId, suite.getSuiteCode());

        // 1. 校验物理表名冲突
        try {
            // 解析大JSON获取将要安装的所有物理表名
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
                            SysSuiteSubApp installRecord;
                            DynamicDataSourceContextHolder.push("MASTER");
                            try {
                                installRecord = sysSuiteSubAppMapper.selectBySubAppAndSuite(subAppId, suiteId);
                            } finally {
                                DynamicDataSourceContextHolder.poll();
                            }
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

            // 1. 获取/生成本地安装关联表记录，更改状态为 '1'（安装中）进行幂等置灰
            installRecord = sysSuiteSubAppMapper.selectBySubAppAndSuite(subAppId, suiteId);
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
        } finally {
            DynamicDataSourceContextHolder.poll();
        }

        log.info("启动套件物理安装流水线：AppId: {}, SuiteCode: {}, VersionNum: {}", subAppId, suite.getSuiteCode(), versionNum);

        File frontBakFolder = null;
        File frontTargetFolder = null;
        boolean isSuccess = false;
        String errorMessage = null;

        try {
            // 2. 前置冲突校验
            preCheck(subAppId, suiteId, versionNum);

            String ownerSubApp = suite.getOwnerSubApp();

            // 3. 读取元数据大 JSON
            String metaPath = ver.getMetadataPath();
            DynamicDataSourceContextHolder.push(ownerSubApp);
            File metaFile;
            try {
                metaFile = new File(Config.getUploadPath() + metaPath.replace("/profile", ""));
            } finally {
                DynamicDataSourceContextHolder.poll();
            }
            if (!metaFile.exists()) {
                throw new FileNotFoundException("元数据大JSON物理文件丢失");
            }
            Map<String, Object> metaData = OBJECT_MAPPER.readValue(metaFile, new TypeReference<Map<String, Object>>() {});

            // 4. 读取 DDL SQL 脚本并切换数据源在租户下建表
            String dbScriptPath = ver.getDbScriptPath();
            DynamicDataSourceContextHolder.push(ownerSubApp);
            File dbFile;
            try {
                dbFile = new File(Config.getUploadPath() + dbScriptPath.replace("/profile", ""));
            } finally {
                DynamicDataSourceContextHolder.poll();
            }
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
                    replaceIntoTable("sys_lc_page_source", filteredPages);
                }

                replaceIntoTable("sys_lc_page_registry", (List<Map<String, Object>>) metaData.get("sys_lc_page_registry"));
                replaceIntoTable("sys_lc_data_service", (List<Map<String, Object>>) metaData.get("sys_lc_data_service"));
                replaceIntoTable("sys_category_tree", (List<Map<String, Object>>) metaData.get("sys_category_tree"));

                // 自动在子应用中为该套件的已发布 PC 页面生成/刷新菜单，解决新子应用下载套件后看不见功能菜单的问题
                List<Map<String, Object>> pageRegistries = (List<Map<String, Object>>) metaData.get("sys_lc_page_registry");
                if (filteredPages != null && !filteredPages.isEmpty()) {
                    for (Map<String, Object> pageMap : filteredPages) {
                        String pageCode = (String) pageMap.get("page_code");
                        String terminalType = (String) pageMap.get("terminal_type");
                        Object modelIdObj = pageMap.get("model_id");
                        Long modelId = (modelIdObj != null) ? Long.valueOf(modelIdObj.toString()) : null;

                        String routePath = null;
                        if (pageRegistries != null) {
                            for (Map<String, Object> reg : pageRegistries) {
                                String rCode = (String) reg.get("page_code");
                                String rTerminal = (String) reg.get("terminal_type");
                                Object rModelIdObj = reg.get("model_id");
                                Long rModelId = (rModelIdObj != null) ? Long.valueOf(rModelIdObj.toString()) : null;

                                if (pageCode.equals(rCode) && terminalType.equals(rTerminal)
                                        && ((modelId == null && rModelId == null) || (modelId != null && modelId.equals(rModelId)))) {
                                    routePath = (String) reg.get("route_path");
                                    break;
                                }
                            }
                        }

                        if (routePath != null) {
                            try {
                                SysLcPageSource sourceEntity = mapToEntity(pageMap, SysLcPageSource.class);
                                dynamicPageService.autoCreateMenu(sourceEntity, routePath, null);
                                log.info("成功在数据源 [{}] 下自动生成/刷新页面 [{}] 的系统菜单", subAppId, pageCode);
                            } catch (Exception menuEx) {
                                log.error("自动在数据源 [{}] 下为页面 [{}] 生成菜单失败: {}", subAppId, pageCode, menuEx.getMessage(), menuEx);
                            }
                        }
                    }
                }

            } finally {
                DynamicDataSourceContextHolder.poll();
            }

            // 6. 前端物理包复制及覆盖备份
            String zipRelPath = ver.getFrontPackagePath();
            if (zipRelPath != null && !zipRelPath.trim().isEmpty()) {
                DynamicDataSourceContextHolder.push(ownerSubApp);
                File zipFile;
                try {
                    zipFile = new File(Config.getUploadPath() + zipRelPath.replace("/profile", ""));
                } finally {
                    DynamicDataSourceContextHolder.poll();
                }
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

        // 1. 切换到租户执行卸载
        DynamicDataSourceContextHolder.push(subAppId);
        try {
            // 获取该套件所拥有的所有物理表名
            List<String> tableNames = jdbcTemplate.query(
                "SELECT table_name FROM sys_lc_model_table WHERE table_name LIKE ?",
                (rs, rowNum) -> rs.getString("table_name"),
                "lc_" + suite.getSuiteCode() + "_%"
            );

            // 提前查出套件相关的模型ID与分类ID，用于同步清理/隐藏系统菜单
            List<Long> modelIds = jdbcTemplate.query(
                "SELECT id FROM sys_lc_model_table WHERE table_name LIKE ?",
                (rs, rowNum) -> rs.getLong("id"),
                "lc_" + suite.getSuiteCode() + "_%"
            );
            List<Long> catIds = jdbcTemplate.query(
                "SELECT id FROM sys_category_tree WHERE category_type LIKE ?",
                (rs, rowNum) -> rs.getLong("id"),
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

                // 物理删除对应的系统菜单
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
                // 软卸载：逻辑隐藏菜单，删除动态路由，停用模型
                jdbcTemplate.update("UPDATE sys_lc_model_table SET del_flag = '2' WHERE table_name LIKE ?", "lc_" + suite.getSuiteCode() + "_%");
                jdbcTemplate.update("UPDATE sys_lc_page_source SET status = '1' WHERE model_id IN (SELECT id FROM sys_lc_model_table WHERE table_name LIKE ?)", "lc_" + suite.getSuiteCode() + "_%");
                jdbcTemplate.update("DELETE FROM sys_lc_page_registry WHERE model_id IN (SELECT id FROM sys_lc_model_table WHERE table_name LIKE ?)", "lc_" + suite.getSuiteCode() + "_%");

                // 逻辑隐藏对应的系统菜单 (状态置为 '1')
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

        DynamicDataSourceContextHolder.push("MASTER");
        try {
            if (isHard) {
                sysSuiteSubAppMapper.deleteById(installRecord.getId());
            } else {
                installRecord.setInstallStatus("0"); // 未安装
                installRecord.setCurrentVersion("");
                sysSuiteSubAppMapper.update(installRecord);
            }
        } finally {
            DynamicDataSourceContextHolder.poll();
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
        SysSuite suite;
        SysSuiteSubApp install;
        DynamicDataSourceContextHolder.push("MASTER");
        try {
            suite = sysSuiteMapper.selectByCode(suiteCode);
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

            install = sysSuiteSubAppMapper.selectBySubAppAndSuite(subAppId, suite.getId());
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
        } finally {
            DynamicDataSourceContextHolder.poll();
        }

        log.info("低代码功能重构成功，本地生命周期已绑定 v1.0.0");
    }

    @Override
    @DataSource(DataSourceType.MASTER)
    public List<SysSuiteSubApp> selectInstallList(SysSuiteSubApp query) {
        return sysSuiteSubAppMapper.selectList(query);
    }

    @Override
    @DataSource(DataSourceType.MASTER)
    public List<SysSuiteSubApp> selectAllInstallList(String subAppId) {
        SysSuiteSubApp query = new SysSuiteSubApp();
        query.setSubAppId(subAppId);
        return sysSuiteSubAppMapper.selectList(query);
    }

    @Override
    @DataSource(DataSourceType.MASTER)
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

    /**
     * 自定义 Jackson 反序列化器，用于在低代码套件打包、解包时
     * 兼容解析多种日期时间格式（特别是包含 'T' 的 ISO-8601 格式和指定 @JsonFormat pattern 的格式）
     */
    public static class FlexibleDateDeserializer extends JsonDeserializer<Date> implements ContextualDeserializer {
        
        private final String pattern;
        
        public FlexibleDateDeserializer() {
            this.pattern = null;
        }
        
        public FlexibleDateDeserializer(String pattern) {
            this.pattern = pattern;
        }

        @Override
        public Date deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            String text = p.getText().trim();
            if (text.isEmpty()) {
                return null;
            }
            
            // 1. 如果有指定的 pattern，先尝试用指定的 pattern 解析
            if (pattern != null) {
                try {
                    return new SimpleDateFormat(pattern).parse(text);
                } catch (ParseException e) {
                    // 忽略，继续尝试其他格式
                }
            }
            
            // 2. 尝试解析带有 'T' 的 ISO 8601 格式
            if (text.contains("T")) {
                String cleanText = text.replace("T", " ");
                if (cleanText.contains("+")) {
                    cleanText = cleanText.substring(0, cleanText.indexOf("+"));
                } else if (cleanText.endsWith("Z")) {
                    cleanText = cleanText.substring(0, cleanText.length() - 1);
                }
                cleanText = cleanText.trim();
                
                String[] patterns = {"yyyy-MM-dd HH:mm:ss.SSS", "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd"};
                for (String pat : patterns) {
                    try {
                        return new SimpleDateFormat(pat).parse(cleanText);
                    } catch (ParseException e) {
                        // ignore
                    }
                }
            }
            
            // 3. 尝试直接解析 yyyy-MM-dd HH:mm:ss
            try {
                return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(text);
            } catch (ParseException e) {
                // ignore
            }
            
            // 4. 尝试解析 yyyy-MM-dd
            try {
                return new SimpleDateFormat("yyyy-MM-dd").parse(text);
            } catch (ParseException e) {
                // ignore
            }
            
            // 5. 尝试解析时间戳
            try {
                return new Date(Long.parseLong(text));
            } catch (NumberFormatException e) {
                // ignore
            }
            
            throw new IOException("Cannot deserialize Date from value: " + text);
        }

        @Override
        public JsonDeserializer<?> createContextual(DeserializationContext ctxt, BeanProperty property) throws JsonMappingException {
            if (property != null) {
                JsonFormat.Value format = ctxt.getAnnotationIntrospector().findFormat(property.getMember());
                if (format != null && format.getPattern() != null) {
                    return new FlexibleDateDeserializer(format.getPattern());
                }
            }
            return this;
        }
    }

    /**
     * 递归获取并补全父分类节点
     */
    private void fetchParentCategories(Map<String, Object> currentCat, Set<Long> existsIds, List<Map<String, Object>> collector) {
        Object parentIdVal = currentCat.get("parent_id");
        if (parentIdVal == null) {
            return;
        }
        Long parentId = Long.valueOf(parentIdVal.toString());
        if (parentId == 0L || existsIds.contains(parentId)) {
            return;
        }
        try {
            List<Map<String, Object>> parentList = jdbcTemplate.queryForList(
                    "SELECT * FROM sys_category_tree WHERE id = ?", parentId);
            if (parentList != null && !parentList.isEmpty()) {
                Map<String, Object> parentCat = parentList.get(0);
                collector.add(parentCat);
                existsIds.add(parentId);
                fetchParentCategories(parentCat, existsIds, collector);
            }
        } catch (Exception e) {
            log.warn("补全父分类节点 [{}] 异常: {}", parentId, e.getMessage());
        }
    }
}
