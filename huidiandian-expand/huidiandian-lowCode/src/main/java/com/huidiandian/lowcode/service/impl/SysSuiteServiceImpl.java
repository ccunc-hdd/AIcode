package com.huidiandian.lowcode.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.huidiandian.common.annotation.DataSource;
import com.huidiandian.common.config.Config;
import com.huidiandian.common.enums.DataSourceType;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.lowcode.domain.SysSuite;
import com.huidiandian.lowcode.domain.SysSuiteSubApp;
import com.huidiandian.lowcode.domain.SysSuiteVersion;
import com.huidiandian.lowcode.domain.event.SuitePublishedEvent;
import com.huidiandian.lowcode.mapper.SysSuiteAllowedAppsMapper;
import com.huidiandian.lowcode.mapper.SysSuiteMapper;
import com.huidiandian.lowcode.mapper.SysSuiteSubAppMapper;
import com.huidiandian.lowcode.mapper.SysSuiteVersionMapper;
import com.huidiandian.lowcode.service.ISysSuiteService;
import com.huidiandian.lowcode.service.impl.helper.SuiteInstaller;
import com.huidiandian.lowcode.service.impl.helper.SuitePacker;
import com.huidiandian.lowcode.utils.LowCodeJsonUtils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 应用套件生命周期及核心管理服务实现类
 * 遵循《阿里巴巴 Java 开发手册》规范，实现了职责单一化重构，核心流程由专门的子组件委派执行
 *
 * @author antigravity
 */
@Service
public class SysSuiteServiceImpl implements ISysSuiteService {

    private static final Logger log = LoggerFactory.getLogger(SysSuiteServiceImpl.class);

    @Autowired
    private SysSuiteMapper sysSuiteMapper;

    @Autowired
    private SysSuiteVersionMapper sysSuiteVersionMapper;

    @Autowired
    private SysSuiteSubAppMapper sysSuiteSubAppMapper;

    @Autowired
    private SysSuiteAllowedAppsMapper sysSuiteAllowedAppsMapper;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private SuitePacker suitePacker;

    @Autowired
    private SuiteInstaller suiteInstaller;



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
        return suitePacker.applyUpload(suiteCode, suiteName, description, icon, dependencies, versionNum,
                releaseNote, modelTableIds, pageIds);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @DataSource(DataSourceType.MASTER)
    public void publish(Long suiteId) {
        SysSuite suite = sysSuiteMapper.selectById(suiteId);
        if (suite == null) {
            throw new ServiceException("套件不存在");
        }
        suite.setStatus("3"); // AI 编译中
        suite.setUpdateTime(new Date());
        sysSuiteMapper.update(suite);
        log.info("套件 [{}] 审核通过，触发 AI 静默编译...", suite.getSuiteCode());
        eventPublisher.publishEvent(new SuitePublishedEvent(this, suiteId));
    }

    @Override
    public void preCheck(String subAppId, Long suiteId, String versionNum, boolean isUpgrade) {
        suiteInstaller.preCheck(subAppId, suiteId, versionNum, isUpgrade);
    }

    @Override
    public void install(String subAppId, Long suiteId, String versionNum) {
        suiteInstaller.install(subAppId, suiteId, versionNum);
    }

    @Override
    public void upgrade(String subAppId, Long suiteId, String versionNum) {
        suiteInstaller.upgrade(subAppId, suiteId, versionNum);
    }

