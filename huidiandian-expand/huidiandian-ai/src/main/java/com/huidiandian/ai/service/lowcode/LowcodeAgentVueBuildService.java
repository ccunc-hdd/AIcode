package com.huidiandian.ai.service.lowcode;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.huidiandian.ai.domain.vo.PromptReqVo;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentPromptFactory;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodeDataServiceHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeFieldMappingHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodePageContextHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodePromptContextInjector;
import com.huidiandian.ai.service.lowcode.helper.LowcodeSfcListPageBridge;
import com.huidiandian.ai.service.lowcode.helper.LowcodeSfcListPageParts;
import com.huidiandian.ai.service.lowcode.helper.LowcodeTabContextHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeBuildServiceClient;
import com.huidiandian.ai.service.lowcode.helper.LowcodeChartStatsJsonFilter;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueCodeAssembler;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueCodeValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueCustomScriptMerger;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueTextUtil;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;

/**
 * 低代码 Agent 步骤 5～7：Vue 合并、校验与 Vite 编译
 *
 * @author huidiandian
 */
@Service
public class LowcodeAgentVueBuildService {

    private static final Logger log = LoggerFactory.getLogger(LowcodeAgentVueBuildService.class);

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private IPromptService promptService;

    @Autowired
    private LowcodeAgentPromptFactory promptFactory;

    @Autowired
    private LowcodePageContextHelper pageContextHelper;

    @Autowired
    private LowcodeTabContextHelper tabContextHelper;

    @Autowired
    private LowcodeFieldMappingHelper fieldMappingHelper;

    @Autowired
    private LowcodeDataServiceHelper dataServiceHelper;

    @Autowired
    private LowcodeVueCodeAssembler vueCodeAssembler;

    @Autowired
    private LowcodeVueCodeValidator vueCodeValidator;

    @Autowired
    private LowcodeAgentScriptStepService scriptStepService;

    @Autowired
    private LowcodePromptContextInjector promptContextInjector;

    @Autowired
    private SysLcDynamicPageService sysLcDynamicPageService;

    @Autowired
    private LowcodeBuildServiceClient buildServiceClient;

    @Autowired
    private LowcodeVueCustomScriptMerger customScriptMerger;

    @Autowired
    private LowcodeSfcListPageBridge sfcListPageBridge;

    @Autowired
    private LowcodeAgentRetryPolicy retryPolicy;

