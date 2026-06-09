package com.huidiandian.ai.service.impl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.UUID;
import java.util.concurrent.RejectedExecutionException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.adapter.DeepSeekAiAdapter;
import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.domain.vo.PromptReqVo;
import com.huidiandian.ai.service.ILowcodeAgentService;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.ai.service.lowcode.LowcodeAgentAdmissionService;
import com.huidiandian.ai.service.lowcode.LowcodeAgentSessionManager;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAnalysisValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentStep0Result;
import com.huidiandian.ai.service.lowcode.helper.LowcodeDataServiceHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeFieldMappingHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodePageContextHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeSqlHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeTabContextHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodePageFieldHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeSqlAliasCoverageValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeStaticPageQualityChecker;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueCodeAssembler;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueCodeValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueScriptInjector;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueTextUtil;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageRegistry;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.mapper.SysLcPageRegistryMapper;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;

/**
 * 低代码静态转动态 Agent 业务实现层（流程编排）
 *
 * @author huidiandian
 */
@Service
public class LowcodeAgentServiceImpl implements ILowcodeAgentService {

    private static final Logger log = LoggerFactory.getLogger(LowcodeAgentServiceImpl.class);
    private static final int MAX_RETRY = 3;
    private static final String PROMPT_ID_STEP0D_API_DYNAMIC = "320000000000000004";

    @Autowired
    private IPromptService promptService;

    @Autowired
    private DeepSeekAiAdapter deepSeekAiAdapter;

    @Autowired
    private SysLcDynamicPageService sysLcDynamicPageService;

    @Autowired
    private ISysLcDataServiceService sysLcDataServiceService;

    @Autowired
    private SysLcPageRegistryMapper registryMapper;

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private LowcodeSqlHelper sqlHelper;

    @Autowired
    private LowcodeDataServiceHelper dataServiceHelper;

    @Autowired
    private LowcodeFieldMappingHelper fieldMappingHelper;

    @Autowired
    private LowcodePageContextHelper pageContextHelper;

    @Autowired
    private LowcodeVueCodeAssembler vueCodeAssembler;

    @Autowired
    private LowcodeVueCodeValidator vueCodeValidator;

    @Autowired
    private LowcodeVueScriptInjector scriptInjector;

    @Autowired
    private LowcodeTabContextHelper tabContextHelper;

    @Autowired
    private LowcodeAnalysisValidator analysisValidator;

    @Autowired
    private LowcodeStaticPageQualityChecker staticPageQualityChecker;

    @Autowired
    private LowcodePageFieldHelper pageFieldHelper;

    @Autowired
    private LowcodeSqlAliasCoverageValidator sqlAliasCoverageValidator;

    @Autowired
    private LowcodeAgentAdmissionService admissionService;

    @Autowired
    private LowcodeAgentSessionManager sessionManager;

    @Autowired
    @Qualifier("lowcodeAgentExecutor")
    private ThreadPoolTaskExecutor lowcodeAgentExecutor;

    @Value("${ai.deepseek.model:deepseek-v4-pro}")
    private String modelName;

    @Override
    public SseEmitter runConversionAgent(AgentConvertReqVo vo, SseEmitter emitter) {
        final RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        final String dataSourceType = DynamicDataSourceContextHolder.getDataSourceType();
        final String sessionId = UUID.randomUUID().toString();

        LowcodeAgentAdmissionService.AdmissionTicket ticket = admissionService.tryAcquire(
                dataSourceType, vo.getTemplateId());
        if (!ticket.isAcquired()) {
            sseHelper.sendProgress(emitter, "error", ticket.getRejectMessage());
            completeEmitter(emitter);
            return emitter;
        }

        sessionManager.register(sessionId, emitter, ticket, dataSourceType, vo.getTemplateId());
        try {
            lowcodeAgentExecutor.execute(() -> runConversionTask(vo, emitter, requestAttributes, sessionId));
        } catch (RejectedExecutionException ex) {
            sessionManager.finish(sessionId);
            sseHelper.sendProgress(emitter, "error", "系统线程池繁忙，请稍后重试");
            completeEmitter(emitter);
        }
        return emitter;
    }

    @Override
    public void cancelConversionAgent(AgentConvertReqVo vo) {
        String dataSourceType = DynamicDataSourceContextHolder.getDataSourceType();
        sessionManager.cancelByTemplate(dataSourceType, vo.getTemplateId());
    }

    private void runConversionTask(AgentConvertReqVo vo, SseEmitter emitter, RequestAttributes requestAttributes,
            String sessionId) {
        if (requestAttributes != null) {
            RequestContextHolder.setRequestAttributes(requestAttributes);
        }
        try {
            executeConversionPipeline(vo, emitter, sessionId);
        } catch (Exception e) {
            if (sessionManager.isCancelled(sessionId)) {
                return;
            }
            log.error("Conversion Agent error: ", e);
            String errorMessage = e instanceof ServiceException
                    ? e.getMessage()
                    : "Agent 执行发生未知系统异常: " + e.getMessage();
            sseHelper.sendProgress(emitter, "error", errorMessage);
            completeEmitter(emitter);
        } finally {
            sessionManager.finish(sessionId);
            RequestContextHolder.resetRequestAttributes();
        }
    }

    private boolean isCancelled(String sessionId) {
        return sessionManager.isCancelled(sessionId);
    }

    private void abortIfCancelled(SseEmitter emitter, String sessionId) {
        if (isCancelled(sessionId)) {
            completeEmitter(emitter);
            throw new ServiceException("转换已取消");
        }
    }

