package com.huidiandian.ai.service.lowcode;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.common.config.Config;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.mapper.SysSuiteMapper;
import com.huidiandian.lowcode.mapper.SysSuiteVersionMapper;
import com.huidiandian.lowcode.domain.SysSuite;
import com.huidiandian.lowcode.domain.SysSuiteVersion;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 套件审核通过后的 AI 静默编译与在线物理编译服务。
 * <p>
 * 流程：
 * <ol>
 *   <li>读取套件元数据大 JSON，提取所有 sys_lc_page_source 记录</li>
 *   <li>对 vue_source 为空的页面，调用 {@link LowcodeWritePipeline} 静默编译</li>
 *   <li>将编译结果（vue_source）回写到大 JSON 物理文件，供安装方直接下载使用</li>
 *   <li>对每个已编译的页面执行在线物理编译（Vite 构建），生成 Federation 模块产物</li>
 * </ol>
 * </p>
 */
@Service
public class SuiteAiCompileService {

    private static final Logger log = LoggerFactory.getLogger(SuiteAiCompileService.class);

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Autowired
    private SysSuiteMapper sysSuiteMapper;

    @Autowired
    private SysSuiteVersionMapper sysSuiteVersionMapper;

    @Autowired
    private LowcodeWritePipeline lowcodeWritePipeline;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private SysLcDynamicPageService dynamicPageService;

    /**
     * 审核通过后，异步触发指定套件最新版本的 AI 静默编译。
     * 编译期间 status = '3'（AI 编译中），成功后改为 '1'（已发布）。
     *
     * @param suiteId 套件 ID
     */
    @Async
    public void compileAsync(Long suiteId) {
        SysSuite suite = sysSuiteMapper.selectById(suiteId);
        if (suite == null) {
            log.error("[SuiteCompile] 套件不存在: suiteId={}", suiteId);
            return;
        }

        // 找到最新版本（按 create_time 降序取第一条）
        List<SysSuiteVersion> versions = sysSuiteVersionMapper.selectListBySuiteId(suiteId);
        if (versions == null || versions.isEmpty()) {
            log.warn("[SuiteCompile] 套件 [{}] 无版本记录，跳过编译", suite.getSuiteCode());
            return;
        }
        SysSuiteVersion ver = versions.get(0);

        log.info("[SuiteCompile] 开始静默编译套件 [{}] v{}", suite.getSuiteCode(), ver.getVersionNum());

        try {
            DynamicDataSourceContextHolder.push(suite.getOwnerSubApp());
            try {
                doCompile(suite, ver);
            } finally {
                DynamicDataSourceContextHolder.poll();
            }
            // 编译成功：status 改为 '1'（已发布）
            suite.setStatus("1");
            suite.setUpdateTime(new Date());
            sysSuiteMapper.update(suite);
            log.info("[SuiteCompile] 套件 [{}] 编译完成，状态更新为已发布", suite.getSuiteCode());
        } catch (Exception e) {
            // 编译失败：status 回退为 '0'（待审核），保留错误日志
            log.error("[SuiteCompile] 套件 [{}] 编译失败，回退状态为待审核: {}", suite.getSuiteCode(), e.getMessage(), e);
            suite.setStatus("0");
            suite.setUpdateTime(new Date());
            sysSuiteMapper.update(suite);
        }
    }

