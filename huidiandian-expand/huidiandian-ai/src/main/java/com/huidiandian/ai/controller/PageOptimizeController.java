package com.huidiandian.ai.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import com.huidiandian.ai.domain.vo.PageOptimizeReqVo;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeBuildServiceClient;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueScriptFixer;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueTextUtil;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizeDataServicePersister;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizeFieldNameCorrector;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizePatchApplier;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizePromptHelper;
import com.huidiandian.ai.util.PromptVarsUtil;
import com.huidiandian.ai.service.lowcode.LowcodeAgentLlmClient;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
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
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 页面优化 AI 服务控制器
 *
 * @author huidiandian
 */
@RestController
@RequestMapping("/ai/page")
public class PageOptimizeController extends BaseController {

    private static final Logger log = LoggerFactory.getLogger(PageOptimizeController.class);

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

    /** 与 spring.mvc.async.request-timeout、一键编写 SSE 超时对齐，默认 20 分钟 */
    @Value("${ai.agent.sse-timeout-ms:1200000}")
    private long sseTimeoutMs;

    /** 编译修复 phase1/2 失败后，额外 Vite retry 轮数 */
    @Value("${ai.page-optimize.vite-retry:2}")
    private int viteRetryMax;

    /**
     * 页面优化流式对话接口
     */
    @PostMapping(value = "/optimize", produces = "text/event-stream")
    public SseEmitter optimizePage(@RequestBody PageOptimizeReqVo vo) {
        SseEmitter emitter = new SseEmitter(sseTimeoutMs);
        emitter.onTimeout(() -> log.warn("页面优化 SSE 超时, templateId={}", vo.getTemplateId()));
        emitter.onError(ex -> log.warn("页面优化 SSE 异常结束, templateId={}, err={}", vo.getTemplateId(),
                ex != null ? ex.getMessage() : "null"));

        if (StringUtils.isEmpty(vo.getTemplateId())) {
            sseHelper.sendProgress(emitter, "error", "页面模板 ID 不能为空");
            sseHelper.completeEmitter(emitter);
            return emitter;
        }

        // 主线程获取用户名，避免子线程 ThreadLocal 安全上下文丢失
        String username = getUsername();

        lowcodeAgentExecutor.execute(() -> {
            try {
                // 1. 获取页面源码与模板数据
                SysLcPageSource page = sysLcDynamicPageService.selectSourceById(Long.valueOf(vo.getTemplateId()));
                if (page == null) {
                    sseHelper.sendProgress(emitter, "error", "未找到页面模板（ID: " + vo.getTemplateId() + "）");
                    sseHelper.completeEmitter(emitter);
                    return;
                }

                // 2. 页面已解包为平铺 Vue，不加载 lc 组件文档
                String componentDocs = "";
                String pageCategory = firstNonBlank(vo.getPageCategory(), page.getPageCategory());
                String modelId = firstNonBlank(vo.getModelId(), page.getModelId());

                // 3. 先扩写修改需求，再生成增量补丁
                // 优先用编辑器传入的当前源码，避免 DB 未保存/过期版本导致 SEARCH 对不上或回填无变化
                String workingVue = resolveWorkingVueSource(vo, page);
                String lcListSlotContext = buildLcListSlotContext(vo.getLcListSlotInfo());
                String dataServiceContext = buildDataServiceContext(vo.getSelectedDataServices(), vo.getRequirement());
                Map<String, String> commentToColumn = new LinkedHashMap<>();
                Set<String> allowedColumns = new LinkedHashSet<>();
                fillFieldCorrectionMaps(page, vo, commentToColumn, allowedColumns);

                String expandedRequirement = expandOptimizeRequirement(workingVue, vo.getRequirement(),
                        pageCategory, modelId, vo.getTemplateId(), vo.getErrorContext(), emitter);
                if (StringUtils.isEmpty(expandedRequirement)) {
                    expandedRequirement = vo.getRequirement();
                }

                String userPrompt = promptHelper.buildUserPrompt(
                        expandedRequirement,
                        componentDocs,
                        workingVue,
                        dataServiceContext,
                        vo.getErrorContext())
                        .replace("{lc_list_slot_context}", lcListSlotContext);
                userPrompt = promptVarsUtil.replaceAll(
                        userPrompt,
                        pageCategory,
                        modelId,
                        vo.getTemplateId(),
                        null, null, null, null);

                String systemPrompt = promptHelper.getSystemPrompt();

                sseHelper.sendProgress(emitter, "progress", "正在调用 AI 生成增量补丁（未开启思考模式）...");

                // 4. 强制关闭 thinking；温度对齐解包优化，降低理解漂移
                String result = agentLlmClient.generate("page-optimize", systemPrompt, userPrompt, 0, 0.3, false);

                // 未解析到补丁时，强制格式提醒后重试一次
                if (StringUtils.isNotEmpty(result) && PageOptimizePatchApplier.parsePatches(result).isEmpty()
                        && !looksLikeFullVue(result)) {
                    sseHelper.sendProgress(emitter, "progress", "未识别到差异块，正在按强制格式重试一次...");
                    String retryPrompt = userPrompt + "\n\n【格式纠正 — 强制】上一次输出无效。"
                            + "现在禁止解释、禁止完整 Vue、禁止 checklist。"
                            + "必须立刻输出至少一个如下差异块（定界符逐字一致）：\n"
                            + "<<<<<<< SEARCH\n"
                            + "（源码原文一行或多行）\n"
                            + "=======\n"
                            + "（替换后内容）\n"
                            + ">>>>>>> REPLACE\n";
                    String retryResult = agentLlmClient.generate(
                            "page-optimize-retry", systemPrompt, retryPrompt, 1, 0.2, false);
                    if (StringUtils.isNotEmpty(retryResult)) {
                        result = retryResult;
                    }
                }

                if (StringUtils.isEmpty(result)) {
                    sseHelper.sendProgress(emitter, "error", "AI 优化未返回有效结果");
                } else {
                    // 1. 解析并入库/更新 AI 自动生成的数据服务（merge + SQL 校验）
                    try {
                        dataServicePersister.persistFromAiOutput(
                                result,
                                Long.valueOf(vo.getTemplateId()),
                                username,
                                msg -> sseHelper.sendProgress(emitter, "progress", msg));
                    } catch (Exception ex) {
                        log.error("页面优化保存数据服务发生异常", ex);
                        sseHelper.sendProgress(emitter, "progress", "⚠️ 数据服务保存失败，将继续应用页面补丁: " + ex.getMessage());
                    }

                    // 2. 应用 SEARCH/REPLACE；若模型误返回整页 Vue 则降级整页替换
                    String originalVue = workingVue;
                    PageOptimizePatchApplier.ApplyResult applyResult =
                            PageOptimizePatchApplier.apply(originalVue, result);
                    if (applyResult.getAppliedCount() > 0) {
                        sseHelper.sendProgress(emitter, "progress",
                                "已成功应用 " + applyResult.getAppliedCount() + " 处增量修改");
                        if (!applyResult.getErrors().isEmpty()) {
                            sseHelper.sendProgress(emitter, "progress",
                                    "部分补丁未匹配（已保留已成功的修改）："
                                            + String.join("；", applyResult.getErrors()));
                        }
                        String corrected = PageOptimizeFieldNameCorrector.correct(
                                applyResult.getSource(), commentToColumn, allowedColumns, vo.getRequirement());
                        if (!corrected.equals(applyResult.getSource())) {
                            sseHelper.sendProgress(emitter, "progress",
                                    "已按模型字段白名单纠回 AI 臆造的字段英文名");
                        }
                        if (corrected.equals(originalVue)) {
                            sseHelper.sendProgress(emitter, "error",
                                    "补丁已解析但替换结果与原文相同（可能 SEARCH/REPLACE 内容一致），页面无实际变化");
                        } else {
                            emitOptimizeSuccessIfValid(emitter, corrected, systemPrompt, userPrompt);
                        }
                    } else if (PageOptimizePatchApplier.parsePatches(result).isEmpty() && looksLikeFullVue(result)) {
                        String fullVue = LowcodeVueTextUtil.cleanCodeBlock(result);
                        sseHelper.sendProgress(emitter, "progress",
                                "未解析到差异块，但识别到完整 Vue，已按整页结果回填");
                        String corrected = PageOptimizeFieldNameCorrector.correct(
                                fullVue, commentToColumn, allowedColumns, vo.getRequirement());
                        emitOptimizeSuccessIfValid(emitter, corrected, systemPrompt, userPrompt);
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
            } catch (Exception e) {
                log.error("Page optimization AI process error", e);
                sseHelper.sendProgress(emitter, "error", "AI 优化过程中发生系统异常: " + e.getMessage());
            } finally {
                sseHelper.completeEmitter(emitter);
            }
        });

        return emitter;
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
     */
    private void emitOptimizeSuccessIfValid(SseEmitter emitter, String candidate,
            String systemPrompt, String userPrompt) {
        String validated = ensureVueCompiles(emitter, candidate, systemPrompt, userPrompt);
        if (StringUtils.isEmpty(validated)) {
            return;
        }
        String resultId = UUID.randomUUID().toString().replace("-", "");
        String cacheKey = PAGE_OPTIMIZE_RESULT_KEY + resultId;
        redisCache.setCacheObject(cacheKey, validated, 30, TimeUnit.MINUTES);
        Map<String, Object> payload = new HashMap<>(4);
        payload.put("resultId", resultId);
        payload.put("sourceLength", validated.length());
        sseHelper.sendEvent(emitter, "success", "AI 优化完成，请审阅 Diff 对比", payload);
    }

    /**
     * @return 通过校验的源码；无法通过时返回 null（已向 SSE 写明错误）
     */
    private String ensureVueCompiles(SseEmitter emitter, String candidate,
            String systemPrompt, String userPrompt) {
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
        String validateResult = validateVueQuietly(candidate);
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

        // Phase1/2 仍失败：额外 Vite retry（默认最多 2 轮）
        int maxRetry = Math.max(0, viteRetryMax);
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
            String repairRaw = agentLlmClient.generate(
                    "page-optimize-vite-retry", systemPrompt, repairPrompt, round, 0.2, false);
            if (StringUtils.isEmpty(repairRaw)) {
                return null;
            }
            PageOptimizePatchApplier.ApplyResult repairApply =
                    PageOptimizePatchApplier.apply(brokenVue, repairRaw);
            if (repairApply.getAppliedCount() > 0) {
                return repairApply.getSource();
            }
            if (PageOptimizePatchApplier.parsePatches(repairRaw).isEmpty() && looksLikeFullVue(repairRaw)) {
                return LowcodeVueTextUtil.cleanCodeBlock(repairRaw);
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
            String repairRaw = agentLlmClient.generate(
                    "page-optimize-tdz-repair", systemPrompt, repairPrompt, 0, 0.2, false);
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
        String repairRaw = agentLlmClient.generate(
                "page-optimize-syntax-repair", systemPrompt, repairPrompt, 0, 0.2, false);
        if (StringUtils.isEmpty(repairRaw)) {
            return null;
        }
        PageOptimizePatchApplier.ApplyResult repairApply =
                PageOptimizePatchApplier.apply(brokenVue, repairRaw);
        if (repairApply.getAppliedCount() > 0) {
            return repairApply.getSource();
        }
        if (PageOptimizePatchApplier.parsePatches(repairRaw).isEmpty() && looksLikeFullVue(repairRaw)) {
            return LowcodeVueTextUtil.cleanCodeBlock(repairRaw);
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
        String repairRaw = agentLlmClient.generate(
                "page-optimize-syntax-repair-full", systemPrompt, repairPrompt, 0, 0.2, false);
        if (StringUtils.isEmpty(repairRaw)) {
            return null;
        }
        if (!looksLikeFullVue(repairRaw)) {
            log.warn("页面优化全量语法修复未返回有效 Vue 源码");
            return null;
        }
        return LowcodeVueTextUtil.cleanCodeBlock(repairRaw);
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
        if (StringUtils.isEmpty(raw)) {
            return false;
        }
        String cleaned = LowcodeVueTextUtil.cleanCodeBlock(raw).toLowerCase();
        return cleaned.contains("<template") && (cleaned.contains("</template>") || cleaned.contains("<script"));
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
        String normalizedScript = LowcodeVueTextUtil.normalizeOptimizeScript(script);
        normalizedScript = scriptFixer.deduplicateConstDeclarations(normalizedScript);
        return LowcodeVueTextUtil.replaceVueBlockInner(vueSource, "script", normalizedScript);
    }

    private static String detectScriptTdz(String vueSource) {
        String script = LowcodeVueTextUtil.extractVueBlock(vueSource, "script");
        if (StringUtils.isEmpty(script)) {
            return null;
        }
        return LowcodeVueTextUtil.detectConstUseBeforeDeclaration(script);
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
            String modelId, String templateId, String errorContext, SseEmitter emitter) {
        if (StringUtils.isEmpty(requirement)) {
            return requirement;
        }
        try {
            sseHelper.sendProgress(emitter, "progress", "正在理解并扩写修改需求...");
            String pageOutline = promptHelper.buildPageOutline(vueSource);
            String expandUserPrompt = promptHelper.buildExpandUserPrompt(requirement, pageOutline,
                    "{target_node_modules_columns_columnNames}", errorContext);
            expandUserPrompt = promptVarsUtil.replaceAll(
                    expandUserPrompt, pageCategory, modelId, templateId, null, null, null, null);
            String expanded = agentLlmClient.generate(
                    "page-optimize-expand",
                    promptHelper.getExpandSystemPrompt(),
                    expandUserPrompt,
                    0,
                    0.2,
                    false);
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
                        sb.append("    - 解包列表行级按钮位于 `.card-actions` 内，通过 `lc_lclist_N_normalizedRowButtons` 循环渲染；"
                                + "新增「修改」等行按钮请在此区域补丁，调用 `lc_lclist_N_handleRowAction('edit', row)`\n");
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
     * 将用户在修改需求中引用的数据服务拼接为 Prompt 节。
     * 用户通过 `数据服务[编码]` 标记服务，并在需求正文中描述用途，AI 需据此增补页面代码。
     */
    private String buildDataServiceContext(List<Map<String, Object>> selectedList, String requirement) {
        Set<String> codes = collectMentionedDataServiceCodes(selectedList, requirement);
        if (codes.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("### 2.6 用户在修改需求中引用的关联数据服务\n");
        sb.append("用户已通过 `数据服务[编码]` 标记以下接口，并在「修改需求说明」中描述了各服务的用途。"
                + "请仔细阅读修改需求正文，理解每个数据服务要做什么（如静默执行、控制显隐、触发其他接口、展示数据等），"
                + "然后在页面代码中增补对应的 getLcData 调用与 UI 逻辑。\n");
        sb.append("标准调用方式：`import { getLcData } from '@/api/lc/dataService'`，"
                + "`const res = await getLcData('{code}', params)`，返回数据在 `res.data` 中。\n\n");

        for (String code : codes) {
            SysLcDataService service = sysLcDataServiceService.selectSysLcDataServiceByCode(code);
            if (service == null) {
                sb.append("#### 数据服务: `").append(code).append("`\n");
                sb.append("- **说明**: 用户在需求中引用了该编码，请按需求描述集成调用逻辑。\n\n");
                continue;
            }

            sb.append("#### 数据服务: ").append(service.getName()).append(" (`").append(code).append("`)\n");
            if (StringUtils.isNotEmpty(service.getRequirementDesc())) {
                sb.append("- **服务需求描述**: ").append(service.getRequirementDesc()).append("\n");
            }
            if (StringUtils.isNotEmpty(service.getCustomSql())) {
                sb.append("- **SQL**:\n```sql\n").append(service.getCustomSql()).append("\n```\n");
            }
            if (StringUtils.isNotEmpty(service.getReqParamsJson())) {
                sb.append("- **请求参数定义**: ").append(service.getReqParamsJson()).append("\n");
            }
            if (StringUtils.isNotEmpty(service.getResParamsJson())) {
                sb.append("- **响应字段定义**: ").append(service.getResParamsJson()).append("\n");
            }
            sb.append("- **标准调用示例**:\n```javascript\n");
            sb.append("import { getLcData } from '@/api/lc/dataService'\n\n");
            sb.append("const res = await getLcData('").append(code).append("', {\n");
            sb.append("  // 按请求参数定义传入\n");
            sb.append("})\n");
            sb.append("// 返回数据: res.data\n");
            sb.append("```\n");
            sb.append("- **实现要求**: 请根据修改需求说明中对该服务的描述，在页面代码中增补对应逻辑。\n");
            appendServiceColumnLabels(sb, code);
            sb.append("\n");
        }
        return sb.toString();
    }

    /**
     * 从提交列表与修改需求正文中收集 `数据服务[编码]` 引用。
     */
    private Set<String> collectMentionedDataServiceCodes(List<Map<String, Object>> selectedList, String requirement) {
        Set<String> codes = new LinkedHashSet<>();
        if (selectedList != null) {
            for (Map<String, Object> item : selectedList) {
                if (item == null || item.get("code") == null) {
                    continue;
                }
                String code = String.valueOf(item.get("code")).trim();
                if (StringUtils.isNotEmpty(code)) {
                    codes.add(code);
                }
            }
        }
        if (StringUtils.isNotEmpty(requirement)) {
            Pattern pattern = Pattern.compile("数据服务\\[([^\\]]+)\\]");
            Matcher matcher = pattern.matcher(requirement);
            while (matcher.find()) {
                String code = matcher.group(1).trim();
                if (StringUtils.isNotEmpty(code)) {
                    codes.add(code);
                }
            }
        }
        return codes;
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
        String vueSource = redisCache.getCacheObject(cacheKey);
        if (StringUtils.isEmpty(vueSource)) {
            return error("优化结果已过期或不存在，请重新发起优化");
        }
        Map<String, Object> data = new HashMap<>(2);
        data.put("vueSource", vueSource);
        return AjaxResult.success(data);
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