    private void executeConversionPipeline(AgentConvertReqVo vo, SseEmitter emitter, String sessionId) {
        abortIfCancelled(emitter, sessionId);
        sseHelper.sendProgress(emitter, "progress", "正在加载页面模板上下文...");
        SysLcPageSource source = sysLcDynamicPageService.selectSourceById(Long.valueOf(vo.getTemplateId()));
        if (source == null) {
            sseHelper.sendProgress(emitter, "error", "未找到待转换的页面源码 (TemplateId: " + vo.getTemplateId() + ")");
            completeEmitter(emitter);
            return;
        }

        // 检测已有转换状态，避免对已正确转换的页面做无意义的全量覆盖
        String currentVueSource = source.getVueSource();
        if (StringUtils.isNotEmpty(currentVueSource) && currentVueSource.contains("/api/lc/data-service/")) {
            SysLcDataService svcQuery = new SysLcDataService();
            svcQuery.setPageId(source.getId());
            svcQuery.setType("2");
            List<SysLcDataService> existingSvcs = sysLcDataServiceService.selectSysLcDataServiceList(svcQuery);
            if (existingSvcs != null && !existingSvcs.isEmpty()) {
                if (!hasMockArrayPatterns(currentVueSource)) {
                    if (hasUndeclaredKeyVars(currentVueSource)) {
                        // 已转换但存在 recordId/formMode 未声明 → 快速注入修复，无需重跑 LLM 流水线
                        sseHelper.sendProgress(emitter, "warning",
                                "检测到页面已完成接口转换，但存在 recordId/formMode 未声明，启动快速注入修复...");
                        if (applyQuickVarInjectionPatch(source, emitter)) {
                            sseHelper.sendProgress(emitter, "success", "智能一键转换全部成功！");
                            completeEmitter(emitter);
                            return;
                        }
                        sseHelper.sendProgress(emitter, "warning", "快速注入修复失败，将重新执行完整转换流程...");
                        // 快速修复失败则继续走完整流水线
                    } else {
                        // 已完整转换：有 API 调用 + 数据服务在库 + 无残留 Mock + 无未声明变量 → 快速跳过
                        sseHelper.sendProgress(emitter, "info",
                                "检测到页面已完成动态化转换（含 " + existingSvcs.size()
                                        + " 个数据服务配置），本次快速跳过。");
                        sseHelper.sendProgress(emitter, "info",
                                "如需重新转换，请先将页面源码还原为静态版本后再执行。");
                        sseHelper.sendProgress(emitter, "success", "智能一键转换全部成功！");
                        completeEmitter(emitter);
                        return;
                    }
                } else {
                    // 部分转换：有 API 调用 + 数据服务在库，但仍含 Mock 数组 → 继续补充转换
                    sseHelper.sendProgress(emitter, "warning",
                            "检测到页面已包含动态接口（" + existingSvcs.size()
                                    + " 个数据服务），但仍存在未完成的 Mock 数据区块，将继续执行补充转换...");
                }
            }
        }

        LowcodeAgentStep0Result step0Result = runStep0IfNeeded(vo, emitter, source, sessionId);
        source = sysLcDynamicPageService.selectSourceById(source.getId());
        abortIfCancelled(emitter, sessionId);

        String step11Result;
        String step12Result;
        List<SysLcDataService> services;
        if (step0Result.isApiFirstCompleted()) {
            step11Result = step0Result.getStep11Result();
            step12Result = step0Result.getStep12Result();
            services = step0Result.getServices();
            sseHelper.sendProgress(emitter, "info",
                    "API 优先生成已完成分析/SQL/JSON，跳过 [1/7]～[3/7]，直接进入 Script 补全阶段。");
        } else {
            step11Result = runStep11Analysis(vo, emitter, source);
            abortIfCancelled(emitter, sessionId);
            step12Result = runStep12SqlDesign(vo, emitter, source, step11Result);
            if (step12Result == null) {
                return;
            }
            abortIfCancelled(emitter, sessionId);
            services = runStep13DataServices(vo, emitter, step12Result);
        }
        abortIfCancelled(emitter, sessionId);
        String jsonText = services.isEmpty() ? "[]" : JSON.toJSONString(services);

        String step21Result = runStep21BaseScript(vo, emitter, jsonText, step11Result, source);
        if (!runVueGenerationAndBuild(vo, emitter, source, step11Result, step12Result, step21Result, jsonText, services)) {
            return;
        }

        if (!services.isEmpty()) {
            jsonText = JSON.toJSONString(services);
        }
        persistDataServices(emitter, source, services);

        sseHelper.sendProgress(emitter, "success", "智能一键转换全部成功！");
        completeEmitter(emitter);
    }

    /**
     * 静态页预检：质量不足时走 API 优先生成（模式 A）；通过则沿用现有静态页。
     */
    private LowcodeAgentStep0Result runStep0IfNeeded(AgentConvertReqVo vo, SseEmitter emitter,
            SysLcPageSource source, String sessionId) {
        LowcodeStaticPageQualityChecker.QualityResult quality = staticPageQualityChecker
                .evaluate(source, source.getVueSource());
        if (!quality.isNeedsRegeneration()) {
            sseHelper.sendProgress(emitter, "info", "静态页预检通过，使用现有页面源码进行转换。");
            return LowcodeAgentStep0Result.passed();
        }

        sseHelper.sendProgress(emitter, "progress", "[0/7] 静态页预检未通过，启动 API 优先生成流程...");
        sseHelper.sendProgress(emitter, "warning", "预检提示：" + String.join("；", quality.getIssues()));
        if (StringUtils.isEmpty(source.getPageDescription())) {
            sseHelper.sendProgress(emitter, "warning",
                    "页面需求分析为空，API 优先生成将主要依赖模块元数据，建议完善需求分析后重试。");
        }

        sseHelper.sendProgress(emitter, "progress", "[0a/7] 基于页面需求分析字段与区块...");
        String step11Result = runStep11AnalysisForDescription(vo, emitter, source);
        abortIfCancelled(emitter, sessionId);

        sseHelper.sendProgress(emitter, "progress", "[0b/7] 正在设计 SQL 并执行 Dry-run...");
        String step12Result = runStep12SqlDesign(vo, emitter, source, step11Result, "[0b/7]");
        if (step12Result == null) {
            throw new ServiceException("API 优先生成：SQL 设计失败");
        }
        abortIfCancelled(emitter, sessionId);

        sseHelper.sendProgress(emitter, "progress", "[0c/7] 正在生成数据服务 JSON 配置...");
        List<SysLcDataService> services = runStep13DataServices(vo, emitter, step12Result, "[0c/7]");
        String jsonText = services.isEmpty() ? "[]" : JSON.toJSONString(services);
        abortIfCancelled(emitter, sessionId);

        sseHelper.sendProgress(emitter, "progress", "[0d/7] 正在生成已接 API 的动态 Vue 页面...");
        String dynamicVue = runStep0dDynamicVueGeneration(vo, emitter, step11Result, jsonText);

        source.setVueSource(dynamicVue);
        sysLcDynamicPageService.saveSource(source);
        sseHelper.sendProgress(emitter, "dynamicPage", dynamicVue);
        sseHelper.sendProgress(emitter, "info", "API 优先生成页面已保存，继续执行 Script 补全与编译。");
        return LowcodeAgentStep0Result.apiFirst(step11Result, step12Result, services);
    }