    @Override
    public void uninstall(String subAppId, Long suiteId, boolean isHard) {
        suiteInstaller.uninstall(subAppId, suiteId, isHard);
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

    @Override
    @DataSource(DataSourceType.MASTER)
    public Map<String, Object> selectMarketDetail(Long suiteId, String subAppId) {
        SysSuite suite = sysSuiteMapper.selectById(suiteId);
        if (suite == null) {
            throw new ServiceException("套件不存在");
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("suite", suite);

        SysSuiteSubApp install = null;
        if (StringUtils.isNotEmpty(subAppId)) {
            install = sysSuiteSubAppMapper.selectBySubAppAndSuite(subAppId, suiteId);
        }
        result.put("installStatus", install != null ? install.getInstallStatus() : "0");
        result.put("currentVersion", install != null ? install.getCurrentVersion() : "");
        result.put("errorMessage", install != null ? install.getErrorMessage() : "");
        result.put("installTime", install != null ? install.getInstallTime() : null);

        SysSuiteVersion latest = sysSuiteVersionMapper.selectLatestBySuiteId(suiteId);
        result.put("latestVersion", latest != null ? latest.getVersionNum() : "");
        result.put("releaseNote", latest != null ? latest.getReleaseNote() : "");
        result.put("dependencies", parseJsonList(latest != null ? latest.getDependencies() : null));
        result.put("suiteMetadata", parseJsonMap(latest != null ? latest.getSuiteMetadata() : null));
        result.put("models", buildModelsFromMetadata(latest, suite.getOwnerSubApp()));
        return result;
    }

    /**
     * 从最新版本 metadata.json 解析模块及其字段清单（仅返回详情展示所需轻量字段）。
     * 元数据文件按研发源子应用隔离目录存放，读取时需切换到 ownerSubApp 上下文（与安装逻辑一致）。
     */
    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> buildModelsFromMetadata(SysSuiteVersion latest, String ownerSubApp) {
        List<Map<String, Object>> models = new ArrayList<>();
        if (latest == null || StringUtils.isEmpty(latest.getMetadataPath())) {
            return models;
        }
        File metaFile = resolveSuiteMetadataFile(latest.getMetadataPath(), ownerSubApp);
        if (metaFile == null || !metaFile.exists()) {
            log.warn("套件详情元数据文件不存在: path={}, ownerSubApp={}",
                    latest.getMetadataPath(), ownerSubApp);
            return models;
        }
        try {
            Map<String, Object> metaData = LowCodeJsonUtils.getObjectMapper()
                    .readValue(metaFile, new TypeReference<Map<String, Object>>() {});
            List<Map<String, Object>> tables = (List<Map<String, Object>>) metaData.get("sys_lc_model_table");
            List<Map<String, Object>> columns = (List<Map<String, Object>>) metaData.get("sys_lc_model_column");
            if (tables == null || tables.isEmpty()) {
                return models;
            }

            Map<String, List<Map<String, Object>>> columnsByTableId = new HashMap<>();
            if (columns != null) {
                for (Map<String, Object> col : columns) {
                    String tableId = metaValueAsString(col, "table_id", "tableId");
                    if (StringUtils.isEmpty(tableId)) {
                        continue;
                    }
                    columnsByTableId.computeIfAbsent(tableId, k -> new ArrayList<>()).add(col);
                }
            }

            for (Map<String, Object> table : tables) {
                String tableId = metaValueAsString(table, "id");
                Map<String, Object> model = new LinkedHashMap<>();
                model.put("id", tableId);
                model.put("tableName", metaValueAsString(table, "table_name", "tableName"));
                model.put("moduleName", metaValueAsString(table, "module_name", "moduleName"));
                model.put("tableComment", metaValueAsString(table, "table_comment", "tableComment"));

                List<Map<String, Object>> rawCols = columnsByTableId.getOrDefault(tableId, new ArrayList<>());
                rawCols.sort(Comparator.comparing(
                        c -> {
                            Object sort = firstMetaValue(c, "sort_order", "sortOrder");
                            if (sort instanceof Number) {
                                return ((Number) sort).intValue();
                            }
                            try {
                                return sort == null ? Integer.MAX_VALUE : Integer.parseInt(sort.toString());
                            } catch (Exception e) {
                                return Integer.MAX_VALUE;
                            }
                        }));

                List<Map<String, Object>> fieldList = new ArrayList<>();
                for (Map<String, Object> col : rawCols) {
                    Map<String, Object> field = new LinkedHashMap<>();
                    field.put("columnName", metaValueAsString(col, "column_name", "columnName"));
                    field.put("columnComment", metaValueAsString(col, "column_comment", "columnComment"));
                    field.put("columnType", metaValueAsString(col, "column_type", "columnType"));
                    field.put("javaType", metaValueAsString(col, "java_type", "javaType"));
                    field.put("componentType", metaValueAsString(col, "component_type", "componentType"));
                    field.put("isRequired", firstMetaValue(col, "is_required", "isRequired"));
                    field.put("isUnique", firstMetaValue(col, "is_unique", "isUnique"));
                    field.put("isList", firstMetaValue(col, "is_list", "isList"));
                    field.put("isInsert", firstMetaValue(col, "is_insert", "isInsert"));
                    field.put("isEdit", firstMetaValue(col, "is_edit", "isEdit"));
                    field.put("isImport", firstMetaValue(col, "is_import", "isImport"));
                    field.put("isExport", firstMetaValue(col, "is_export", "isExport"));
                    fieldList.add(field);
                }
                model.put("columns", fieldList);
                models.add(model);
            }
        } catch (Exception e) {
            log.error("解析套件元数据失败: {}", e.getMessage(), e);
            throw new ServiceException("解析套件模块字段失败: " + e.getMessage());
        }
        return models;
    }

    /**
     * 解析套件元数据物理文件路径。上传目录按子应用隔离，必须在 ownerSubApp 上下文中调用 Config.getUploadPath()。
     */
    private File resolveSuiteMetadataFile(String metadataPath, String ownerSubApp) {
        if (StringUtils.isEmpty(metadataPath)) {
            return null;
        }
        String relativePath = metadataPath.replace("/profile", "");
        if (StringUtils.isNotEmpty(ownerSubApp)
                && !"main".equalsIgnoreCase(ownerSubApp)
                && !"master".equalsIgnoreCase(ownerSubApp)) {
            DynamicDataSourceContextHolder.push(ownerSubApp);
            try {
                return new File(Config.getUploadPath() + relativePath);
            } finally {
                DynamicDataSourceContextHolder.poll();
            }
        }
        return new File(Config.getUploadPath() + relativePath);
    }

    private List<String> parseJsonList(String json) {
        if (StringUtils.isEmpty(json)) {
            return new ArrayList<>();
        }
        try {
            return LowCodeJsonUtils.getObjectMapper().readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private Map<String, Object> parseJsonMap(String json) {
        if (StringUtils.isEmpty(json)) {
            return new HashMap<>();
        }
        try {
            return LowCodeJsonUtils.getObjectMapper().readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            return new HashMap<>();
        }
    }

    private String metaValueAsString(Map<String, Object> map, String... keys) {
        Object val = firstMetaValue(map, keys);
        return val == null ? "" : String.valueOf(val);
    }

    private Object firstMetaValue(Map<String, Object> map, String... keys) {
        if (map == null || keys == null) {
            return null;
        }
        for (String key : keys) {
            if (map.containsKey(key) && map.get(key) != null) {
                return map.get(key);
            }
        }
        return null;
    }

    @Override
    public List<com.huidiandian.lowcode.domain.SysLcPageSource> selectRelatedPagesByModelIds(List<Long> modelIds) {
        return suitePacker.selectRelatedPagesByModelIds(modelIds);
    }
}
