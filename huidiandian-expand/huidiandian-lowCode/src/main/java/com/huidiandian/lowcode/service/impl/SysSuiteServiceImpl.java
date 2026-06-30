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
import com.huidiandian.system.service.ISysCategoryTreeService;
import com.huidiandian.lowcode.validator.SuitePackValidator;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import org.springframework.context.ApplicationEventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import com.huidiandian.common.annotation.DataSource;
import com.huidiandian.common.enums.DataSourceType;
import org.springframework.context.annotation.Lazy;

import jakarta.annotation.PostConstruct;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

    private ObjectMapper objectMapper;

    @PostConstruct
    public void initObjectMapper() {
        objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .setPropertyNamingStrategy(com.fasterxml.jackson.databind.PropertyNamingStrategies.SNAKE_CASE)
                .configure(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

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
        objectMapper.registerModule(module);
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
    private ISysCategoryTreeService sysCategoryTreeService;

    @Autowired
    private SuitePackValidator suitePackValidator;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private TransactionTemplate metadataTxTemplate() {
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        template.setIsolationLevel(TransactionDefinition.ISOLATION_DEFAULT);
        return template;
    }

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

        // 1. 级联拉取元数据（支持关联表递归级联打包）
        List<SysLcModelTable> modelTables = new ArrayList<>();
        List<SysLcModelColumn> columns = new ArrayList<>();
        List<SysLcPageSource> pages = new ArrayList<>();
        List<SysLcPageRegistry> registries = new ArrayList<>();
        List<SysLcDataService> dataServices = new ArrayList<>();

        Set<Long> processedTableIds = new LinkedHashSet<>(modelTableIds);
        List<Long> tableIdList = new ArrayList<>(modelTableIds);

        for (int i = 0; i < tableIdList.size(); i++) {
            Long tableId = tableIdList.get(i);
            Map<String, Object> tableMap = jdbcTemplate.queryForMap("SELECT * FROM sys_lc_model_table WHERE id = ?", tableId);
            SysLcModelTable table = mapToEntity(tableMap, SysLcModelTable.class);
            modelTables.add(table);

            List<Map<String, Object>> colList = jdbcTemplate.queryForList("SELECT * FROM sys_lc_model_column WHERE table_id = ?", tableId);
            for (Map<String, Object> cMap : colList) {
                SysLcModelColumn column = mapToEntity(cMap, SysLcModelColumn.class);
                columns.add(column);

                // 递归抓取被此字段 relate 关联的其他模型表
                String relate = column.getRelate();
                if (StringUtils.isNotEmpty(relate)) {
                    String[] relateTables = relate.split(",");
                    for (String tbl : relateTables) {
                        tbl = tbl.trim();
                        if (StringUtils.isEmpty(tbl) || tbl.startsWith("sys_") || tbl.startsWith("gen_") || "ry_config".equalsIgnoreCase(tbl)) {
                            continue;
                        }
                        try {
                            List<Map<String, Object>> tList = jdbcTemplate.queryForList("SELECT id FROM sys_lc_model_table WHERE table_name = ?", tbl);
                            if (tList != null && !tList.isEmpty()) {
                                Long relTableId = Long.valueOf(tList.get(0).get("id").toString());
                                if (!processedTableIds.contains(relTableId)) {
                                    processedTableIds.add(relTableId);
                                    tableIdList.add(relTableId);
                                    log.info("[SuitePack] 套件打包级联补充关联模型表: {} (ID: {})", tbl, relTableId);
                                }
                            }
                        } catch (Exception ex) {
                            log.warn("检查字段关联表 [{}] 属性异常: {}", tbl, ex.getMessage());
                        }
                    }
                }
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

        // 1.5 级联拉取套件内所有页面关联的数据服务（通过 page_id 关联）
        List<Long> allCollectedPageIds = new ArrayList<>();
        for (SysLcPageSource p : pages) {
            if (p.getId() != null) {
                allCollectedPageIds.add(p.getId());
            }
        }
        if (!allCollectedPageIds.isEmpty()) {
            Set<Long> existingDsIds = new HashSet<>();
            for (SysLcDataService ds : dataServices) {
                if (ds.getId() != null) {
                    existingDsIds.add(ds.getId());
                }
            }
            try {
                List<Map<String, Object>> pageDsList = jdbcTemplate.queryForList(
                        "SELECT * FROM sys_lc_data_service WHERE page_id IN (" + listToCsv(allCollectedPageIds) + ")");
                if (pageDsList != null && !pageDsList.isEmpty()) {
                    for (Map<String, Object> dsMap : pageDsList) {
                        SysLcDataService ds = mapToEntity(dsMap, SysLcDataService.class);
                        if (ds.getId() != null && !existingDsIds.contains(ds.getId())) {
                            existingDsIds.add(ds.getId());
                            dataServices.add(ds);
                            log.info("[SuitePack] 套件打包级联补充页面关联的数据服务: {} (ID: {})", ds.getName(), ds.getId());
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("拉取页面关联的数据服务失败: {}", e.getMessage());
            }
        }

        // 2. 调用打包强校验引擎
        suitePackValidator.validatePackScope(suiteCode, dependencies, modelTables, columns, dataServices);

        // 3. 构建元数据大 JSON
        // 3. 构建元数据大 JSON
        Map<String, Object> bigMetadata = new HashMap<>();
        List<Long> finalPackTableIds = new ArrayList<>(processedTableIds);
        List<Map<String, Object>> packModelTables = jdbcTemplate.queryForList("SELECT * FROM sys_lc_model_table WHERE id IN (" + listToCsv(finalPackTableIds) + ")");
        List<Map<String, Object>> packModelColumns = jdbcTemplate.queryForList("SELECT * FROM sys_lc_model_column WHERE table_id IN (" + listToCsv(finalPackTableIds) + ")");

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

        List<Map<String, Object>> packPageSources;
        if (allPageIds.isEmpty()) {
            packPageSources = new ArrayList<>();
        } else {
            packPageSources = jdbcTemplate.queryForList("SELECT * FROM sys_lc_page_source WHERE id IN (" + listToCsv(allPageIds) + ")");
        }

        List<Map<String, Object>> packPageRegistries;
        if (allRegistryIds.isEmpty()) {
            packPageRegistries = new ArrayList<>();
        } else {
            packPageRegistries = jdbcTemplate.queryForList("SELECT * FROM sys_lc_page_registry WHERE id IN (" + listToCsv(allRegistryIds) + ")");
        }

        List<Long> finalDsIds = new ArrayList<>();
        for (SysLcDataService ds : dataServices) {
            if (ds.getId() != null) {
                finalDsIds.add(ds.getId());
            }
        }
        List<Map<String, Object>> packDataServices;
        if (finalDsIds.isEmpty()) {
            packDataServices = new ArrayList<>();
        } else {
            packDataServices = jdbcTemplate.queryForList("SELECT * FROM sys_lc_data_service WHERE id IN (" + listToCsv(finalDsIds) + ")");
        }

        // 级联查询并补全树分类（通用树节点同步）
        List<Map<String, Object>> categoryTrees = new ArrayList<>();
        Set<Long> categoryIds = new HashSet<>();

        // A. 优先查出与将要打包的模型表相关联的所有分类树节点
        for (SysLcModelTable table : modelTables) {
            String tName = table.getTableName();
            if (StringUtils.isNotEmpty(tName)) {
                List<Map<String, Object>> prefixCats = jdbcTemplate.queryForList(
                        "SELECT * FROM sys_category_tree WHERE category_type = ? OR category_type LIKE ?", tName, tName + "_%");
                if (prefixCats != null) {
                    for (Map<String, Object> cat : prefixCats) {
                        Object catIdObj = cat.get("id");
                        if (catIdObj != null) {
                            Long relId = Long.valueOf(catIdObj.toString());
                            if (!categoryIds.contains(relId)) {
                                categoryIds.add(relId);
                                categoryTrees.add(cat);
                            }
                        }
                    }
                }
            }
        }

        // B. 补充模型绑定的分类节点（模型对应的通用树节点）
        for (SysLcModelTable table : modelTables) {
            Long catId = table.getCategoryId();
            if (catId != null && catId != 0L && !categoryIds.contains(catId)) {
                List<Map<String, Object>> catList = jdbcTemplate.queryForList(
                        "SELECT * FROM sys_category_tree WHERE id = ?", catId);
                if (catList != null && !catList.isEmpty()) {
                    Map<String, Object> cat = catList.get(0);
                    categoryIds.add(catId);
                    categoryTrees.add(cat);
                }
            }
        }

        // C. 补充字段属性关联的分类节点，涵盖下拉选项、单选、复选、级联（字段相关的通用树节点）
        if (columns != null) {
            for (SysLcModelColumn col : columns) {
                String relate = col.getRelate();
                if (StringUtils.isNotEmpty(relate)) {
                    String[] rels = relate.split(",");
                    for (String r : rels) {
                        r = r.trim();
                        if (StringUtils.isEmpty(r)) {
                            continue;
                        }
                        // 1. 尝试作为 ID 数字查询
                        try {
                            if (r.matches("\\d+")) {
                                Long relId = Long.valueOf(r);
                                if (!categoryIds.contains(relId)) {
                                    List<Map<String, Object>> catList = jdbcTemplate.queryForList(
                                            "SELECT * FROM sys_category_tree WHERE id = ?", relId);
                                    if (catList != null && !catList.isEmpty()) {
                                        Map<String, Object> cat = catList.get(0);
                                        categoryIds.add(relId);
                                        categoryTrees.add(cat);
                                    }
                                }
                            }
                        } catch (Exception ex) {
                            // ignore
                        }
                        // 2. 尝试作为 category_type 查询
                        if (!isSystemTable(r)) {
                            try {
                                List<Map<String, Object>> catList = jdbcTemplate.queryForList(
                                        "SELECT * FROM sys_category_tree WHERE category_type = ?", r);
                                if (catList != null && !catList.isEmpty()) {
                                    for (Map<String, Object> cat : catList) {
                                        Object catIdObj = cat.get("id");
                                        if (catIdObj != null) {
                                            Long relId = Long.valueOf(catIdObj.toString());
                                            if (!categoryIds.contains(relId)) {
                                                categoryIds.add(relId);
                                                categoryTrees.add(cat);
                                            }
                                        }
                                    }
                                }
                            } catch (Exception ex) {
                                // ignore
                            }
                        }
                    }
                }
            }
        }

        // D. 递归补全分类节点的祖先父节点，确保安装时层级菜单可以完整同步
        if (!categoryTrees.isEmpty()) {
            List<Map<String, Object>> parentCats = new ArrayList<>();
            for (Map<String, Object> cat : categoryTrees) {
                fetchParentCategories(cat, categoryIds, parentCats);
            }
            categoryTrees.addAll(parentCats);
        }
        bigMetadata.put("sys_category_tree", categoryTrees);

        // E. 级联打包页面和分类绑定的系统菜单，并递归抓取其所有的上级菜单
        List<Map<String, Object>> menus = new ArrayList<>();
        if (pages != null && !pages.isEmpty()) {
            Set<Long> menuIds = new HashSet<>();
            List<Map<String, Object>> matchedMenus = new ArrayList<>();

            List<String> permsList = new ArrayList<>();
            for (SysLcPageSource p : pages) {
                String pCode = p.getPageCode();
                Long mId = p.getModelId();
                if (mId != null) {
                    permsList.add("lowcode:page:" + mId + ":" + pCode);
                    permsList.add("lowcode:page:" + mId + ":" + pCode + "%");
                } else {
                    permsList.add("lowcode:page:" + pCode);
                    permsList.add("lowcode:page:" + pCode + "%");
                }
            }

            if (!permsList.isEmpty()) {
                for (String perm : permsList) {
                    List<Map<String, Object>> list;
                    if (perm.endsWith("%")) {
                        list = jdbcTemplate.queryForList("SELECT * FROM sys_menu WHERE perms LIKE ?", perm);
                    } else {
                        list = jdbcTemplate.queryForList("SELECT * FROM sys_menu WHERE perms = ?", perm);
                    }
                    if (list != null) {
                        matchedMenus.addAll(list);
                    }
                }
            }

            if (!categoryTrees.isEmpty()) {
                for (Map<String, Object> cat : categoryTrees) {
                    Object catId = cat.get("id");
                    if (catId != null) {
                        List<Map<String, Object>> list = jdbcTemplate.queryForList("SELECT * FROM sys_menu WHERE perms = ?", "lowcode:cat:" + catId);
                        if (list != null) {
                            matchedMenus.addAll(list);
                        }
                    }
                }
            }

            for (Map<String, Object> menu : matchedMenus) {
                Object menuIdVal = menu.get("menu_id");
                if (menuIdVal != null) {
                    Long mId = Long.valueOf(menuIdVal.toString());
                    if (!menuIds.contains(mId)) {
                        menuIds.add(mId);
                        menus.add(menu);
                    }
                }
            }

            List<Map<String, Object>> parentMenus = new ArrayList<>();
            for (Map<String, Object> menu : menus) {
                fetchParentMenus(menu, menuIds, parentMenus);
            }
            menus.addAll(parentMenus);
        }
        bigMetadata.put("sys_lc_model_table", packModelTables);
        bigMetadata.put("sys_lc_model_column", packModelColumns);
        bigMetadata.put("sys_lc_page_source", packPageSources);
        bigMetadata.put("sys_lc_page_registry", packPageRegistries);
        bigMetadata.put("sys_lc_data_service", packDataServices);
        bigMetadata.put("sys_category_tree", categoryTrees);
        bigMetadata.put("sys_menu", menus);

        // 3.5 分析模型表名是否符合规范，并在内存中进行全局重命名映射替换
        Map<String, String> tableNameMapping = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        String suffix = "_" + suiteCode.toLowerCase();
        for (SysLcModelTable table : modelTables) {
            // 系统模块不参与表名重命名
            if ("system".equalsIgnoreCase(table.getTableCategory())) {
                continue;
            }
            String oldTableName = table.getTableName();
            if (oldTableName != null) {
                if (!oldTableName.toLowerCase().endsWith(suffix)) {
                    String newTableName = oldTableName + "_" + suiteCode.toLowerCase();
                    tableNameMapping.put(oldTableName, newTableName);
                } else {
                    // 补充补偿映射：防范打包时源码里可能仍残留不带后缀的旧表名
                    String baseTableName = oldTableName.substring(0, oldTableName.length() - suffix.length());
                    tableNameMapping.put(baseTableName, oldTableName);
                }
            }
        }

        if (!tableNameMapping.isEmpty()) {
            log.info("[SuitePack] 检测到套件内表名不符合规范，在打包上架时对大JSON元数据执行物理表名重命名映射: {}", tableNameMapping);
            replaceMetadataTableNames(bigMetadata, tableNameMapping);
        }

        // 4. 将大 JSON 保存为物理文件
        String uploadPath = Config.getUploadPath();
        File metaDir = new File(uploadPath + File.separator + "suite" + File.separator + "metadata");
        if (!metaDir.exists()) {
            metaDir.mkdirs();
        }
        String metaFilename = suiteCode + "_" + versionNum + "_metadata.json";
        File metaFile = new File(metaDir, metaFilename);
        try {
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(metaFile, bigMetadata);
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
                // 执行物理表名替换
                if (!tableNameMapping.isEmpty()) {
                    List<Map.Entry<String, String>> sortedMapping = new ArrayList<>(tableNameMapping.entrySet());
                    sortedMapping.sort((o1, o2) -> Integer.compare(o2.getKey().length(), o1.getKey().length()));
                    for (Map.Entry<String, String> entry : sortedMapping) {
                        createSql = createSql.replaceAll("(?i)\\b" + entry.getKey() + "\\b", entry.getValue());
                    }
                }
                ddlBuilder.append(createSql).append(";\n\n");
            } catch (Exception e) {
                log.error("获取表 [{}] 建表 DDL 失败, 触发降级建表逻辑: {}", table.getTableName(), e.getMessage());
                String tName = table.getTableName();
                if (!tableNameMapping.isEmpty() && tName != null && tableNameMapping.containsKey(tName)) {
                    tName = tableNameMapping.get(tName);
                }
                ddlBuilder.append(buildFallbackCreateTable(tName, table.getId(), tableNameMapping, columns));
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
            ver.setSuiteMetadata(objectMapper.writeValueAsString(briefDesc));
            ver.setDependencies(objectMapper.writeValueAsString(dependencies));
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
                throw new ServiceException("元数据大JSON文件丢失，无法进行前置校验，路径: " + metaFile.getAbsolutePath());
            }
            Map<String, Object> metaData = objectMapper.readValue(metaFile, new TypeReference<Map<String, Object>>() {});
            List<Map<String, Object>> modelTables = (List<Map<String, Object>>) metaData.get("sys_lc_model_table");

            // 升级场景下表已存在是预期行为，跳过冲突检查
            if (!isUpgrade && modelTables != null) {
                log.info("[SuitePreCheck] 安装场景，执行表冲突检查");
                // 切换到目标子数据源
                DynamicDataSourceContextHolder.push(subAppId);
                try {
                    for (Map<String, Object> table : modelTables) {
                        String tableName = (String) table.get("table_name");
                        Integer count = jdbcTemplate.queryForObject(
                            "SELECT count(1) FROM information_schema.tables WHERE table_schema = (SELECT database()) AND table_name = ?",
                            Integer.class, tableName);
                        if (count != null && count > 0) {
                            // 表已经存在，检查是否为当前套件的安装关联记录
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
                List<String> depCodes = objectMapper.readValue(depsJson, new TypeReference<List<String>>() {});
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
        List<String> createdTables = new ArrayList<>();

        try {
            // 2. 前置冲突校验
            preCheck(subAppId, suiteId, versionNum, isUpgrade);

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
                throw new FileNotFoundException("元数据大JSON物理文件丢失，路径: " + metaFile.getAbsolutePath());
            }
            log.info("[SuiteInstall] 读取元数据文件: {} (大小: {} bytes)", metaFile.getAbsolutePath(), metaFile.length());
            Map<String, Object> metaData = objectMapper.readValue(metaFile, new TypeReference<Map<String, Object>>() {});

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
                throw new FileNotFoundException("物理建表DDL文件丢失，路径: " + dbFile.getAbsolutePath());
            }
            log.info("[SuiteInstall] 读取DDL脚本: {} (大小: {} bytes)", dbFile.getAbsolutePath(), dbFile.length());
            String ddlSql = new String(Files.readAllBytes(dbFile.toPath()), StandardCharsets.UTF_8);

            // 3.5 分析模型表名是否符合规范，并在内存中进行全局重命名映射替换
            List<Map<String, Object>> modelTablesInMeta = (List<Map<String, Object>>) metaData.get("sys_lc_model_table");
            Map<String, String> tableNameMapping = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            String suiteCode = suite.getSuiteCode();
            String expectedSuffix = "_" + suiteCode.toLowerCase();
            if (modelTablesInMeta != null) {
                for (Map<String, Object> tableMap : modelTablesInMeta) {
                    // 系统模块不参与表名重命名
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
                            // 防范巧合匹配：表名虽以 _套件编码 结尾，但去掉后缀后主体过短
                            // 如 lc_gzjh 与套件编码 gzjh，去掉 _gzjh 后只剩 lc，实为前缀+编码的巧合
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
                            // 即使不需要重命名，也补充建立基础表名到带后缀表名的替换关系，以补偿替换安装时大JSON里可能残留的旧表名
                            tableNameMapping.put(baseTableName, oldTableName);
                        }
                    }
                }
            }

            if (!tableNameMapping.isEmpty()) {
                log.info("检测到套件内表名不符合规范，在安装时自动执行重命名映射: {}", tableNameMapping);
                // 对表名重命名映射关系按 Key 长度进行降序排序，确保长表名优先被替换，防止子串冲突
                List<Map.Entry<String, String>> sortedMapping = new ArrayList<>(tableNameMapping.entrySet());
                sortedMapping.sort((o1, o2) -> Integer.compare(o2.getKey().length(), o1.getKey().length()));

                // A. 替换 DDL 语句中的表名
                ddlSql = safeReplaceTableNames(ddlSql, tableNameMapping);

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
                                categoryType = newT; // 更新局部变量
                            } else if (categoryType.startsWith(oldT + "_")) {
                                String replaced = categoryType.replaceFirst("^" + oldT + "_", newT + "_");
                                tableMap.put("category_type", replaced);
                                categoryType = replaced; // 更新局部变量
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
                            vueSource = safeReplaceTableNames(vueSource, tableNameMapping);
                            pageMap.put("vue_source", vueSource);
                        }
                        String modelTableName = (String) pageMap.get("model_table_name");
                        if (StringUtils.isNotEmpty(modelTableName)) {
                            for (Map.Entry<String, String> entry : sortedMapping) {
                                String oldT = entry.getKey();
                                String newT = entry.getValue();
                                if (modelTableName.equals(oldT)) {
                                    pageMap.put("model_table_name", newT);
                                    modelTableName = newT; // 更新局部变量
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
                            executeSql = safeReplaceTableNames(executeSql, tableNameMapping);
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
                            regMap.put("route_path", safeReplaceTableNames(routePath, tableNameMapping));
                        }
                    }
                }

                // G. 替换 sys_menu 中的 path 和 component
                List<Map<String, Object>> menusList = (List<Map<String, Object>>) metaData.get("sys_menu");
                if (menusList != null) {
                    for (Map<String, Object> menuMap : menusList) {
                        String mPath = (String) menuMap.get("path");
                        if (StringUtils.isNotEmpty(mPath)) {
                            menuMap.put("path", safeReplaceTableNames(mPath, tableNameMapping));
                        }
                        String mComponent = (String) menuMap.get("component");
                        if (StringUtils.isNotEmpty(mComponent)) {
                            menuMap.put("component", safeReplaceTableNames(mComponent, tableNameMapping));
                        }
                    }
                }

                // H. 替换 sys_category_tree 中的 category_type, node_value 和 ext_data
                List<Map<String, Object>> catTrees = (List<Map<String, Object>>) metaData.get("sys_category_tree");
                if (catTrees != null) {
                    for (Map<String, Object> catMap : catTrees) {
                        String categoryType = (String) catMap.get("category_type");
                        if (StringUtils.isNotEmpty(categoryType)) {
                            catMap.put("category_type", safeReplaceTableNames(categoryType, tableNameMapping));
                        }
                        String nodeValue = (String) catMap.get("node_value");
                        if (StringUtils.isNotEmpty(nodeValue)) {
                            catMap.put("node_value", safeReplaceTableNames(nodeValue, tableNameMapping));
                        }
                        String extData = (String) catMap.get("ext_data");
                        if (StringUtils.isNotEmpty(extData)) {
                            catMap.put("ext_data", safeReplaceTableNames(extData, tableNameMapping));
                        }
                    }
                }
            }

            log.info("切换数据源至 [{}]，执行物理建表...", subAppId);
            DynamicDataSourceContextHolder.push(subAppId);
            try {
                // 阶段一：执行 DDL 建表（MySQL DDL 隐式提交，必须独立阶段并支持回滚）
                createdTables = executeDdlWithRollback(ddlSql);
                log.info("物理建表成功，共创建/确认表 [{}] 张: {}", createdTables.size(), createdTables);

                // 阶段二：在独立事务内导入元数据 + 菜单 + 自动发布（任一失败整体回滚）
                try {
                    metadataTxTemplate().executeWithoutResult(status -> doImportMetadataAndPublish(metaData, isUpgrade, subAppId));
                } catch (Exception importEx) {
                    // 元数据导入事务失败时，先把已经创建出来的物理表清理掉，再把异常往上抛
                    log.error("套件元数据导入失败，开始回滚已建物理表", importEx);
                    rollbackCreatedTables(createdTables);
                    throw importEx;
                }

            } finally {
                DynamicDataSourceContextHolder.poll();
            }

            // 7. 清空/刷新对应数据源的菜单、路由及元数据缓存
            refreshCache(subAppId);

            isSuccess = true;
            log.info("套件物理安装成功: {} v{}", suite.getSuiteCode(), versionNum);

        } catch (Exception e) {
            errorMessage = e.getMessage() != null ? e.getMessage() : e.toString();
            log.error("套件物理安装流水线异常！触发软回滚恢复: {}", errorMessage, e);
            try {
                DynamicDataSourceContextHolder.push(subAppId);
                if (createdTables != null && !createdTables.isEmpty()) {
                    Set<String> failedRollbackTables = rollbackCreatedTables(createdTables);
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
                "%_" + suite.getSuiteCode().toLowerCase()
            );

            // 提前查出套件相关的模型ID与分类ID，用于同步清理/隐藏系统菜单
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
                // 硬卸载：物理 DROP TABLE 并彻底清理
                for (String tName : tableNames) {
                    jdbcTemplate.execute("DROP TABLE IF EXISTS `" + tName + "`");
                }
                // 清理低代码系统库中的元数据记录
                jdbcTemplate.update("DELETE FROM sys_lc_model_column WHERE table_id IN (SELECT id FROM sys_lc_model_table WHERE table_name LIKE ?)", "%_" + suite.getSuiteCode().toLowerCase());
                jdbcTemplate.update("DELETE FROM sys_lc_page_source WHERE model_id IN (SELECT id FROM sys_lc_model_table WHERE table_name LIKE ?)", "%_" + suite.getSuiteCode().toLowerCase());
                jdbcTemplate.update("DELETE FROM sys_lc_page_registry WHERE model_id IN (SELECT id FROM sys_lc_model_table WHERE table_name LIKE ?)", "%_" + suite.getSuiteCode().toLowerCase());
                jdbcTemplate.update("DELETE FROM sys_lc_data_service WHERE model_id IN (SELECT id FROM sys_lc_model_table WHERE table_name LIKE ?)", "%_" + suite.getSuiteCode().toLowerCase());
                jdbcTemplate.update("DELETE FROM sys_lc_model_table WHERE table_name LIKE ?", "%_" + suite.getSuiteCode().toLowerCase());
                jdbcTemplate.update("DELETE FROM sys_category_tree WHERE category_type LIKE ?", "%_" + suite.getSuiteCode().toLowerCase() + "%");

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
                jdbcTemplate.update("UPDATE sys_lc_model_table SET del_flag = '2' WHERE table_name LIKE ?", "%_" + suite.getSuiteCode().toLowerCase());
                jdbcTemplate.update("UPDATE sys_lc_page_source SET status = '1' WHERE model_id IN (SELECT id FROM sys_lc_model_table WHERE table_name LIKE ?)", "%_" + suite.getSuiteCode().toLowerCase());
                jdbcTemplate.update("DELETE FROM sys_lc_page_registry WHERE model_id IN (SELECT id FROM sys_lc_model_table WHERE table_name LIKE ?)", "%_" + suite.getSuiteCode().toLowerCase());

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

        String suffix = "_" + suiteCode.toLowerCase();
        if (oldTableName.toLowerCase().endsWith(suffix)) {
            throw new ServiceException("该表已经具有合规的套件后缀，无需重构");
        }

        String newTableName = oldTableName + "_" + suiteCode.toLowerCase();
        log.info("启动低代码功能重构向导：AppId: {}, 旧表: {}, 新表: {}", subAppId, oldTableName, newTableName);

        // 1. 切换到租户数据源执行物理表重命名与全链路更新
        DynamicDataSourceContextHolder.push(subAppId);
        try {
            // 物理重命名表
            jdbcTemplate.execute(String.format("RENAME TABLE `%s` TO `%s` ", oldTableName, newTableName));

            // 更新模型表元数据表名
            jdbcTemplate.update("UPDATE sys_lc_model_table SET table_name = ? WHERE table_name = ?", newTableName, oldTableName);


            Map<String, String> mapping = Collections.singletonMap(oldTableName, newTableName);

            // 更新字段列的 relate 外键引用指向
            List<Map<String, Object>> columns = jdbcTemplate.queryForList("SELECT id, relate FROM sys_lc_model_column WHERE relate LIKE ?", "%" + oldTableName + "%");
            for (Map<String, Object> col : columns) {
                Long colId = ((Number) col.get("id")).longValue();
                String relate = (String) col.get("relate");
                if (StringUtils.isNotEmpty(relate)) {
                    jdbcTemplate.update("UPDATE sys_lc_model_column SET relate = ? WHERE id = ?", safeReplaceTableNames(relate, mapping), colId);
                }
            }

            // 更新树分类的 category_type、node_value、ext_data
            List<Map<String, Object>> cats = jdbcTemplate.queryForList(
                    "SELECT id, category_type, node_value, ext_data FROM sys_category_tree WHERE category_type LIKE ? OR node_value LIKE ? OR ext_data LIKE ?",
                    "%" + oldTableName + "%", "%" + oldTableName + "%", "%" + oldTableName + "%");
            for (Map<String, Object> cat : cats) {
                Long catId = ((Number) cat.get("id")).longValue();
                String catType = (String) cat.get("category_type");
                String nodeVal = (String) cat.get("node_value");
                String extData = (String) cat.get("ext_data");
                
                String newCatType = safeReplaceTableNames(catType, mapping);
                String newNodeVal = safeReplaceTableNames(nodeVal, mapping);
                String newExtData = safeReplaceTableNames(extData, mapping);
                
                jdbcTemplate.update("UPDATE sys_category_tree SET category_type = ?, node_value = ?, ext_data = ? WHERE id = ?",
                        newCatType, newNodeVal, newExtData, catId);
            }

            // 精准正则全文替换页面 Vue 源码中的表名和分类树属性引用
            List<Map<String, Object>> pages = jdbcTemplate.queryForList("SELECT id, vue_source FROM sys_lc_page_source");
            for (Map<String, Object> page : pages) {
                Long pageId = ((Number) page.get("id")).longValue();
                String vueSource = (String) page.get("vue_source");
                if (vueSource != null && vueSource.contains(oldTableName)) {
                    String newSource = safeReplaceTableNames(vueSource, mapping);
                    jdbcTemplate.update("UPDATE sys_lc_page_source SET vue_source = ? WHERE id = ?", newSource, pageId);
                }
            }

            // 更新数据服务中的 SQL 表名引用 (边界词匹配及前缀匹配)
            List<Map<String, Object>> dataServices = jdbcTemplate.queryForList("SELECT id, execute_sql FROM sys_lc_data_service");
            for (Map<String, Object> ds : dataServices) {
                Long dsId = ((Number) ds.get("id")).longValue();
                String sql = (String) ds.get("execute_sql");
                if (sql != null && sql.toLowerCase().contains(oldTableName.toLowerCase())) {
                    String newSql = safeReplaceTableNames(sql, mapping);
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
            String json = objectMapper.writeValueAsString(map);
            return objectMapper.readValue(json, clazz);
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
     * 阶段二：导入套件元数据 + 菜单元数据 + 页面自动发布编译。
     * 该方法必须运行在事务上下文（{@code PROPAGATION_REQUIRES_NEW}）内，任一异常会触发整体回滚。
     */
    private void doImportMetadataAndPublish(Map<String, Object> metaData, boolean isUpgrade, String subAppId) {
        int modelCount = countList(metaData, "sys_lc_model_table");
        int pageCount = countList(metaData, "sys_lc_page_source");
        int dsCount = countList(metaData, "sys_lc_data_service");
        log.info("[SuiteInstall] 开始在租户 [{}] 下导入套件元数据 (模型表: {} / 页面: {} / 数据服务: {})，升级模式: {}",
                subAppId, modelCount, pageCount, dsCount, isUpgrade);

        // 定制化升级保护：先取当前已被用户定制的页面编码列表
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

        // 自动批量导入菜单数据
        List<Map<String, Object>> menusInMeta = (List<Map<String, Object>>) metaData.get("sys_menu");
        if (menusInMeta != null && !menusInMeta.isEmpty()) {
            replaceIntoTable("sys_menu", menusInMeta);
            log.info("成功在租户下导入菜单元数据条数: {}", menusInMeta.size());
        }

        // 自动为安装的页面在子应用下执行物理编译生成，防止访问 404
        List<Map<String, Object>> pageRegistries = (List<Map<String, Object>>) metaData.get("sys_lc_page_registry");
        if (filteredPages != null && !filteredPages.isEmpty()) {
            log.info("开始在租户 [{}] 下对套件动态页面执行物理发布编译...", subAppId);
            for (Map<String, Object> pageMap : filteredPages) {
                String pageCode = (String) pageMap.get("page_code");
                if (pageCode == null) continue;
                String terminalType = (String) pageMap.get("terminal_type");
                Object modelIdObj = pageMap.get("model_id");
                Long modelId = (modelIdObj != null) ? Long.valueOf(modelIdObj.toString()) : null;
                String pageCategory = pageMap.get("page_category") != null ? pageMap.get("page_category").toString() : null;

                String routePath = null;
                String currentVersion = "v1.0.0";
                if (pageRegistries != null) {
                    for (Map<String, Object> reg : pageRegistries) {
                        String rCode = (String) reg.get("page_code");
                        String rTerminal = (String) reg.get("terminal_type");
                        if (rCode == null) continue;
                        Object rModelIdObj = reg.get("model_id");
                        Long rModelId = (rModelIdObj != null) ? Long.valueOf(rModelIdObj.toString()) : null;

                        if (java.util.Objects.equals(pageCode, rCode) && java.util.Objects.equals(terminalType, rTerminal)
                                && ((modelId == null && rModelId == null) || (modelId != null && modelId.equals(rModelId)))) {
                            routePath = (String) reg.get("route_path");
                            if (reg.get("current_version") != null && !reg.get("current_version").toString().isEmpty()) {
                                currentVersion = reg.get("current_version").toString();
                            }
                            break;
                        }
                    }
                }

                if (routePath != null) {
                    try {
                        PagePublishDTO publishDTO = new PagePublishDTO();
                        publishDTO.setPageCode(pageCode);
                        publishDTO.setVersionNum(currentVersion);
                        publishDTO.setRoutePath(routePath);
                        publishDTO.setTerminalType(terminalType);
                        publishDTO.setModelId(modelId);
                        publishDTO.setPageCategory(pageCategory);

                        // 在同一事务内执行页面发布编译（不能使用 REQUIRES_NEW，否则发布步骤看不到前一步 replaceIntoTable 刚写入的数据）
                        dynamicPageService.executePublish(publishDTO);
                        log.info("成功在租户 [{}] 下对页面 [{}] 执行发布编译", subAppId, pageCode);
                    } catch (Exception pubEx) {
                        log.error("在租户 [{}] 下对页面 [{}] 执行物理编译发布失败，触发保底菜单生成: {}", subAppId, pageCode, pubEx.getMessage());
                        try {
                            SysLcPageSource sourceEntity = mapToEntity(pageMap, SysLcPageSource.class);
                            final String finalRoutePath = routePath;
                            dynamicPageService.autoCreateMenu(sourceEntity, finalRoutePath, null);
                            log.info("已在租户 [{}] 下为页面 [{}] 自动执行菜单保底生成", subAppId, pageCode);
                        } catch (Exception menuEx) {
                            // 编译与保底菜单两道工序都失败时，必须冒泡让事务整体回滚，避免出现半成品页面
                            throw new ServiceException("页面 [" + pageCode + "] 发布与保底菜单生成均失败: " + menuEx.getMessage()).setDetailMessage(menuEx.getMessage());
                        }
                    }
                }
            }
        }
    }

    /**
     * 拆分 DDL 脚本：逐字符扫描，跳过单行注释(--)与多行注释(/* *\/)、字符串字面量、单引号字符串，
     * 只在语句外的分号处切分，避免注释内或字符串内的分号被误切。
     * 该实现足以应付由 SHOW CREATE TABLE 生成的建表脚本。
     */
    private List<String> splitSqlStatements(String ddlSql) {
        List<String> statements = new ArrayList<>();
        if (ddlSql == null || ddlSql.isEmpty()) {
            return statements;
        }
        StringBuilder current = new StringBuilder();
        int len = ddlSql.length();
        int i = 0;
        while (i < len) {
            char ch = ddlSql.charAt(i);
            // 多行注释
            if (ch == '/' && i + 1 < len && ddlSql.charAt(i + 1) == '*') {
                int end = ddlSql.indexOf("*/", i + 2);
                if (end < 0) {
                    // 未闭合的注释：视为直到结尾
                    i = len;
                } else {
                    i = end + 2;
                }
                continue;
            }
            // 单行注释
            if (ch == '-' && i + 1 < len && ddlSql.charAt(i + 1) == '-') {
                int nl = ddlSql.indexOf('\n', i + 2);
                if (nl < 0) {
                    i = len;
                } else {
                    current.append(ddlSql, i, nl);
                    i = nl;
                }
                continue;
            }
            // 反引号/双引号包裹的标识符
            if (ch == '`' || ch == '"') {
                char quote = ch;
                current.append(ch);
                i++;
                while (i < len) {
                    char c = ddlSql.charAt(i);
                    current.append(c);
                    if (c == '\\' && i + 1 < len) {
                        current.append(ddlSql.charAt(i + 1));
                        i += 2;
                        continue;
                    }
                    if (c == quote) {
                        i++;
                        break;
                    }
                    i++;
                }
                continue;
            }
            // 单引号字符串
            if (ch == '\'') {
                current.append(ch);
                i++;
                while (i < len) {
                    char c = ddlSql.charAt(i);
                    current.append(c);
                    if (c == '\\' && i + 1 < len) {
                        current.append(ddlSql.charAt(i + 1));
                        i += 2;
                        continue;
                    }
                    if (c == '\'') {
                        // 处理 SQL 标准的 '' 转义
                        if (i + 1 < len && ddlSql.charAt(i + 1) == '\'') {
                            current.append('\'');
                            i += 2;
                            continue;
                        }
                        i++;
                        break;
                    }
                    i++;
                }
                continue;
            }
            // 语句分界
            if (ch == ';') {
                String stmt = current.toString().trim();
                if (!stmt.isEmpty()) {
                    statements.add(stmt);
                }
                current.setLength(0);
                i++;
                continue;
            }
            current.append(ch);
            i++;
        }
        String tail = current.toString().trim();
        if (!tail.isEmpty()) {
            statements.add(tail);
        }
        return statements;
    }

    /**
     * 阶段一：执行 DDL 建表，并记录本阶段已建的物理表名，便于后续阶段失败时回滚。
     * MySQL 的 DDL 默认隐式提交，所以无法依赖事务回滚；必须显式 DROP。
     */
    private List<String> executeDdlWithRollback(String ddlSql) {
        List<String> createdTables = new ArrayList<>();
        List<String> statements = splitSqlStatements(ddlSql);
        try {
            for (String stmt : statements) {
                String upper = stmt.toUpperCase();
                if (upper.startsWith("CREATE TABLE")) {
                    String tName = extractTableNameFromCreate(stmt);
                    if (tName != null) {
                        createdTables.add(tName);
                    }
                }
                jdbcTemplate.execute(stmt);
            }
        } catch (Exception e) {
            log.error("DDL 执行失败，开始回滚已建物理表: {}", createdTables, e);
            Set<String> failedRollbackTables = rollbackCreatedTables(createdTables);
            if (!failedRollbackTables.isEmpty()) {
                log.error("严重警告：以下物理表回滚失败，需人工清理: {}", failedRollbackTables);
                throw new ServiceException(String.format(
                        "执行物理建表DDL失败: %s。【残留表需人工清理: %s】",
                        e.getMessage(), String.join(",", failedRollbackTables)))
                        .setDetailMessage(e.getMessage());
            }
            throw new ServiceException("执行物理建表DDL失败: " + e.getMessage()).setDetailMessage(e.getMessage());
        }
        return createdTables;
    }

    /**
     * 从 CREATE TABLE [IF NOT EXISTS] `table_name` 语句中提取表名。
     */
    private String extractTableNameFromCreate(String stmt) {
        if (stmt == null) {
            return null;
        }
        String[] tokens = stmt.split("\\s+");
        for (int k = 0; k < tokens.length - 1; k++) {
            if ("TABLE".equalsIgnoreCase(tokens[k])) {
                String next = tokens[k + 1];
                if ("IF".equalsIgnoreCase(next)) {
                    // CREATE TABLE IF NOT EXISTS `xxx`
                    for (int m = k + 2; m < tokens.length; m++) {
                        String t = tokens[m];
                        if (!"NOT".equalsIgnoreCase(t) && !"EXISTS".equalsIgnoreCase(t)) {
                            return stripQuotes(t);
                        }
                    }
                    return null;
                }
                return stripQuotes(next);
            }
        }
        return null;
    }

    private String stripQuotes(String name) {
        if (name == null) {
            return null;
        }
        String t = name.trim();
        if (t.length() >= 2 && (t.charAt(0) == '`' && t.charAt(t.length() - 1) == '`'
                || t.charAt(0) == '"' && t.charAt(t.length() - 1) == '"')) {
            return t.substring(1, t.length() - 1);
        }
        // 去掉尾部括号或分号残留
        int paren = t.indexOf('(');
        if (paren > 0) {
            t = t.substring(0, paren);
        }
        return t.trim();
    }

    /**
     * 清理阶段一中已经创建出来的物理表。逆序 DROP，避免外键依赖顺序错误。
     * 内置最多 3 次重试（间隔 1s / 2s / 4s），返回最终仍无法删除的表名集合。
     *
     * @return 回滚失败（重试后仍无法删除）的表名集合，空集表示全部清理成功
     */
    private Set<String> rollbackCreatedTables(List<String> createdTables) {
        Set<String> failedTables = new LinkedHashSet<>();
        if (createdTables == null || createdTables.isEmpty()) {
            return failedTables;
        }
        List<String> reversed = new ArrayList<>(createdTables);
        Collections.reverse(reversed);
        for (String tName : reversed) {
            boolean dropped = false;
            String safeName = tName.replace("`", "");
            for (int attempt = 0; attempt < 3; attempt++) {
                try {
                    jdbcTemplate.execute("DROP TABLE IF EXISTS `" + safeName + "`");
                    log.warn("DDL 回滚：清理已建物理表 [{}] (第{}次尝试成功)", tName, attempt + 1);
                    dropped = true;
                    break;
                } catch (Exception dropEx) {
                    if (attempt < 2) {
                        long delayMs = (long) Math.pow(2, attempt) * 1000L;
                        log.warn("DDL 回滚清理表 [{}] 第{}次失败，{}ms后重试: {}",
                                tName, attempt + 1, delayMs, dropEx.getMessage());
                        try {
                            Thread.sleep(delayMs);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                    } else {
                        log.error("DDL 回滚清理表 [{}] 3次重试均失败，最终错误: {}", tName, dropEx.getMessage());
                    }
                }
            }
            if (!dropped) {
                failedTables.add(safeName);
            }
        }
        return failedTables;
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
            // 同时清理分类树 Redis 缓存，确保套件安装/卸载/重构后分类树数据即时生效
            sysCategoryTreeService.clearCategoryTreeCache();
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

    /**
     * 递归获取并补全父菜单元数据
     */
    private void fetchParentMenus(Map<String, Object> currentMenu, Set<Long> existsIds, List<Map<String, Object>> collector) {
        Object parentIdVal = currentMenu.get("parent_id");
        if (parentIdVal == null) {
            return;
        }
        Long parentId = Long.valueOf(parentIdVal.toString());
        if (parentId == 0L || existsIds.contains(parentId)) {
            return;
        }
        try {
            List<Map<String, Object>> parentList = jdbcTemplate.queryForList(
                    "SELECT * FROM sys_menu WHERE menu_id = ?", parentId);
            if (parentList != null && !parentList.isEmpty()) {
                Map<String, Object> parentMenu = parentList.get(0);
                collector.add(parentMenu);
                Object pMenuIdObj = parentMenu.get("menu_id");
                if (pMenuIdObj != null) {
                    existsIds.add(Long.valueOf(pMenuIdObj.toString()));
                }
                fetchParentMenus(parentMenu, existsIds, collector);
            }
        } catch (Exception e) {
            log.warn("补全父菜单节点 [{}] 异常: {}", parentId, e.getMessage());
        }
    }

    private void replaceMetadataTableNames(Map<String, Object> bigMetadata, Map<String, String> tableNameMapping) {
        if (tableNameMapping == null || tableNameMapping.isEmpty()) {
            return;
        }

        // 1. 替换 sys_lc_model_table
        List<Map<String, Object>> modelTables = (List<Map<String, Object>>) bigMetadata.get("sys_lc_model_table");
        if (modelTables != null) {
            for (Map<String, Object> tableMap : modelTables) {
                String oldTableName = (String) tableMap.get("table_name");
                if (StringUtils.isNotEmpty(oldTableName) && tableNameMapping.containsKey(oldTableName)) {
                    tableMap.put("table_name", tableNameMapping.get(oldTableName));
                }
                String categoryType = (String) tableMap.get("category_type");
                if (StringUtils.isNotEmpty(categoryType)) {
                    tableMap.put("category_type", safeReplaceTableNames(categoryType, tableNameMapping));
                }
            }
        }

        // 2. 替换 sys_lc_model_column
        List<Map<String, Object>> columnsList = (List<Map<String, Object>>) bigMetadata.get("sys_lc_model_column");
        if (columnsList != null) {
            for (Map<String, Object> colMap : columnsList) {
                String oldTableName = (String) colMap.get("table_name");
                if (StringUtils.isNotEmpty(oldTableName) && tableNameMapping.containsKey(oldTableName)) {
                    colMap.put("table_name", tableNameMapping.get(oldTableName));
                }
                String relate = (String) colMap.get("relate");
                if (StringUtils.isNotEmpty(relate)) {
                    colMap.put("relate", safeReplaceTableNames(relate, tableNameMapping));
                }
            }
        }

        // 3. 替换 sys_lc_page_source
        List<Map<String, Object>> pagesList = (List<Map<String, Object>>) bigMetadata.get("sys_lc_page_source");
        if (pagesList != null) {
            for (Map<String, Object> pageMap : pagesList) {
                String vueSource = (String) pageMap.get("vue_source");
                if (StringUtils.isNotEmpty(vueSource)) {
                    pageMap.put("vue_source", safeReplaceTableNames(vueSource, tableNameMapping));
                }
                String modelTableName = (String) pageMap.get("model_table_name");
                if (StringUtils.isNotEmpty(modelTableName)) {
                    if (tableNameMapping.containsKey(modelTableName)) {
                        pageMap.put("model_table_name", tableNameMapping.get(modelTableName));
                    }
                }
            }
        }

        // 4. 替换 sys_lc_data_service
        List<Map<String, Object>> dsList = (List<Map<String, Object>>) bigMetadata.get("sys_lc_data_service");
        if (dsList != null) {
            for (Map<String, Object> dsMap : dsList) {
                String executeSql = (String) dsMap.get("execute_sql");
                if (StringUtils.isNotEmpty(executeSql)) {
                    dsMap.put("execute_sql", safeReplaceTableNames(executeSql, tableNameMapping));
                }
                String customSql = (String) dsMap.get("custom_sql");
                if (StringUtils.isNotEmpty(customSql)) {
                    dsMap.put("custom_sql", safeReplaceTableNames(customSql, tableNameMapping));
                }
            }
        }

        // 5. 替换 sys_lc_page_registry
        List<Map<String, Object>> registriesList = (List<Map<String, Object>>) bigMetadata.get("sys_lc_page_registry");
        if (registriesList != null) {
            for (Map<String, Object> regMap : registriesList) {
                String routePath = (String) regMap.get("route_path");
                if (StringUtils.isNotEmpty(routePath)) {
                    regMap.put("route_path", safeReplaceTableNames(routePath, tableNameMapping));
                }
            }
        }

        // 6. 替换 sys_menu
        List<Map<String, Object>> menusList = (List<Map<String, Object>>) bigMetadata.get("sys_menu");
        if (menusList != null) {
            for (Map<String, Object> menuMap : menusList) {
                String mPath = (String) menuMap.get("path");
                if (StringUtils.isNotEmpty(mPath)) {
                    menuMap.put("path", safeReplaceTableNames(mPath, tableNameMapping));
                }
                String mComponent = (String) menuMap.get("component");
                if (StringUtils.isNotEmpty(mComponent)) {
                    menuMap.put("component", safeReplaceTableNames(mComponent, tableNameMapping));
                }
            }
        }

        // 7. 替换 sys_category_tree
        List<Map<String, Object>> catTrees = (List<Map<String, Object>>) bigMetadata.get("sys_category_tree");
        if (catTrees != null) {
            for (Map<String, Object> catMap : catTrees) {
                String categoryType = (String) catMap.get("category_type");
                if (StringUtils.isNotEmpty(categoryType)) {
                    catMap.put("category_type", safeReplaceTableNames(categoryType, tableNameMapping));
                }
                String nodeValue = (String) catMap.get("node_value");
                if (StringUtils.isNotEmpty(nodeValue)) {
                    catMap.put("node_value", safeReplaceTableNames(nodeValue, tableNameMapping));
                }
                String extData = (String) catMap.get("ext_data");
                if (StringUtils.isNotEmpty(extData)) {
                    catMap.put("ext_data", safeReplaceTableNames(extData, tableNameMapping));
                }
            }
        }
    }

    /**
     * 安全地替换文本中的表名，防止重叠/双重替换 bug。
     */
    private String safeReplaceTableNames(String source, Map<String, String> tableNameMapping) {
        if (StringUtils.isEmpty(source) || tableNameMapping == null || tableNameMapping.isEmpty()) {
            return source;
        }
        
        // 按照 Key 长度降序排序，确保长表名优先被处理，防止子串冲突
        List<Map.Entry<String, String>> sortedMapping = new ArrayList<>(tableNameMapping.entrySet());
        sortedMapping.sort((o1, o2) -> Integer.compare(o2.getKey().length(), o1.getKey().length()));
        
        String result = source;
        for (Map.Entry<String, String> entry : sortedMapping) {
            String oldT = entry.getKey();
            String newT = entry.getValue();
            
            // 构造专属正则表达式，匹配包含 oldT 作为子串的合法标识符（忽略大小写）
            String regex = "(?i)\\b[a-zA-Z0-9_]*" + Pattern.quote(oldT) + "[a-zA-Z0-9_]*\\b";
            Pattern pattern = Pattern.compile(regex);
            Matcher matcher = pattern.matcher(result);
            StringBuilder sb = new StringBuilder();
            
            while (matcher.find()) {
                String matched = matcher.group();
                boolean alreadyReplaced = false;
                
                // 核心安全检查：如果匹配到的完整词中已经包含了任何一个新表名（不区分大小写），则说明该位置已被替换，直接跳过
                for (String tNew : tableNameMapping.values()) {
                    if (matched.toLowerCase().contains(tNew.toLowerCase())) {
                        alreadyReplaced = true;
                        break;
                    }
                }
                
                String replacement;
                if (alreadyReplaced) {
                    replacement = matched;
                } else {
                    // 精准替换标识符内部的旧表名
                    replacement = matched.replaceAll("(?i)" + Pattern.quote(oldT), Matcher.quoteReplacement(newT));
                }
                matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
            }
            matcher.appendTail(sb);
            result = sb.toString();
        }
        return result;
    }

    /**
     * 降级建表逻辑：当 SHOW CREATE TABLE 不可用时，从已拉取的字段列元数据生成完整的建表语句。
     * 至少保证 id / del_flag 两个核心字段存在。
     */
    private String buildFallbackCreateTable(String tName, Long tableId, Map<String, String> tableNameMapping,
                                              List<SysLcModelColumn> columnList) {
        StringBuilder ddl = new StringBuilder();
        ddl.append("CREATE TABLE IF NOT EXISTS `").append(tName).append("` (\n");
        ddl.append("  `id` BIGINT NOT NULL PRIMARY KEY COMMENT '主键',\n");

        // 从已拉取的字段列元数据列表中筛选属于此表的字段
        for (SysLcModelColumn col : columnList) {
            if (col.getTableId() != null && col.getTableId().equals(tableId)
                    && col.getColumnName() != null && !"id".equalsIgnoreCase(col.getColumnName())
                    && !"del_flag".equalsIgnoreCase(col.getColumnName())) {
                String colType = col.getColumnType();
                if (colType == null || colType.trim().isEmpty()) {
                    colType = "VARCHAR(255)";
                }
                String nullable = (col.getIsRequired() != null && col.getIsRequired() == 1) ? " NOT NULL" : "";
                String comment = (col.getColumnComment() != null && !col.getColumnComment().isEmpty())
                        ? " COMMENT '" + col.getColumnComment().replace("'", "''") + "'"
                        : "";
                ddl.append("  `").append(col.getColumnName()).append("` ").append(colType).append(nullable).append(comment).append(",\n");
            }
        }

        ddl.append("  `del_flag` CHAR(1) DEFAULT '0' COMMENT '删除标志'\n");
        ddl.append(") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;\n");

        // 对降级生成的 DDL 也需要执行表名映射替换
        String ddlStr = ddl.toString();
        if (!tableNameMapping.isEmpty()) {
            List<Map.Entry<String, String>> sortedMapping = new ArrayList<>(tableNameMapping.entrySet());
            sortedMapping.sort((o1, o2) -> Integer.compare(o2.getKey().length(), o1.getKey().length()));
            for (Map.Entry<String, String> entry : sortedMapping) {
                ddlStr = ddlStr.replaceAll("(?i)\\b" + entry.getKey() + "\\b", entry.getValue());
            }
        }
        return ddlStr + "\n";
    }

    /**
     * 安全获取元数据大 JSON 中指定列表的元素数量
     */
    private int countList(Map<String, Object> metaData, String key) {
        List<?> list = (List<?>) metaData.get(key);
        return list == null ? 0 : list.size();
    }

    private boolean isSystemTable(String tableName) {
        if (tableName == null) {
            return false;
        }
        String lower = tableName.toLowerCase();
        return lower.startsWith("sys_") || lower.startsWith("gen_") || "ry_config".equals(lower);
    }
}
