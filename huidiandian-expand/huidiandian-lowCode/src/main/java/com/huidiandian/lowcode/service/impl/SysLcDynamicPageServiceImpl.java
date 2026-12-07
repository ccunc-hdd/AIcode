package com.huidiandian.lowcode.service.impl;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcPageRegistry;
import com.huidiandian.lowcode.domain.SysLcPageVersion;
import com.huidiandian.lowcode.mapper.SysLcModelColumnMapper;
import com.huidiandian.lowcode.mapper.SysLcPageSourceMapper;
import com.huidiandian.lowcode.mapper.SysLcPageRegistryMapper;
import com.huidiandian.lowcode.mapper.SysLcPageVersionMapper;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import com.huidiandian.lowcode.service.ISysLcImpactService;
import com.huidiandian.common.utils.http.HttpUtils;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.core.domain.entity.SysMenu;
import com.huidiandian.system.domain.SysCategoryTree;
import com.huidiandian.system.service.ISysMenuService;
import com.huidiandian.system.service.ISysCategoryTreeService;
import com.huidiandian.system.service.ISysNoticeService;
import com.huidiandian.system.domain.SysNotice;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.dto.MenuSyncDTO;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.dto.PageRollbackDTO;
import com.huidiandian.lowcode.gate.LowcodeBuildGate;
import com.huidiandian.lowcode.helper.RequirementWhitelistSnapshotHelper;
import com.huidiandian.lowcode.helper.SuiteNameHelper;
import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.common.core.domain.model.LoginUser;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.huidiandian.lowcode.service.ISysLcBuildArtifactCleanupService;

@Service
public class SysLcDynamicPageServiceImpl implements SysLcDynamicPageService {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(SysLcDynamicPageServiceImpl.class);

    @Autowired
    private SysLcPageSourceMapper sourceMapper;

    @Autowired
    private SysLcPageVersionMapper versionMapper;

    @Autowired
    private SysLcPageRegistryMapper registryMapper;

    @Autowired
    private SysLcModelColumnMapper columnMapper;

    @Autowired
    private ISysMenuService menuService;

    @Autowired
    private ISysCategoryTreeService categoryTreeService;

    @Autowired
    private ISysLcModelService modelService;

    @Autowired
    private ISysLcBuildArtifactCleanupService buildArtifactCleanupService;

    @Value("${huidiandian.buildServiceUrl}")
    private String buildServiceUrl;

    @Value("${huidiandian.buildServiceToken}")
    private String buildServiceToken;

    @Value("${rocketmq.enabled:false}")
    private boolean mqEnabled;

    @Autowired(required = false)
    private org.apache.rocketmq.spring.core.RocketMQTemplate rocketMQTemplate;

    @Value("${huidiandian.mq.pagePublishTopic:lc_page_publish}")
    private String pagePublishTopic;

    @Value("${huidiandian.mq.menuSyncTopic:lc_menu_sync}")
    private String menuSyncTopic;

    @Autowired
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    @Autowired
    private ISysNoticeService noticeService;

    @Autowired
    private LowcodeBuildGate buildGate;

    @Autowired
    private RequirementWhitelistSnapshotHelper whitelistSnapshotHelper;

    @Autowired
    private ISysLcImpactService impactService;

