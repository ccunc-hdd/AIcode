package com.huidiandian.ai.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import com.huidiandian.ai.domain.vo.PageOptimizeAcceptReqVo;
import com.huidiandian.ai.domain.vo.PageOptimizeDraftDiffVo;
import com.huidiandian.ai.domain.vo.PageOptimizeReqVo;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeBuildServiceClient;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueCodeValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueScriptFixer;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueTextUtil;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizeAcceptService;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizeAccessService;
import com.huidiandian.ai.service.lowcode.helper.LowcodeComponentDocHelper;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizeDataServiceContextHelper;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizeDataServicePersister;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizeDraftOnlyOutcome;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizeOutputMode;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizePatchApplier;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizePatchRetryHelper;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizePostApplyHelper;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizePromptHelper;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizeTaskRegistry;
import com.huidiandian.ai.util.PromptVarsUtil;
import com.huidiandian.ai.service.lowcode.LowcodeAgentLlmClient;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.vo.SysLcModelColumnSimpleVo;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.huidiandian.common.core.redis.RedisCache;
import org.springframework.jdbc.core.JdbcTemplate;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import com.huidiandian.ai.service.lowcode.helper.PageOptimizeDataServicePersister.DraftSaveResult;

/**
 * 页面优化 AI 服务控制器
 *
 * @author huidiandian
 */
@RestController
@RequestMapping("/ai/page")
public class PageOptimizeController extends BaseController {

    private static final Logger log = LoggerFactory.getLogger(PageOptimizeController.class);

    /** 当前优化任务线程绑定的 SSE，供嵌套 LLM 调用发心跳 */
    private static final ThreadLocal<SseEmitter> CURRENT_OPTIMIZE_EMITTER = new ThreadLocal<>();

    /** 当前优化任务线程绑定的 templateId，供嵌套步骤检查取消 */
    private static final ThreadLocal<String> CURRENT_OPTIMIZE_TEMPLATE_ID = new ThreadLocal<>();

    private static final long LLM_HEARTBEAT_INTERVAL_MS = 15000L;

    /** 优化结果暂存 Redis 前缀，避免 SSE 推送超大 Vue 源码失败 */
    private static final String PAGE_OPTIMIZE_RESULT_KEY = "lowcode:page-optimize:result:";

    @Autowired
    private SysLcDynamicPageService sysLcDynamicPageService;

    @Autowired
    private ISysLcModelService sysLcModelService;

    @Autowired
    private ISysLcDataServiceService sysLcDataServiceService;

    @Autowired
    private PromptVarsUtil promptVarsUtil;

    @Autowired
    private LowcodeAgentLlmClient agentLlmClient;

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private ThreadPoolTaskExecutor lowcodeAgentExecutor;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private RedisCache redisCache;

    @Autowired
    private PageOptimizePromptHelper promptHelper;

    @Autowired
    private LowcodeBuildServiceClient buildServiceClient;

    @Autowired
    private LowcodeVueScriptFixer scriptFixer;

    @Autowired
    private PageOptimizeDataServicePersister dataServicePersister;

    @Autowired
    private PageOptimizeDataServiceContextHelper dataServiceContextHelper;

    @Autowired
    private PageOptimizeAcceptService pageOptimizeAcceptService;

    @Autowired
    private PageOptimizeAccessService pageOptimizeAccessService;

    @Autowired
    private PageOptimizeTaskRegistry pageOptimizeTaskRegistry;

    @Autowired
    private LowcodeComponentDocHelper componentDocHelper;

    @Autowired
    private LowcodeVueCodeValidator vueCodeValidator;

    /** 与 spring.mvc.async.request-timeout、一键编写 SSE 超时对齐，默认 20 分钟 */
    @Value("${ai.agent.sse-timeout-ms:1200000}")
    private long sseTimeoutMs;

    /** 编译修复 phase1/2 失败后，额外 Vite retry 轮数 */
    @Value("${ai.page-optimize.vite-retry:2}")
    private int viteRetryMax;

    /**
     * 输出策略：patch=仅补丁；full=仅整页；auto=先补丁，未生效再整页（已调整为 full 提升生成效果）
     */
    @Value("${ai.page-optimize.output-mode:full}")
    private String pageOptimizeOutputMode;