    /**
     * 无静态页源码时，基于页面需求描述做字段/区块分析（步骤 0a，复用 1.1 prompt）
     */
    private String runStep11AnalysisForDescription(AgentConvertReqVo vo, SseEmitter emitter,
            SysLcPageSource source) {
        PromptReqVo step11Req = buildPromptReq("320000000000000001", vo);
        String step11Prompt = promptService.prompt(step11Req);
        step11Prompt = enhanceAnalysisPromptForNoStaticPage(step11Prompt, source);
        step11Prompt = pageFieldHelper.enhanceAnalysisPromptForPhysicalPage(step11Prompt, source, source.getVueSource());

        String step11Result = deepSeekAiAdapter.generateText(
                "你是一个高级系统设计专家 + 业务架构师 + 数据库 DBA。"
                        + "当前页面无有效静态 Vue 源码，请仅依据页面设计说明与物理表结构规划字段映射与数据服务方案。",
                step11Prompt,
                modelName);
        sseHelper.sendProgress(emitter, "step0Analysis", step11Result);
        sseHelper.sendProgress(emitter, "analysis", step11Result);
        sseHelper.sendProgress(emitter, "info", "API 优先生成：字段区块分析完成。");
        return step11Result;
    }

    private String enhanceAnalysisPromptForNoStaticPage(String step11Prompt, SysLcPageSource source) {
        if (StringUtils.isEmpty(step11Prompt)) {
            return step11Prompt;
        }
        String enhanced = step11Prompt.replace("附录 C：现有 Vue 源文件",
                "附录 C：现有 Vue 源文件（无有效源码，请忽略 Mock 扫描，直接依据附录 A 设计说明推断区块）");
        if (StringUtils.isEmpty(source.getVueSource())) {
            enhanced = enhanced.replace("附录 C：现有 Vue 源文件（无有效源码，请忽略 Mock 扫描，直接依据附录 A 设计说明推断区块）",
                    "附录 C：现有 Vue 源文件（空，请忽略 Mock 扫描，直接依据附录 A 页面设计说明推断区块）");
        }
        return enhanced + "\n\n【重要】当前页面无有效静态 Vue 源码。"
                + "请**不要**扫描 Mock 变量，仅依据附录 A `{target_template_description}` 与附录 B 物理表结构，"
                + "直接规划页面区块、物理列名映射与数据服务方案。";
    }

    /**
     * 生成已接入数据服务的 Vue 单文件组件（步骤 0d）
     */
    private String runStep0dDynamicVueGeneration(AgentConvertReqVo vo, SseEmitter emitter, String step11Result,
            String jsonText) {
        PromptReqVo step0dReq = buildPromptReq(PROMPT_ID_STEP0D_API_DYNAMIC, vo);
        String step0dPrompt = promptService.prompt(step0dReq);
        step0dPrompt = step0dPrompt.replace("{generated_json_config}", jsonText)
                .replace("[请在此处粘贴阶段1.1生成的分析与映射结果]", step11Result)
                .replace(LowcodeAgentConstants.STEP11_PLACEHOLDER_A, step11Result)
                .replace(LowcodeAgentConstants.STEP11_PLACEHOLDER_B, step11Result);
        step0dPrompt = pageContextHelper.injectAnalysisResult(step0dPrompt, step11Result);

        String step0dResult = deepSeekAiAdapter.generateText(
                "你是一个 Vue 3 前端专家。请生成已接入 /api/lc/data-service 的完整单文件组件，"
                        + "禁止 Mock 本地数组，字段名必须与物理列名及 SQL SELECT 别名一致，"
                        + "所有动态数据区必须添加 LC_DYNAMIC 注释与 data-lc-* 属性，只输出完整 Vue 代码。",
                step0dPrompt,
                modelName);

        String cleanedVue = LowcodeVueTextUtil.cleanCodeBlock(step0dResult);
        String cleanedVueLower = cleanedVue == null ? "" : cleanedVue.toLowerCase();
        if (StringUtils.isEmpty(cleanedVue) || !cleanedVueLower.contains("<template")
                || !cleanedVueLower.contains("<script")) {
            sseHelper.sendProgress(emitter, "error", "API 优先生成失败：AI 未返回有效 Vue 组件代码（缺少 template 或 script 代码块）");
            completeEmitter(emitter);
            throw new ServiceException("API 优先生成失败");
        }
        return cleanedVue;
    }