    /**
     * 核心编译流程：逐页调用 AI Pipeline，回写 vue_source 到大 JSON 文件。
     */
    private void doCompile(SysSuite suite, SysSuiteVersion ver) throws IOException {
        // 1. 读取元数据大 JSON 文件
        String metaPath = ver.getMetadataPath();
        File metaFile = new File(Config.getUploadPath() + metaPath.replace("/profile", ""));
        if (!metaFile.exists()) {
            throw new IOException("元数据大JSON文件不存在: " + metaFile.getAbsolutePath());
        }

        Map<String, Object> bigMetadata = OBJECT_MAPPER.readValue(metaFile,
                new TypeReference<Map<String, Object>>() {});

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> pageSources =
                (List<Map<String, Object>>) bigMetadata.get("sys_lc_page_source");

        if (pageSources == null || pageSources.isEmpty()) {
            log.info("[SuiteCompile] 套件 [{}] 无页面记录，无需编译", suite.getSuiteCode());
            return;
        }

        int total = pageSources.size();
        int compiled = 0;
        int skipped = 0;

        for (Map<String, Object> pageMap : pageSources) {
            Object pageIdObj = pageMap.get("id");
            if (pageIdObj == null) {
                log.warn("[SuiteCompile] 页面记录缺少 id 字段，跳过");
                skipped++;
                continue;
            }
            String pageId = pageIdObj.toString();
            String pageCode = (String) pageMap.get("page_code");
            String originalVueSource = (String) pageMap.get("vue_source");

            log.info("[SuiteCompile] 正在编译页面 [{}/{}]: id={}, pageCode={}", compiled + 1, total, pageId, pageCode);

            try {
                // 使用 Future 限制 25 秒超时，防止 AI 接口卡死挂起
                java.util.concurrent.ExecutorService executor = java.util.concurrent.Executors.newSingleThreadExecutor();
                java.util.concurrent.Future<?> future = executor.submit(() -> {
                    compileSinglePage(pageId, suite.getSuiteCode(), ver.getVersionNum());
                });
                try {
                    future.get(25, java.util.concurrent.TimeUnit.SECONDS);
                } catch (java.util.concurrent.TimeoutException te) {
                    future.cancel(true);
                    throw new RuntimeException("AI 编译调用超时");
                } finally {
                    executor.shutdown();
                }

                // 从 DB 读取编译后的 vue_source，回写到 bigMetadata 内存对象
                String newVueSource = queryVueSourceFromDb(pageId);
                if (newVueSource != null && !newVueSource.trim().isEmpty()) {
                    pageMap.put("vue_source", newVueSource);
                    compiled++;
                    log.info("[SuiteCompile] 页面 [{}] 编译成功", pageCode);
                } else {
                    if (originalVueSource != null && !originalVueSource.trim().isEmpty()) {
                        log.info("[SuiteCompile] 页面 [{}] 编译后源码为空，自动还原保留原有的 vue_source 源码", pageCode);
                        pageMap.put("vue_source", originalVueSource);
                        compiled++;
                    } else {
                        log.warn("[SuiteCompile] 页面 [{}] 编译后 vue_source 仍为空且无备份，可能 AI 生成失败", pageCode);
                        skipped++;
                    }
                }
            } catch (Exception e) {
                log.error("[SuiteCompile] 页面 [{}] 编译异常: {}", pageCode, e.getMessage(), e);
                if (originalVueSource != null && !originalVueSource.trim().isEmpty()) {
                    log.info("[SuiteCompile] 页面 [{}] 编译失败，自动回退并保留原有的 vue_source 源码", pageCode);
                    pageMap.put("vue_source", originalVueSource);
                    compiled++;
                } else {
                    skipped++;
                }
            }
        }

        // 2. 将更新后的 bigMetadata（含 vue_source）覆盖写回物理文件
        OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValue(metaFile, bigMetadata);
        log.info("[SuiteCompile] 大JSON回写完成，编译: {}, 跳过: {}, 总计: {}", compiled, skipped, total);

        // 3. 对套件源子应用中的页面执行在线物理编译，确保审核通过后页面可正常访问
        triggerPagePhysicalBuild(suite, pageSources, bigMetadata);
    }

    /**
     * 对 AI 编译完成的页面执行在线物理编译（Vite 构建），
     * 生成 Federation 模块产物，防止页面访问 404。
     */
    private void triggerPagePhysicalBuild(SysSuite suite,
                                          List<Map<String, Object>> pageSources,
                                          Map<String, Object> bigMetadata) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> pageRegistries =
                (List<Map<String, Object>>) bigMetadata.get("sys_lc_page_registry");