    /**
     * 注入上传限制（fileSize/fileType/fileTotalSize）到生成的 Vue 源码。
     * 0 与空串是「显式无限制」，必须注入以覆盖组件自身的默认限制。
     */
    private String injectUploadProps(String vueSource, Long modelId) {
        if (vueSource == null || modelId == null) {
            return vueSource;
        }
        try {
            List<SysLcModelColumn> columns = columnMapper.selectByTableId(modelId);
            if (columns == null || columns.isEmpty()) {
                return vueSource;
            }

            // 收集有上传限制配置的 upload 字段
            Map<String, SysLcModelColumn> uploadFields = new HashMap<>();
            for (SysLcModelColumn col : columns) {
                String ct = col.getComponentType();
                if (ct == null) {
                    continue;
                }
                boolean isUpload = "file-upload".equals(ct) || "upload-file".equals(ct) || "upload".equals(ct)
                        || "file".equals(ct) || "image-upload".equals(ct) || "upload-image".equals(ct)
                        || "image".equals(ct) || "video".equals(ct) || "audio".equals(ct);
                if (!isUpload) {
                    continue;
                }
                // 只要字段属于 upload 且库里已有值（0 与空串也算有效值），就必须注入：
                // :file-size="0" :file-type="[]" 是「显式无限制」，用来覆盖组件自身的默认限制。
                if (col.getFileSize() == null && col.getFileTotalSize() == null
                        && (col.getFileType() == null || col.getFileType().isEmpty())) {
                    continue;
                }
                uploadFields.put(col.getColumnName(), col);
            }
            if (uploadFields.isEmpty()) {
                return vueSource;
            }

            String result = vueSource;
            for (Map.Entry<String, SysLcModelColumn> entry : uploadFields.entrySet()) {
                String columnName = entry.getKey();
                SysLcModelColumn col = entry.getValue();

                // 构建新 props
                StringBuilder props = new StringBuilder();
                if (col.getFileSize() != null) {
                    props.append(" :file-size=\"").append(col.getFileSize()).append("\"");
                }
                if (col.getFileType() != null) {
                    if (col.getFileType().isEmpty()) {
                        props.append(" :file-type=\"[]\"");
                    } else {
                        String[] parts = col.getFileType().split(",");
                        StringBuilder arr = new StringBuilder("'" + parts[0].trim() + "'");
                        for (int i = 1; i < parts.length; i++) {
                            arr.append(",'").append(parts[i].trim()).append("'");
                        }
                        props.append(" :file-type=\"").append("[").append(arr).append("]\"");
                    }
                }
                if (col.getFileTotalSize() != null) {
                    props.append(" :file-total-size=\"").append(col.getFileTotalSize()).append("\"");
                }

                // 三段式匹配整个标签：v-model 段 + 其他属性段 + 结尾
                String tagPattern = "(<(?:file|image|video|audio)-upload\\b[^>]*?v-model\\s*=\\s*[\"']form\\."
                        + columnName + "[\"'])([^>]*?)(\\s*/?>)";
                Matcher m = Pattern.compile(tagPattern).matcher(result);
                StringBuffer sb = new StringBuffer();
                while (m.find()) {
                    String g1 = m.group(1);
                    String g2 = m.group(2);
                    String g3 = m.group(3);

                    // 清理旧 props，避免重复注入
                    String cleanedG2 = g2
                            .replaceAll("\\s+:file-size\\s*=\\s*\"[^\"]*\"", "")
                            .replaceAll("\\s+:file-size\\s*=\\s*'[^']*'", "")
                            .replaceAll("\\s+:file-total-size\\s*=\\s*\"[^\"]*\"", "")
                            .replaceAll("\\s+:file-total-size\\s*=\\s*'[^']*'", "")
                            .replaceAll("\\s+:file-type\\s*=\\s*\"[^\"]*\"", "")
                            .replaceAll("\\s+:file-type\\s*=\\s*'[^']*'", "");

                    m.appendReplacement(sb, Matcher.quoteReplacement(g1 + props + cleanedG2 + g3));
                }
                m.appendTail(sb);
                result = sb.toString();
            }

            return result;
        } catch (Exception e) {
            log.warn("注入 upload props 失败（忽略，继续用原始 VUE_SOURCE）: {}", e.getMessage());
            return vueSource;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int saveSource(SysLcPageSource source) {
        // 1. 业务唯一性校验 (编码 + 终端)
        if (!checkPageCodeUnique(source)) {
            String terminalLabel = LowCodeConstants.TERMINAL_MOBILE.equals(source.getTerminalType()) ? "移动端" : "电脑端";
            throw new ServiceException(
                    "保存页面'" + source.getPageName() + "'失败，" + terminalLabel + "编码'" + source.getPageCode() + "'已存在");
        }

        if (source.getRequirementUnderstanding() != null) {
            whitelistSnapshotHelper.refreshSnapshotOnSave(source);
        }

        if (source.getId() == null) {
            // 2. 新增逻辑
            source.setId(IdUtils.getSnowflakeId());
            source.setCreateTime(new Date());
            source.setUpdateTime(new Date());
            // 如果前端未指定终端，默认为 PC 端
            if (StringUtils.isEmpty(source.getTerminalType())) {
                source.setTerminalType(LowCodeConstants.TERMINAL_PC);
            }
            int rows = sourceMapper.insert(source);
            if (rows > 0) {
                refreshImpact(source.getPageCode());
            }
            return rows;
        } else {
            // 3. 修改逻辑
            SysLcPageSource before = sourceMapper.selectByIdLite(source.getId());
            source.setUpdateTime(new Date());
            int rows = sourceMapper.update(source);
            if (rows > 0) {
                if (before != null && StringUtils.isNotEmpty(before.getPageCode())
                        && !before.getPageCode().equals(source.getPageCode())) {
                    refreshImpact(before.getPageCode());
                }
                refreshImpact(source.getPageCode());
            }
            return rows;
        }
    }

    @Override
    public List<SysLcPageSource> selectSourceList(SysLcPageSource query) {
        return sourceMapper.selectList(query);
    }

    @Override
    public int markCustomized(Long id, String value) {
        if (id == null) {
            throw new ServiceException("页面主键不能为空");
        }
        int rows = sourceMapper.updateIsCustomized(id, "1".equals(value) ? "1" : "0");
        if (rows == 0) {
            throw new ServiceException("页面不存在或已被删除：" + id);
        }
        return rows;
    }

    @Override
    public SysLcPageSource selectSourceById(Long id) {
        return sourceMapper.selectById(id);
    }

    @Override
    public SysLcPageSource selectSourceByIdLite(Long id) {
        return sourceMapper.selectByIdLite(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean publishVersion(PagePublishDTO publishDTO)
            throws Exception {
        if (Boolean.TRUE.equals(publishDTO.getIsTest())) {
            publishDTO.setVersionNum("test");
        }
        // 1. 基础校验 (这部分必须在同步流程中完成，以便立即反馈错误给用户)
        validatePublishParams(publishDTO);

        // 2. 准备上下文信息
        publishDTO.setUserId(SecurityUtils.getUserId());
        publishDTO.setUsername(SecurityUtils.getUsername());
        publishDTO.setDataSource(DynamicDataSourceContextHolder.getDataSourceType());

        // 3. 同步调用发布逻辑
        executePublish(publishDTO);

        // 4. 返回 false，表示同步发布完成
        return false;
    }

    /**
     * 
     * 基础参数校验逻辑 (提取自原 publishVersion)
     */
    private void validatePublishParams(PagePublishDTO publishDTO) {
        String pageCode = publishDTO.getPageCode();
        String versionNum = publishDTO.getVersionNum();
        String routePath = publishDTO.getRoutePath();
        String terminalType = publishDTO.getTerminalType();
        Long modelId = publishDTO.getModelId();
        String pageCategory = publishDTO.getPageCategory();

        if (StringUtils.isAnyBlank(pageCode, versionNum, terminalType)) {
            throw new ServiceException("参数缺少必填项（页面编码、版本号、终端类型）");
        }
        if (!Boolean.TRUE.equals(publishDTO.getIsTest()) && !versionNum.matches("v\\d+\\.\\d+\\.\\d+")) {
            throw new ServiceException("版本号格式错误，请使用如 v1.0.0 格式");
        }

        // 源码校验（提前进行以便于推导默认路由）
        SysLcPageSource source = sourceMapper.selectByPageCodeAndTerminal(pageCode, terminalType, modelId);
        if (source == null) {
            throw new ServiceException("未找到待发布的页面源码（Code: " + pageCode + ", ModelId: " + modelId + "）");
        }
        if (StringUtils.isBlank(source.getVueSource())) {
            throw new ServiceException("页面源码内容为空，无法进行编译发布");
        }

        if (StringUtils.isNotEmpty(routePath) && !routePath.startsWith("/")) {
            routePath = "/" + routePath;
            publishDTO.setRoutePath(routePath);
        }

        // 自动推导默认路由路径，防止插入 registry 时 route_path 缺失引发数据库报错
        if (StringUtils.isEmpty(routePath)) {
            String termPart = LowCodeConstants.TERMINAL_MOBILE.equals(terminalType) ? "/mobile" : "";
            String subCat = "common";
            if (source.getModelId() != null && StringUtils.isNotEmpty(source.getModelTableName())) {
                subCat = source.getModelTableName();
            } else if (source.getPageCategory() != null) {
                subCat = String.valueOf(source.getPageCategory());
            }
            routePath = termPart + "/dynamic/" + subCat + "/" + pageCode;
            publishDTO.setRoutePath(routePath);
        }

        // 路由冲突校验
        SysLcPageRegistry registry = registryMapper.selectByPageCode(pageCode, terminalType, modelId, pageCategory);
        String currentRoutePath = publishDTO.getRoutePath();
        SysLcPageRegistry existingByPath = StringUtils.isNotEmpty(currentRoutePath)
                ? registryMapper.selectByRoutePath(currentRoutePath)
                : null;

        if (existingByPath != null) {
            if (registry != null) {
                if (!existingByPath.getId().equals(registry.getId())) {
                    throw new ServiceException("路由路径 '" + currentRoutePath + "' 已被其他页面占用");
                }
            } else {
                if (!isSamePageOwner(existingByPath, pageCode, terminalType, modelId, pageCategory)) {
                    throw new ServiceException("路由路径 '" + currentRoutePath + "' 已被其他页面占用");
                }
            }
        }

        // 重复发布检查
        if (!Boolean.TRUE.equals(publishDTO.getIsTest())) {
            SysLcPageVersion existingVersion = versionMapper.selectByCodeAndVersion(pageCode, versionNum, terminalType,
                    modelId);
            if (existingVersion != null) {
                throw new ServiceException("版本号 '" + versionNum + "' 已被占用，请递增版本号后再尝试发布");
            }
        }
    }

    /**
     * 执行核心发布逻辑 (提取自原 publishVersion)
     */
    @Override
    @Transactional(propagation = Propagation.NESTED, rollbackFor = Exception.class)
    public void executePublish(PagePublishDTO publishDTO) throws Exception {
        String pageCode = publishDTO.getPageCode();
        String versionNum = publishDTO.getVersionNum();
        String routePath = publishDTO.getRoutePath();
        String terminalType = publishDTO.getTerminalType();
        Long modelId = publishDTO.getModelId();
        String pageCategory = publishDTO.getPageCategory();

        // 再次获取最新的源码 (防止异步延迟导致的数据不一致)
        SysLcPageSource source = sourceMapper.selectByPageCodeAndTerminal(pageCode, terminalType, modelId);
        if (source == null) {
            throw new ServiceException("未找到待发布的页面源码（Code: " + pageCode + ", ModelId: " + modelId + "），请确认元数据导入是否成功");
        }

        // 解析分类 (层级化路径: appId/terminal/tableName) - 修复双斜杠问题
        String appId = DynamicDataSourceContextHolder.getDataSourceType();
        String appBase = (StringUtils.isNotEmpty(appId) && !"master".equals(appId)) ? appId : "main";
        String termPart = LowCodeConstants.TERMINAL_MOBILE.equals(terminalType) ? "/mobile" : "";

        String subCat = "common";
        if (source.getModelId() != null && StringUtils.isNotEmpty(source.getModelTableName())) {
            subCat = source.getModelTableName();
        } else if (source.getPageCategory() != null) {
            subCat = String.valueOf(source.getPageCategory());
        } else if (StringUtils.isNotEmpty(routePath)) {
            // 兜底逻辑：尝试从路由路径推导
            String[] parts = routePath.startsWith("/") ? routePath.substring(1).split("/") : routePath.split("/");
            if (parts.length >= 4 && "app".equals(parts[0])) {
                // appId 已经确定，主要是提取末尾的业务分类
                subCat = parts[parts.length - 2];
            } else if (parts.length >= 3 && "main".equals(parts[0])) {
                subCat = parts[parts.length - 2];
            } else if (parts.length >= 3 && "dynamic".equals(parts[0])) {
                subCat = parts[parts.length - 2];
            } else if (parts.length >= 4 && "mobile".equals(parts[0]) && "dynamic".equals(parts[1])) {
                subCat = parts[parts.length - 2];
            }
        }

        String category = appBase + termPart + "/" + subCat;

        // 注入上传限制（fileSize/fileType/fileTotalSize）到生成的 Vue 源码
        String vueSource = injectUploadProps(source.getVueSource(), modelId);

        // 不可变构建产物：artifactId + sourceHash
        final String artifactId = String.valueOf(IdUtils.getSnowflakeId());
        final String sourceHash = sha256Hex(vueSource);

        // 构建编译参数
        JSONObject requestBodyJson = new JSONObject();
        requestBodyJson.put("pageCode", pageCode);
        requestBodyJson.put("version", versionNum);
        requestBodyJson.put("vueSource", vueSource);
        requestBodyJson.put("category", category);
        requestBodyJson.put("artifactId", artifactId);
        requestBodyJson.put("sourceHash", sourceHash);
        requestBodyJson.put("appId", appBase);
        final String requestBody = requestBodyJson.toJSONString();

        String responseModulePath = null;
        buildGate.acquire();
        try {
            java.net.URL urlObj = new java.net.URL(buildServiceUrl);
            java.net.HttpURLConnection conn = (java.net.HttpURLConnection) urlObj.openConnection();
            conn.setDoOutput(true);
            conn.setDoInput(true);
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json;charset=utf-8");
            conn.setRequestProperty("x-build-token", buildServiceToken);
            // 识别并注入当前子应用数据源标识为 X-App-Id
            String curAppId = DynamicDataSourceContextHolder.getDataSourceType();
            if (curAppId != null && !curAppId.trim().isEmpty() && !"master".equals(curAppId)) {
                conn.setRequestProperty("X-App-Id", curAppId);
            }
            // 核心优化：设置超时时间，防止线上 Docker/防火墙 导致连接无声无息地永久挂起
            conn.setConnectTimeout(5000); // 5秒连接超时
            conn.setReadTimeout(120000); // 120秒读取超时 (留足 Vite 构建时间)

            try (java.io.OutputStream os = conn.getOutputStream()) {
                os.write(requestBody.getBytes(StandardCharsets.UTF_8));
                os.flush();
            }

            int responseCode = conn.getResponseCode();
            StringBuilder result = new StringBuilder();
            try (java.io.BufferedReader br = new java.io.BufferedReader(
                    new java.io.InputStreamReader(
                            responseCode >= 200 && responseCode < 300 ? conn.getInputStream() : conn.getErrorStream(),
                            StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    result.append(line);
                }
            }
            String response = result.toString();

            if (responseCode < 200 || responseCode >= 300 || response == null || !response.contains("\"success\":true")) {
                log.error("低代码页面 [{}] 编译服务调用失败: {}", pageCode, response);
                String errorDetail = "远程构建组件失败，产物未生成";
                if (StringUtils.isNotEmpty(response)) {
                    try {
                        JSONObject resObj = JSONObject.parseObject(response);
                        if (resObj != null && resObj.containsKey("error")) {
                            errorDetail += "：" + resObj.getString("error");
                        }
                    } catch (Exception parseEx) {
                        log.warn("解析低代码编译服务返回的异常 JSON 失败", parseEx);
                    }
                }
                throw new ServiceException(errorDetail);
            }
            try {
                JSONObject resObj = JSONObject.parseObject(response);
                if (resObj != null && StringUtils.isNotEmpty(resObj.getString("modulePath"))) {
                    responseModulePath = resObj.getString("modulePath");
                }
            } catch (Exception parseEx) {
                log.warn("解析编译服务 modulePath 失败，将回退旧路径拼接", parseEx);
            }
            log.info("低代码页面 [{}] 编译与构建成功! artifactId={}", pageCode, artifactId);
        } catch (ServiceException se) {
            throw se;
        } catch (Exception e) {
            log.error("调用大前端编译服务发生系统级网络异常，URL: {}", buildServiceUrl, e);
            throw new ServiceException("编译服务网络调用异常，请检查配置和网络状态 (" + e.getMessage() + ")");
        } finally {
            buildGate.release();
        }

        // 1. 记录版本信息（优先用构建服务返回的 modulePath，兼容旧服务回退拼接）
        final String modulePath = StringUtils.isNotEmpty(responseModulePath)
                ? responseModulePath
                : "/modules/" + category + "/" + pageCode + "/" + versionNum + "/remoteEntry.js";

        // HTTP 成功后、DB 写入前：事务回滚时精确删除产物（禁止清固定 test 目录）
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_COMMITTED) {
                        return;
                    }
                    try {
                        buildArtifactCleanupService.deleteRemoteArtifact(artifactId);
                    } catch (Exception deleteEx) {
                        log.error("事务回滚后清理构建产物失败 artifactId={}，写入补偿表", artifactId, deleteEx);
                        try {
                            buildArtifactCleanupService.insertPending(artifactId, modulePath,
                                    deleteEx.getMessage());
                        } catch (Exception insertEx) {
                            log.error("写入构建产物补偿表失败 artifactId={}", artifactId, insertEx);
                        }
                    }
                }
            });
        }

        SysLcPageVersion version = new SysLcPageVersion();
        version.setPageCode(pageCode);
        version.setVersionNum(versionNum);
        version.setModulePath(modulePath);
        version.setStatus(Boolean.TRUE.equals(publishDTO.getIsTest()) ? "9" : "0");
        version.setTerminalType(terminalType);
        version.setCreateTime(new Date());
        version.setId(IdUtils.getSnowflakeId());
        version.setModelId(modelId);
        version.setVueSource(source.getVueSource());
        if (Boolean.TRUE.equals(publishDTO.getIsTest())) {
            // 清理掉以往的测试版数据库记录，使每个页面的测试版在库里永远只有最新的一条
            SysLcPageVersion queryTest = new SysLcPageVersion();
            queryTest.setPageCode(pageCode);
            queryTest.setTerminalType(terminalType);
            queryTest.setModelId(modelId);
            queryTest.setVersionNum("test");
            List<SysLcPageVersion> oldTests = versionMapper.selectList(queryTest);
            if (oldTests != null && !oldTests.isEmpty()) {
                for (SysLcPageVersion old : oldTests) {
                    versionMapper.deleteById(old.getId());
                }
            }
        }

        versionMapper.insert(version);

        // 2. 更新路由注册表
        SysLcPageRegistry registry = registryMapper.selectByPageCode(pageCode, terminalType, modelId, pageCategory);
        // route_path 全局唯一：modelId/category 变化时按 pageCode 可能查不到旧记录，改按路由复用，避免重复插入
        if (registry == null && StringUtils.isNotEmpty(routePath)) {
            SysLcPageRegistry byRoute = registryMapper.selectByRoutePath(routePath);
            if (byRoute != null) {
                if (pageCode.equals(byRoute.getPageCode())
                        && (StringUtils.isEmpty(terminalType) || terminalType.equals(byRoute.getTerminalType()))) {
                    registry = byRoute;
                } else {
                    throw new ServiceException("路由路径已被页面 [" + byRoute.getPageCode() + "] 占用：" + routePath);
                }
            }
        }
        String oldRoutePath = null;
        if (registry == null) {
            registry = new SysLcPageRegistry();
            registry.setPageCode(pageCode);
            registry.setRoutePath(routePath);
            registry.setCurrentVersion(Boolean.TRUE.equals(publishDTO.getIsTest()) ? "" : versionNum);
            registry.setTerminalType(terminalType);
            registry.setId(IdUtils.getSnowflakeId());
            registry.setModelId(modelId);
            registry.setPageCategory(StringUtils.isNotEmpty(pageCategory) ? pageCategory : null);
            registry.setStatus("0");
            registry.setCreateTime(new Date());
            registryMapper.insert(registry);
        } else {
            if (!Boolean.TRUE.equals(publishDTO.getIsTest())) {
                oldRoutePath = registry.getRoutePath();
                registry.setRoutePath(routePath);
                registry.setCurrentVersion(versionNum);
                registry.setModelId(modelId);
                if (StringUtils.isNotEmpty(pageCategory)) {
                    registry.setPageCategory(pageCategory);
                }
                registry.setUpdateTime(new Date());
                registryMapper.update(registry);
            }
        }

        if (Boolean.TRUE.equals(publishDTO.getIsTest())) {
            // 测试版本不更新菜单
            return;
        }

        // 站点生成的页面由「站点管理」统一维护，不进入管理端菜单
        if (Boolean.TRUE.equals(publishDTO.getSkipMenuSync())) {
            return;
        }

        // 3. 自动同步菜单逻辑
        final String finalOldRoutePath = oldRoutePath;
        final String currentDataSource = DynamicDataSourceContextHolder.getDataSourceType();
        // 捕获权限上下文，防止异步线程查询菜单时权限缺失导致查重失败（生成重复菜单）
        final org.springframework.security.core.Authentication authentication = org.springframework.security.core.context.SecurityContextHolder
                .getContext().getAuthentication();

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    new Thread(() -> {
                        if (authentication != null) {
                            SecurityContextHolder.getContext().setAuthentication(authentication);
                        }
                        try {
                            sendMenuSync(source, routePath, finalOldRoutePath, currentDataSource);
                        } finally {
                            SecurityContextHolder.clearContext();
                        }
                    }).start();
                }
            });
        } else {
            new Thread(() -> {
                if (authentication != null) {
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
                try {
                    sendMenuSync(source, routePath, finalOldRoutePath, currentDataSource);
                } finally {
                    SecurityContextHolder.clearContext();
                }
            }).start();
        }
    }

    private void sendMenuSync(SysLcPageSource source, String routePath, String oldRoutePath, String dataSource) {
        try {
            if (StringUtils.isNotEmpty(dataSource)) {
                DynamicDataSourceContextHolder.push(dataSource);
            }

            if (mqEnabled && rocketMQTemplate != null) {
                MenuSyncDTO syncDTO = new MenuSyncDTO();
                syncDTO.setDataSource(dataSource);
                syncDTO.setSourceId(source.getId());
                syncDTO.setRoutePath(routePath);
                syncDTO.setOldRoutePath(oldRoutePath);
                try {
                    rocketMQTemplate.convertAndSend(menuSyncTopic, syncDTO);
                    log.info("已通过 MQ 发送菜单同步消息: sourceId={}, dataSource={}", source.getId(), dataSource);
                } catch (Exception e) {
                    log.error("发送自动创建菜单异步消息失败, 降级为同步执行: {}", e.getMessage());
                    try {
                        autoCreateMenu(source, routePath, oldRoutePath);
                    } catch (Exception innerE) {
                        log.error("同步自动创建菜单失败", innerE);
                    }
                }
            } else {
                try {
                    autoCreateMenu(source, routePath, oldRoutePath);
                } catch (Exception e) {
                    log.error("自动创建菜单失败", e);
                }
            }
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    @Override
    @Transactional
    public void rollbackVersion(PageRollbackDTO rollbackDTO) {
        String pageCode = rollbackDTO.getPageCode();
        String versionNum = rollbackDTO.getVersionNum();
        String terminalType = rollbackDTO.getTerminalType();
        Long modelId = rollbackDTO.getModelId();
        String pageCategory = rollbackDTO.getPageCategory();

        SysLcPageVersion version = versionMapper.selectByCodeAndVersion(pageCode, versionNum, terminalType, modelId);
        if (version == null) {
            throw new RuntimeException("Version not found");
        }

        SysLcPageRegistry registry = registryMapper.selectByPageCode(pageCode, terminalType, modelId, pageCategory);
        if (registry != null) {
            registry.setCurrentVersion(versionNum);
            registry.setUpdateTime(new Date());
            registryMapper.update(registry);

            // 还原源码到 SysLcPageSource
            if (StringUtils.isNotEmpty(version.getVueSource())) {
                SysLcPageSource source = sourceMapper.selectByPageCodeAndTerminal(pageCode, terminalType, modelId);
                if (source != null) {
                    source.setVueSource(version.getVueSource());
                    source.setUpdateTime(new Date());
                    sourceMapper.update(source);
                    refreshImpact(pageCode);
                }
            }
        }

    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int removeSourceById(Long id) {
        return removeSourceById(id, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int removeSourceById(Long id, Boolean isPhysical) {
        SysLcPageSource source = sourceMapper.selectById(id);
        if (source != null) {
            deletePageMenu(source);
        }
        int rows;
        if (Boolean.TRUE.equals(isPhysical)) {
            rows = sourceMapper.deleteById(id);
        } else {
            rows = sourceMapper.updateStatusById(id, "1");
        }
        if (rows > 0 && source != null) {
            refreshImpact(source.getPageCode());
        }
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int removeSourceByPageCode(String pageCode) {
        return removeSourceByPageCode(pageCode, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int removeSourceByPageCode(String pageCode, Boolean isPhysical) {
        SysLcPageSource query = new SysLcPageSource();
        query.setPageCode(pageCode);
        List<SysLcPageSource> list = sourceMapper.selectList(query);
        if (list != null && !list.isEmpty()) {
            for (SysLcPageSource source : list) {
                deletePageMenu(source);
            }
        }
        int rows;
        if (Boolean.TRUE.equals(isPhysical)) {
            rows = sourceMapper.deleteByPageCode(pageCode);
        } else {
            rows = sourceMapper.updateStatusByPageCode(pageCode, "1");
        }
        if (rows > 0) {
            refreshImpact(pageCode);
        }
        return rows;
    }

    /**
     * 刷新引用索引，索引异常不影响页面主流程。
     * 解耦事务：在事务提交后(afterCommit)执行，避免与页面主保存事务竞争锁产生死锁回滚。
     */
    private void refreshImpact(String pageCode) {
        if (StringUtils.isEmpty(pageCode)) {
            return;
        }
        Runnable task = () -> {
            try {
                impactService.refreshByRef("page", pageCode);
            } catch (Exception e) {
                log.warn("刷新页面[{}]引用索引失败：{}", pageCode, e.getMessage());
            }
        };

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    task.run();
                }
            });
        } else {
            task.run();
        }
    }

    /**
     * 删除页面对应的菜单管理记录
     */
    private void deletePageMenu(SysLcPageSource source) {
        if (source == null || StringUtils.isEmpty(source.getPageCode())) {
            return;
        }
        try {
            String perms = "lowcode:page:" + (source.getModelId() != null ? source.getModelId() + ":" : "")
                    + source.getPageCode();
            SysMenu query = new SysMenu();
            query.setPerms(perms);
            List<SysMenu> list = menuService.selectMenuList(query, 1L);
            if (list != null && !list.isEmpty()) {
                for (SysMenu m : list) {
                    if (perms.equals(m.getPerms())) {
                        menuService.deleteMenuById(m.getId());
                    }
                }
            } else {
                // 回退逻辑：尝试根据路由路径进行匹配删除
                String moduleName = source.getModelTableName() != null ? source.getModelTableName() : "common";
                String routePath = "/dynamic/" + moduleName + "/" + source.getPageCode();
                if ("mobile".equals(source.getTerminalType())) {
                    routePath = "/mobile" + routePath;
                }
                SysMenu pathQuery = new SysMenu();
                List<SysMenu> allMenus = menuService.selectMenuList(pathQuery, 1L);
                if (allMenus != null) {
                    for (SysMenu m : allMenus) {
                        if (routePath.equals(m.getPath())) {
                            menuService.deleteMenuById(m.getId());
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("删除页面 [{}] 关联菜单失败: {}", source.getPageCode(), e.getMessage());
        }
    }



    @Override
    public SysLcPageRegistry getPageRegistry(String routePath) {
        return registryMapper.selectByRoutePath(routePath);
    }

    @Override
    public SysLcPageSource selectByPageCodeAndTerminal(String pageCode, String terminalType, Long modelId) {
        return sourceMapper.selectByPageCodeAndTerminal(pageCode, terminalType, modelId);
    }

    @Override
    public boolean checkPageCodeUnique(SysLcPageSource source) {
        Long id = (source.getId() == null) ? -1L : source.getId();

        SysLcPageSource query = new SysLcPageSource();
        query.setPageCode(source.getPageCode());
        query.setTerminalType(source.getTerminalType());
        // 加上模型ID校验，确保同一终端、同一模型下编码唯一
        query.setModelId(source.getModelId());
        if (source.getModelId() == null) {
            query.getParams().put("modelIdIsNull", true);
        }

        List<SysLcPageSource> list = sourceMapper.selectList(query);
        for (SysLcPageSource info : list) {
            if (!info.getId().equals(id)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public List<SysLcPageVersion> selectVersionList(String pageCode, String terminalType, Long modelId) {
        SysLcPageVersion query = new SysLcPageVersion();
        query.setPageCode(pageCode);
        query.setTerminalType(terminalType);
        query.setModelId(modelId);
        if (modelId == null) {
            query.getParams().put("modelIdIsNull", true);
        }
        return versionMapper.selectList(query);
    }

    @Override
    public String getNextVersion(String pageCode, String terminalType, Long modelId) {
        SysLcPageVersion query = new SysLcPageVersion();
        query.setPageCode(pageCode);
        query.setTerminalType(terminalType);
        query.setModelId(modelId);
        if (modelId == null) {
            query.getParams().put("modelIdIsNull", true);
        }
        List<SysLcPageVersion> versions = versionMapper.selectList(query);
        if (versions == null || versions.isEmpty()) {
            return "v1.0.0";
        }

        // 语义化排序
        String latest = versions.stream()
                .map(SysLcPageVersion::getVersionNum)
                .filter(v -> v != null && v.matches("v?\\d+\\.\\d+\\.\\d+"))
                .max((v1, v2) -> compareVersion(v1, v2))
                .orElse("v1.0.0");

        return incrementPatch(latest);
    }

    private int compareVersion(String v1, String v2) {
        String[] parts1 = v1.replace("v", "").split("\\.");
        String[] parts2 = v2.replace("v", "").split("\\.");
        for (int i = 0; i < Math.min(parts1.length, parts2.length); i++) {
            int n1 = Integer.parseInt(parts1[i]);
            int n2 = Integer.parseInt(parts2[i]);
            if (n1 != n2)
                return n1 - n2;
        }
        return parts1.length - parts2.length;
    }

    private String incrementPatch(String version) {
        String prefix = version.startsWith("v") ? "v" : "";
        String[] parts = version.replace("v", "").split("\\.");
        if (parts.length >= 3) {
            int patch = Integer.parseInt(parts[2]);
            return prefix + parts[0] + "." + parts[1] + "." + (patch + 1);
        }
        return version + ".1"; // 兜底
    }

    // Simple helper to escape JSON string
    private String escapeJson(String src) {
        if (src == null)
            return "";
        return src.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }

    /**
     * 自动创建/更新页面关联的菜单
     */
    @Transactional(propagation = Propagation.NESTED, rollbackFor = Exception.class)
    public void autoCreateMenu(SysLcPageSource source, String routePath, String oldRoutePath) {
        synchronized (SysLcDynamicPageServiceImpl.class) {
            // 1. 仅 PC 端自动创建菜单
            if (source == null || !LowCodeConstants.TERMINAL_PC.equals(source.getTerminalType())) {
                return;
            }

            // 仅管理端列表页自动生成管理端菜单；表单页、游客端页面、工作台等其他页面均不生成菜单
            if (!"list".equalsIgnoreCase(source.getPageType())) {
                return;
            }

            // 2. 检查页面类别，如果是 form 则不创建
            if (source.getPageCategory() != null) {
                SysCategoryTree catNode = categoryTreeService
                        .selectSysCategoryTreeById(source.getPageCategory());
                if (catNode != null && "form".equalsIgnoreCase(source.getPageType())) {
                    return;
                }
            }

            // 3. 检查页面功能类型，如果是 data_detail 则不创建菜单
            if (source.getPageFunctionType() != null) {
                SysCategoryTree funcNode = categoryTreeService
                        .selectSysCategoryTreeById(source.getPageFunctionType());
                if (funcNode != null && "data_detail".equalsIgnoreCase(funcNode.getNodeValue())) {
                    return;
                }
            }

            Long parentMenuId = 0L;

            // 3. 递归同步/创建目录 (优先判断模型绑定)
            if (source.getModelId() != null) {
                // A. 模型模式：绑定模型后不再生成中间模型目录，直接挂载到分类下
                SysLcModelTable modelTable = modelService.getModelTableById(source.getModelId());
                if (modelTable != null) {
                    // 递归创建模型所在的分类层级目录
                    parentMenuId = getOrCreateMenuFromCategory(modelTable.getCategoryId());
                }
            } else if (source.getPageCategory() != null) {
                // B. 树节点模式 (未绑定模型时)：保持 [分类节点] -> [子节点] -> [页面] 结构
                parentMenuId = getOrCreateMenuFromCategory(source.getPageCategory());
            }

            // 4. 创建/更新最终页面菜单
            createOrUpdatePageMenu(source, routePath, parentMenuId, oldRoutePath);
            refreshImpact(source.getPageCode());
        }
    }

    /**
     * 递归从分类树同步菜单目录
     */
    private Long getOrCreateMenuFromCategory(Long categoryId) {
        if (categoryId == null || categoryId == 0L) {
            return 0L;
        }
        SysCategoryTree node = categoryTreeService.selectSysCategoryTreeById(categoryId);
        if (node == null) {
            return 0L;
        }

        // 递归处理父节点
        Long parentMenuId = getOrCreateMenuFromCategory(node.getParentId());

        // 判断是否为 module_type_root 或类似的系统级根节点，如果是，则不生成目录菜单，直接返回其父 ID
        if ("module_type_root".equalsIgnoreCase(node.getNodeValue())) {
            return parentMenuId;
        }

        // 处理当前节点，同步数据库排序字段 (分类节点默认使用 tree-table 等目录标识图标)
        return getOrCreateDirectoryMenu(SuiteNameHelper.truncateMenuName(node.getNodeName()), parentMenuId,
                "lowcode:cat:" + node.getId(), node.getOrderNum() != null ? node.getOrderNum() : 1, "tree-table");
    }

    /**
     * 获取或创建目录菜单
     */
    private Long getOrCreateDirectoryMenu(String menuName, Long parentId, String perms, int orderNum, String icon) {
        SysMenu query = new SysMenu();
        query.setPerms(perms);
        // 使用 1L (超管身份) 查询，确保不会因为异步线程丢失权限状态导致误判菜单不存在而重复创建
        List<SysMenu> list = menuService.selectMenuList(query, 1L);
        if (list != null && !list.isEmpty()) {
            for (SysMenu m : list) {
                if (perms.equals(m.getPerms())) {
                    // 已存在，检查并更新关键信息以维持层级和排序
                    boolean changed = false;
                    if (!m.getMenuName().equals(menuName)) {
                        m.setMenuName(SuiteNameHelper.truncateMenuName(menuName));
                        changed = true;
                    }
                    if (m.getParentId() == null || !m.getParentId().equals(parentId)) {
                        m.setParentId(parentId);
                        changed = true;
                    }
                    if (m.getOrderNum() == null || !m.getOrderNum().equals(orderNum)) {
                        m.setOrderNum(orderNum);
                        changed = true;
                    }
                    if (changed) {
                        menuService.updateMenu(m);
                    }
                    return m.getId();
                }
            }
        }

        SysMenu menu = new SysMenu();
        menu.setMenuName(SuiteNameHelper.truncateMenuName(menuName));
        menu.setParentId(parentId);
        menu.setOrderNum(orderNum);
        menu.setMenuType("M");
        menu.setPath(perms.replace(":", "_"));
        menu.setPerms(perms);
        menu.setStatus("0");
        menu.setVisible("0");
        menu.setIsCache("1");
        menu.setIsFrame("1");
        menu.setDisplayRange("0"); // 默认管理端
        menu.setIcon(icon); // 动态获取特定类型分配的初始图标

        menuService.insertMenu(menu);

        // Mybatis 的 insert 在某些版本中未配置 useGeneratedKeys，导致回写的 menuId 可能为空
        // 此处利用唯一授权标识 perms 将落库后的真实 menuId 查出来，保证层级能够正常挂载
        if (menu.getId() == null) {
            SysMenu insertedQuery = new SysMenu();
            insertedQuery.setPerms(perms);
            List<SysMenu> insertedList = menuService.selectMenuList(insertedQuery, 1L);
            if (insertedList != null && !insertedList.isEmpty()) {
                menu.setId(insertedList.get(0).getId());
            }
        }

        return menu.getId() != null ? menu.getId() : 0L;
    }

    /**
     * 创建或更新页面级别的菜单
     */
    private void createOrUpdatePageMenu(SysLcPageSource source, String routePath, Long parentId, String oldRoutePath) {
        // 权限标识中引入模型 ID 以实现多租户/多模型环境下的编码唯一性，防止不同模型的同名 pageCode 互相覆盖
        String perms = "lowcode:page:" + (source.getModelId() != null ? source.getModelId() + ":" : "")
                + source.getPageCode();
        SysMenu query = new SysMenu();
        query.setPerms(perms);

        List<SysMenu> list = menuService.selectMenuList(query, 1L);
        SysMenu menu = null;

        if (list != null && !list.isEmpty()) {
            for (SysMenu m : list) {
                if (perms.equals(m.getPerms())) {
                    menu = m;
                    break;
                }
            }
        }

        // 如果按标识未找到，可能存在未加 perms 标识的历史遗留菜单，尝试通过路由路径进行关联。
        if (menu == null) {
            SysMenu pathQuery = new SysMenu();
            List<SysMenu> allMenus = menuService.selectMenuList(pathQuery, 1L);
            if (allMenus != null) {
                // 先根据旧路径匹配
                if (StringUtils.isNotEmpty(oldRoutePath)) {
                    for (SysMenu m : allMenus) {
                        if (oldRoutePath.equals(m.getPath())) {
                            menu = m;
                            break;
                        }
                    }
                }
                // 若仍未匹配上，再尝试根据新路径匹配
                if (menu == null && StringUtils.isNotEmpty(routePath)) {
                    for (SysMenu m : allMenus) {
                        if (routePath.equals(m.getPath())) {
                            menu = m;
                            break;
                        }
                    }
                }
            }
        }

        boolean isUpdate = (menu != null);
        if (menu == null) {
            menu = new SysMenu();
            menu.setMenuType("C");
            menu.setOrderNum(1);
            menu.setIcon("form"); // 为新建页面菜单配置默认图标
        }

        // 强制绑定权限标识，防止后续丢失关联
        menu.setPerms(perms);

        menu.setMenuName(SuiteNameHelper.truncateMenuName(source.getPageName()));
        menu.setParentId(parentId);
        menu.setPath(routePath);
        // 根据路由路径智能判断组件：
        // 1. 若路径中包含 /dynamic/，说明是基于渲染引擎的动态页面
        // 2. 否则，推导为物理生成的组件路径（常见于生成的 lowCode/data/xxx/index 页面）
        if (StringUtils.isNotEmpty(routePath) && routePath.contains("/dynamic/")) {
            menu.setComponent("lowCode/dynamicPage/renderer");
        } else {
            String comp = routePath;
            if (StringUtils.isNotEmpty(comp) && comp.startsWith("/")) {
                comp = comp.substring(1);
            }
            // 适配低代码生成的业务数据页面：lowCode/data/表名 -> lowCode/data/表名/index
            if (StringUtils.isNotEmpty(comp) && comp.startsWith("lowCode/data/") && !comp.endsWith("/index")) {
                comp += "/index";
            }
            menu.setComponent(comp);
        }
        // 仅新建菜单时给默认值：已存在菜单的启用/可见状态由菜单管理决定，发布/安装不得重置（否则隐藏菜单会被改回可见）
        if (!isUpdate) {
            menu.setStatus("0");
            menu.setVisible("0");
        }
        menu.setIsCache("0");
        menu.setIsFrame("1");
        menu.setDisplayRange("0");

        if (isUpdate) {
            menuService.updateMenu(menu);
        } else {
            menuService.insertMenu(menu);
        }
    }

    /**
     * 判断是否为同一个页面所有者（模糊匹配：编码+终端一致，且模型ID或分类其中一个匹配）
     */
    private boolean isSamePageOwner(SysLcPageRegistry reg, String pageCode, String terminalType, Long modelId,
            String pageCategory) {
        if (reg == null)
            return false;
        return Objects.equals(reg.getPageCode(), pageCode)
                && Objects.equals(reg.getTerminalType(), terminalType)
                && (Objects.equals(reg.getModelId(), modelId)
                        || Objects.equals(StringUtils.nvl(reg.getPageCategory(), ""),
                                StringUtils.nvl(pageCategory, "")));
    }

    private static String sha256Hex(String input) {
        if (input == null) {
            input = "";
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