    /**
     * @return true 表示编译成功；false 表示失败且已推送 error
     */
    public boolean run(LowcodeConversionContext ctx, String step11Result, String step12Result, String step21Result,
            String jsonText, List<SysLcDataService> services) {
        SysLcPageSource source = ctx.getSource();
        PromptReqVo step22Req = promptFactory.build(LowcodeAgentConstants.PROMPT_ID_AGENT_22, ctx.getVo());
        String step22PromptBase = promptService.prompt(step22Req);
        String chartStatsJson = LowcodeChartStatsJsonFilter.filterChartStatsServicesJson(jsonText);
        step22PromptBase = step22PromptBase.replace("{generated_base_script}", step21Result)
                .replace("{generated_json_config}", chartStatsJson);
        step22PromptBase = pageContextHelper.injectAnalysisResult(step22PromptBase, step11Result);
        String originalVueSource = source.getVueSource();
        String tabConversionHint = tabContextHelper.buildTabConversionHint(originalVueSource);
        if (StringUtils.isNotEmpty(tabConversionHint)) {
            sseHelper.sendProgress(ctx.getEmitter(), "info", "检测到多标签页结构，将逐页转换全部 el-tab-pane...");
        }
        step22PromptBase += tabContextHelper.buildChartTabHint(originalVueSource);
        String formPagePath = pageContextHelper.resolveFormPagePath(source);
        boolean usePcListGenerator = pageContextHelper.shouldUsePcListGenerator(source, originalVueSource);
        LowcodeSfcListPageParts pcListParts = usePcListGenerator ? sfcListPageBridge.generate(source, originalVueSource) : null;
        if (usePcListGenerator && pcListParts == null) {
            sseHelper.sendProgress(ctx.getEmitter(), "warning",
                    "标准左树右表列表页未能调用 pc-list-agent.js，回退 AI Template 生成路径");
            usePcListGenerator = false;
        } else if (usePcListGenerator) {
            sseHelper.sendProgress(ctx.getEmitter(), "info",
                    "检测到标准左树右表列表页，Template/Script 将由 sfc-generator/pc-list-agent.js 生成");
        }

        PromptReqVo step3Req = promptFactory.build(LowcodeAgentConstants.PROMPT_ID_AGENT_3, ctx.getVo());
        String step3PromptBase = promptService.prompt(step3Req);
        step3PromptBase = pageContextHelper.injectAnalysisResult(step3PromptBase, step11Result);
        step3PromptBase += tabConversionHint;
        Map<String, String> fieldMapping = fieldMappingHelper.parseFieldMappingFromAnalysis(step11Result);
        PagePublishDTO publishDTO = pageContextHelper.buildPublishDto(source);

        int vueRetry = 0;
        String vueErrorContext = "";
        int maxRetry = retryPolicy.getMaxRetry();
        boolean javaBindingRetry = false;
        boolean javaPlatformCrudRetry = false;
        int javaPatchRetryCount = 0;
        final int maxJavaPatchRetry = 3;
        String cachedStep22Result = null;
        String cachedStep3Result = null;
        String cachedMergedAiScript = null;

        while (vueRetry < maxRetry) {
            boolean skipAiThisRound = (javaBindingRetry || javaPlatformCrudRetry)
                    && cachedMergedAiScript != null;
            if (vueRetry == 0) {
                sseHelper.sendProgress(ctx.getEmitter(), "progress", "[5/7] 正在生成图表与统计数据服务 Script（其余由 sfc-generator 注入）...");
            } else if (skipAiThisRound) {
                sseHelper.sendProgress(ctx.getEmitter(), "warning",
                        "Script/Template 绑定修补重试 " + javaPatchRetryCount + "/" + maxJavaPatchRetry
                                + "（跳过 AI，仅 Java 合并层修补）...");
            } else {
                sseHelper.sendProgress(ctx.getEmitter(), "warning",
                        "Vue 代码校验/编译失败，正在进行第 " + vueRetry + " 次自动修复（调用 AI，约需 30-90 秒）...");
            }
            javaBindingRetry = false;
            javaPlatformCrudRetry = false;

            String step22Result;
            String mergedAiScript;
            if (skipAiThisRound) {
                step22Result = cachedStep22Result;
                mergedAiScript = cachedMergedAiScript;
            } else {
                step22Result = scriptStepService.generateAdvancedScript(step22PromptBase, vueRetry, vueErrorContext);
                mergedAiScript = customScriptMerger.assembleScriptInput(step21Result, step22Result, originalVueSource);
                cachedStep22Result = step22Result;
                cachedMergedAiScript = mergedAiScript;
            }
            sseHelper.sendProgress(ctx.getEmitter(), "script", mergedAiScript);

            String step3Result;
            if (usePcListGenerator) {
                step3Result = pcListParts.getTemplate();
                sseHelper.sendProgress(ctx.getEmitter(), "template", step3Result);
            } else if (skipAiThisRound && cachedStep3Result != null) {
                step3Result = cachedStep3Result;
            } else {
                sseHelper.sendProgress(ctx.getEmitter(), "progress", "[6/7] 正在重写 HTML 模板，实现动态数据绑定...");
                String step3Prompt = step3PromptBase + promptContextInjector.buildTemplateStepEnhancement(mergedAiScript);
                step3Result = scriptStepService.generateTemplate(step3Prompt, mergedAiScript, vueRetry,
                        vueErrorContext);
                cachedStep3Result = step3Result;
                sseHelper.sendProgress(ctx.getEmitter(), "template", step3Result);
            }

            int originalTabCount = LowcodeTabContextHelper.countTabPanes(originalVueSource);
            if (originalTabCount > 0 && vueRetry < maxRetry - 1) {
                int generatedTabCount = LowcodeTabContextHelper.countTabPanes(step3Result);
                if (generatedTabCount < originalTabCount) {
                    vueErrorContext = "生成的 Template 中只有 " + generatedTabCount + " 个 el-tab-pane，"
                            + "原始页面有 " + originalTabCount + " 个，部分标签页未转换。"
                            + "请输出全部 " + originalTabCount + " 个 el-tab-pane 的完整 Template，禁止省略任何标签页。";
                    vueRetry++;
                    log.warn("tabCount 跨步骤校验失败，重试次数: {}, 原始: {}, 生成: {}", vueRetry, originalTabCount,
                            generatedTabCount);
                    sseHelper.sendProgress(ctx.getEmitter(), "warning",
                            "检测到部分标签页未转换（" + generatedTabCount + "/" + originalTabCount + "），触发自动修复...");
                    continue;
                }
            }

            sseHelper.sendProgress(ctx.getEmitter(), "progress", "[7/7] 正在合并代码并进行 Vue 静态校验...");
            String finalVueCode;
            if (usePcListGenerator) {
                finalVueCode = vueCodeAssembler.assembleFromPcListSfc(pcListParts, mergedAiScript, formPagePath,
                        jsonText, services, step11Result, fieldMapping, source);
                if (StringUtils.isEmpty(finalVueCode)) {
                    vueErrorContext = "pc-list-agent.js 合并失败，请检查 build-service /generate-list-sfc";
                    vueRetry++;
                    usePcListGenerator = false;
                    pcListParts = null;
                    continue;
                }
            } else {
                String[] resolvedLayoutHolder = new String[1];
                finalVueCode = vueCodeAssembler.assembleFinalVueCode(step3Result, mergedAiScript, originalVueSource,
                        formPagePath, jsonText, services, step11Result, step12Result, fieldMapping, source,
                        ctx.getPageLayoutResult(), resolvedLayoutHolder);
                if (resolvedLayoutHolder[0] != null) {
                    ctx.setResolvedPageLayoutResult(resolvedLayoutHolder[0]);
                }
            }
            String resolvedLayout = ctx.getResolvedPageLayoutResult();
            finalVueCode = vueCodeAssembler.finalizeBindings(finalVueCode, source, originalVueSource, step11Result,
                    resolvedLayout);
            finalVueCode = vueCodeAssembler.finalSanitizeScript(finalVueCode, source, originalVueSource, step11Result);
            sseHelper.sendProgress(ctx.getEmitter(), "info", "代码合并完成，正在进行静态校验...");
            log.info("Vue 合并完成，源码长度 {} 字符，开始静态校验", finalVueCode.length());
            sseHelper.sendProgress(ctx.getEmitter(), "info", "正在核对 Script 中的数据服务引用...");
            String assembledScript = LowcodeVueTextUtil.extractVueBlock(finalVueCode, "script");
            List<String> unresolvedCodes = dataServiceHelper.filterResolvableServiceCodes(
                    dataServiceHelper.reconcileServicesFromScriptChecked(services, assembledScript, step12Result));
            sseHelper.sendProgress(ctx.getEmitter(), "info", "正在执行 Script/Template 绑定一致性检查...");
            if (!unresolvedCodes.isEmpty()) {
                String missMsg = "Script 引用了以下数据服务但未找到对应配置，请确认服务编码正确：" + unresolvedCodes;
                sseHelper.sendProgress(ctx.getEmitter(), "warning", missMsg);
                if (vueRetry == 0) {
                    vueErrorContext = missMsg;
                    vueRetry++;
                    sseHelper.sendProgress(ctx.getEmitter(), "warning", "检测到服务配置缺失，触发自动修复...");
                    continue;
                }
            }

            long validateStartedAt = System.currentTimeMillis();
            String staticValidation = vueCodeValidator.validateGeneratedVue(finalVueCode, services, fieldMapping,
                    source, originalVueSource);
            log.info("Vue 静态校验结束，耗时 {} ms，结果: {}", System.currentTimeMillis() - validateStartedAt,
                    LowcodeAgentConstants.VUE_VALIDATE_SUCCESS.equals(staticValidation) ? "通过" : staticValidation);
            if (!LowcodeAgentConstants.VUE_VALIDATE_SUCCESS.equals(staticValidation)) {
                boolean bindingError = staticValidation.contains("未声明绑定")
                        || staticValidation.contains("getUploadAction")
                        || staticValidation.contains("uploadHeaders");
                boolean platformCrudError = staticValidation.contains("平台 CRUD 注入失败")
                        || staticValidation.contains("平台标准 CRUD 契约未满足")
                        || staticValidation.contains("缺少 getDetail() 或 loadDetail()")
                        || staticValidation.contains("缺少 submitForm()")
                        || staticValidation.contains("重复声明 const");
                vueErrorContext = staticValidation;
                if (bindingError) {
                    vueErrorContext = staticValidation
                            + "（此类错误由平台 Script 合并注入引起，非 AI 图表/Template 产出；"
                            + "自动重试将优先走 Java 绑定修补，请勿手动让 AI 重写完整 Script）";
                } else if (platformCrudError) {
                    vueErrorContext = staticValidation
                            + "（平台 sfc-generator CRUD 注入问题，重试 AI 无法修复；请检查页面主表绑定与步骤 1.1 mapping_json.tableName）";
                }
                vueRetry++;
                log.warn("Vue 静态校验失败，重试次数: {}, 错误: {}", vueRetry, staticValidation);
                if (bindingError && javaPatchRetryCount < maxJavaPatchRetry) {
                    javaBindingRetry = true;
                    javaPatchRetryCount++;
                    sseHelper.sendProgress(ctx.getEmitter(), "warning",
                            "Script/Template 绑定未通过（平台合并层），正在 Java 修补后重试…");
                    continue;
                }
                if (platformCrudError) {
                    if (javaPatchRetryCount < maxJavaPatchRetry) {
                        javaPlatformCrudRetry = true;
                        javaPatchRetryCount++;
                        sseHelper.sendProgress(ctx.getEmitter(), "warning",
                                "平台 CRUD 注入未通过，正在 Java 层重试修补…");
                        continue;
                    }
                    log.error("平台 CRUD 注入连续失败，停止自纠错重试");
                    break;
                }
                sseHelper.sendProgress(ctx.getEmitter(), "warning", "Vue 静态校验未通过：" + staticValidation);
                continue;
            }

            String fieldMappingHint = vueCodeValidator.detectDataServiceFieldMismatchHint(finalVueCode, services,
                    fieldMapping);
            if (StringUtils.isNotEmpty(fieldMappingHint)) {
                log.info("表格列字段匹配提示（不触发纠错）: {}", fieldMappingHint);
                sseHelper.sendProgress(ctx.getEmitter(), "info",
                        "【提示】表格列与数据服务字段可能不匹配，请人工核对：" + fieldMappingHint);
            }

            sseHelper.sendProgress(ctx.getEmitter(), "info", "静态校验通过，正在进行 Vite 语法 dry-run...");
            String viteDryRun = buildServiceClient.validateVueSource(finalVueCode);
            if (!LowcodeBuildServiceClient.VALIDATE_SUCCESS.equals(viteDryRun)) {
                vueErrorContext = "Vite 语法 dry-run 失败：" + viteDryRun;
                vueRetry++;
                log.warn("Vite dry-run 失败，重试次数: {}, 错误: {}", vueRetry, vueErrorContext);
                sseHelper.sendProgress(ctx.getEmitter(), "warning", vueErrorContext);
                continue;
            }

            sseHelper.sendProgress(ctx.getEmitter(), "info",
                    "Vite 语法校验通过，正在完整编译（若并发繁忙最多排队 3 分钟）...");
            source.setVueSource(finalVueCode);
            sysLcDynamicPageService.saveSource(source);
            try {
                sysLcDynamicPageService.publishVersion(publishDTO);
                sseHelper.sendProgress(ctx.getEmitter(), "info", "Vite 编译构建通过！前端热重载已生效。");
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
        sseHelper.sendProgress(ctx.getEmitter(), "error",
                "Vue 代码自纠错尝试达到上限 (" + maxRetry + "次)，最后一次报错: " + vueErrorContext);
        sseHelper.completeEmitter(ctx.getEmitter());
        return false;
    }
}