    /**
     * 页面优化流式对话接口
     */
    @PostMapping(value = "/optimize", produces = "text/event-stream")
    public SseEmitter optimizePage(@RequestBody PageOptimizeReqVo vo) {
        SseEmitter emitter = new SseEmitter(sseTimeoutMs);

        if (StringUtils.isEmpty(vo.getTemplateId())) {
            sseHelper.sendProgress(emitter, "error", "页面模板 ID 不能为空");
            sseHelper.completeEmitter(emitter);
            return emitter;
        }

        // 主线程获取用户与会话，避免子线程 ThreadLocal 安全上下文丢失
        String username = getUsername();
        Long ownerUserId = getUserId();
        final String sessionId = StringUtils.isNotEmpty(vo.getSessionId())
                ? vo.getSessionId()
                : UUID.randomUUID().toString().replace("-", "");
        final String batchId = StringUtils.isNotEmpty(vo.getBatchId())
                ? vo.getBatchId()
                : UUID.randomUUID().toString().replace("-", "");

        Long pageId;
        try {
            pageId = Long.valueOf(vo.getTemplateId());
        } catch (NumberFormatException e) {
            sseHelper.sendProgress(emitter, "error", "页面模板 ID 无效");
            sseHelper.completeEmitter(emitter);
            return emitter;
        }
        try {
            pageOptimizeAccessService.bindSessionForOptimize(sessionId, pageId, ownerUserId, username);
        } catch (ServiceException ex) {
            sseHelper.sendProgress(emitter, "error",
                    ex.getCode() != null && ex.getCode() == 403 ? ex.getMessage() : ("会话绑定失败: " + ex.getMessage()));
            sseHelper.completeEmitter(emitter);
            return emitter;
        }

        final Long boundPageId = pageId;
        final Long boundOwnerUserId = ownerUserId;
        final String templateId = vo.getTemplateId();
        pageOptimizeTaskRegistry.begin(templateId);
        AtomicBoolean finishedNormally = new AtomicBoolean(false);
        Runnable onClientDisconnect = () -> {
            if (!finishedNormally.get()) {
                pageOptimizeTaskRegistry.cancel(templateId);
            }
        };
        emitter.onCompletion(onClientDisconnect);
        emitter.onTimeout(() -> {
            log.warn("页面优化 SSE 超时, templateId={}", templateId);
            onClientDisconnect.run();
        });
        emitter.onError(ex -> {
            log.warn("页面优化 SSE 异常结束, templateId={}, err={}", templateId,
                    ex != null ? ex.getMessage() : "null");
            onClientDisconnect.run();
        });

        lowcodeAgentExecutor.execute(() -> {
            CURRENT_OPTIMIZE_EMITTER.set(emitter);
            CURRENT_OPTIMIZE_TEMPLATE_ID.set(templateId);
            try {
                pageOptimizeTaskRegistry.abortIfCancelled(templateId);
                // 1. 获取页面源码与模板数据
                SysLcPageSource page = sysLcDynamicPageService.selectSourceById(boundPageId);
                if (page == null) {
                    sseHelper.sendProgress(emitter, "error", "未找到页面模板（ID: " + vo.getTemplateId() + "）");
                    return;
                }

                // 2. 拼接低代码自定义组件说明文档（供给 AI 在页面优化时参考组件说明与规范）
                String componentDocs = componentDocHelper.getAllComponentDocs();
                String pageCategory = firstNonBlank(vo.getPageCategory(), page.getPageCategory());
                String modelId = firstNonBlank(vo.getModelId(), page.getModelId());

                // 3. 先扩写修改需求，再生成增量补丁
                // 优先用编辑器传入的当前源码，避免 DB 未保存/过期版本导致 SEARCH 对不上或回填无变化
                String workingVue = resolveWorkingVueSource(vo, page);
                String lcListSlotContext = buildLcListSlotContext(vo.getLcListSlotInfo());
                String treeClickContext = promptHelper.buildTreeClickContext(workingVue);
                String dataServiceContext = dataServiceContextHelper.buildContext(
                        page, workingVue, vo.getSelectedDataServices(), vo.getRequirement());
                Set<String> recognizedCodes = dataServiceContextHelper.collectServiceCodes(
                        vo.getSelectedDataServices(), vo.getRequirement(), workingVue);
                if (!recognizedCodes.isEmpty()) {
                    sseHelper.sendProgress(emitter, "progress",
                            "已识别本页数据服务: " + String.join("、", recognizedCodes));
                }
                Map<String, String> commentToColumn = new LinkedHashMap<>();
                Set<String> allowedColumns = new LinkedHashSet<>();
                fillFieldCorrectionMaps(page, vo, commentToColumn, allowedColumns);

                pageOptimizeTaskRegistry.abortIfCancelled(templateId);
                String pageIdentityContext = promptHelper.buildPageIdentityContext(page);
                boolean enableThinking = shouldEnableThinking(vo, null);
                String expandedRequirement = expandOptimizeRequirement(workingVue, vo.getRequirement(),
                        pageCategory, modelId, vo.getTemplateId(), vo.getErrorContext(),
                        pageIdentityContext, emitter, enableThinking);
                pageOptimizeTaskRegistry.abortIfCancelled(templateId);
                if (StringUtils.isEmpty(expandedRequirement)) {
                    expandedRequirement = vo.getRequirement();
                }
                // 扩写后再次确认是否有数据服务/SQL需求
                enableThinking = enableThinking || shouldEnableThinking(vo, expandedRequirement);

                String userPrompt = promptHelper.buildUserPrompt(
                        expandedRequirement,
                        componentDocs,
                        workingVue,
                        dataServiceContext,
                        vo.getErrorContext(),
                        pageIdentityContext)
                        .replace("{lc_list_slot_context}", lcListSlotContext)
                        .replace("{tree_click_context}", treeClickContext);
                userPrompt = promptVarsUtil.replaceAll(
                        userPrompt,
                        pageCategory,
                        modelId,
                        vo.getTemplateId(),
                        null, null, null, null);

                PageOptimizeOutputMode outputMode = PageOptimizeOutputMode.fromConfig(pageOptimizeOutputMode);
                boolean isLargeFile = workingVue != null && countLines(workingVue) > 1500;
                if (isLargeFile && outputMode == PageOptimizeOutputMode.FULL) {
                    sseHelper.sendProgress(emitter, "progress",
                            "页面源码较长（共 " + countLines(workingVue) + " 行），全量重新生成极其耗时，已自动切换为增量 Patch 补丁模式...");
                    outputMode = PageOptimizeOutputMode.PATCH;
                }

                String fullPageUserPrompt = buildOptimizeUserPrompt(
                        expandedRequirement, componentDocs, workingVue, dataServiceContext,
                        vo.getErrorContext(), pageIdentityContext, lcListSlotContext, treeClickContext,
                        pageCategory, modelId, vo.getTemplateId(), true);
                String fullPageSystemPrompt = promptHelper.getFullPageSystemPrompt();

                if (outputMode == PageOptimizeOutputMode.FULL) {
                    pageOptimizeTaskRegistry.abortIfCancelled(templateId);
                    if (!emitFullPageOptimize(emitter, workingVue, fullPageUserPrompt, fullPageSystemPrompt,
                            commentToColumn, allowedColumns, vo.getRequirement(), sessionId, batchId,
                            boundOwnerUserId, boundPageId, page, username, 0, Map.of(), enableThinking)) {
                        sseHelper.sendProgress(emitter, "error", "整页模式未生成有效修改结果");
                    }
                    return;
                }

                String systemPrompt = promptHelper.getSystemPrompt();

                if (enableThinking) {
                    sseHelper.sendProgress(emitter, "progress", "正在调用 AI 生成增量补丁（已开启思考模式）...");
                } else {
                    sseHelper.sendProgress(emitter, "progress", "正在调用 AI 生成增量补丁...");
                }

                // 按需开启 thinking（涉及数据服务/SQL变更开启，常规样式/布局调整不开启）
                pageOptimizeTaskRegistry.abortIfCancelled(templateId);
                String result = llmGenerate("page-optimize", systemPrompt, userPrompt, 0, 0.3, enableThinking);
                pageOptimizeTaskRegistry.abortIfCancelled(templateId);

                // 未解析到补丁时，强制格式提醒后重试一次。
                // 例外：首轮已含可解析 ```json``` 数据服务时禁止覆盖（仅改/新建服务、零补丁是合法路径）。
                boolean firstRoundHasDataServiceJson = !dataServicePersister.parseFromAiOutput(result).isEmpty();
                if (PageOptimizeDraftOnlyOutcome.shouldForceFormatRetry(
                        result, looksLikeFullVue(result), firstRoundHasDataServiceJson)) {
                    sseHelper.sendProgress(emitter, "progress", "未识别到差异块，正在按强制格式重试一次...");
                    String retryPrompt = userPrompt + "\n\n【格式纠正 — 强制】上一次输出无效。"
                            + "现在禁止解释、禁止完整 Vue、禁止 checklist。"
                            + "必须立刻输出至少一个如下差异块（定界符逐字一致）：\n"
                            + "<<<<<<< SEARCH\n"
                            + "（源码原文一行或多行）\n"
                            + "=======\n"
                            + "（替换后内容）\n"
                            + ">>>>>>> REPLACE\n"
                            + "若需求含新建/修改数据服务，差异块之后须一并重新输出 ```json``` 数组。\n";
                    pageOptimizeTaskRegistry.abortIfCancelled(templateId);
                    String retryResult = llmGenerate(
                            "page-optimize-retry", systemPrompt, retryPrompt, 1, 0.2, enableThinking);
                    pageOptimizeTaskRegistry.abortIfCancelled(templateId);
                    if (StringUtils.isNotEmpty(retryResult)) {
                        result = retryResult;
                    }
                } else if (firstRoundHasDataServiceJson
                        && PageOptimizePatchApplier.parsePatches(result).isEmpty()
                        && !looksLikeFullVue(result)) {
                    sseHelper.sendProgress(emitter, "progress",
                            "首轮未含页面补丁，但已识别到数据服务 JSON，跳过格式重试以免覆盖草稿配置");
                }

                if (StringUtils.isEmpty(result)) {
                    sseHelper.sendProgress(emitter, "error", "AI 优化未返回有效结果");
                } else {
                    // 1. 解析并写入数据服务草稿（Accept 前不写正式表；同 batch 重试幂等）
                    //    写入冲突 / 唯一键冲突等硬失败须中止本轮，禁止假成功
                    int draftSavedCount = 0;
                    Map<String, String> draftFailures = new LinkedHashMap<>();
                    try {
                        draftSavedCount = mergeDraftSavesFromAi(
                                emitter, result, sessionId, boundPageId, batchId, username,
                                boundOwnerUserId, page, draftFailures);
                    } catch (Exception ex) {
                        log.error("页面优化保存数据服务草稿发生异常，本轮中止", ex);
                        sseHelper.sendProgress(emitter, "error",
                                "数据服务草稿保存失败，本轮已中止: " + ex.getMessage());
                        return;
                    }

                    // 2. 应用 SEARCH/REPLACE；未命中时带诊断重试一次（适用于任意需求）
                    String originalVue = workingVue;
                    PageOptimizePatchApplier.ApplyResult applyResult =
                            PageOptimizePatchApplier.apply(originalVue, result);
                    String corrected = applyPostCorrectors(emitter, applyResult.getSource(), originalVue,
                            commentToColumn, allowedColumns, vo.getRequirement());
                    if (PageOptimizePatchRetryHelper.shouldRetry(applyResult, corrected, originalVue, result)) {
                        pageOptimizeTaskRegistry.abortIfCancelled(templateId);
                        sseHelper.sendProgress(emitter, "progress",
                                "补丁未命中或未产生变化，正在根据源码诊断重试一次...");
                        String patchRetryPrompt = PageOptimizePatchRetryHelper.buildRetryPrompt(
                                userPrompt, originalVue, applyResult, result);
                        String patchRetryResult = llmGenerate(
                                "page-optimize-patch-retry", systemPrompt, patchRetryPrompt, 2, 0.2, enableThinking);
                        pageOptimizeTaskRegistry.abortIfCancelled(templateId);
                        if (StringUtils.isNotEmpty(patchRetryResult)
                                && !PageOptimizePatchApplier.parsePatches(patchRetryResult).isEmpty()) {
                            PageOptimizePatchApplier.ApplyResult retryApply =
                                    PageOptimizePatchApplier.apply(originalVue, patchRetryResult);
                            String retryCorrected = applyPostCorrectors(emitter, retryApply.getSource(), originalVue,
                                    commentToColumn, allowedColumns, vo.getRequirement());
                            if (isPatchRetryBetter(applyResult, corrected, retryApply, retryCorrected, originalVue)) {
                                applyResult = retryApply;
                                corrected = retryCorrected;
                                result = patchRetryResult;
                                sseHelper.sendProgress(emitter, "progress",
                                        "补丁重试已成功应用 " + retryApply.getAppliedCount() + " 处修改");
                                // 重试输出可能才带上 ```json```：补写草稿（同 batch upsert 幂等）
                                try {
                                    int retryDrafts = mergeDraftSavesFromAi(
                                            emitter, patchRetryResult, sessionId, boundPageId, batchId,
                                            username, boundOwnerUserId, page, draftFailures);
                                    if (retryDrafts > draftSavedCount) {
                                        draftSavedCount = retryDrafts;
                                    }
                                } catch (Exception ex) {
                                    log.warn("补丁重试后保存数据服务草稿失败（保留首轮草稿）: {}", ex.getMessage());
                                }
                            }
                        }
                    }
                    if (applyResult.getAppliedCount() > 0) {
                        emitPatchApplyStatus(emitter, applyResult);
                        sseHelper.sendProgress(emitter, "progress",
                                "已成功应用 " + applyResult.getAppliedCount() + " 处增量修改");
                        if (!applyResult.getErrors().isEmpty()) {
                            sseHelper.sendProgress(emitter, "progress",
                                    "部分补丁未匹配（已保留已成功的修改）："
                                            + String.join("；", applyResult.getErrors()));
                        }
                        if (corrected.equals(originalVue)) {
                            // 补丁结果与原文相同：有草稿则仍 success（仅 DS 审阅）；否则 error
                            if (PageOptimizeDraftOnlyOutcome.shouldSucceedWhenVueUnchanged(draftSavedCount)) {
                                sseHelper.sendProgress(emitter, "progress",
                                        "页面源码无变化，但已写入 " + draftSavedCount
                                                + " 个数据服务草稿，进入审阅");
                                emitOptimizeSuccessIfValid(
                                        emitter, originalVue, systemPrompt, userPrompt,
                                        sessionId, batchId, boundOwnerUserId, boundPageId, true,
                                        page, username, draftFailures);
                            } else if (tryFullPageFallback(emitter, outputMode, workingVue, fullPageUserPrompt,
                                    fullPageSystemPrompt, commentToColumn, allowedColumns, vo.getRequirement(),
                                    sessionId, batchId, boundOwnerUserId, boundPageId, page, username,
                                    draftSavedCount, draftFailures)) {
                                // 整页降级已成功回填
                            } else {
                                sseHelper.sendProgress(emitter, "error",
                                        "补丁已解析但替换结果与原文相同（可能 SEARCH/REPLACE 内容一致），"
                                                + "且无数据服务草稿，页面无实际变化");
                            }
                        } else {
                            emitOptimizeSuccessIfValid(
                                    emitter, corrected, systemPrompt, userPrompt, sessionId, batchId,
                                    boundOwnerUserId, boundPageId, false, page, username, draftFailures);
                        }
                    } else if (PageOptimizePatchApplier.parsePatches(result).isEmpty() && looksLikeFullVue(result)) {
                        String fullVue = LowcodeVueTextUtil.cleanCodeBlock(result);
                        if (PageOptimizePatchApplier.containsPatchMarkers(fullVue)) {
                            sseHelper.sendProgress(emitter, "error",
                                    "识别到疑似整页 Vue，但仍含 SEARCH/REPLACE 定界符，已拒绝回填。请重试。");
                        } else {
                            emitFullPageReplaceStatus(emitter);
                            sseHelper.sendProgress(emitter, "progress",
                                    "未解析到差异块，但识别到完整 Vue，已按整页结果回填");
                            corrected = applyPostCorrectors(emitter, fullVue, originalVue,
                                    commentToColumn, allowedColumns, vo.getRequirement());
                            boolean vueUnchanged = corrected.equals(originalVue);
                            if (vueUnchanged
                                    && !PageOptimizeDraftOnlyOutcome.shouldSucceedWhenVueUnchanged(draftSavedCount)) {
                                sseHelper.sendProgress(emitter, "error",
                                        "整页结果与原文相同，且无数据服务草稿，页面无实际变化");
                            } else {
                                emitOptimizeSuccessIfValid(
                                        emitter, corrected, systemPrompt, userPrompt,
                                        sessionId, batchId, boundOwnerUserId, boundPageId, vueUnchanged,
                                        page, username, draftFailures);
                            }
                        }
                    } else {
                        emitPatchApplyStatus(emitter, applyResult);
                        String structural = applyPostCorrectors(emitter, originalVue, originalVue,
                                commentToColumn, allowedColumns, vo.getRequirement());
                        if (!structural.equals(originalVue)) {
                            sseHelper.sendProgress(emitter, "progress",
                                    "AI 补丁未匹配，已应用确定性结构修正");
                            emitOptimizeSuccessIfValid(
                                    emitter, structural, systemPrompt, userPrompt,
                                    sessionId, batchId, boundOwnerUserId, boundPageId, false,
                                    page, username, draftFailures);
                        } else if (PageOptimizeDraftOnlyOutcome.shouldSucceedWhenVueUnchanged(draftSavedCount)) {
                            // 仅改数据服务 SQL：AI 常只输出 ```json```、零 SEARCH/REPLACE，仍应进入草稿审阅
                            sseHelper.sendProgress(emitter, "progress",
                                    "页面源码无变化，但已写入 " + draftSavedCount
                                            + " 个数据服务草稿，进入审阅");
                            emitOptimizeSuccessIfValid(
                                    emitter, originalVue, systemPrompt, userPrompt,
                                    sessionId, batchId, boundOwnerUserId, boundPageId, true,
                                    page, username, draftFailures);
                        } else if (tryFullPageFallback(emitter, outputMode, workingVue, fullPageUserPrompt,
                                fullPageSystemPrompt, commentToColumn, allowedColumns, vo.getRequirement(),
                                sessionId, batchId, boundOwnerUserId, boundPageId, page, username,
                                draftSavedCount, draftFailures)) {
                            // 整页降级已成功回填
                        } else {
                            String errDetail = applyResult.getErrors().isEmpty()
                                    ? "未能应用任何差异块"
                                    : String.join("；", applyResult.getErrors());
                            log.warn("页面优化补丁失败 templateId={} detail={} preview={}",
                                    vo.getTemplateId(), errDetail, previewAiOutput(result));
                            sseHelper.sendProgress(emitter, "error",
                                    "页面补丁应用失败：" + errDetail
                                            + "。AI 输出预览：" + previewAiOutput(result));
                        }
                    }
                }
            } catch (ServiceException e) {
                if (PageOptimizeTaskRegistry.CANCEL_MESSAGE.equals(e.getMessage())
                        || pageOptimizeTaskRegistry.isCancelled(templateId)) {
                    log.info("页面优化已取消 templateId={}", templateId);
                    sseHelper.sendProgress(emitter, "error", PageOptimizeTaskRegistry.CANCEL_MESSAGE);
                } else {
                    log.error("Page optimization AI process error", e);
                    sseHelper.sendProgress(emitter, "error", "AI 优化过程中发生系统异常: " + e.getMessage());
                }
            } catch (Exception e) {
                if (pageOptimizeTaskRegistry.isCancelled(templateId)) {
                    log.info("页面优化已取消（运行中断） templateId={}", templateId);
                    sseHelper.sendProgress(emitter, "error", PageOptimizeTaskRegistry.CANCEL_MESSAGE);
                } else {
                    log.error("Page optimization AI process error", e);
                    String detail = e.getMessage();
                    StackTraceElement[] stack = e.getStackTrace();
                    if (stack != null && stack.length > 0) {
                        detail = detail + " @" + stack[0].getClassName() + "." + stack[0].getMethodName()
                                + ":" + stack[0].getLineNumber();
                    }
                    sseHelper.sendProgress(emitter, "error", "AI 优化过程中发生系统异常: " + detail);
                }
            } finally {
                finishedNormally.set(true);
                pageOptimizeTaskRegistry.finish(templateId);
                try {
                    sseHelper.completeEmitter(emitter);
                } finally {
                    CURRENT_OPTIMIZE_EMITTER.remove();
                    CURRENT_OPTIMIZE_TEMPLATE_ID.remove();
                }
            }
        });

        return emitter;
    }

