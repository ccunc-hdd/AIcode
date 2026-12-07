package com.huidiandian.lowcode.service.impl.helper;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.huidiandian.common.annotation.DataSource;
import com.huidiandian.common.config.Config;
import com.huidiandian.common.enums.DataSourceType;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.domain.*;
import com.huidiandian.lowcode.helper.SuiteNameHelper;
import com.huidiandian.lowcode.helper.SuiteSqlHelper;
import com.huidiandian.lowcode.mapper.SysSuiteMapper;
import com.huidiandian.lowcode.mapper.SysSuiteVersionMapper;
import com.huidiandian.lowcode.utils.LowCodeJsonUtils;
import com.huidiandian.lowcode.validator.SuitePackValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

/**
 * 低代码套件打包及元数据保存流程托管组件
 * <p>打包范围以所选低代码模型为核心级联扩展；命中「资源分配业务模型」时，
 * 配置行、配置引用的主/子模块、生成的四个页面与其数据接口，以及分配表的建表 DDL
 * （只含表结构与业务字段，不含分配关系、使用时长等业务数据行）一并进包。</p>
 * 遵循《阿里巴巴 Java 开发手册》规范
 *
 * @author antigravity
 */
@Component
public class SuitePacker {

    private static final Logger log = LoggerFactory.getLogger(SuitePacker.class);

    @Autowired
    @Lazy
    private SuitePacker self;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private SysSuiteMapper sysSuiteMapper;

    @Autowired
    private SysSuiteVersionMapper sysSuiteVersionMapper;

    @Autowired
    private SuitePackValidator suitePackValidator;

    /**
     * 核心应用套件打包逻辑：级联抓取低代码模型、页面、数据服务和分类菜单并组装大 JSON 元数据物理文件
     */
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

        // 命中的资源分配配置行（按配置主键去重，同一主模块可有多条配置）
        Map<Long, Map<String, Object>> resourceAllocConfigs = new LinkedHashMap<>();
        boolean resourceAllocQueryFailed = false;