    private String runStep11Analysis(AgentConvertReqVo vo, SseEmitter emitter, SysLcPageSource source) {
        sseHelper.sendProgress(emitter, "progress", "[1/7] 扫描页面，分析数据字段映射中...");
        PromptReqVo step11Req = buildPromptReq("320000000000000001", vo);
        String step11Prompt = promptService.prompt(step11Req);
        step11Prompt = pageFieldHelper.enhanceAnalysisPromptForPhysicalPage(step11Prompt, source,
                source != null ? source.getVueSource() : null);
        step11Prompt += tabContextHelper.buildTabConversionHint(source.getVueSource());

        String systemPrompt = "你是一个高级系统设计专家 + 业务架构师 + 数据库 DBA，请根据规范生成字段映射分析报告。"
                + "若页面含多个 el-tab-pane 标签页，必须为每个标签页单独分析数据区块与接口方案，禁止只分析第一个标签页。"
                + "分析完成后必须在 <analysis> 围栏之后紧跟输出 <mapping_json> 结构化 JSON，格式见任务说明第 4 节。";

        int step11Retry = 0;
        String step11Result = "";
        String step11ErrorContext = "";

        while (step11Retry < MAX_RETRY) {
            String userPrompt = step11Prompt;
            if (step11Retry > 0) {
                userPrompt += "\n\n【系统提醒：上一次分析报告校验未通过，请根据以下问题重新输出完整的 <analysis> 和 <mapping_json>】\n"
                        + step11ErrorContext;
            }
            step11Result = deepSeekAiAdapter.generateText(systemPrompt, userPrompt, modelName);
            String validationError = analysisValidator.validate(step11Result, source);
            if (validationError == null) {
                break;
            }
            step11ErrorContext = validationError;
            step11Retry++;
            log.warn("步骤 1.1 分析校验失败，重试次数: {}, 错误: {}", step11Retry, step11ErrorContext);
            if (step11Retry < MAX_RETRY) {
                sseHelper.sendProgress(emitter, "warning", "字段映射分析校验未通过，正在进行第 " + step11Retry + " 次自动修正...");
            }
        }
        if (step11Retry >= MAX_RETRY) {
            sseHelper.sendProgress(emitter, "warning", "字段映射分析自纠错已达上限，将使用最后一次结果继续，请人工核对分析报告。");
        }
        sseHelper.sendProgress(emitter, "analysis", step11Result);
        sseHelper.sendProgress(emitter, "info", "字段映射分析完成！");
        return step11Result;
    }

    private String runStep12SqlDesign(AgentConvertReqVo vo, SseEmitter emitter, SysLcPageSource source,
            String step11Result) {
        return runStep12SqlDesign(vo, emitter, source, step11Result, "[2/7]");
    }

    private String runStep12SqlDesign(AgentConvertReqVo vo, SseEmitter emitter, SysLcPageSource source,
            String step11Result, String progressLabel) {
        sseHelper.sendProgress(emitter, "progress",
                progressLabel + " 正在设计 SQL，并执行数据库 Dry-run 自纠错验证...");
        PromptReqVo step12Req = buildPromptReq("320000000000000002", vo);
        String step12Prompt = promptService.prompt(step12Req);
        step12Prompt = step12Prompt.replace(LowcodeAgentConstants.STEP11_PLACEHOLDER_A, step11Result)
                .replace(LowcodeAgentConstants.STEP11_PLACEHOLDER_B, step11Result);
        step12Prompt = pageFieldHelper.enhanceSqlPromptForListProps(step12Prompt,
                source != null ? source.getVueSource() : null);

        int sqlRetry = 0;
        String sqlErrorContext = "";
        String step12Result = "";

        while (sqlRetry < MAX_RETRY) {
            String finalUserPrompt = step12Prompt;
            if (sqlRetry > 0) {
                finalUserPrompt += "\n\n【系统提醒：上一次生成的 SQL 验证失败，请根据以下数据库报错进行修正】\n" + sqlErrorContext;
            }

            step12Result = deepSeekAiAdapter.generateText(
                    "你是一个高级 MySQL DBA，请严格遵守 SQL 敏感词屏蔽（禁止包含 delete 等11个词）及 Ambiguous 表别名规范。",
                    finalUserPrompt,
                    modelName);

            List<String> sqlList = sqlHelper.extractSqls(step12Result);
            if (sqlList.isEmpty()) {
                String lowerRes = step12Result.toLowerCase();
                if (lowerRes.contains("无需") || lowerRes.contains("no sql") || lowerRes.contains("无sql")
                        || lowerRes.contains("none") || lowerRes.contains("不需")) {
                    sseHelper.sendProgress(emitter, "sql", step12Result);
                    sseHelper.sendProgress(emitter, "info", "系统判定该页面无需自定义 SQL 服务。");
                    return step12Result;
                }
                sqlErrorContext = "未检测到有效的 SQL 语句，请以 <sqls> 围栏输出，并在其中包含 SQL 语句。";
                sqlRetry++;
                sseHelper.sendProgress(emitter, "warning", "未检测到 SQL 语句，正在重新尝试生成 (第 " + sqlRetry + " 次)...");
                continue;
            }

            boolean allPass = true;
            for (String sql : sqlList) {
                String validationResult = sqlHelper.validateSql(sql);
                if (!LowcodeAgentConstants.SQL_VALIDATE_SUCCESS.equals(validationResult)) {
                    sqlErrorContext = "SQL 校验失败！原因: " + validationResult + "\nSQL 语句: " + sql;
                    allPass = false;
                    break;
                }
            }

            if (allPass) {
                String vueSource = source != null ? source.getVueSource() : null;
                String aliasCoverageError = sqlAliasCoverageValidator.validateListSqlCoversTableProps(step12Result,
                        vueSource);
                if (StringUtils.isNotEmpty(aliasCoverageError)) {
                    sqlErrorContext = aliasCoverageError;
                    sqlRetry++;
                    log.warn("SQL 别名覆盖校验失败，重试次数: {}, 错误: {}", sqlRetry, sqlErrorContext);
                    sseHelper.sendProgress(emitter, "warning",
                            "SQL 别名与表格 prop 未对齐，正在进行第 " + sqlRetry + " 次自动修复...");
                    continue;
                }
                sseHelper.sendProgress(emitter, "sql", step12Result);
                sseHelper.sendProgress(emitter, "info", "SQL 语句自校验全部通过！");
                return step12Result;
            }

            sqlRetry++;
            log.warn("SQL 自纠错失败，重试次数: {}, 错误: {}", sqlRetry, sqlErrorContext);
            sseHelper.sendProgress(emitter, "warning", "SQL 编译校验失败，正在进行第 " + sqlRetry + " 次自动修复...");
        }

        sseHelper.sendProgress(emitter, "error", "SQL 自纠错尝试达到上限 (3次)，最后一次报错: " + sqlErrorContext);
        completeEmitter(emitter);
        return null;
    }

    private List<SysLcDataService> runStep13DataServices(AgentConvertReqVo vo, SseEmitter emitter, String step12Result) {
        return runStep13DataServices(vo, emitter, step12Result, "[3/7]");
    }