    /**
     * 取消进行中的页面优化（按 templateId）
     */
    @PostMapping("/optimize/cancel")
    public AjaxResult cancelOptimize(@RequestBody PageOptimizeReqVo vo) {
        if (StringUtils.isEmpty(vo.getTemplateId())) {
            return error("页面模板 ID 不能为空");
        }
        boolean cancelled = pageOptimizeTaskRegistry.cancel(vo.getTemplateId());
        log.info("页面优化取消请求 templateId={} cancelled={}", vo.getTemplateId(), cancelled);
        return success();
    }

    /**
     * 与 PromptVarsUtil 同源：按 pageCategory / modelId 加载字段注释→物理名，供补丁后纠错。
     */
    private void fillFieldCorrectionMaps(SysLcPageSource page, PageOptimizeReqVo vo,
            Map<String, String> commentToColumn, Set<String> allowedColumns) {
        for (SysLcModelTable table : loadTablesForCorrection(page, vo)) {
            if (table == null || table.getId() == null) {
                continue;
            }
            List<SysLcModelColumn> columns = sysLcModelService.selectModelColumnList(table.getId());
            if (columns == null) {
                continue;
            }
            for (SysLcModelColumn col : columns) {
                if (col == null || StringUtils.isEmpty(col.getColumnName()) || "1".equals(col.getDelFlag())) {
                    continue;
                }
                allowedColumns.add(col.getColumnName());
                if (StringUtils.isNotEmpty(col.getColumnComment())) {
                    commentToColumn.put(col.getColumnComment().trim(), col.getColumnName());
                }
            }
        }
    }

    private List<SysLcModelTable> loadTablesForCorrection(SysLcPageSource page, PageOptimizeReqVo vo) {
        List<SysLcModelTable> result = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        Long modelId = resolveModelId(page, vo);
        if (modelId != null) {
            SysLcModelTable main = sysLcModelService.getModelTableById(modelId);
            if (main != null && StringUtils.isNotEmpty(main.getTableName()) && seen.add(main.getTableName())) {
                result.add(main);
                if (main.getCategoryId() != null) {
                    appendTablesByCategory(result, seen, main.getCategoryId());
                }
                return result;
            }
        }
        Long categoryId = resolvePageCategoryId(page, vo);
        if (categoryId != null) {
            appendTablesByCategory(result, seen, categoryId);
        }
        return result;
    }

    private void appendTablesByCategory(List<SysLcModelTable> result, Set<String> seen, Long categoryId) {
        SysLcModelTable query = new SysLcModelTable();
        query.setCategoryId(categoryId);
        List<SysLcModelTable> tables = sysLcModelService.selectModelTableListWithParam(query);
        if (tables == null) {
            return;
        }
        for (SysLcModelTable table : tables) {
            if (table != null && StringUtils.isNotEmpty(table.getTableName()) && seen.add(table.getTableName())) {
                result.add(table);
            }
        }
    }