        for (int i = 0; i < tableIdList.size(); i++) {
            Long tableId = tableIdList.get(i);
            List<Map<String, Object>> tableMaps = jdbcTemplate.queryForList(
                    "SELECT * FROM sys_lc_model_table WHERE id = ?", tableId);
            if (tableMaps.isEmpty()) {
                throw new ServiceException("打包上下文错误：模型 id " + tableId + " 在当前应用库中不存在，"
                        + "请在套件所属子应用上下文打包（X-App-Id 需为该应用的 appKey）。");
            }
            SysLcModelTable table = LowCodeJsonUtils.mapToEntity(tableMaps.get(0), SysLcModelTable.class);
            modelTables.add(table);

            // 模型命中资源分配业务模型时，把配置引用的主/子模块一并纳入打包范围：
            // 配置行的 main_alloc_table / sub_alloc_table 由这两个模块的表名派生，缺一不可。
            try {
                List<Map<String, Object>> relatedConfigs = jdbcTemplate.queryForList(
                        "SELECT * FROM sys_lc_resource_alloc_config WHERE main_model_id = ? OR sub_model_id = ?",
                        tableId, tableId);
                for (Map<String, Object> allocConfig : relatedConfigs) {
                    Object configIdObj = allocConfig.get("id");
                    if (configIdObj == null) {
                        continue;
                    }
                    Long configId = Long.valueOf(configIdObj.toString());
                    if (resourceAllocConfigs.putIfAbsent(configId, allocConfig) == null) {
                        log.info("[SuitePack] 套件打包携带资源分配配置: {} (ID: {})",
                                allocConfig.get("config_name"), configId);
                    }
                    growPackScopeWithModel(allocConfig.get("main_model_id"), "资源分配主模块",
                            processedTableIds, tableIdList);
                    growPackScopeWithModel(allocConfig.get("sub_model_id"), "资源分配子模块",
                            processedTableIds, tableIdList);
                }
            } catch (Exception ex) {
                if (!resourceAllocQueryFailed) {
                    resourceAllocQueryFailed = true;
                    log.warn("[SuitePack] 查询资源分配配置失败，本次打包不携带资源分配要素: {}", ex.getMessage());
                }
            }

            List<Map<String, Object>> colList = jdbcTemplate.queryForList("SELECT * FROM sys_lc_model_column WHERE table_id = ?", tableId);
            for (Map<String, Object> cMap : colList) {
                SysLcModelColumn column = LowCodeJsonUtils.mapToEntity(cMap, SysLcModelColumn.class);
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

            List<Map<String, Object>> pList = jdbcTemplate.queryForList("SELECT * FROM sys_lc_page_source WHERE model_id = ? AND (status IS NULL OR status != '1')", tableId);
            for (Map<String, Object> pMap : pList) {
                pages.add(LowCodeJsonUtils.mapToEntity(pMap, SysLcPageSource.class));
            }

            List<Map<String, Object>> rList = jdbcTemplate.queryForList("SELECT * FROM sys_lc_page_registry WHERE model_id = ?", tableId);
            for (Map<String, Object> rMap : rList) {
                registries.add(LowCodeJsonUtils.mapToEntity(rMap, SysLcPageRegistry.class));
            }

            List<Map<String, Object>> dsList = jdbcTemplate.queryForList("SELECT * FROM sys_lc_data_service WHERE model_id = ?", tableId);
            for (Map<String, Object> dsMap : dsList) {
                dataServices.add(LowCodeJsonUtils.mapToEntity(dsMap, SysLcDataService.class));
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
                            SysLcPageSource pageSource = LowCodeJsonUtils.mapToEntity(pMap, SysLcPageSource.class);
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
                                SysLcPageRegistry registry = LowCodeJsonUtils.mapToEntity(rMap, SysLcPageRegistry.class);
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

        // 1.42 资源分配业务模型生成的页面随所选模型自动携带（四个页面编码 + 配置引用的页面 id），
        //      不依赖打包向导额外勾选，也不被向导的页面勾选结果过滤，否则安装后配置行会指向不存在的页面。
        Set<Long> resourceAllocPageIds = collectResourceAllocPages(resourceAllocConfigs.values(), pages);

        // 1.45 若前端指定了关联页面，则仅保留用户勾选的页面（避免将全部模型页面与无关菜单打入套件）
        if (pageIds != null && !pageIds.isEmpty()) {
            Set<Long> selectedPageIds = new HashSet<>(pageIds);
            int beforeCount = pages.size();
            pages.removeIf(p -> p.getId() == null
                    || (!selectedPageIds.contains(p.getId()) && !resourceAllocPageIds.contains(p.getId())));
            Set<String> selectedPageKeys = new HashSet<>();
            for (SysLcPageSource p : pages) {
                selectedPageKeys.add(buildPageKey(p.getPageCode(), p.getTerminalType(), p.getModelId()));
            }
            registries.removeIf(r -> !selectedPageKeys.contains(
                    buildPageKey(r.getPageCode(), r.getTerminalType(), r.getModelId())));
            log.info("[SuitePack] 按用户勾选过滤页面: {} -> {}", beforeCount, pages.size());
        }

        // 1.5 级联拉取套件内所有页面关联的数据服务（通过 page_id 关联）
        List<Long> allCollectedPageIds = new ArrayList<>();
        for (SysLcPageSource p : pages) {
            if (p.getId() != null) {
                allCollectedPageIds.add(p.getId());
            }
        }
        Set<Long> existingDsIds = new HashSet<>();
        for (SysLcDataService ds : dataServices) {
            if (ds.getId() != null) {
                existingDsIds.add(ds.getId());
            }
        }
        if (!allCollectedPageIds.isEmpty()) {
            try {
                List<Map<String, Object>> pageDsList = jdbcTemplate.queryForList(
                        "SELECT * FROM sys_lc_data_service WHERE page_id IN (" + SuiteSqlHelper.listToCsv(allCollectedPageIds) + ")");
                if (pageDsList != null && !pageDsList.isEmpty()) {
                    for (Map<String, Object> dsMap : pageDsList) {
                        SysLcDataService ds = LowCodeJsonUtils.mapToEntity(dsMap, SysLcDataService.class);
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

        // 1.55 资源分配业务模型的数据接口（编码前缀 api_ra_{配置ID}_）未绑定页面与模型，按编码前缀显式收集
        collectResourceAllocDataServices(resourceAllocConfigs.keySet(), dataServices, existingDsIds);

        // 1.6 打包前为每个模型的所有页面补全缺失的 page_registry（仅写路由元数据，不触发编译）
        supplementMissingPageRegistries(pages, registries, modelTables);

        // 2. 调用打包强校验引擎（资源分配表不由模型元数据声明，需一并声明为套件自有表）
        suitePackValidator.validatePackScope(suiteCode, dependencies, modelTables, columns, dataServices,
                collectResourceAllocTableNames(resourceAllocConfigs.values()));

        // 3. 构建元数据大 JSON
        Map<String, Object> bigMetadata = new HashMap<>();
        List<Long> finalPackTableIds = new ArrayList<>(processedTableIds);
        List<Map<String, Object>> packModelTables = jdbcTemplate.queryForList("SELECT * FROM sys_lc_model_table WHERE id IN (" + SuiteSqlHelper.listToCsv(finalPackTableIds) + ")");
        List<Map<String, Object>> packModelColumns = jdbcTemplate.queryForList("SELECT * FROM sys_lc_model_column WHERE table_id IN (" + SuiteSqlHelper.listToCsv(finalPackTableIds) + ")");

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
            packPageSources = jdbcTemplate.queryForList("SELECT * FROM sys_lc_page_source WHERE id IN (" + SuiteSqlHelper.listToCsv(allPageIds) + ")");
        }

        List<Map<String, Object>> packPageRegistries;
        if (allRegistryIds.isEmpty()) {
            packPageRegistries = new ArrayList<>();
        } else {
            packPageRegistries = jdbcTemplate.queryForList("SELECT * FROM sys_lc_page_registry WHERE id IN (" + SuiteSqlHelper.listToCsv(allRegistryIds) + ")");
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
            packDataServices = jdbcTemplate.queryForList("SELECT * FROM sys_lc_data_service WHERE id IN (" + SuiteSqlHelper.listToCsv(finalDsIds) + ")");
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
                } else {
                    permsList.add("lowcode:page:" + pCode);
                }
            }

            if (!permsList.isEmpty()) {
                for (String perm : permsList) {
                    List<Map<String, Object>> list = jdbcTemplate.queryForList(
                            "SELECT * FROM sys_menu WHERE perms = ?", perm);
                    if (list != null) {
                        matchedMenus.addAll(list);
                    }
                }
            }

            // 仅基于打包页面所属的模型表收集导航分类，避免级联关联表把无关模块的菜单带入
            Set<Long> pageModelIds = new HashSet<>();
            for (SysLcPageSource p : pages) {
                if (p.getModelId() != null) {
                    pageModelIds.add(p.getModelId());
                }
            }
            List<SysLcModelTable> pageModelTables = new ArrayList<>();
            for (SysLcModelTable table : modelTables) {
                if (table.getId() != null && pageModelIds.contains(table.getId())) {
                    pageModelTables.add(table);
                }
            }
            Set<Long> navCategoryIds = collectNavigationCategoryIds(pageModelTables, pages);
            for (Long catId : navCategoryIds) {
                List<Map<String, Object>> list = jdbcTemplate.queryForList(
                        "SELECT * FROM sys_menu WHERE perms = ?", "lowcode:cat:" + catId);
                if (list != null) {
                    matchedMenus.addAll(list);
                }
            }

            for (Map<String, Object> menu : matchedMenus) {
                Long mId = resolveMenuId(menu);
                if (mId != null && !menuIds.contains(mId)) {
                    menuIds.add(mId);
                    menus.add(menu);
                }
            }

            List<Map<String, Object>> parentMenus = new ArrayList<>();
            for (Map<String, Object> menu : menus) {
                fetchParentMenus(menu, menuIds, parentMenus);
            }
            menus.addAll(parentMenus);
            menus.removeIf(m -> !isLowCodeMenu(m));
        }
        bigMetadata.put("sys_lc_model_table", packModelTables);
        bigMetadata.put("sys_lc_model_column", packModelColumns);
        bigMetadata.put("sys_lc_page_source", packPageSources);
        bigMetadata.put("sys_lc_page_registry", packPageRegistries);
        bigMetadata.put("sys_lc_data_service", packDataServices);
        bigMetadata.put("sys_category_tree", categoryTrees);
        bigMetadata.put("sys_menu", menus);

        // 3.6 级联打包页面关联的自定义组件（sys_lc_component）
        List<Map<String, Object>> components = new ArrayList<>();
        Set<String> componentCodes = new HashSet<>();
        if (packPageSources != null && !packPageSources.isEmpty()) {
            for (Map<String, Object> page : packPageSources) {
                String pageCode = (String) page.get("page_code");
                if (StringUtils.isNotEmpty(pageCode) && !componentCodes.contains(pageCode)) {
                    componentCodes.add(pageCode);
                }
            }
        }
        if (!componentCodes.isEmpty()) {
            for (String code : componentCodes) {
                try {
                    List<Map<String, Object>> compList = jdbcTemplate.queryForList(
                            "SELECT * FROM sys_lc_component WHERE component_code = ?", code);
                    if (compList != null) {
                        components.addAll(compList);
                    }
                } catch (Exception e) {
                    log.warn("查询页面 [{}] 关联的自定义组件失败: {}", code, e.getMessage());
                }
            }
            log.info("[SuitePack] 套件打包级联收集自定义组件 {} 条", components.size());
        }
        bigMetadata.put("components", components);

        // 3.7 资源分配业务模型的配置行：引用的模型、页面与分配表都已在套件内，
        //     安装侧按原主键 REPLACE INTO，配置行里的 id 关系安装后依旧成立。
        List<Map<String, Object>> resourceAllocRows = queryResourceAllocConfigsByIds(resourceAllocConfigs.keySet());
        if (!resourceAllocRows.isEmpty()) {
            bigMetadata.put("sys_lc_resource_alloc_config", resourceAllocRows);
        }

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
                    String baseTableName = oldTableName.substring(0, oldTableName.length() - suffix.length());
                    tableNameMapping.put(baseTableName, oldTableName);
                }
            }
        }

        if (!tableNameMapping.isEmpty()) {
            log.info("[SuitePack] 检测到套件内表名不符合规范，在打包上架时对大JSON元数据执行物理表名重命名映射: {}", tableNameMapping);
            SuiteNameHelper.replaceMetadataTableNames(bigMetadata, tableNameMapping);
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
            ObjectMapper mapper = LowCodeJsonUtils.getObjectMapper();
            mapper.writerWithDefaultPrettyPrinter().writeValue(metaFile, bigMetadata);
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
                createSql = createSql.replace("CREATE TABLE", "CREATE TABLE IF NOT EXISTS");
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
                ddlBuilder.append(SuiteSqlHelper.buildFallbackCreateTable(tName, table.getId(), tableNameMapping, columns));
            }
        }
        // 5.1 资源分配表建表 DDL：分配表不由 sys_lc_model_table 声明，需按配置记录的真实物理表名单独抓取，
        //     只导出建表语句，分配关系、使用时长等业务数据行不随套件分发。
        appendResourceAllocTableDdls(ddlBuilder, resourceAllocConfigs.values(), tableNameMapping);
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