    private List<SysLcDataService> runStep13DataServices(AgentConvertReqVo vo, SseEmitter emitter, String step12Result,
            String progressLabel) {
        sseHelper.sendProgress(emitter, "progress", progressLabel + " 正在生成数据服务 JSON 配置...");

        List<SysLcDataService> services = dataServiceHelper.buildDataServicesFromSqlDesign(step12Result);
        if (!services.isEmpty()) {
            sseHelper.sendProgress(emitter, "json", JSON.toJSONString(services));
            sseHelper.sendProgress(emitter, "info",
                    "已从 SQL 设计结果直接解析 " + services.size() + " 个数据服务配置（规则化主路径）。");
            return services;
        }

        sseHelper.sendProgress(emitter, "info", "规则化解析无结果，降级调用 LLM 生成数据服务 JSON...");
        PromptReqVo step13Req = buildPromptReq("114", vo);
        String step13Prompt = promptService.prompt(step13Req);
        step13Prompt = step13Prompt.replace("[此处粘贴阶段1.2生成的SQL设计结果]", step12Result)
                .replace("[请在此处粘贴阶段1.2生成的SQL设计结果]", step12Result);

        String step13Result = deepSeekAiAdapter.generateText(
                "你是一个 JSON 数据解析器。请只输出可被 JSON.parse 解析的纯 JSON 数组，禁止包含 markdown 围栏或其它说明文字。若无需数据服务请输出 []。",
                step13Prompt,
                modelName);

        String jsonText = step13Result.replaceAll("(?i)```(json)?", "").replace("```", "").trim();
        services = dataServiceHelper.parseDataServiceJson(jsonText);

        if (services.isEmpty()) {
            sseHelper.sendProgress(emitter, "json", "[]");
            sseHelper.sendProgress(emitter, "info", "该页面无需注册自定义数据服务。");
        } else {
            sseHelper.sendProgress(emitter, "json", JSON.toJSONString(services));
            sseHelper.sendProgress(emitter, "info", "数据服务 JSON 配置生成成功（LLM 兜底），共解析出 " + services.size() + " 个数据服务。");
        }
        return services;
    }

    private String runStep21BaseScript(AgentConvertReqVo vo, SseEmitter emitter, String jsonText, String step11Result,
            SysLcPageSource source) {
        sseHelper.sendProgress(emitter, "progress", "[4/7] 正在编写 Vue 3 Script Setup 基础逻辑与 CRUD 代码...");
        PromptReqVo step21Req = buildPromptReq("320000000000000003", vo);
        String step21Prompt = promptService.prompt(step21Req);
        step21Prompt = step21Prompt.replace("{generated_json_config}", jsonText)
                .replace("[请在此处粘贴阶段一生成的 JSON 配置数组]", jsonText)
                .replace("[此处粘贴阶段一生成的 JSON 配置数组]", jsonText);
        step21Prompt = pageContextHelper.injectAnalysisResult(step21Prompt, step11Result);
        step21Prompt += tabContextHelper.buildTabConversionHint(source.getVueSource());

        String step21Result = deepSeekAiAdapter.generateText(
                "你是一个前端全栈逻辑架构师。请严格按附录 D 字段映射表使用物理下划线列名；getList 解析数据服务时优先 Array.isArray(res.data)；列表页跳转表单必须用 openDialog 禁止 router.push；"
                        + "列表页禁止 defineProps/recordId/getDetail/watch(recordId)；详情页必须 defineProps+recordId computed+getDetail 使用 recordId.value；"
                        + "openDialog 须设置 formId=row.id，模板 dynamic-renderer 用 :id=\"formId\" 禁止 data-id；"
                        + "advancedParams 每字段独立物理列名，applyAdvancedSearch 逐字段映射 queryParams；"
                        + "若内容页中含有其他关联表的列表区域（如明细列表、附件列表），须为其单独生成对应的 getXxxList() 方法，使用对应数据服务接口而非硬编码默认数据；"
                        + "若页面含多个 el-tab-pane，必须为每个标签页编写独立数据加载/CRUD 逻辑，禁止只实现第一个标签页或保留 Mock 硬编码数组；"
                        + "每个 const xxx = ref(...) 变量全局只能声明一次，禁止重复声明；"
                        + "上传须 getUploadAction（含 window.__HC_BASE_API__）+ uploadHeaders；原生 el-upload 模板须 :headers=\"uploadHeaders\"；"
                        + "部门树用 getDeptTree 赋值 deptTree，禁止 onMounted 调用未定义的 loadDeptTreeOptions；"
                        + "data-lc-type=relate 或 sys_dept/sys_user 关联字段禁止声明 xxxOptions（步骤3用 RelatedField）；"
                        + "只输出 <script setup> 围栏内代码，不要说明文字。",
                step21Prompt,
                modelName);
        if (StringUtils.isEmpty(step21Result) || step21Result.trim().length() < 100) {
            sseHelper.sendProgress(emitter, "warning", "[4/7] 步骤4 基础脚本输出异常（内容过短或为空），后续步骤质量可能受影响。");
        } else if (!step21Result.contains("onMounted") && !step21Result.contains("getList")
                && !step21Result.contains("getDetail")) {
            sseHelper.sendProgress(emitter, "warning",
                    "[4/7] 步骤4 基础脚本缺少核心生命周期/数据加载函数（onMounted/getList/getDetail），请关注步骤5生成质量。");
        }
        sseHelper.sendProgress(emitter, "baseScript", step21Result);
        return step21Result;
    }