        if (pageSources == null || pageSources.isEmpty()) {
            return;
        }

        int buildCount = 0;
        int buildSkipped = 0;
        for (Map<String, Object> pageMap : pageSources) {
            String pageCode = (String) pageMap.get("page_code");
            String vueSource = (String) pageMap.get("vue_source");
            if (StringUtils.isEmpty(vueSource)) {
                buildSkipped++;
                continue;
            }

            String terminalType = (String) pageMap.get("terminal_type");
            Object modelIdObj = pageMap.get("model_id");
            Long modelId = (modelIdObj != null) ? Long.valueOf(modelIdObj.toString()) : null;
            String pageCategory = pageMap.get("page_category") != null
                    ? pageMap.get("page_category").toString() : null;

            // 从 registry 获取 route_path
            String routePath = null;
            if (pageRegistries != null) {
                for (Map<String, Object> reg : pageRegistries) {
                    String rCode = (String) reg.get("page_code");
                    String rTerminal = (String) reg.get("terminal_type");
                    Object rModelIdObj = reg.get("model_id");
                    Long rModelId = (rModelIdObj != null) ? Long.valueOf(rModelIdObj.toString()) : null;

                    if (pageCode.equals(rCode) && terminalType.equals(rTerminal)
                            && ((modelId == null && rModelId == null)
                            || (modelId != null && modelId.equals(rModelId)))) {
                        routePath = (String) reg.get("route_path");
                        break;
                    }
                }
            }

            if (StringUtils.isEmpty(routePath)) {
                log.warn("[SuiteCompile] 页面 [{}] 无路由信息，跳过在线编译", pageCode);
                buildSkipped++;
                continue;
            }

            try {
                String nextVersion = dynamicPageService.getNextVersion(pageCode, terminalType, modelId);
                PagePublishDTO dto = new PagePublishDTO();
                dto.setPageCode(pageCode);
                dto.setVersionNum(nextVersion);
                dto.setRoutePath(routePath);
                dto.setTerminalType(terminalType);
                dto.setModelId(modelId);
                dto.setPageCategory(pageCategory);
                dynamicPageService.executePublish(dto);
                buildCount++;
                log.info("[SuiteCompile] 页面 [{}] 在线编译成功，版本: {}", pageCode, nextVersion);
            } catch (Exception e) {
                log.error("[SuiteCompile] 页面 [{}] 在线编译失败: {}", pageCode, e.getMessage(), e);
                buildSkipped++;
            }
        }
        log.info("[SuiteCompile] 在线编译完成，成功: {}, 跳过: {}, 总页面: {}",
                buildCount, buildSkipped, pageSources.size());
    }

    /**
     * 针对单个页面调用 AI 编写流水线（静默模式）。
     */
    private void compileSinglePage(String pageId, String suiteCode, String versionNum) {
        String sessionId = "suite_compile_" + suiteCode + "_" + versionNum + "_" + pageId;

        AgentConvertReqVo vo = new AgentConvertReqVo();
        vo.setTemplateId(pageId);

        SilentSseEmitter silentEmitter = new SilentSseEmitter(sessionId);
        LowcodeConversionContext ctx = new LowcodeConversionContext(vo, silentEmitter, sessionId);

        lowcodeWritePipeline.execute(ctx);
    }

    /**
     * 从数据库查询编译后的 vue_source。
     */
    private String queryVueSourceFromDb(String pageId) {
        try {
            return jdbcTemplate.queryForObject(
                    "SELECT vue_source FROM sys_lc_page_source WHERE id = ?",
                    String.class, Long.parseLong(pageId));
        } catch (Exception e) {
            log.warn("[SuiteCompile] 查询 vue_source 失败, pageId={}: {}", pageId, e.getMessage());
            return null;
        }
    }
}