    /**
     * 在主数据源下保存套件基础及版本元数据记录
     */
    @Transactional(rollbackFor = Exception.class)
    @DataSource(DataSourceType.MASTER)
    public SysSuiteVersion saveSuiteMetadataInMaster(String suiteCode, String suiteName, String description,
                                                     String icon, List<String> dependencies, String versionNum,
                                                     String releaseNote, String dbFilename, String metaFilename,
                                                     int modelCount, int pageCount, int dataServiceCount,
                                                     String ownerSubApp) {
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

        Map<String, Object> briefDesc = new HashMap<>();
        briefDesc.put("modelCount", modelCount);
        briefDesc.put("pageCount", pageCount);
        briefDesc.put("dataServiceCount", dataServiceCount);
        try {
            ObjectMapper mapper = LowCodeJsonUtils.getObjectMapper();
            ver.setSuiteMetadata(mapper.writeValueAsString(briefDesc));
            ver.setDependencies(mapper.writeValueAsString(dependencies));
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
                    "SELECT * FROM sys_menu WHERE id = ?", parentId);
            if (parentList != null && !parentList.isEmpty()) {
                Map<String, Object> parentMenu = parentList.get(0);
                if (!isLowCodeMenu(parentMenu)) {
                    return;
                }
                collector.add(parentMenu);
                Long pMenuId = resolveMenuId(parentMenu);
                if (pMenuId != null) {
                    existsIds.add(pMenuId);
                }
                fetchParentMenus(parentMenu, existsIds, collector);
            }
        } catch (Exception e) {
            log.warn("补全父菜单节点 [{}] 异常: {}", parentId, e.getMessage());
        }
    }

    /**
     * 收集导航分类 ID：模型挂载分类、页面挂载分类及其祖先节点（不含数据字典选项节点）
     */
    private Set<Long> collectNavigationCategoryIds(List<SysLcModelTable> modelTables, List<SysLcPageSource> pages) {
        Set<Long> navCategoryIds = new HashSet<>();
        if (modelTables != null) {
            for (SysLcModelTable table : modelTables) {
                Long catId = table.getCategoryId();
                if (catId != null && catId != 0L) {
                    collectCategoryAncestors(catId, navCategoryIds);
                }
            }
        }
        if (pages != null) {
            for (SysLcPageSource page : pages) {
                Long catId = page.getPageCategory();
                if (catId != null && catId != 0L) {
                    collectCategoryAncestors(catId, navCategoryIds);
                }
            }
        }
        return navCategoryIds;
    }

    private void collectCategoryAncestors(Long categoryId, Set<Long> collector) {
        if (categoryId == null || categoryId == 0L || collector.contains(categoryId)) {
            return;
        }
        collector.add(categoryId);
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT parent_id FROM sys_category_tree WHERE id = ?", categoryId);
            if (rows != null && !rows.isEmpty()) {
                Object parentIdObj = rows.get(0).get("parent_id");
                if (parentIdObj != null) {
                    Long parentId = Long.valueOf(parentIdObj.toString());
                    if (parentId != 0L) {
                        collectCategoryAncestors(parentId, collector);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("收集分类祖先节点 [{}] 异常: {}", categoryId, e.getMessage());
        }
    }

    private boolean isLowCodeMenu(Map<String, Object> menu) {
        if (menu == null) {
            return false;
        }
        Object permsObj = menu.get("perms");
        return permsObj instanceof String && ((String) permsObj).startsWith("lowcode:");
    }

    private String buildPageKey(String pageCode, String terminalType, Long modelId) {
        return pageCode + "|" + terminalType + "|" + (modelId != null ? modelId : "null");
    }

    private Long resolveMenuId(Map<String, Object> menu) {
        if (menu == null) {
            return null;
        }
        Object val = menu.get("id");
        if (val == null) {
            val = menu.get("menu_id");
        }
        return val != null ? Long.valueOf(val.toString()) : null;
    }

    private boolean isSystemTable(String tableName) {
        if (tableName == null) {
            return false;
        }
        String lower = tableName.toLowerCase();
        return lower.startsWith("sys_") || lower.startsWith("gen_") || "ry_config".equals(lower);
    }

    /**
     * 打包前补全缺失的 page_registry，确保元数据大 JSON 中每个页面都有路由注册记录。
     * 规则与动态页面「编译发布」的路由推导一致，但不触发在线编译。
     */
    private void supplementMissingPageRegistries(List<SysLcPageSource> pages,
            List<SysLcPageRegistry> registries, List<SysLcModelTable> modelTables) {
        if (pages == null || pages.isEmpty()) {
            return;
        }
        Map<Long, String> modelTableNameMap = new HashMap<>();
        if (modelTables != null) {
            for (SysLcModelTable table : modelTables) {
                if (table.getId() != null && StringUtils.isNotEmpty(table.getTableName())) {
                    modelTableNameMap.put(table.getId(), table.getTableName());
                }
            }
        }

        int supplemented = 0;
        for (SysLcPageSource page : pages) {
            String pageCode = page.getPageCode();
            String terminalType = page.getTerminalType();
            Long modelId = page.getModelId();
            if (StringUtils.isEmpty(pageCode) || StringUtils.isEmpty(terminalType)) {
                continue;
            }
            if (findRegistryInList(registries, pageCode, terminalType, modelId) != null) {
                continue;
            }
            SysLcPageRegistry existing = loadRegistryFromDb(pageCode, terminalType, modelId);
            if (existing != null) {
                registries.add(existing);
                continue;
            }
            if (StringUtils.isEmpty(page.getVueSource())) {
                log.warn("[SuitePack] 页面 [{}] modelId={} vue_source 为空，跳过 registry 补全（请先生成默认页面）",
                        pageCode, modelId);
                continue;
            }

            String modelTableName = modelId != null ? modelTableNameMap.get(modelId) : null;
            String routePath = resolvePackRoutePath(page, modelTableName);
            Long registryId = IdUtils.getSnowflakeId();
            jdbcTemplate.update(
                    "INSERT INTO sys_lc_page_registry (id, page_code, route_path, current_version, status, create_time, model_id, terminal_type) "
                            + "VALUES (?, ?, ?, ?, ?, NOW(), ?, ?)",
                    registryId, pageCode, routePath, "v1.0.0", "0", modelId, terminalType);

            SysLcPageRegistry created = new SysLcPageRegistry();
            created.setId(registryId);
            created.setPageCode(pageCode);
            created.setRoutePath(routePath);
            created.setCurrentVersion("v1.0.0");
            created.setStatus("0");
            created.setModelId(modelId);
            created.setTerminalType(terminalType);
            created.setCreateTime(new Date());
            registries.add(created);
            supplemented++;
            log.info("[SuitePack] 已为页面 [{}] modelId={} 补全 page_registry: {}", pageCode, modelId, routePath);
        }
        if (supplemented > 0) {
            log.info("[SuitePack] 打包前共补全 page_registry {} 条", supplemented);
        }
    }

    private SysLcPageRegistry findRegistryInList(List<SysLcPageRegistry> registries, String pageCode,
            String terminalType, Long modelId) {
        if (registries == null) {
            return null;
        }
        for (SysLcPageRegistry registry : registries) {
            if (Objects.equals(pageCode, registry.getPageCode())
                    && Objects.equals(terminalType, registry.getTerminalType())
                    && ((modelId == null && registry.getModelId() == null)
                    || (modelId != null && modelId.equals(registry.getModelId())))) {
                return registry;
            }
        }
        return null;
    }

    private SysLcPageRegistry loadRegistryFromDb(String pageCode, String terminalType, Long modelId) {
        List<Map<String, Object>> rows;
        if (modelId != null) {
            rows = jdbcTemplate.queryForList(
                    "SELECT * FROM sys_lc_page_registry WHERE page_code = ? AND terminal_type = ? AND model_id = ?",
                    pageCode, terminalType, modelId);
        } else {
            rows = jdbcTemplate.queryForList(
                    "SELECT * FROM sys_lc_page_registry WHERE page_code = ? AND terminal_type = ? AND model_id IS NULL",
                    pageCode, terminalType);
        }
        if (rows == null || rows.isEmpty()) {
            return null;
        }
        return LowCodeJsonUtils.mapToEntity(rows.get(0), SysLcPageRegistry.class);
    }

    /**
     * 按模型表名推导默认路由，与动态页面「编译发布」及套件安装规则一致。
     */
    private String resolvePackRoutePath(SysLcPageSource page, String modelTableName) {
        String pageCode = page.getPageCode();
        String terminalType = page.getTerminalType();
        String subCat = StringUtils.isNotEmpty(modelTableName)
                ? modelTableName
                : (page.getPageCategory() != null ? String.valueOf(page.getPageCategory()) : "common");
        String termPart = LowCodeConstants.TERMINAL_MOBILE.equals(terminalType) ? "/mobile" : "";
        return termPart + "/dynamic/" + subCat + "/" + pageCode;
    }

    /**
     * 根据模型 ID 列表检索关联页面（包括直接关联模型的页面以及所属分类/子分类节点下的页面）
     */
    public List<SysLcPageSource> selectRelatedPagesByModelIds(List<Long> modelIds) {
        List<SysLcPageSource> result = new ArrayList<>();
        if (modelIds == null || modelIds.isEmpty()) {
            return result;
        }
        Set<Long> processedPageIds = new HashSet<>();

        // 1. 查询模型直接关联的页面（过滤已删除 status != '1'）
        for (Long modelId : modelIds) {
            String sql = "SELECT t.*, c.node_name as category_name, m.table_name as model_table_name, m.module_name as model_module_name " +
                    "FROM sys_lc_page_source t " +
                    "LEFT JOIN sys_category_tree c ON t.page_category = c.id " +
                    "LEFT JOIN sys_lc_model_table m ON t.model_id = m.id " +
                    "WHERE t.model_id = ? AND (t.status IS NULL OR t.status != '1')";
            List<Map<String, Object>> list = jdbcTemplate.queryForList(sql, modelId);
            if (list != null) {
                for (Map<String, Object> map : list) {
                    SysLcPageSource p = LowCodeJsonUtils.mapToEntity(map, SysLcPageSource.class);
                    if (p != null && p.getId() != null && !processedPageIds.contains(p.getId())) {
                        processedPageIds.add(p.getId());
                        result.add(p);
                    }
                }
            }
        }

        // 2. 查询模型绑定的分类节点及所有子分类节点
        Set<Long> categoryIds = new HashSet<>();
        for (Long modelId : modelIds) {
            try {
                List<Map<String, Object>> mList = jdbcTemplate.queryForList("SELECT category_id FROM sys_lc_model_table WHERE id = ?", modelId);
                if (mList != null && !mList.isEmpty()) {
                    Object catIdObj = mList.get(0).get("category_id");
                    if (catIdObj != null) {
                        Long catId = Long.valueOf(catIdObj.toString());
                        if (catId != 0L) {
                            categoryIds.add(catId);
                            collectChildCategoryIds(catId, categoryIds);
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("获取模型 [{}] 关联分类树失败: {}", modelId, e.getMessage());
            }
        }

        // 3. 查询分类节点及其子节点下的页面（过滤已删除 status != '1'）
        if (!categoryIds.isEmpty()) {
            String catCsv = SuiteSqlHelper.listToCsv(new ArrayList<>(categoryIds));
            String catSql = "SELECT t.*, c.node_name as category_name, m.table_name as model_table_name, m.module_name as model_module_name " +
                    "FROM sys_lc_page_source t " +
                    "LEFT JOIN sys_category_tree c ON t.page_category = c.id " +
                    "LEFT JOIN sys_lc_model_table m ON t.model_id = m.id " +
                    "WHERE t.page_category IN (" + catCsv + ") AND (t.status IS NULL OR t.status != '1')";
            List<Map<String, Object>> catPages = jdbcTemplate.queryForList(catSql);
            if (catPages != null) {
                for (Map<String, Object> map : catPages) {
                    SysLcPageSource p = LowCodeJsonUtils.mapToEntity(map, SysLcPageSource.class);
                    if (p != null && p.getId() != null && !processedPageIds.contains(p.getId())) {
                        processedPageIds.add(p.getId());
                        result.add(p);
                    }
                }
            }
        }

        return result;
    }

    /**
     * 递归收集分类树下的所有子分类节点 ID
     */
    private void collectChildCategoryIds(Long parentId, Set<Long> categoryIds) {
        try {
            List<Map<String, Object>> children = jdbcTemplate.queryForList("SELECT id FROM sys_category_tree WHERE parent_id = ?", parentId);
            if (children != null && !children.isEmpty()) {
                for (Map<String, Object> child : children) {
                    Object cIdObj = child.get("id");
                    if (cIdObj != null) {
                        Long cId = Long.valueOf(cIdObj.toString());
                        if (!categoryIds.contains(cId)) {
                            categoryIds.add(cId);
                            collectChildCategoryIds(cId, categoryIds);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("递归获取子分类节点 [{}] 失败: {}", parentId, e.getMessage());
        }
    }

    /**
     * 把资源分配配置引用的模型追加进打包范围。
     * <p>配置行的主模块分配表由主模块表名派生、子模块分配表由子模块表名派生，
     * 只打包其中一个模块会产出指向套件外物理表的配置行，因此两个模块都必须随包分发。</p>
     *
     * @param modelIdObj       配置行里的模型 ID（main_model_id / sub_model_id）
     * @param role             模型角色描述，仅用于日志
     * @param processedTableIds 已纳入打包范围的模型表 ID 集合
     * @param tableIdList      待处理的模型表 ID 队列
     */
    private void growPackScopeWithModel(Object modelIdObj, String role, Set<Long> processedTableIds,
            List<Long> tableIdList) {
        if (modelIdObj == null) {
            return;
        }
        Long modelId = Long.valueOf(modelIdObj.toString());
        if (processedTableIds.contains(modelId)) {
            return;
        }
        try {
            List<Map<String, Object>> modelList = jdbcTemplate.queryForList(
                    "SELECT id FROM sys_lc_model_table WHERE id = ?", modelId);
            if (modelList == null || modelList.isEmpty()) {
                log.warn("[SuitePack] 资源分配配置引用的{} [{}] 不存在，跳过级联打包", role, modelId);
                return;
            }
        } catch (Exception e) {
            log.warn("[SuitePack] 校验资源分配配置引用的{} [{}] 失败: {}", role, modelId, e.getMessage());
            return;
        }
        processedTableIds.add(modelId);
        tableIdList.add(modelId);
        log.info("[SuitePack] 套件打包级联补充{}模型表 ID: {}", role, modelId);
    }

    /**
     * 收集资源分配业务模型生成的页面，并强制纳入套件。
     * <p>页面来自两处：按配置主键推导的四个固定页面编码（zyfp_gzt_ / zyfp_my_ / zyfp_sygk_ / zyfp_sygzt_ +
     * 配置ID），以及配置行中指向页面实体的 page_id / my_page_id / detail_page_id / usage_workbench_page_id。
     * 同一页面编码的电脑版与手机版记录都会被收集。</p>
     *
     * @param configs 套件内命中的资源分配配置行
     * @param pages   已收集的页面集合，命中的页面会被补入
     * @return 强制携带的页面 ID 集合，用于跳过打包向导的页面勾选过滤
     */
    private Set<Long> collectResourceAllocPages(Collection<Map<String, Object>> configs, List<SysLcPageSource> pages) {
        Set<Long> mandatoryPageIds = new LinkedHashSet<>();
        Set<Long> existingPageIds = new HashSet<>();
        for (SysLcPageSource page : pages) {
            if (page.getId() != null) {
                existingPageIds.add(page.getId());
            }
        }
        for (Map<String, Object> config : configs) {
            Object configIdObj = config.get("id");
            if (configIdObj == null) {
                continue;
            }
            String configId = configIdObj.toString();
            List<Map<String, Object>> pageMaps = new ArrayList<>();
            List<String> fixedPageCodes = new ArrayList<>();
            for (String prefix : LowCodeConstants.ResourceAlloc.PAGE_CODE_PREFIXES) {
                fixedPageCodes.add(prefix + configId);
            }
            try {
                pageMaps.addAll(jdbcTemplate.queryForList(
                        "SELECT * FROM sys_lc_page_source WHERE (status IS NULL OR status != '1') "
                                + "AND page_code IN (" + buildPlaceholders(fixedPageCodes.size()) + ")",
                        fixedPageCodes.toArray()));
            } catch (Exception e) {
                log.warn("[SuitePack] 查询资源分配固定页面失败 configId={}: {}", configId, e.getMessage());
            }
            List<Long> referencedPageIds = new ArrayList<>();
            for (String column : LowCodeConstants.ResourceAlloc.PAGE_ID_COLUMNS) {
                Object pageIdObj = config.get(column);
                if (pageIdObj != null) {
                    referencedPageIds.add(Long.valueOf(pageIdObj.toString()));
                }
            }
            if (!referencedPageIds.isEmpty()) {
                try {
                    pageMaps.addAll(jdbcTemplate.queryForList(
                            "SELECT * FROM sys_lc_page_source WHERE (status IS NULL OR status != '1') AND id IN ("
                                    + SuiteSqlHelper.listToCsv(referencedPageIds) + ")"));
                } catch (Exception e) {
                    log.warn("[SuitePack] 查询资源分配配置引用页面失败 configId={}: {}", configId, e.getMessage());
                }
            }
            for (Map<String, Object> pageMap : pageMaps) {
                SysLcPageSource page = LowCodeJsonUtils.mapToEntity(pageMap, SysLcPageSource.class);
                if (page.getId() == null) {
                    continue;
                }
                mandatoryPageIds.add(page.getId());
                if (existingPageIds.add(page.getId())) {
                    pages.add(page);
                }
            }
        }
        return mandatoryPageIds;
    }

    /**
     * 收集资源分配业务模型的数据接口（编码前缀 api_ra_{配置ID}_）。
     * <p>这些接口由页面生成器创建，未绑定 page_id 与 model_id，无法被页面级联规则收集，
     * 只能按接口编码前缀显式补入套件。</p>
     *
     * @param configIds     套件内命中的资源分配配置 ID
     * @param dataServices  已收集的数据服务集合，命中的接口会被补入
     * @param existingDsIds 已收集的数据服务 ID 集合
     */
    private void collectResourceAllocDataServices(Collection<Long> configIds, List<SysLcDataService> dataServices,
            Set<Long> existingDsIds) {
        for (Long configId : configIds) {
            String codePrefix = LowCodeConstants.ResourceAlloc.SERVICE_CODE_PREFIX + configId + "_";
            try {
                List<Map<String, Object>> allocDsList = jdbcTemplate.queryForList(
                        "SELECT * FROM sys_lc_data_service WHERE code LIKE ?", codePrefix + "%");
                for (Map<String, Object> dsMap : allocDsList) {
                    Object codeObj = dsMap.get("code");
                    // LIKE 的通配符无法区分 123 与 1234 这类前缀重合的配置ID，此处按编码前缀精确判定
                    if (codeObj == null || !codeObj.toString().startsWith(codePrefix)) {
                        continue;
                    }
                    SysLcDataService ds = LowCodeJsonUtils.mapToEntity(dsMap, SysLcDataService.class);
                    if (ds.getId() != null && !existingDsIds.contains(ds.getId())) {
                        existingDsIds.add(ds.getId());
                        dataServices.add(ds);
                        log.info("[SuitePack] 套件打包级联补充资源分配数据接口: {} (ID: {})", ds.getCode(), ds.getId());
                    }
                }
            } catch (Exception e) {
                log.warn("[SuitePack] 查询资源分配数据接口失败 configId={}: {}", configId, e.getMessage());
            }
        }
    }

    /**
     * 生成 IN 子句的占位符串
     *
     * @param count 占位符个数
     * @return 形如 "?, ?, ?" 的占位符串
     */
    private String buildPlaceholders(int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append("?");
        }
        return sb.toString();
    }

    /**
     * 按配置 ID 重新读取资源分配配置行，作为元数据大 JSON 的内容。
     * <p>重新查询可避免把非物理列写入大 JSON，并保证列集合来自数据库定义。</p>
     *
     * @param configIds 套件内命中的资源分配配置 ID
     * @return 配置行列表
     */
    private List<Map<String, Object>> queryResourceAllocConfigsByIds(Collection<Long> configIds) {
        if (configIds == null || configIds.isEmpty()) {
            return new ArrayList<>();
        }
        return jdbcTemplate.queryForList("SELECT * FROM sys_lc_resource_alloc_config WHERE id IN ("
                + SuiteSqlHelper.listToCsv(new ArrayList<>(configIds)) + ")");
    }

    /**
     * 提取配置行里的分配表名，供打包校验判定为套件自有表。
     *
     * @param configs 套件内命中的资源分配配置行
     * @return 分配表名列表
     */
    private List<String> collectResourceAllocTableNames(Collection<Map<String, Object>> configs) {
        List<String> tableNames = new ArrayList<>();
        for (Map<String, Object> config : configs) {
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
     * 追加资源分配表的建表 DDL。
     * <p>表名与数据服务 SQL、配置行使用同一套替换口径（{@link SuiteNameHelper#safeReplaceTableNames}），
     * 保证三处安装后指向同一张物理表；表不存在时跳过，不影响套件中其余内容。</p>
     *
     * @param ddlBuilder       物理建表脚本缓冲
     * @param configs          套件内命中的资源分配配置行
     * @param tableNameMapping 打包时的表名映射
     */
    private void appendResourceAllocTableDdls(StringBuilder ddlBuilder, Collection<Map<String, Object>> configs,
            Map<String, String> tableNameMapping) {
        Set<String> dumpedTables = new HashSet<>();
        for (Map<String, Object> config : configs) {
            for (String column : LowCodeConstants.ResourceAlloc.TABLE_COLUMNS) {
                appendResourceAllocTableDdl(ddlBuilder, config.get(column), dumpedTables, tableNameMapping);
            }
        }
    }

    private void appendResourceAllocTableDdl(StringBuilder ddlBuilder, Object tableNameObj, Set<String> dumpedTables,
            Map<String, String> tableNameMapping) {
        if (tableNameObj == null) {
            return;
        }
        String tableName = tableNameObj.toString().trim();
        if (tableName.isEmpty() || !dumpedTables.add(tableName.toLowerCase())) {
            return;
        }
        try {
            Map<String, Object> createMap = jdbcTemplate.queryForMap("SHOW CREATE TABLE `" + tableName + "`");
            String createSql = (String) createMap.get("Create Table");
            if (StringUtils.isEmpty(createSql)) {
                log.warn("[SuitePack] 资源分配表 [{}] 建表 DDL 为空，已跳过", tableName);
                return;
            }
            createSql = createSql.replace("CREATE TABLE", "CREATE TABLE IF NOT EXISTS");
            createSql = SuiteNameHelper.safeReplaceTableNames(createSql, tableNameMapping);
            ddlBuilder.append(createSql).append(";\n\n");
        } catch (Exception e) {
            log.warn("[SuitePack] 获取资源分配表 [{}] 建表 DDL 失败，已跳过（该表可能尚未生成）: {}", tableName, e.getMessage());
        }
    }
}