    private boolean runVueGenerationAndBuild(AgentConvertReqVo vo, SseEmitter emitter, SysLcPageSource source,
            String step11Result, String step12Result, String step21Result, String jsonText,
            List<SysLcDataService> services) {
        PromptReqVo step22Req = buildPromptReq("318622790901174272", vo);
        String step22PromptBase = promptService.prompt(step22Req);
        step22PromptBase = step22PromptBase.replace("{generated_base_script}", step21Result)
                .replace("{generated_json_config}", jsonText);
        step22PromptBase = pageContextHelper.injectAnalysisResult(step22PromptBase, step11Result);
        String originalVueSource = source.getVueSource();
        String tabConversionHint = tabContextHelper.buildTabConversionHint(originalVueSource);
        if (StringUtils.isNotEmpty(tabConversionHint)) {
            sseHelper.sendProgress(emitter, "info", "检测到多标签页结构，将逐页转换全部 el-tab-pane...");
        }
        step22PromptBase += tabConversionHint;

        PromptReqVo step3Req = buildPromptReq("154", vo);
        String step3PromptBase = promptService.prompt(step3Req);
        step3PromptBase = pageContextHelper.injectAnalysisResult(step3PromptBase, step11Result);
        step3PromptBase += tabConversionHint;
        String formPagePath = pageContextHelper.resolveFormPagePath(source);
        Map<String, String> fieldMapping = fieldMappingHelper.parseFieldMappingFromAnalysis(step11Result);
        PagePublishDTO publishDTO = buildPublishDto(source);

        int vueRetry = 0;
        String vueErrorContext = "";

        while (vueRetry < MAX_RETRY) {
            if (vueRetry == 0) {
                sseHelper.sendProgress(emitter, "progress", "[5/7] 正在合并补全高级逻辑与 ECharts 渲染脚本...");
            } else {
                sseHelper.sendProgress(emitter, "warning", "Vue 代码校验/编译失败，正在进行第 " + vueRetry + " 次自动修复...");
            }

            String step22Result = generateStep22Script(step22PromptBase, vueRetry, vueErrorContext);
            sseHelper.sendProgress(emitter, "script", step22Result);

            sseHelper.sendProgress(emitter, "progress", "[6/7] 正在重写 HTML 模板，实现动态数据绑定...");
            String step3Result = generateStep3Template(step3PromptBase, step22Result, vueRetry, vueErrorContext);
            sseHelper.sendProgress(emitter, "template", step3Result);

            // 多标签页完整性校验：生成的 Template 标签页数量不得少于原始页面
            int originalTabCount = LowcodeTabContextHelper.countTabPanes(originalVueSource);
            if (originalTabCount > 0 && vueRetry < MAX_RETRY - 1) {
                int generatedTabCount = LowcodeTabContextHelper.countTabPanes(step3Result);
                if (generatedTabCount < originalTabCount) {
                    vueErrorContext = "生成的 Template 中只有 " + generatedTabCount + " 个 el-tab-pane，"
                            + "原始页面有 " + originalTabCount + " 个，部分标签页未转换。"
                            + "请输出全部 " + originalTabCount + " 个 el-tab-pane 的完整 Template，禁止省略任何标签页。";
                    vueRetry++;
                    log.warn("tabCount 跨步骤校验失败，重试次数: {}, 原始: {}, 生成: {}", vueRetry, originalTabCount, generatedTabCount);
                    sseHelper.sendProgress(emitter, "warning",
                            "检测到部分标签页未转换（" + generatedTabCount + "/" + originalTabCount + "），触发自动修复...");
                    continue;
                }
            }

            sseHelper.sendProgress(emitter, "progress", "[7/7] 正在合并代码并进行 Vue 静态校验...");
            List<String> unresolvedCodes = dataServiceHelper.reconcileServicesFromScriptChecked(services, step22Result, step12Result);
            if (!unresolvedCodes.isEmpty()) {
                String missMsg = "Script 引用了以下数据服务但未找到对应配置，请确认服务编码正确：" + unresolvedCodes;
                sseHelper.sendProgress(emitter, "warning", missMsg);
                if (vueRetry == 0) {
                    vueErrorContext = missMsg;
                    vueRetry++;
                    sseHelper.sendProgress(emitter, "warning", "检测到服务配置缺失，触发自动修复...");
                    continue;
                }
            }
            String finalVueCode = vueCodeAssembler.assembleFinalVueCode(step3Result, step22Result, originalVueSource,
                    formPagePath, jsonText, services, step11Result, step12Result, fieldMapping, source);

            String staticValidation = vueCodeValidator.validateGeneratedVue(finalVueCode, services, fieldMapping,
                    source, originalVueSource);
            if (!LowcodeAgentConstants.VUE_VALIDATE_SUCCESS.equals(staticValidation)) {
                vueErrorContext = staticValidation;
                vueRetry++;
                log.warn("Vue 静态校验失败，重试次数: {}, 错误: {}", vueRetry, vueErrorContext);
                sseHelper.sendProgress(emitter, "warning", "Vue 静态校验未通过：" + staticValidation);
                continue;
            }

            String fieldMappingHint = vueCodeValidator.detectDataServiceFieldMismatchHint(finalVueCode, services,
                    fieldMapping);
            if (StringUtils.isNotEmpty(fieldMappingHint)) {
                log.info("表格列字段匹配提示（不触发纠错）: {}", fieldMappingHint);
                sseHelper.sendProgress(emitter, "info",
                        "【提示】表格列与数据服务字段可能不匹配，请人工核对：" + fieldMappingHint);
            }

            sseHelper.sendProgress(emitter, "info", "Vue 静态校验通过，正在调用 Vite 编译构建引擎...");
            source.setVueSource(finalVueCode);
            sysLcDynamicPageService.saveSource(source);
            try {
                sysLcDynamicPageService.publishVersion(publishDTO);
                sseHelper.sendProgress(emitter, "info", "Vite 编译构建通过！前端热重载已生效。");
                return true;
            } catch (ServiceException se) {
                vueErrorContext = "Vite 编译构建失败：" + se.getMessage();
                vueRetry++;
                log.warn("Vue 编译自纠错失败，重试次数: {}, 错误: {}", vueRetry, vueErrorContext);
            } catch (Exception ex) {
                vueErrorContext = "Vite 编译构建失败：" + ex.getMessage();
                vueRetry++;
                log.warn("Vue 编译自纠错失败，重试次数: {}, 错误: {}", vueRetry, vueErrorContext);
            }
        }

        source.setVueSource(originalVueSource);
        sysLcDynamicPageService.saveSource(source);
        sseHelper.sendProgress(emitter, "error", "Vue 代码自纠错尝试达到上限 (3次)，最后一次报错: " + vueErrorContext);
        completeEmitter(emitter);
        return false;
    }