    private Long resolveModelId(SysLcPageSource page, PageOptimizeReqVo vo) {
        if (page != null && page.getModelId() != null) {
            return page.getModelId();
        }
        if (vo != null && StringUtils.isNotEmpty(vo.getModelId())) {
            try {
                return Long.valueOf(vo.getModelId());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private Long resolvePageCategoryId(SysLcPageSource page, PageOptimizeReqVo vo) {
        if (page != null && page.getPageCategory() != null) {
            return page.getPageCategory();
        }
        if (vo != null && StringUtils.isNotEmpty(vo.getPageCategory())) {
            try {
                return Long.valueOf(vo.getPageCategory());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private static String firstNonBlank(String preferred, Long fallback) {
        if (StringUtils.isNotEmpty(preferred)) {
            return preferred;
        }
        return fallback != null ? String.valueOf(fallback) : null;
    }

    /**
     * 回填前做 Vite SFC 语法校验；失败则尝试一次补丁修复，仍失败则取消回填，避免把缺闭合标签等坏代码写入编辑器。
     *
     * @param vueUnchanged true 表示候选与原文相同（仅数据服务草稿可审阅场景）
     */
    private void emitOptimizeSuccessIfValid(SseEmitter emitter, String candidate,
            String systemPrompt, String userPrompt, String sessionId, String batchId, Long ownerUserId,
            Long pageId, boolean vueUnchanged, SysLcPageSource page, String username) {
        emitOptimizeSuccessIfValid(emitter, candidate, systemPrompt, userPrompt, sessionId, batchId,
                ownerUserId, pageId, vueUnchanged, page, username, Map.of());
    }

    private void emitOptimizeSuccessIfValid(SseEmitter emitter, String candidate,
            String systemPrompt, String userPrompt, String sessionId, String batchId, Long ownerUserId,
            Long pageId, boolean vueUnchanged, SysLcPageSource page, String username,
            Map<String, String> draftFailures) {
        pageOptimizeTaskRegistry.abortIfCancelled(CURRENT_OPTIMIZE_TEMPLATE_ID.get());
        if (PageOptimizePatchApplier.containsPatchMarkers(candidate)) {
            log.warn("页面优化候选源码残留 SEARCH/REPLACE 定界符，取消回填");
            sseHelper.sendProgress(emitter, "error",
                    "优化结果残留 SEARCH/REPLACE 定界符（补丁格式异常），已取消回填。请缩小改动范围后重试。");
            return;
        }
        String validated = ensureVueCompiles(emitter, candidate, systemPrompt, userPrompt);
        if (StringUtils.isEmpty(validated)) {
            return;
        }
        // 门禁：页面引用了 api_*，但正式表与本轮草稿均无 → 能补则补，否则必须推送 error（禁止静默断流）
        if (!vueUnchanged) {
            try {
                Map<String, String> mutableFailures = draftFailures == null
                        ? new LinkedHashMap<>()
                        : new LinkedHashMap<>(draftFailures);
                List<String> unresolved = dataServicePersister.findUnresolvedReferencedCodes(
                        validated, sessionId, pageId, batchId);
                if (!unresolved.isEmpty()) {
                    log.warn("页面优化引用了未落库数据服务，尝试自动补齐 pageId={} batchId={} codes={}",
                            pageId, batchId, unresolved);
                    sseHelper.sendProgress(emitter, "progress",
                            "页面已调用新数据服务，但配置未保存，正在自动补齐："
                                    + String.join(", ", unresolved));
                    Map<String, String> failureHints = filterFailuresForCodes(mutableFailures, unresolved);
                    List<String> needLlmBackfill = new ArrayList<>();
                    for (String code : unresolved) {
                        if (StringUtils.isNotEmpty(code) && !failureHints.containsKey(code)) {
                            needLlmBackfill.add(code);
                        }
                    }
                    // 本轮草稿校验已全部失败：禁止再开 LLM。长链路后连接常已半开，再调必「无最终结果」。
                    if (needLlmBackfill.isEmpty()) {
                        sseHelper.sendProgress(emitter, "error",
                                "本轮页面改动需要新的数据服务，但草稿校验未通过（"
                                        + String.join(", ", unresolved)
                                        + "）" + formatFailureHints(failureHints)
                                        + "。请按原因修正 SQL 列名后重试（列名须来自字段白名单）。");
                        return;
                    }
                    Map<String, String> backfillFails = tryBackfillMissingDataServiceJson(
                            emitter, needLlmBackfill, systemPrompt, userPrompt, sessionId, batchId,
                            ownerUserId, pageId, page, username, failureHints);
                    mutableFailures.putAll(backfillFails);
                    unresolved = dataServicePersister.findUnresolvedReferencedCodes(
                            validated, sessionId, pageId, batchId);
                }
                if (!unresolved.isEmpty()) {
                    log.warn("页面优化自动补齐后仍缺数据服务 pageId={} batchId={} codes={}",
                            pageId, batchId, unresolved);
                    String hint = formatFailureHints(filterFailuresForCodes(mutableFailures, unresolved));
                    sseHelper.sendProgress(emitter, "error",
                            "本轮页面改动需要新的数据服务，但配置没保存成功（"
                                    + String.join(", ", unresolved)
                                    + "）" + hint + "。原页面未改动，请直接重试一次。");
                    return;
                }
            } catch (Exception gateEx) {
                log.error("页面优化数据服务门禁异常 pageId={} batchId={}", pageId, batchId, gateEx);
                sseHelper.sendProgress(emitter, "error",
                        "数据服务配置补齐过程异常: "
                                + (gateEx.getMessage() != null ? gateEx.getMessage() : gateEx.getClass().getSimpleName())
                                + "。原页面未改动，请重试。");
                return;
            }
        }
        String resultId = UUID.randomUUID().toString().replace("-", "");
        String cacheKey = PAGE_OPTIMIZE_RESULT_KEY + resultId;
        Map<String, Object> cached = new HashMap<>(8);
        cached.put("vueSource", validated);
        cached.put("ownerUserId", ownerUserId);
        cached.put("sessionId", sessionId);
        cached.put("pageId", pageId);
        redisCache.setCacheObject(cacheKey, cached, 30, TimeUnit.MINUTES);
        Map<String, Object> payload = new HashMap<>(8);
        payload.put("resultId", resultId);
        payload.put("sessionId", sessionId);
        payload.put("batchId", batchId);
        payload.put("sourceLength", validated.length());
        payload.put("vueUnchanged", vueUnchanged);
        String message = vueUnchanged
                ? "页面源码无变化，请审阅数据服务草稿"
                : "AI 优化完成，请审阅 Diff 对比";
        sseHelper.sendEvent(emitter, "success", message, payload);
    }

    /**
     * 补丁已改页面引用、但首轮未带/未通过 ```json``` 时：再要一次仅 json，写入同 batch 草稿。
     */
    private void tryBackfillMissingDataServiceJson(SseEmitter emitter, List<String> missingCodes,
            String systemPrompt, String userPrompt, String sessionId, String batchId, Long ownerUserId,
            Long pageId, SysLcPageSource page, String username) {
        tryBackfillMissingDataServiceJson(emitter, missingCodes, systemPrompt, userPrompt, sessionId,
                batchId, ownerUserId, pageId, page, username, Map.of());
    }

    /**
     * @return 本轮补齐写入失败的 code→原因（可能为空 map）
     */
    private Map<String, String> tryBackfillMissingDataServiceJson(SseEmitter emitter, List<String> missingCodes,
            String systemPrompt, String userPrompt, String sessionId, String batchId, Long ownerUserId,
            Long pageId, SysLcPageSource page, String username, Map<String, String> priorValidationErrors) {
        Map<String, String> backfillFailures = new LinkedHashMap<>();
        if (missingCodes == null || missingCodes.isEmpty()) {
            return backfillFailures;
        }
        try {
            String backfillPrompt = PageOptimizeDataServicePersister.buildMissingCodesBackfillPrompt(
                    missingCodes, userPrompt, priorValidationErrors);
            sseHelper.sendProgress(emitter, "progress", "正在调用 AI 补齐数据服务配置（请稍候）...");
            // 立刻发一帧心跳，避免补齐 LLM 启动前代理因空闲掐断
            sseHelper.sendProgress(emitter, "ping", "数据服务补齐进行中…");
            String backfillRaw = llmGenerate(
                    "page-optimize-ds-backfill", systemPrompt, backfillPrompt, 0, 0.2, false);
            if (StringUtils.isEmpty(backfillRaw)) {
                sseHelper.sendProgress(emitter, "progress", "自动补齐未返回结果");
                return backfillFailures;
            }
            int saved = mergeDraftSavesFromAi(
                    emitter, backfillRaw, sessionId, pageId, batchId, username, ownerUserId, page,
                    backfillFailures);
            if (saved > 0) {
                sseHelper.sendProgress(emitter, "progress",
                        "已自动补齐 " + saved + " 个数据服务草稿");
            } else {
                String hint = formatFailureHints(backfillFailures);
                sseHelper.sendProgress(emitter, "progress",
                        "自动补齐未写入草稿（可能 JSON 缺失或校验未通过）" + hint);
            }
        } catch (Exception ex) {
            log.warn("页面优化自动补齐数据服务草稿失败 pageId={} codes={}: {}",
                    pageId, missingCodes, ex.getMessage());
            sseHelper.sendProgress(emitter, "progress",
                    "自动补齐失败: " + ex.getMessage());
        }
        return backfillFailures;
    }

    /**
     * @return 通过校验的源码；无法通过时返回 null（已向 SSE 写明错误）
     */
    private String ensureVueCompiles(SseEmitter emitter, String candidate,
            String systemPrompt, String userPrompt) {
        pageOptimizeTaskRegistry.abortIfCancelled(CURRENT_OPTIMIZE_TEMPLATE_ID.get());
        sseHelper.sendProgress(emitter, "progress", "正在规范化脚本...");
        long normalizeStart = System.currentTimeMillis();
        candidate = normalizeVueScript(candidate);
        long normalizeMs = System.currentTimeMillis() - normalizeStart;
        if (normalizeMs > 3000) {
            log.info("页面优化脚本规范化耗时 {}ms", normalizeMs);
        }
        sseHelper.sendProgress(emitter, "progress", "正在检测变量声明顺序...");
        String tdzError = detectScriptTdz(candidate);
        if (tdzError != null) {
            sseHelper.sendProgress(emitter, "progress",
                    "检测到脚本变量声明顺序问题，正在尝试自动修复：" + tdzError);
            String script = LowcodeVueTextUtil.extractVueBlock(candidate, "script");
            if (StringUtils.isNotEmpty(script)) {
                String tdzFixed = LowcodeVueTextUtil.repairScriptTdzOrder(script);
                if (!tdzFixed.equals(script)) {
                    candidate = LowcodeVueTextUtil.replaceVueBlockInner(candidate, "script", tdzFixed);
                    candidate = normalizeVueScript(candidate);
                    tdzError = detectScriptTdz(candidate);
                }
            }
        }
        if (tdzError != null) {
            sseHelper.sendProgress(emitter, "progress",
                    "程序化 TDZ 修复未完全消除，尝试 AI 补丁修复：" + tdzError);
            sseHelper.sendProgress(emitter, "progress",
                    "正在调用 AI 修复变量声明顺序（仅调整 const 位置，请稍候）...");
            String tdzRepaired = tryRepairTdzOrder(candidate, tdzError, systemPrompt, userPrompt);
            if (StringUtils.isNotEmpty(tdzRepaired) && !tdzRepaired.equals(candidate)) {
                candidate = normalizeVueScript(tdzRepaired);
                tdzError = detectScriptTdz(candidate);
            }
            if (tdzError != null) {
                log.warn("页面优化 TDZ 修复失败，取消回填。err={}", tdzError);
                sseHelper.sendProgress(emitter, "error",
                        "优化后源码存在变量初始化顺序错误，已取消回填（保留原页面）：" + tdzError
                                + "。常见原因：SEARCH/REPLACE 把变量声明插到了引用之后。请缩小改动范围或手动调整后重试。");
                return null;
            }
            sseHelper.sendProgress(emitter, "progress", "变量声明顺序修复完成");
        }
        sseHelper.sendProgress(emitter, "progress", "正在调用编译服务校验语法...");
        String localStaticError = vueCodeValidator.validateTemplateTagBalance(candidate);
        String validateResult = validateVueQuietly(candidate);
        if (StringUtils.isNotEmpty(localStaticError)) {
            log.info("本地静态标签栈校验捕获到问题: {}", localStaticError);
            if (validateResult == null || LowcodeBuildServiceClient.VALIDATE_SUCCESS.equals(validateResult)
                    || validateResult.contains("missing end tag")) {
                validateResult = localStaticError + (validateResult != null ? " | Vite: " + validateResult : "");
            }
        }

        if (validateResult == null || LowcodeBuildServiceClient.VALIDATE_SUCCESS.equals(validateResult)) {
            sseHelper.sendProgress(emitter, "progress", "语法校验通过");
            return candidate;
        }
        if (validateResult.contains("Unexpected token")
                || validateResult.contains("has already been declared")) {
            sseHelper.sendProgress(emitter, "progress",
                    "检测到脚本语法异常，正在尝试程序化修复：" + validateResult);
            String script = LowcodeVueTextUtil.extractVueBlock(candidate, "script");
            if (StringUtils.isNotEmpty(script)) {
                String syntaxFixed = script;
                if (validateResult.contains("Unexpected token")) {
                    syntaxFixed = LowcodeVueTextUtil.repairDuplicateObjectPropertyLines(syntaxFixed);
                    syntaxFixed = LowcodeVueTextUtil.repairStatementIntrudingObjectLiterals(syntaxFixed);
                    syntaxFixed = LowcodeVueTextUtil.repairTruncatedClosingsBeforeTopLevelDecl(syntaxFixed);
                    syntaxFixed = LowcodeVueTextUtil.repairUnclosedTooltipBeforeSeries(syntaxFixed);
                }
                if (validateResult.contains("has already been declared")) {
                    syntaxFixed = LowcodeVueTextUtil.deduplicateConstDeclarations(syntaxFixed);
                }
                syntaxFixed = LowcodeVueTextUtil.normalizeOptimizeScript(syntaxFixed);
                syntaxFixed = scriptFixer.deduplicateConstDeclarations(syntaxFixed);
                if (!syntaxFixed.equals(script)) {
                    candidate = LowcodeVueTextUtil.replaceVueBlockInner(candidate, "script", syntaxFixed);
                    validateResult = validateVueQuietly(candidate);
                    if (validateResult == null || LowcodeBuildServiceClient.VALIDATE_SUCCESS.equals(validateResult)) {
                        sseHelper.sendProgress(emitter, "progress", "脚本语法程序化修复成功");
                        return candidate;
                    }
                }
            }
        }
        sseHelper.sendProgress(emitter, "progress",
                "优化后源码未通过语法校验，正在尝试自动修复：" + validateResult);
        sseHelper.sendProgress(emitter, "progress", "正在调用 AI 修复语法错误（请稍候）...");
        String repaired = tryRepairBrokenVue(candidate, validateResult, systemPrompt, userPrompt);
        if (StringUtils.isNotEmpty(repaired) && !repaired.equals(candidate)) {
            repaired = normalizeVueScript(repaired);
            String second = validateVueQuietly(repaired);
            if (second == null || LowcodeBuildServiceClient.VALIDATE_SUCCESS.equals(second)) {
                sseHelper.sendProgress(emitter, "progress", "语法修复成功");
                return repaired;
            }
            validateResult = second != null ? second : validateResult;
            candidate = repaired;
        }

        // 标签缺失类错误如果首轮修复失败，不再走漫长且多为无效的 Vite 盲目重试，防止连接超时挂断
        boolean isTagMissingError = validateResult != null && validateResult.contains("missing end tag");

        // Phase1/2 仍失败：额外 Vite retry（默认最多 2 轮；标签未闭合时最多 1 轮）
        int maxRetry = isTagMissingError ? 1 : Math.max(0, viteRetryMax);
        for (int round = 1; round <= maxRetry; round++) {
            sseHelper.sendProgress(emitter, "progress",
                    "语法修复未通过，正在进行第 " + round + "/" + maxRetry + " 轮 Vite 重试修复...");
            String retryRepaired = tryViteRetryRepair(candidate, validateResult, systemPrompt, userPrompt, round);
            if (StringUtils.isEmpty(retryRepaired) || retryRepaired.equals(candidate)) {
                continue;
            }
            retryRepaired = normalizeVueScript(retryRepaired);
            String retryValidate = validateVueQuietly(retryRepaired);
            if (retryValidate == null || LowcodeBuildServiceClient.VALIDATE_SUCCESS.equals(retryValidate)) {
                sseHelper.sendProgress(emitter, "progress", "Vite 重试修复成功（第 " + round + " 轮）");
                return retryRepaired;
            }
            validateResult = retryValidate != null ? retryValidate : validateResult;
            candidate = retryRepaired;
        }

        log.warn("页面优化语法校验失败，取消回填。err={}", validateResult);
        sseHelper.sendProgress(emitter, "error",
                "优化后源码未通过语法校验，已取消回填（保留原页面），避免编译失败：" + validateResult
                        + "。常见原因：SEARCH/REPLACE 漏删/漏补闭合标签。请缩小改动范围或手动调整后重试。");
        return null;
    }

    /**
     * Vite 校验失败后的额外重试：仅输出 SEARCH/REPLACE 修编译错误。
     */
    private String tryViteRetryRepair(String brokenVue, String compileError,
            String systemPrompt, String userPrompt, int round) {
        if (StringUtils.isEmpty(brokenVue) || StringUtils.isEmpty(compileError)) {
            return null;
        }
        try {
            String repairPrompt = userPrompt
                    + "\n\n【Vite 编译重试 — 第 " + round + " 轮】上一轮修复后源码仍无法编译：\n"
                    + compileError
                    + "\n请只输出 SEARCH/REPLACE 差异块，修复与报错直接相关的语法问题；"
                    + "不要重写整页，不要改动与报错无关的逻辑。\n"
                    + "当前待修复源码摘要：\n```vue\n"
                    + truncateForRetry(brokenVue)
                    + "\n```\n";
            String repairRaw = llmGenerate(
                    "page-optimize-vite-retry", systemPrompt, repairPrompt, round, 0.2, true);
            if (StringUtils.isEmpty(repairRaw)) {
                return null;
            }
            PageOptimizePatchApplier.ApplyResult repairApply =
                    PageOptimizePatchApplier.apply(brokenVue, repairRaw);
            if (repairApply.getAppliedCount() > 0) {
                return repairApply.getSource();
            }
            if (PageOptimizePatchApplier.parsePatches(repairRaw).isEmpty() && looksLikeFullVue(repairRaw)) {
                String full = LowcodeVueTextUtil.cleanCodeBlock(repairRaw);
                if (PageOptimizePatchApplier.containsPatchMarkers(full)) {
                    return null;
                }
                return full;
            }
        } catch (Exception ex) {
            log.warn("页面优化 Vite 重试修复失败: {}", ex.getMessage());
        }
        return null;
    }

    private static String truncateForRetry(String code) {
        if (code == null) {
            return "";
        }
        int max = 12000;
        if (code.length() <= max) {
            return code;
        }
        return code.substring(0, max) + "\n/* ... truncated for retry ... */\n";
    }

    /**
     * @return SUCCESS；校验服务不可用时返回 null（放行）；语法错误返回错误文案
     */
    private String validateVueQuietly(String vueSource) {
        try {
            return buildServiceClient.validateVueSource(vueSource);
        } catch (Exception ex) {
            log.warn("页面优化语法校验服务不可用，跳过校验: {}", ex.getMessage());
            return null;
        }
    }

    /**
     * TDZ 修复：仅 SEARCH/REPLACE 调整 const 声明顺序，避免全量重写导致长时间无响应。
     */
    private String tryRepairTdzOrder(String brokenVue, String tdzError,
            String systemPrompt, String userPrompt) {
        if (StringUtils.isEmpty(brokenVue) || StringUtils.isEmpty(tdzError)) {
            return null;
        }
        try {
            String repairPrompt = userPrompt
                    + "\n\n【变量初始化顺序修复 — 强制】补丁应用后存在 TDZ 错误：\n"
                    + tdzError
                    + "\n请只输出 SEARCH/REPLACE 差异块，将相关 const 声明移动到首次引用之前；"
                    + "不要重写整页，不要改动与报错无关的业务逻辑。\n"
                    + "当前待修复源码：\n```vue\n"
                    + truncateForRetry(brokenVue)
                    + "\n```\n";
            String repairRaw = llmGenerate(
                    "page-optimize-tdz-repair", systemPrompt, repairPrompt, 0, 0.2, true);
            if (StringUtils.isEmpty(repairRaw)) {
                return null;
            }
            PageOptimizePatchApplier.ApplyResult repairApply =
                    PageOptimizePatchApplier.apply(brokenVue, repairRaw);
            if (repairApply.getAppliedCount() > 0) {
                return repairApply.getSource();
            }
        } catch (Exception ex) {
            log.warn("页面优化 TDZ AI 修复失败: {}", ex.getMessage());
        }
        return null;
    }

    private String tryRepairBrokenVue(String brokenVue, String compileError,
            String systemPrompt, String userPrompt) {
        if (StringUtils.isEmpty(brokenVue) || StringUtils.isEmpty(compileError)) {
            return null;
        }
        try {
            // Phase 1: 尝试用 SEARCH/REPLACE 差异块修复
            String phase1Result = tryRepairViaSearchReplace(brokenVue, compileError, systemPrompt, userPrompt);
            if (StringUtils.isNotEmpty(phase1Result)) {
                return phase1Result;
            }
            // Phase 2: SEARCH/REPLACE 修复失败，改为要求 AI 直接输出完整修复后的源码
            String phase2Result = tryRepairViaFullSource(brokenVue, compileError, systemPrompt, userPrompt);
            if (StringUtils.isNotEmpty(phase2Result)) {
                return phase2Result;
            }
        } catch (Exception ex) {
            log.warn("页面优化语法自动修复失败: {}", ex.getMessage());
        }
        return null;
    }

    /**
     * Phase 1 修复：让 AI 输出 SEARCH/REPLACE 差异块修复语法错误。
     */
    private String tryRepairViaSearchReplace(String brokenVue, String compileError,
            String systemPrompt, String userPrompt) {
        String repairPrompt = userPrompt
                + "\n\n【语法修复 — 强制】上一轮补丁应用后源码无法编译：\n"
                + compileError
                + "\n请只输出 SEARCH/REPLACE 差异块，修复缺失/多余的标签闭合问题；"
                + "不要重写整页，不要改动与报错无关的逻辑。\n"
                + "当前待修复源码：\n```vue\n"
                + truncateForRetry(brokenVue)
                + "\n```\n";
        String repairRaw = llmGenerate(
                "page-optimize-syntax-repair", systemPrompt, repairPrompt, 0, 0.2, true);
        if (StringUtils.isEmpty(repairRaw)) {
            return null;
        }
        PageOptimizePatchApplier.ApplyResult repairApply =
                PageOptimizePatchApplier.apply(brokenVue, repairRaw);
        if (repairApply.getAppliedCount() > 0) {
            return repairApply.getSource();
        }
        if (PageOptimizePatchApplier.parsePatches(repairRaw).isEmpty() && looksLikeFullVue(repairRaw)) {
            String full = LowcodeVueTextUtil.cleanCodeBlock(repairRaw);
            if (PageOptimizePatchApplier.containsPatchMarkers(full)) {
                return null;
            }
            return full;
        }
        return null;
    }

    /**
     * Phase 2 修复：SEARCH/REPLACE 无效时，让 AI 直接输出完整的修复后 Vue 源码。
     */
    private String tryRepairViaFullSource(String brokenVue, String compileError,
            String systemPrompt, String userPrompt) {
        log.warn("页面优化 SEARCH/REPLACE 语法修复无效，改为请求 AI 直接输出完整源码。err={}", compileError);
        String repairPrompt = userPrompt
                + "\n\n【语法修复 — 第二枪】上一轮 SEARCH/REPLACE 修复无法应用。"
                + "现在请直接输出修复后的完整 Vue 源码：\n"
                + compileError
                + "\n只修复标签闭合问题，不要改动页面逻辑和功能。"
                + "直接输出完整 ```vue 代码块，禁止使用 SEARCH/REPLACE 定界符。\n"
                + "当前待修复源码：\n```vue\n"
                + brokenVue
                + "\n```\n";
        String repairRaw = llmGenerate(
                "page-optimize-syntax-repair-full", systemPrompt, repairPrompt, 0, 0.2, true);
        if (StringUtils.isEmpty(repairRaw)) {
            return null;
        }
        if (!looksLikeFullVue(repairRaw)) {
            log.warn("页面优化全量语法修复未返回有效 Vue 源码");
            return null;
        }
        String full = LowcodeVueTextUtil.cleanCodeBlock(repairRaw);
        if (PageOptimizePatchApplier.containsPatchMarkers(full)) {
            log.warn("页面优化全量语法修复结果含 SEARCH/REPLACE 定界符，已丢弃");
            return null;
        }
        return full;
    }

    private String buildOptimizeUserPrompt(String expandedRequirement, String componentDocs, String workingVue,
            String dataServiceContext, String errorContext, String pageIdentityContext,
            String lcListSlotContext, String treeClickContext, String pageCategory, String modelId,
            String templateId, boolean fullPage) {
        String prompt = fullPage
                ? promptHelper.buildFullPageUserPrompt(expandedRequirement, componentDocs, workingVue,
                        dataServiceContext, errorContext, pageIdentityContext)
                : promptHelper.buildUserPrompt(expandedRequirement, componentDocs, workingVue,
                        dataServiceContext, errorContext, pageIdentityContext);
        prompt = prompt.replace("{lc_list_slot_context}", lcListSlotContext)
                .replace("{tree_click_context}", treeClickContext);
        return promptVarsUtil.replaceAll(prompt, pageCategory, modelId, templateId, null, null, null, null);
    }

    private boolean tryFullPageFallback(SseEmitter emitter, PageOptimizeOutputMode outputMode,
            String workingVue, String fullPageUserPrompt, String fullPageSystemPrompt,
            Map<String, String> commentToColumn, Set<String> allowedColumns, String requirement,
            String sessionId, String batchId, Long boundOwnerUserId, Long boundPageId,
            SysLcPageSource page, String username, int priorDraftCount) {
        return tryFullPageFallback(emitter, outputMode, workingVue, fullPageUserPrompt, fullPageSystemPrompt,
                commentToColumn, allowedColumns, requirement, sessionId, batchId,
                boundOwnerUserId, boundPageId, page, username, priorDraftCount, Map.of());
    }

    private boolean tryFullPageFallback(SseEmitter emitter, PageOptimizeOutputMode outputMode,
            String workingVue, String fullPageUserPrompt, String fullPageSystemPrompt,
            Map<String, String> commentToColumn, Set<String> allowedColumns, String requirement,
            String sessionId, String batchId, Long boundOwnerUserId, Long boundPageId,
            SysLcPageSource page, String username, int priorDraftCount,
            Map<String, String> draftFailures) {
        if (!outputMode.allowsFullPage()) {
            return false;
        }
        if (workingVue != null && countLines(workingVue) > 1500) {
            log.warn("页面源码过长（{} 行），跳过整页降级以防超时", countLines(workingVue));
            sseHelper.sendProgress(emitter, "progress",
                    "页面源码较长（共 " + countLines(workingVue) + " 行），已自动跳过整页模式降级，避免全量生成超时。");
            return false;
        }
        sseHelper.sendProgress(emitter, "progress", "补丁未生效，正在自动切换整页模式重新生成...");
        return emitFullPageOptimize(emitter, workingVue, fullPageUserPrompt, fullPageSystemPrompt,
                commentToColumn, allowedColumns, requirement, sessionId, batchId,
                boundOwnerUserId, boundPageId, page, username, priorDraftCount, draftFailures);
    }

    private static int countLines(String str) {
        if (StringUtils.isEmpty(str)) {
            return 0;
        }
        int lines = 1;
        for (int i = 0; i < str.length(); i++) {
            if (str.charAt(i) == '\n') {
                lines++;
            }
        }
        return lines;
    }

    /**
     * 整页模式：调用 LLM 输出完整 .vue，校验后进入 Diff。
     *
     * @return true 表示已向 SSE 发送 success
     */
    private boolean emitFullPageOptimize(SseEmitter emitter, String workingVue, String fullPageUserPrompt,
            String fullPageSystemPrompt, Map<String, String> commentToColumn, Set<String> allowedColumns,
            String requirement, String sessionId, String batchId, Long boundOwnerUserId, Long boundPageId,
            SysLcPageSource page, String username, int priorDraftCount) {
        return emitFullPageOptimize(emitter, workingVue, fullPageUserPrompt, fullPageSystemPrompt,
                commentToColumn, allowedColumns, requirement, sessionId, batchId,
                boundOwnerUserId, boundPageId, page, username, priorDraftCount, Map.of(), false);
    }

    private boolean emitFullPageOptimize(SseEmitter emitter, String workingVue, String fullPageUserPrompt,
            String fullPageSystemPrompt, Map<String, String> commentToColumn, Set<String> allowedColumns,
            String requirement, String sessionId, String batchId, Long boundOwnerUserId, Long boundPageId,
            SysLcPageSource page, String username, int priorDraftCount,
            Map<String, String> draftFailures) {
        return emitFullPageOptimize(emitter, workingVue, fullPageUserPrompt, fullPageSystemPrompt,
                commentToColumn, allowedColumns, requirement, sessionId, batchId,
                boundOwnerUserId, boundPageId, page, username, priorDraftCount, draftFailures, false);
    }

    private boolean emitFullPageOptimize(SseEmitter emitter, String workingVue, String fullPageUserPrompt,
            String fullPageSystemPrompt, Map<String, String> commentToColumn, Set<String> allowedColumns,
            String requirement, String sessionId, String batchId, Long boundOwnerUserId, Long boundPageId,
            SysLcPageSource page, String username, int priorDraftCount,
            Map<String, String> draftFailures, boolean enableThinking) {
        if (enableThinking) {
            sseHelper.sendProgress(emitter, "progress", "正在以整页模式生成修改后源码（已开启思考模式）...");
        } else {
            sseHelper.sendProgress(emitter, "progress", "正在以整页模式生成修改后源码...");
        }
        String fullResult = llmGenerate(
                "page-optimize-full", fullPageSystemPrompt, fullPageUserPrompt, 0, 0.3, enableThinking);
        if (StringUtils.isEmpty(fullResult) || !looksLikeFullVue(fullResult)) {
            return false;
        }
        String fullVue = LowcodeVueTextUtil.cleanCodeBlock(fullResult);
        if (PageOptimizePatchApplier.containsPatchMarkers(fullVue)) {
            return false;
        }
        int draftSavedCount = priorDraftCount;
        Map<String, String> failures = draftFailures == null
                ? new LinkedHashMap<>()
                : new LinkedHashMap<>(draftFailures);
        try {
            draftSavedCount += mergeDraftSavesFromAi(
                    emitter, fullResult, sessionId, boundPageId, batchId, username, boundOwnerUserId,
                    page, failures);
        } catch (Exception ex) {
            log.warn("整页模式保存数据服务草稿失败: {}", ex.getMessage());
        }
        emitFullPageReplaceStatus(emitter);
        sseHelper.sendProgress(emitter, "progress", "整页模式已生成修改结果，正在校验...");
        String corrected = applyPostCorrectors(emitter, fullVue, workingVue,
                commentToColumn, allowedColumns, requirement);
        if (corrected.equals(workingVue)
                && !PageOptimizeDraftOnlyOutcome.shouldSucceedWhenVueUnchanged(draftSavedCount)) {
            return false;
        }
        emitOptimizeSuccessIfValid(emitter, corrected, fullPageSystemPrompt, fullPageUserPrompt,
                sessionId, batchId, boundOwnerUserId, boundPageId, corrected.equals(workingVue),
                page, username, failures);
        return true;
    }

    private static boolean isPatchRetryBetter(PageOptimizePatchApplier.ApplyResult firstApply,
            String firstCorrected, PageOptimizePatchApplier.ApplyResult retryApply,
            String retryCorrected, String originalVue) {
        if (retryApply.getAppliedCount() > firstApply.getAppliedCount()) {
            return true;
        }
        if (!retryCorrected.equals(originalVue) && firstCorrected.equals(originalVue)) {
            return true;
        }
        return retryApply.getAppliedCount() >= firstApply.getAppliedCount()
                && retryApply.getErrors().size() < firstApply.getErrors().size();
    }

    /**
     * 补丁应用后的确定性修正：字段白名单、重置/defaultQueryParams、字符串 null 展示、:deep 样式穿透。
     * AI 补丁无变化或未匹配时，仍尝试对原文做结构修正。
     */
    private String applyPostCorrectors(SseEmitter emitter, String candidate, String originalVue,
            Map<String, String> commentToColumn, Set<String> allowedColumns, String requirement) {
        PageOptimizePostApplyHelper.CorrectResult result = PageOptimizePostApplyHelper.correctAllDetailed(
                candidate, commentToColumn, allowedColumns, requirement);
        String corrected = result.getSource();
        if (result.isStyleDeepFixed()) {
            sseHelper.sendProgress(emitter, "progress",
                    "已自动为 <style scoped> 中的 .el-* 选择器补上 :deep() 穿透（避免样式无效果）");
        } else if (result.isStructuralFixed()) {
            sseHelper.sendProgress(emitter, "progress", "已应用确定性结构修正");
        }
        if (corrected.equals(originalVue) && !candidate.equals(originalVue)) {
            return corrected;
        }
        if (corrected.equals(originalVue)) {
            PageOptimizePostApplyHelper.CorrectResult structural =
                    PageOptimizePostApplyHelper.correctAllDetailed(
                            originalVue, commentToColumn, allowedColumns, requirement);
            if (structural.isChanged()) {
                if (structural.isStyleDeepFixed()) {
                    sseHelper.sendProgress(emitter, "progress",
                            "AI 补丁未产生有效变更，已自动补上 :deep() 样式穿透");
                } else {
                    sseHelper.sendProgress(emitter, "progress",
                            "AI 补丁未产生有效变更，已改用确定性结构修正");
                }
                return structural.getSource();
            }
        }
        return corrected;
    }

    /**
     * 编辑器传入的 vueSource 优先；为空时回退 DB 中的页面源码。
     */
    private static String resolveWorkingVueSource(PageOptimizeReqVo vo, SysLcPageSource page) {
        if (vo != null && StringUtils.isNotEmpty(vo.getVueSource())) {
            return vo.getVueSource();
        }
        if (page != null && page.getVueSource() != null) {
            return page.getVueSource();
        }
        return "";
    }

    private static boolean looksLikeFullVue(String raw) {
        return LowcodeVueTextUtil.looksLikeVueSfc(raw);
    }

    /**
     * 对补丁应用后的 Vue 源码做脚本规范化修复，覆盖 AI 增量修改常见的编译错误：
     * 重复 import、TDZ（声明前使用）、孤立对象属性行、重复 const 声明等。
     */
    private String normalizeVueScript(String vueSource) {
        if (StringUtils.isEmpty(vueSource)) {
            return vueSource;
        }
        String script = LowcodeVueTextUtil.extractVueBlock(vueSource, "script");
        if (StringUtils.isEmpty(script)) {
            return vueSource;
        }
        String template = LowcodeVueTextUtil.extractVueBlock(vueSource, "template");
        String normalizedScript = LowcodeVueTextUtil.normalizeOptimizeScript(script);
        normalizedScript = scriptFixer.deduplicateConstDeclarations(normalizedScript);
        // 补回 AI 补丁可能删掉的 queryParams / searchParams 等查询模型声明
        normalizedScript = LowcodeVueTextUtil.finalizeQueryParamsBinding(normalizedScript, template);
        return LowcodeVueTextUtil.replaceVueBlockInner(vueSource, "script", normalizedScript);
    }

    private static String detectScriptTdz(String vueSource) {
        String script = LowcodeVueTextUtil.extractVueBlock(vueSource, "script");
        if (StringUtils.isEmpty(script)) {
            return null;
        }
        return LowcodeVueTextUtil.detectConstUseBeforeDeclaration(script);
    }

    /**
     * 在最终 success/error 前推送本轮 Patch 结构化状态（前端看板驱动，不解析中文文案）。
     */
    private void emitPatchApplyStatus(SseEmitter emitter, PageOptimizePatchApplier.ApplyResult applyResult) {
        Map<String, Object> payload = PageOptimizePatchApplier.buildPatchStatusPayload(applyResult);
        sseHelper.sendEvent(emitter, PageOptimizePatchApplier.EVENT_PATCH_APPLY_STATUS, "补丁应用状态", payload);
    }

    /**
     * 整页 Vue 降级：明确标记为 full_page，不伪造逐 Patch 成功列表。
     */
    private void emitFullPageReplaceStatus(SseEmitter emitter) {
        Map<String, Object> payload = PageOptimizePatchApplier.buildFullPageStatusPayload();
        sseHelper.sendEvent(emitter, PageOptimizePatchApplier.EVENT_PATCH_APPLY_STATUS, "整页替换", payload);
    }

    private static String previewAiOutput(String raw) {
        if (raw == null) {
            return "";
        }
        // 换行显示为字面 \n，避免把多行输出误读成单行（诊断定界符格式问题时更直观）
        String normalized = raw.replace("\r\n", "\n").replace('\r', '\n').replace("\n", "\\n").trim();
        if (normalized.length() <= 300) {
            return normalized;
        }
        return normalized.substring(0, 300) + "...";
    }

    /**
     * 前置步骤：把用户口语需求扩写为结构化修改清单。
     * 失败时返回空串，由调用方回退到原文，不阻断补丁生成。
     */
    private String expandOptimizeRequirement(String vueSource, String requirement, String pageCategory,
            String modelId, String templateId, String errorContext, String pageIdentityContext,
            SseEmitter emitter) {
        return expandOptimizeRequirement(vueSource, requirement, pageCategory, modelId, templateId,
                errorContext, pageIdentityContext, emitter, false);
    }

    private String expandOptimizeRequirement(String vueSource, String requirement, String pageCategory,
            String modelId, String templateId, String errorContext, String pageIdentityContext,
            SseEmitter emitter, boolean enableThinking) {
        if (StringUtils.isEmpty(requirement)) {
            return requirement;
        }
        try {
            if (enableThinking) {
                sseHelper.sendProgress(emitter, "progress", "正在理解并扩写修改需求（已开启思考模式）...");
            } else {
                sseHelper.sendProgress(emitter, "progress", "正在理解并扩写修改需求...");
            }
            String pageOutline = promptHelper.buildPageOutline(vueSource);
            String expandUserPrompt = promptHelper.buildExpandUserPrompt(requirement, pageOutline,
                    "{target_node_modules_columns_columnNames}", errorContext, pageIdentityContext, vueSource);
            expandUserPrompt = promptVarsUtil.replaceAll(
                    expandUserPrompt, pageCategory, modelId, templateId, null, null, null, null);
            String expanded = llmGenerate(
                    "page-optimize-expand",
                    promptHelper.getExpandSystemPrompt(),
                    expandUserPrompt,
                    0,
                    0.2,
                    enableThinking);
            if (StringUtils.isEmpty(expanded)) {
                sseHelper.sendProgress(emitter, "progress", "需求扩写无结果，将按用户原文生成补丁");
                return "";
            }
            sseHelper.sendProgress(emitter, "progress", "需求已扩写为结构化修改清单");
            return expanded.trim();
        } catch (Exception ex) {
            log.warn("页面优化需求扩写失败，回退原文: {}", ex.getMessage());
            sseHelper.sendProgress(emitter, "progress", "需求扩写失败，将按用户原文生成补丁");
            return "";
        }
    }

    /**
     * 判定当前页面优化需求是否需要开启大模型思考模式 (Thinking Chain)。
     * 规则：默认不开启思考模式（常规页面样式布局调整、页面侧调用/绑定/调整已有数据服务均不开启）；
     * 仅当识别到需求中包含新增 SQL 或修改数据服务 SQL 逻辑时才开启思考模式。
     */
    private boolean shouldEnableThinking(PageOptimizeReqVo vo, String expandedRequirement) {
        if (vo == null) {
            return false;
        }
        String reqText = (vo.getRequirement() != null ? vo.getRequirement() : "")
                + " " + (expandedRequirement != null ? expandedRequirement : "");
        if (StringUtils.isEmpty(reqText.trim())) {
            return false;
        }
        String reqLower = reqText.toLowerCase();
        // 只在显式涉及新增/修改 SQL 或编写数据服务 SQL 逻辑时开启思考模式
        String[] sqlKeywords = {
            "sql", "customsql", "写sql", "编写sql", "修改sql", "新增sql", "更新sql",
            "新建数据服务", "新增数据服务", "修改数据服务", "数据服务sql", "sql语句"
        };
        for (String kw : sqlKeywords) {
            if (reqLower.contains(kw)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 将前端提取的 LcList 插槽作用域变量信息拼接成 Prompt 节
     * 让 AI 明确知道页面中每个 LcList 组件的循环变量名与插槽结构，
     * 并附上对应表的字段中文名映射，避免 AI 用英文字段名当标签。
     */
    private String buildLcListSlotContext(List<Map<String, Object>> slotInfoList) {
        if (slotInfoList == null || slotInfoList.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("### 2.5 页面中 LcList 组件的循环体变量说明\n");
        sb.append("以下是当前页面中各 LcList 组件的标识与自定义插槽作用域变量，请在优化时严格使用对应变量名访问行数据，不要自行假设变量名：\n\n");
        for (Map<String, Object> item : slotInfoList) {
            String ref = item.get("ref") != null ? (String) item.get("ref") : "（未配置 ref）";
            String tableName = item.get("tableName") != null ? (String) item.get("tableName") : null;
            String serviceCode = item.get("serviceCode") != null ? (String) item.get("serviceCode") : null;
            sb.append("- **LcList** ref=\"").append(ref).append("\"");
            if (tableName != null) {
                sb.append("，数据表：`").append(tableName).append("`");
            }
            if (serviceCode != null) {
                sb.append("，数据服务：`").append(serviceCode).append("`");
            }
            sb.append("\n");

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> slots = (List<Map<String, Object>>) item.get("slots");
            if (slots != null && !slots.isEmpty()) {
                for (Map<String, Object> slot : slots) {
                    String slotName = (String) slot.get("slotName");
                    String vars = slot.get("vars") != null ? (String) slot.get("vars") : "row";
                    String region = slot.get("region") != null ? (String) slot.get("region") : null;
                    sb.append("  - 插槽 `#").append(slotName).append("=\"{ ").append(vars).append(" }\"` → 循环变量为 `")
                            .append(vars).append("`，代表该列表单行/单卡数据对象");
                    if (StringUtils.isNotEmpty(region)) {
                        sb.append("（").append(region).append("）");
                    }
                    sb.append("\n");
            if ("card-actions".equals(slotName)) {
                        sb.append("    - 解包列表行级按钮位于 `.card-actions` 内，通过 `lc_lclist_N.normalizedRowButtons` 循环渲染；"
                                + "新增「修改」等行按钮请在此区域补丁，调用 `lc_lclist_N.handleRowAction('edit', row)`"
                                + "（历史扁平：`lc_lclist_N_normalizedRowButtons` / `lc_lclist_N_handleRowAction`，勿混用）\n");
                    } else if ("tree-click".equals(slotName)) {
                        sb.append("    - 解包列表左树点击区：修改样式/高亮时**必须**保留 script 传参："
                                + "`lc_lclist_N.queryParams[treeRelationField] = nodeData.id`，"
                                + "并调用 `lc_lclist_N.handleQuery()`；禁止只改 template"
                                + "（历史扁平：`lc_lclist_N_queryParams` / `lc_lclist_N_handleQuery`）\n");
                    }
                }
            } else {
                sb.append("  - 未检测到自定义插槽（使用默认渲染）\n");
            }

            // 查询该表或该数据服务的字段中文名映射，喂给 AI 作为白名单
            if (StringUtils.isNotEmpty(tableName)) {
                appendColumnLabels(sb, tableName);
            } else if (StringUtils.isNotEmpty(serviceCode)) {
                appendServiceColumnLabels(sb, serviceCode);
            }
        }
        sb.append("\n");
        return sb.toString();
    }

    /**
     * 查询指定数据服务（自定义SQL接口）的响应字段映射并追加到 Prompt。
     * 优先读 resParamsJson 中配置的字段；若未配置则降级执行 customSql LIMIT 0 从结果集元数据获取列名。
     */
    private void appendServiceColumnLabels(StringBuilder prompt, String serviceCode) {
        try {
            SysLcDataService service = sysLcDataServiceService.selectSysLcDataServiceByCode(serviceCode);
            if (service == null) {
                return;
            }
            // 优先：从 resParamsJson 配置读取字段描述
            if (StringUtils.isNotEmpty(service.getResParamsJson())) {
                com.alibaba.fastjson2.JSONArray array = com.alibaba.fastjson2.JSONArray
                        .parseArray(service.getResParamsJson());
                if (array != null && !array.isEmpty()) {
                    prompt.append("  - 数据服务字段中文名映射（`row.字段名` → 中文标签，请用中文标签作为 UI 显示文字，必须严格且只能使用这几个字段名，绝不能自造字段！）：\n");
                    for (int i = 0; i < array.size(); i++) {
                        com.alibaba.fastjson2.JSONObject obj = array.getJSONObject(i);
                        String name = obj.getString("name");
                        String desc = obj.getString("desc");
                        if (StringUtils.isEmpty(desc)) {
                            desc = obj.getString("label");
                        }
                        if (StringUtils.isEmpty(desc)) {
                            desc = name;
                        }
                        if (StringUtils.isNotEmpty(name)) {
                            prompt.append("    - `row.").append(name).append("` → **").append(desc).append("**\n");
                        }
                    }
                    return;
                }
            }
            // 降级：resParamsJson 未配置时，执行 customSql LIMIT 0 从结果集元数据获取列名
            if (StringUtils.isNotEmpty(service.getCustomSql())) {
                appendServiceSqlColumnLabels(prompt, service.getCustomSql());
            }
        } catch (Exception e) {
            log.warn("获取数据服务 {} 字段元数据失败: {}", serviceCode, e.getMessage());
        }
    }

    /**
     * 执行数据服务 SQL（包装为 LIMIT 0）从 ResultSetMetaData 获取实际列名作为兜底白名单
     */
    private void appendServiceSqlColumnLabels(StringBuilder prompt, String customSql) {
        try {
            String sql = customSql.trim().replaceAll(";$", "");
            String wrappedSql = "SELECT * FROM (" + sql + ") _meta_query_ LIMIT 0";
            jdbcTemplate.query(wrappedSql, rs -> {
                try {
                    java.sql.ResultSetMetaData meta = rs.getMetaData();
                    int count = meta.getColumnCount();
                    if (count > 0) {
                        prompt.append("  - 数据服务字段中文名映射（`row.字段名` → 中文标签，请用中文标签作为 UI 显示文字，必须严格且只能使用这几个字段名，绝不能自造字段！）：\n");
                        for (int i = 1; i <= count; i++) {
                            String colName = meta.getColumnLabel(i);
                            prompt.append("    - `row.").append(colName).append("` → **").append(colName)
                                    .append("**\n");
                        }
                    }
                } catch (Exception ex) {
                    log.warn("解析数据服务 SQL 列元数据失败: {}", ex.getMessage());
                }
            });
        } catch (Exception e) {
            log.warn("执行数据服务 SQL 获取列名失败: {}", e.getMessage());
        }
    }

    /**
     * 查询指定表的列元数据（字段名 → 中文名）并追加到 Prompt。
     * 优先从低代码模型元数据获取；若未注册模型则降级从 information_schema 查物理列。
     */
    private void appendColumnLabels(StringBuilder prompt, String tableName) {
        try {
            List<SysLcModelColumnSimpleVo> columns = sysLcModelService.selectBusinessColumnSimpleList(tableName);
            if (columns != null && !columns.isEmpty()) {
                String cols = columns.stream()
                        .filter(c -> StringUtils.isNotEmpty(c.getColumnName())
                                && StringUtils.isNotEmpty(c.getColumnComment()))
                        .map(c -> c.getColumnComment() + "[" + c.getColumnName() + "]")
                        .collect(Collectors.joining("、"));
                if (!cols.isEmpty()) {
                    prompt.append("  - 字段映射（必须严格且只能使用以下几个字段名，绝不能自造字段！）：").append(cols).append("\n");
                }
                return;
            }
            // 低代码模型未注册：禁止 AI 猜测字段，要求原样复用现有代码中的字段名
            prompt.append("  - ⚠️ 无法获取表 `").append(tableName)
                    .append("` 的字段元数据。【绝对禁止】猜测或新增任何字段名！"
                            + "必须严格原样保留当前页面源码中已有的所有 `row.xxx` 字段名，不得修改或替换！\n");
        } catch (Exception e) {
            log.warn("获取表 {} 字段元数据失败: {}", tableName, e.getMessage());
        }
    }

    /**
     * 拉取页面优化 SSE 成功事件对应的 Vue 源码（大结果存 Redis，避免 SSE 体过大）。
     */
    @GetMapping("/optimize-result/{resultId}")
    public AjaxResult getOptimizeResult(@PathVariable("resultId") String resultId) {
        if (StringUtils.isEmpty(resultId)) {
            return error("结果 ID 不能为空");
        }
        String cacheKey = PAGE_OPTIMIZE_RESULT_KEY + resultId;
        Object cachedObj = redisCache.getCacheObject(cacheKey);
        if (cachedObj == null) {
            return error("优化结果已过期或不存在，请重新发起优化");
        }
        String vueSource;
        if (cachedObj instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> cached = (Map<String, Object>) cachedObj;
            Object ownerObj = cached.get("ownerUserId");
            Long ownerUserId = ownerObj instanceof Number ? ((Number) ownerObj).longValue() : null;
            try {
                pageOptimizeAccessService.assertResultOwner(ownerUserId, getUserId());
            } catch (ServiceException ex) {
                return forbiddenOrError(ex);
            }
            vueSource = cached.get("vueSource") != null ? String.valueOf(cached.get("vueSource")) : null;
        } else if (cachedObj instanceof String) {
            // 兼容旧缓存：无归属信息，拒绝读取以避免 IDOR
            return AjaxResult.error(403, "优化结果缺少归属信息，请重新发起优化");
        } else {
            return error("优化结果格式无效，请重新发起优化");
        }
        if (StringUtils.isEmpty(vueSource)) {
            return error("优化结果已过期或不存在，请重新发起优化");
        }
        Map<String, Object> data = new HashMap<>(2);
        data.put("vueSource", vueSource);
        return AjaxResult.success(data);
    }

    /**
     * 查询当前 session/page/batch 草稿 Diff（before=base_json，after=draft_json）。
     */
    @GetMapping("/optimize/draft-diffs")
    public AjaxResult listDraftDiffs(@RequestParam("sessionId") String sessionId,
            @RequestParam("templateId") String templateId,
            @RequestParam("batchId") String batchId) {
        if (StringUtils.isEmpty(sessionId) || StringUtils.isEmpty(templateId) || StringUtils.isEmpty(batchId)) {
            return error("sessionId、templateId、batchId 不能为空");
        }
        Long pageId;
        try {
            pageId = Long.valueOf(templateId);
        } catch (NumberFormatException e) {
            return error("templateId 无效");
        }
        try {
            pageOptimizeAccessService.assertCanView(sessionId, pageId, getUserId());
            List<PageOptimizeDraftDiffVo> diffs = dataServicePersister.listDraftDiffs(
                    sessionId, pageId, batchId, getUserId());
            Map<String, Object> data = new HashMap<>(2);
            data.put("diffs", diffs);
            return AjaxResult.success(data);
        } catch (ServiceException e) {
            return forbiddenOrError(e);
        } catch (Exception e) {
            log.error("查询草稿 Diff 失败 sessionId={} pageId={} batchId={}", sessionId, pageId, batchId, e);
            return error("查询失败: " + e.getMessage());
        }
    }

    /**
     * 采纳本轮优化：同一事务保存候选 Vue 源码并合并当前批次数据服务草稿。
     */
    @PostMapping("/optimize/accept")
    public AjaxResult acceptOptimize(@RequestBody PageOptimizeAcceptReqVo vo) {
        if (vo == null || StringUtils.isEmpty(vo.getSessionId()) || StringUtils.isEmpty(vo.getTemplateId())) {
            return error("sessionId 与 templateId 不能为空");
        }
        if (StringUtils.isEmpty(vo.getBatchId())) {
            return error("batchId 不能为空（页面优化必须指定批次，避免误提交其他轮次）");
        }
        if (StringUtils.isEmpty(vo.getVueSource())) {
            return error("vueSource 不能为空");
        }
        Long pageId;
        try {
            pageId = Long.valueOf(vo.getTemplateId());
        } catch (NumberFormatException e) {
            return error("templateId 无效");
        }
        try {
            Long userId = getUserId();
            pageOptimizeAccessService.assertCanEdit(vo.getSessionId(), pageId, userId);
            int count = pageOptimizeAcceptService.acceptVueAndDrafts(
                    vo.getSessionId(), pageId, vo.getBatchId(), vo.getVueSource(), getUsername(), userId);
            Map<String, Object> data = new HashMap<>(2);
            data.put("committedCount", count);
            String msg = count > 0
                    ? "已保存页面并提交 " + count + " 个数据服务草稿"
                    : "已保存页面（无待提交草稿）";
            return AjaxResult.success(msg, data);
        } catch (ServiceException e) {
            return forbiddenOrError(e);
        } catch (Exception e) {
            log.error("采纳页面优化失败 sessionId={} pageId={} batchId={}",
                    vo.getSessionId(), pageId, vo.getBatchId(), e);
            return error("采纳失败: " + e.getMessage());
        }
    }

    /**
     * 放弃数据服务草稿：标记 rejected，保留历史，不改正式表。
     * <p>
     * 常规：必须带 batchId，仅拒绝当前批次；结束会话可显式 {@code rejectAllPending=true}。
     */
    @PostMapping("/optimize/reject")
    public AjaxResult rejectOptimize(@RequestBody PageOptimizeAcceptReqVo vo) {
        if (vo == null || StringUtils.isEmpty(vo.getSessionId()) || StringUtils.isEmpty(vo.getTemplateId())) {
            return error("sessionId 与 templateId 不能为空");
        }
        boolean rejectAll = Boolean.TRUE.equals(vo.getRejectAllPending());
        if (!rejectAll && StringUtils.isEmpty(vo.getBatchId())) {
            return error("batchId 不能为空（页面优化必须指定批次，避免误操作其他轮次）");
        }
        Long pageId;
        try {
            pageId = Long.valueOf(vo.getTemplateId());
        } catch (NumberFormatException e) {
            return error("templateId 无效");
        }
        try {
            Long userId = getUserId();
            pageOptimizeAccessService.assertCanEdit(vo.getSessionId(), pageId, userId);
            int count = rejectAll
                    ? dataServicePersister.rejectAllPendingDrafts(vo.getSessionId(), pageId, userId)
                    : dataServicePersister.rejectDrafts(vo.getSessionId(), pageId, vo.getBatchId(), userId);
            Map<String, Object> data = new HashMap<>(2);
            data.put("discardedCount", count);
            return AjaxResult.success(count > 0 ? "已拒绝 " + count + " 个数据服务草稿" : "无待拒绝草稿", data);
        } catch (ServiceException e) {
            return forbiddenOrError(e);
        } catch (Exception e) {
            log.error("拒绝数据服务草稿失败 sessionId={} pageId={} batchId={} rejectAll={}",
                    vo.getSessionId(), pageId, vo.getBatchId(), rejectAll, e);
            return error("丢弃失败: " + e.getMessage());
        }
    }

    private AjaxResult forbiddenOrError(ServiceException e) {
        if (e.getCode() != null && e.getCode() == 403) {
            return AjaxResult.error(403, e.getMessage());
        }
        return error(e.getMessage());
    }

    /**
     * 带 SSE 心跳的 LLM 调用，避免长思考/补齐期间代理掐断连接。
     */
    private String llmGenerate(String stepName, String systemPrompt, String userPrompt, int attempt,
            Double temperature, Boolean thinking) {
        pageOptimizeTaskRegistry.abortIfCancelled(CURRENT_OPTIMIZE_TEMPLATE_ID.get());
        String result = runWithSseHeartbeat(stepName, () -> agentLlmClient.generate(
                stepName, systemPrompt, userPrompt, attempt, temperature, thinking));
        pageOptimizeTaskRegistry.abortIfCancelled(CURRENT_OPTIMIZE_TEMPLATE_ID.get());
        return result;
    }

    private <T> T runWithSseHeartbeat(String stepName, Supplier<T> action) {
        SseEmitter emitter = CURRENT_OPTIMIZE_EMITTER.get();
        if (emitter == null) {
            return action.get();
        }
        String templateId = CURRENT_OPTIMIZE_TEMPLATE_ID.get();
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "page-optimize-hb-" + stepName);
            t.setDaemon(true);
            return t;
        });
        AtomicInteger tick = new AtomicInteger();
        ScheduledFuture<?> future = scheduler.scheduleAtFixedRate(() -> {
            if (pageOptimizeTaskRegistry.isCancelled(templateId)) {
                return;
            }
            int sec = tick.incrementAndGet() * (int) (LLM_HEARTBEAT_INTERVAL_MS / 1000);
            sseHelper.sendProgress(emitter, "ping", "仍在处理（" + stepName + "）…已等待 " + sec + "s");
        }, LLM_HEARTBEAT_INTERVAL_MS, LLM_HEARTBEAT_INTERVAL_MS, TimeUnit.MILLISECONDS);
        try {
            return action.get();
        } finally {
            future.cancel(false);
            scheduler.shutdownNow();
        }
    }

    private int mergeDraftSavesFromAi(SseEmitter emitter, String aiOutput, String sessionId, Long pageId,
            String batchId, String username, Long ownerUserId, SysLcPageSource page,
            Map<String, String> failuresOut) {
        DraftSaveResult result = dataServicePersister.saveDraftsFromAiOutputWithResult(
                aiOutput, sessionId, pageId, batchId, username, ownerUserId, page,
                msg -> sseHelper.sendProgress(emitter, "progress", msg));
        if (failuresOut != null && result.getFailures() != null) {
            failuresOut.putAll(result.getFailures());
        }
        return result.getSavedCount();
    }

    private static Map<String, String> filterFailuresForCodes(Map<String, String> failures,
            List<String> codes) {
        Map<String, String> filtered = new LinkedHashMap<>();
        if (failures == null || failures.isEmpty() || codes == null) {
            return filtered;
        }
        for (String code : codes) {
            if (StringUtils.isEmpty(code)) {
                continue;
            }
            String reason = failures.get(code);
            if (StringUtils.isNotEmpty(reason)) {
                filtered.put(code, reason);
            }
        }
        return filtered;
    }

    private static String formatFailureHints(Map<String, String> failures) {
        if (failures == null || failures.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder("；原因：");
        boolean first = true;
        for (Map.Entry<String, String> entry : failures.entrySet()) {
            if (!first) {
                sb.append("；");
            }
            first = false;
            sb.append(entry.getKey()).append(" → ").append(entry.getValue());
        }
        return sb.toString();
    }

    /**
     * 采纳优化后前端触发的 Vue 语法 dry-run 校验（复用 build-service /validate）。
     */
    @PostMapping("/validate")
    public AjaxResult validatePageVue(@RequestBody HashMap<String, String> body) {
        String vueSource = body != null ? body.get("vueSource") : null;
        if (StringUtils.isEmpty(vueSource)) {
            return error("Vue 源码不能为空");
        }
        try {
            String result = buildServiceClient.validateVueSource(vueSource);
            Map<String, Object> data = new HashMap<>(4);
            if (LowcodeBuildServiceClient.VALIDATE_SUCCESS.equals(result)) {
                data.put("valid", true);
                return AjaxResult.success("语法校验通过", data);
            }
            data.put("valid", false);
            data.put("compileError", result);
            return AjaxResult.success("语法校验未通过", data);
        } catch (Exception e) {
            log.warn("页面优化编译校验异常: {}", e.getMessage());
            return error("编译校验服务不可用：" + e.getMessage());
        }
    }

}
