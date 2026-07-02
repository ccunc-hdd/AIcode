package com.huidiandian.lowcode.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.SysLcComponent;
import com.huidiandian.lowcode.domain.SysLcComponentSubApp;
import com.huidiandian.lowcode.helper.SuiteFileHelper;
import com.huidiandian.lowcode.mapper.SysLcComponentMapper;
import com.huidiandian.lowcode.mapper.SysLcComponentSubAppMapper;
import com.huidiandian.lowcode.service.ISysLcComponentImportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Date;
import java.util.Map;
import java.util.zip.ZipInputStream;

/**
 * 自定义组件上传导入解析与子应用库激活 DDL 服务实现类
 * 遵守《阿里巴巴 Java 开发手册》规范
 * 
 * @author Antigravity
 */
@Service
public class SysLcComponentImportServiceImpl implements ISysLcComponentImportService {

    private static final Logger log = LoggerFactory.getLogger(SysLcComponentImportServiceImpl.class);

    private static final String REDIS_KEY_PREFIX = "lowcode:component:doc:";

    @Autowired
    private SysLcComponentMapper sysLcComponentMapper;

    @Autowired
    private SysLcComponentSubAppMapper sysLcComponentSubAppMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private RedisCache redisCache;

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysLcComponent importComponentZip(MultipartFile file, String ownerAppId) {
        if (file == null || file.isEmpty()) {
            throw new ServiceException("组件上传文件不能为空");
        }
        if (StringUtils.isEmpty(ownerAppId)) {
            throw new ServiceException("开发沙箱/子应用ID不能为空");
        }

        // 创建临时解压目录
        String tempDirName = System.getProperty("java.io.tmpdir") + File.separator + "hcd-comp-" + System.nanoTime();
        File tempFolder = new File(tempDirName);
        if (!tempFolder.exists()) {
            tempFolder.mkdirs();
        }

        try {
            // 1. 解压组件包
            try (ZipInputStream zis = new ZipInputStream(file.getInputStream())) {
                SuiteFileHelper.unzip(zis, tempFolder);
            }

            // 2. 物理读取解压后的核心资产文件
            File manifestFile = new File(tempFolder, "manifest.json");
            File vueFile = new File(tempFolder, "index.vue");
            File groovyFile = new File(tempFolder, "backend.groovy");
            File sqlFile = new File(tempFolder, "init.sql");

            if (!manifestFile.exists()) {
                throw new ServiceException("组件包中缺少元数据描述文件 manifest.json");
            }
            if (!vueFile.exists()) {
                throw new ServiceException("组件包中缺少前端主渲染代码文件 index.vue");
            }

            // 3. 解析 manifest.json
            String manifestJson = new String(Files.readAllBytes(manifestFile.toPath()), StandardCharsets.UTF_8);
            Map<String, Object> manifest = objectMapper.readValue(manifestJson, new TypeReference<Map<String, Object>>() {});
            
            String componentCode = (String) manifest.get("componentCode");
            String componentName = (String) manifest.get("componentName");
            String category = (String) manifest.get("category");
            String description = (String) manifest.get("description");
            String icon = (String) manifest.get("icon");
            String backendType = (String) manifest.get("backendType");
            String docContent = (String) manifest.get("docContent");

            if (StringUtils.isEmpty(componentCode)) {
                throw new ServiceException("manifest.json 中组件编码 componentCode 不能为空");
            }
            if (StringUtils.isEmpty(componentName)) {
                throw new ServiceException("manifest.json 中组件中文名 componentName 不能为空");
            }
            if (StringUtils.isEmpty(category)) {
                throw new ServiceException("manifest.json 中组件分类 category 不能为空");
            }

            // 4. 读取其它代码内容
            String vueContent = new String(Files.readAllBytes(vueFile.toPath()), StandardCharsets.UTF_8);
            String backendScript = null;
            if (groovyFile.exists()) {
                backendScript = new String(Files.readAllBytes(groovyFile.toPath()), StandardCharsets.UTF_8);
            }
            String ddlScript = null;
            if (sqlFile.exists()) {
                ddlScript = new String(Files.readAllBytes(sqlFile.toPath()), StandardCharsets.UTF_8);
            }

            // 5. 校验及主库注册/更新
            SysLcComponent existComp = sysLcComponentMapper.checkComponentCodeUnique(componentCode);
            SysLcComponent component;

            if (existComp != null) {
                // 校验归属，防止恶意覆盖
                if (!ownerAppId.equals(existComp.getOwnerApp())) {
                    throw new ServiceException("当前组件已在其他子应用中被占用，无权进行覆盖更新！");
                }
                if ("1".equals(existComp.getIsMarket())) {
                    throw new ServiceException("该组件已正式发布到组件市场，请通过版本发布进行版本更新，不可直接覆盖！");
                }

                // 允许更新草稿
                component = existComp;
                component.setComponentName(componentName);
                component.setCategory(category);
                component.setIcon(icon);
                component.setDescription(description);
                component.setDocContent(docContent);
                component.setVueContent(vueContent);
                component.setBackendScript(backendScript);
                component.setDdlScript(ddlScript);
                component.setBackendType(StringUtils.isNotEmpty(backendType) ? backendType : (groovyFile.exists() ? "GROOVY" : "NONE"));
                component.setUpdateBy(SecurityUtils.getUsername());
                component.setUpdateTime(new Date());
                sysLcComponentMapper.updateSysLcComponent(component);
                // 同步写入主应用 Redis 缓存，确保 AI 模块能读取组件说明文档
                redisCache.setCacheObject(REDIS_KEY_PREFIX + componentCode, component.getDocContent());
                log.info("本地调试沙箱组件草稿更新成功: {} v{}", componentCode, ownerAppId);
            } else {
                // 插入全新草稿组件
                component = new SysLcComponent();
                component.setId(IdUtils.getSnowflakeId());
                component.setComponentCode(componentCode);
                component.setComponentName(componentName);
                component.setCategory(category);
                component.setIcon(icon);
                component.setDescription(description);
                component.setDocContent(docContent);
                component.setVueContent(vueContent);
                component.setBackendScript(backendScript);
                component.setDdlScript(ddlScript);
                component.setBackendType(StringUtils.isNotEmpty(backendType) ? backendType : (groovyFile.exists() ? "GROOVY" : "NONE"));
                component.setIsMarket("0"); // 上传即为私有草稿
                component.setOwnerApp(ownerAppId);
                component.setStatus("0"); // 默认正常
                component.setCreateBy(SecurityUtils.getUsername());
                component.setCreateTime(new Date());
                sysLcComponentMapper.insertSysLcComponent(component);
                // 同步写入主应用 Redis 缓存，确保 AI 模块能读取组件说明文档
                redisCache.setCacheObject(REDIS_KEY_PREFIX + componentCode, component.getDocContent());
                log.info("本地调试沙箱组件草稿注册成功: {} v{}", componentCode, ownerAppId);
            }

            // 6. 默认激活该组件在开发沙箱中的关系，并自动初始化 DDL 表结构
            enableComponent(componentCode, ownerAppId);

            return component;
        } catch (IOException e) {
            log.error("解析组件 Zip 压缩包发生 IO 异常: {}", e.getMessage(), e);
            throw new ServiceException("解析组件压缩包失败: " + e.getMessage());
        } finally {
            // 物理清理临时解压的文件夹
            SuiteFileHelper.deleteDirectory(tempFolder);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void enableComponent(String componentCode, String subAppId) {
        if (StringUtils.isEmpty(componentCode) || StringUtils.isEmpty(subAppId)) {
            throw new ServiceException("组件编码或子应用ID不能为空");
        }

        SysLcComponent component = sysLcComponentMapper.checkComponentCodeUnique(componentCode);
        if (component == null) {
            throw new ServiceException("组件不存在");
        }

        // 1. 检查或新建组件在当前租户下的关联关系记录
        SysLcComponentSubApp relation = sysLcComponentSubAppMapper.selectByAppAndCode(subAppId, componentCode);
        if (relation == null) {
            relation = new SysLcComponentSubApp();
            relation.setId(IdUtils.getSnowflakeId());
            relation.setComponentCode(componentCode);
            relation.setSubAppId(subAppId);
            relation.setStatus("1"); // 启用
            relation.setCreateTime(new Date());
            sysLcComponentSubAppMapper.insert(relation);
        } else if ("0".equals(relation.getStatus())) {
            relation.setStatus("1");
            sysLcComponentSubAppMapper.delete(subAppId, componentCode); // 物理删除后重插或根据特定业务update，此处可选择重插
            sysLcComponentSubAppMapper.insert(relation);
        }

        // 2. 如果组件包含专属建表 DDL SQL，则动态切换至子库执行建表
        String ddlScript = component.getDdlScript();
        if (StringUtils.isNotEmpty(ddlScript)) {
            log.info("组件 [{}] 被子应用 [{}] 激活启用，触发子应用本地库物理建表...", componentCode, subAppId);
            // 切换目标子应用数据源
            DynamicDataSourceContextHolder.push(subAppId);
            try {
                // 分割 DDL 并依次执行
                String[] sqls = ddlScript.split(";");
                for (String sql : sqls) {
                    sql = sql.trim();
                    if (sql.isEmpty() || sql.startsWith("--")) {
                        continue;
                    }
                    try {
                        jdbcTemplate.execute(sql);
                    } catch (Exception e) {
                        log.warn("执行组件激活专属 DDL 警告: {}, 错误详情: {}", sql, e.getMessage());
                        // 如果是表已存在等常规报错，选择容错放行，防止重复启用时阻断逻辑
                        if (e.getMessage() == null || (!e.getMessage().contains("already exists") && !e.getMessage().contains("Duplicate"))) {
                            throw new ServiceException("组件初始化数据库表结构失败: " + e.getMessage());
                        }
                    }
                }
            } finally {
                // 务必使用 finally 切回原有数据源
                DynamicDataSourceContextHolder.poll();
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disableComponent(String componentCode, String subAppId) {
        if (StringUtils.isEmpty(componentCode) || StringUtils.isEmpty(subAppId)) {
            throw new ServiceException("组件编码或子应用ID不能为空");
        }
        sysLcComponentSubAppMapper.delete(subAppId, componentCode);
        log.info("禁用组件启用关系关联: {} from {}", componentCode, subAppId);
    }
}