    private String generateStep22Script(String step22PromptBase, int vueRetry, String vueErrorContext) {
        String step22Prompt = step22PromptBase;
        if (vueRetry > 0) {
            step22Prompt += "\n\n【系统提醒：上一次生成的 Vue 代码校验或编译失败，请根据以下报错进行修正】\n"
                    + vueErrorContext
                    + "\n\n修复要求：\n"
                    + "1. 数据服务列表解析必须写：const rows = Array.isArray(res.data) ? res.data : (res.rows || (res.data && (res.data.records || res.data.list)) || [])\n"
                    + "2. 成功码必须是 res.code === 200\n"
                    + "3. 若含多个 el-tab-pane，必须为每个标签页补全数据加载逻辑，禁止硬编码 Mock 数组\n"
                    + "4. 禁止重复声明同名 const ref 变量（如 zzbmOptions 只能声明一次）\n"
                    + "5. 列表页禁止 recordId/getDetail/watch(recordId)；详情页 getDetail 必须用 recordId.value 且 onMounted 兼容 props.id\n"
                    + "6. 禁止 onMounted 调用未定义函数（如 loadDeptTreeOptions）；部门树结果赋 deptTree\n"
                    + "7. advancedParams 每字段唯一 v-model；上传须 uploadHeaders\n"
                    + "8. 只输出 <script setup> 完整代码，不要说明文字";
        }
        return deepSeekAiAdapter.generateText(
                "你是一个前端全栈开发与图表可视化专家。必须为所有位置的 el-select/el-radio/el-checkbox/el-tree（含查询区/高级查询 advancedParams）编写 categoryType 参数的 /system/categoryTree/tree 加载；禁止 params.type；选项 value 绑定 item.id；"
                        + "data-lc-type=relate 或 sys_dept/sys_user 关联字段禁止声明 xxxOptions 或调 categoryTree（模板用 RelatedField 自行加载）；"
                        + "合并 Base Script 时禁止重复声明同名 const ref 变量（如 zzbmOptions 只能声明一次）；列表页禁止注入 recordId/getDetail/watch(recordId)；"
                        + "详情页须 watch(recordId) 同步业务主键 ref 后 getDetail()；onMounted 取 id 须 props.id||route；"
                        + "部门树 GET /system/user/deptTree 结果赋 deptTree，禁止只写缓存变量或调用未定义 loadDeptTreeOptions；"
                        + "若表单页含创建者/创建部门/创建单位等默认信息展示字段（create_by、dept_name、org_name 等），新增模式须调用 request.get('/getInfo') 填充创建者与 dept_id/unit_id，部门名取 user.dept.deptName，单位名通过 /system/user/deptTree 按 unitId 解析；查看/编辑模式在 getDetail 后根据 dept_id/unit_id 解析展示名，禁止 userStore.deptName（store 无此字段）；"
                        + "上传须 getUploadAction（含 window.__HC_BASE_API__）+ uploadHeaders；advancedParams 每字段独立物理列名；"
                        + "表单提交成功后调用 handleFormSubmitSuccess(savedId) 代替直接调用 emit('success')，该函数已由平台注入，会同时处理弹窗关闭和独立页面跳转到查看页；"
                        + "若页面含多个 el-tab-pane，必须为每个标签页补全数据加载、子表 CRUD、时间线/图表逻辑，禁止硬编码 Mock 数组，Tab 内图表须在 activeTab 切换后 nextTick 初始化；"
                        + "只输出 <script setup> 完整代码。",
                step22Prompt,
                modelName);
    }

    private String generateStep3Template(String step3PromptBase, String step22Result, int vueRetry, String vueErrorContext) {
        String step3Prompt = step3PromptBase
                .replace("{generated_script_setup}", step22Result)
                .replace("[请在此处粘贴第二步生成的 script setup 代码]", step22Result)
                .replace("[此处粘贴第二步生成的 script setup 代码]", step22Result);
        if (vueRetry > 0) {
            step3Prompt += "\n\n【系统提醒：上一次生成的 Vue 代码校验或编译失败，请根据以下报错修正 Template】\n"
                    + vueErrorContext;
        }
        return deepSeekAiAdapter.generateText(
                "你是一个前端开发专家。v-model/prop 必须使用附录 C 物理列名；所有下拉/单选/复选必须用 v-for 动态选项且变量名与 Script 一致；"
                        + "data-lc-type=relate 或 sys_dept/sys_user 关联字段必须用 RelatedField 组件，禁止 el-select+xxxOptions；"
                        + "上传优先 file-upload；原生 el-upload 须 :headers=\"uploadHeaders\" 且 :action=\"getUploadAction('物理表名')\"；"
                        + "dynamic-renderer 必须 :path=\"getRoutePath(formPagePath)\" :id=\"formId\" :mode=\"formModeVal\"，绝对禁止 data-id；"
                        + "高级查询 advancedParams 每控件独立 v-model 物理列名，禁止两个 el-select 绑定同一字段；"
                        + "若页面含 el-tabs，必须输出全部 el-tab-pane 并逐页绑定 Script 变量，禁止只转换第一个标签页；"
                        + "只输出 <template> 代码块，保留 LC_DYNAMIC_START 及 data-lc-* 属性。",
                step3Prompt,
                modelName);
    }

    private void persistDataServices(SseEmitter emitter, SysLcPageSource source, List<SysLcDataService> services) {
        if (services == null || services.isEmpty()) {
            sysLcDataServiceService.physicalDeleteByPageIdAndType(source.getId(), "2");
            sseHelper.sendProgress(emitter, "info", "该页面无需注册自定义数据服务。");
            sseHelper.sendProgress(emitter, "dataServiceSaved", "0");
            return;
        }
        sseHelper.sendProgress(emitter, "progress", "正在清理并批量注册自定义数据服务...");

        Map<String, SysLcDataService> uniqueByCode = new LinkedHashMap<>();
        for (SysLcDataService service : services) {
            if (service != null && StringUtils.isNotEmpty(service.getCode())) {
                uniqueByCode.put(service.getCode(), service);
            }
        }
        services = new ArrayList<>(uniqueByCode.values());
        List<String> codes = services.stream().map(SysLcDataService::getCode).collect(Collectors.toList());

        // 软删记录仍占用 uk_code，Agent 重复转换须物理清理后再插入
        sysLcDataServiceService.physicalDeleteByPageIdAndType(source.getId(), "2");
        sysLcDataServiceService.physicalDeleteByCodes(codes);

        for (SysLcDataService s : services) {
            s.setId(IdUtils.getSnowflakeId());
            s.setPageId(source.getId());
            s.setType("2");
            s.setStatus("0");
            s.setDelFlag("0");
            s.setCreateBy(source.getCreateBy() != null ? source.getCreateBy() : "admin");
            s.setUpdateBy(source.getUpdateBy() != null ? source.getUpdateBy() : "admin");

            JSONObject aiConfig = new JSONObject();
            aiConfig.put("selectedModules", new JSONArray());
            aiConfig.put("functionType", "select");
            aiConfig.put("queryOutput", "list");
            aiConfig.put("pageSize", 10);
            aiConfig.put("listSize", 10);
            aiConfig.put("promptText", "");
            aiConfig.put("aiSql", s.getCustomSql());

            JSONObject configObj = new JSONObject();
            configObj.put("aiConfig", aiConfig);
            s.setConfigJson(configObj.toJSONString());
        }
        sysLcDataServiceService.batchInsertSysLcDataService(services);
        sseHelper.sendProgress(emitter, "info", "数据服务接口批量注册成功！");
        sseHelper.sendProgress(emitter, "dataServiceSaved", String.valueOf(services.size()));
    }

    private PagePublishDTO buildPublishDto(SysLcPageSource source) {
        String pageCategoryStr = source.getPageCategory() != null ? String.valueOf(source.getPageCategory()) : null;
        SysLcPageRegistry registry = registryMapper.selectByPageCode(source.getPageCode(), source.getTerminalType(),
                source.getModelId(), pageCategoryStr);

        PagePublishDTO publishDTO = new PagePublishDTO();
        publishDTO.setPageCode(source.getPageCode());
        publishDTO.setVersionNum("test");
        publishDTO.setTerminalType(source.getTerminalType());
        publishDTO.setModelId(source.getModelId());
        publishDTO.setPageCategory(pageCategoryStr);
        publishDTO.setRoutePath(registry != null ? registry.getRoutePath() : null);
        publishDTO.setIsTest(true);
        return publishDTO;
    }

    private PromptReqVo buildPromptReq(String promptId, AgentConvertReqVo vo) {
        PromptReqVo req = new PromptReqVo();
        req.setId(promptId);
        req.setNodeId(vo.getPageCategory());
        req.setModuleId(vo.getModelId());
        req.setTemplateId(vo.getTemplateId());
        return req;
    }

    private void completeEmitter(SseEmitter emitter) {
        try {
            emitter.complete();
        } catch (Exception ex) {
            log.warn("Failed to complete SSE emitter: {}", ex.getMessage());
        }
    }

    /**
     * 检测页面源码中是否仍含有 Mock 静态对象数组（未完成动态化的标志）。
     * 典型形式：ref([{...}])，即带有内联对象的非空 ref 初始值。
     * 已转换的页面通常只有空 ref([]) 或基本类型，不含 ref([{。
     */
    private boolean hasMockArrayPatterns(String vueSource) {
        if (StringUtils.isEmpty(vueSource)) {
            return false;
        }
        return vueSource.contains("ref([{")
                || vueSource.contains("ref( [{")
                || vueSource.contains("ref([ {")
                || vueSource.contains("ref(\n[{")
                || vueSource.contains("ref(\r\n[{");
    }

    /**
     * 检测页面源码中是否存在 recordId 或 formMode 被引用但未声明的情况。
     * 此类情况通常由 isDetailOrFormPage 误判导致 injectDetailPagePropsAndLoaders 未执行。
     */
    private boolean hasUndeclaredKeyVars(String vueSource) {
        if (StringUtils.isEmpty(vueSource)) {
            return false;
        }
        boolean recordIdUsedNotDeclared = vueSource.contains("recordId") && !vueSource.contains("const recordId");
        boolean formModeUsedNotDeclared = vueSource.contains("formMode") && !vueSource.contains("const formMode");
        return recordIdUsedNotDeclared || formModeUsedNotDeclared;
    }

    /**
     * 快速注入修复：直接向已转换页面的 script 块注入 props/recordId/formMode 定义，
     * 无需重跑 LLM 流水线，修复后触发 Vite 重新编译。
     *
     * @return true 表示修复并编译成功；false 表示修复失败（调用方应继续走完整转换流程）
     */
    private boolean applyQuickVarInjectionPatch(SysLcPageSource source, SseEmitter emitter) {
        String vueSource = source.getVueSource();
        try {
            String scriptContent = LowcodeVueTextUtil.extractVueBlock(vueSource, "script");
            if (StringUtils.isEmpty(scriptContent)) {
                log.warn("快速注入修复：未能提取 script 块内容");
                return false;
            }
            String patched = scriptInjector.injectDetailPagePropsAndLoaders(scriptContent);
            if (patched.equals(scriptContent)) {
                log.warn("快速注入修复：injectDetailPagePropsAndLoaders 未变更脚本内容");
                return false;
            }
            int idx = vueSource.indexOf(scriptContent);
            if (idx < 0) {
                log.warn("快速注入修复：在 vueSource 中找不到 script 块，跳过");
                return false;
            }
            String patchedVue = vueSource.substring(0, idx) + patched
                    + vueSource.substring(idx + scriptContent.length());
            source.setVueSource(patchedVue);
            sysLcDynamicPageService.saveSource(source);
            sseHelper.sendProgress(emitter, "info", "props/recordId/formMode 定义已注入，正在重新编译...");
            PagePublishDTO publishDTO = buildPublishDto(source);
            sysLcDynamicPageService.publishVersion(publishDTO);
            sseHelper.sendProgress(emitter, "info", "Vite 编译通过，修复完成！");
            return true;
        } catch (Exception e) {
            log.warn("快速注入修复异常，将回退至完整转换流程: {}", e.getMessage());
            return false;
        }
    }
}
