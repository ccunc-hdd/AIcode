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
import com.huidiandian.ai.service.lowcode.helper.LowcodePageFieldHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodePageContextHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodePromptContextInjector;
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
    private LowcodePageFieldHelper pageFieldHelper;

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
    private LowcodeAgentRetryPolicy retryPolicy;

    /**
     * @return true 表示编译成功；false 表示失败且已推送 error
     */
    public boolean run(LowcodeConversionContext ctx, String step11Result, String step12Result, String step21Result,
            String jsonText, List<SysLcDataService> services) {
        SysLcPageSource source = ctx.getSource();
        PromptReqVo step22Req = promptFactory.build(LowcodeAgentConstants.PROMPT_ID_AGENT_22, ctx.getVo(), ctx.getSource());
        String step22PromptBase = promptService.prompt(step22Req);
        String chartStatsJson = LowcodeChartStatsJsonFilter.filterChartStatsServicesJson(jsonText);
        step22PromptBase = step22PromptBase.replace("{generated_base_script}", step21Result)
                .replace("{generated_json_config}", chartStatsJson);
        String originalVueSource = source.getVueSource();
        step22PromptBase = pageContextHelper.injectAnalysisResult(step22PromptBase, step11Result);
        step22PromptBase = pageFieldHelper.enhanceStep22PromptForChartStats(
                step22PromptBase, services, source, originalVueSource);
        String tabConversionHint = tabContextHelper.buildTabConversionHint(originalVueSource);
        if (StringUtils.isNotEmpty(tabConversionHint)) {
            sseHelper.sendProgress(ctx.getEmitter(), "info", "检测到多标签页结构，将逐页转换全部 el-tab-pane...");
        }
        step22PromptBase += tabContextHelper.buildChartTabHint(originalVueSource);
        String formPagePath = pageContextHelper.resolveFormPagePath(source);

        PromptReqVo step3Req = promptFactory.build(LowcodeAgentConstants.PROMPT_ID_AGENT_3, ctx.getVo(), ctx.getSource());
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
        boolean javaFormReactiveRetry = false;
        int javaPatchRetryCount = 0;
        final int maxJavaPatchRetry = 3;
        String cachedStep22Result = null;
        String cachedStep3Result = null;
        String cachedMergedAiScript = null;
        // 步骤 6/7、7/N 的标签在首轮当 nextStepLabel 回就缓存，再次重试时直接复用，避免计数器多次递增
        String step6Label = null;
        String step7Label = null;

        while (vueRetry < maxRetry) {
            boolean abortConversion = false;
            boolean skipAiThisRound = (javaBindingRetry || javaPlatformCrudRetry || javaFormReactiveRetry)
                    && cachedMergedAiScript != null;
            if (vueRetry == 0) {
                sseHelper.sendProgress(ctx.getEmitter(), "progress", ctx.nextStepLabel() + " 正在生成图表与统计数据服务 Script（其余由 sfc-generator 注入）...");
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
            javaFormReactiveRetry = false;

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
            if (skipAiThisRound && cachedStep3Result != null) {
                step3Result = cachedStep3Result;
            } else {
                if (step6Label == null) {
                    step6Label = ctx.nextStepLabel();
                }
                String step3Prompt = step3PromptBase + promptContextInjector.buildTemplateStepEnhancement(mergedAiScript);
                if (StringUtils.isNotEmpty(ctx.getSqlAliasCoverageError())) {
                    step3Prompt += "\n\n【系统提醒：以下 el-table-column 的 prop 需要根据 SQL 的 SELECT 别名进行对应修改，以满足数据对齐要求】\n"
                            + ctx.getSqlAliasCoverageError() + "\n请在重写 HTML 模板时，务必将对应的 el-table-column 的 prop 属性改为 SQL 对应的字段名或别名（支持驼峰命名转换）。\n";
                }
                step3Result = scriptStepService.generateTemplate(step3Prompt, mergedAiScript, vueRetry,
                        vueErrorContext);
                cachedStep3Result = step3Result;
                sseHelper.sendProgress(ctx.getEmitter(), "template", step3Result);
            }

            int originalTabCount = LowcodeTabContextHelper.countTabPanes(originalVueSource);
            if (originalTabCount > 0 && vueRetry < maxRetry - 1) {
                int generatedTabCount = LowcodeTabContextHelper.countTabPanes(step3Result);
                
                boolean hasCustomTabs = LowcodeTabContextHelper.hasCustomTabLayout(originalVueSource);
                String customTabClass = LowcodeTabContextHelper.getCustomTabLayoutClass(originalVueSource);
                boolean generatedHasCustomTabs = customTabClass != null && step3Result.contains(customTabClass);
                
                if (hasCustomTabs && !generatedHasCustomTabs) {
                    vueErrorContext = "原始页面使用了自定义标签切换布局（外层容器 class=\"" + customTabClass + "\"），但生成的 Template 中未保留该结构，反而被替换为 el-tabs。"
                            + "请原样保留原始标签切换结构（包括 " + customTabClass + " 及其内部子项），仅将内部内容替换为低代码组件，禁止替换为 el-tabs。";
                    vueRetry++;
                    log.warn("自定义标签切换布局校验失败，重试次数: {}, 容器class: {}", vueRetry, customTabClass);
                    sseHelper.sendProgress(ctx.getEmitter(), "warning",
                            "检测到自定义标签切换布局被错误替换为 el-tabs，触发自动修复...");
                    continue;
                }
                
                if (!hasCustomTabs && generatedTabCount < originalTabCount) {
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

            if (step7Label == null) {
                step7Label = ctx.nextStepLabel();
            }
            sseHelper.sendProgress(ctx.getEmitter(), "progress", step7Label + " 正在合并代码并进行 Vue 静态校验...");
            String finalVueCode;
            String[] resolvedLayoutHolder = new String[1];
            finalVueCode = vueCodeAssembler.assembleFinalVueCode(step3Result, mergedAiScript, originalVueSource,
                    formPagePath, jsonText, services, step11Result, step12Result, fieldMapping, source,
                    ctx.getPageLayoutResult(), resolvedLayoutHolder);
            if (resolvedLayoutHolder[0] != null) {
                ctx.setResolvedPageLayoutResult(resolvedLayoutHolder[0]);
            }
            String resolvedLayout = ctx.getResolvedPageLayoutResult();
            finalVueCode = vueCodeAssembler.finalizeBindings(finalVueCode, source, originalVueSource, step11Result,
                    resolvedLayout, services, ctx.getVo());
            finalVueCode = vueCodeAssembler.finalSanitizeScript(finalVueCode, source, originalVueSource, step11Result);
            sseHelper.sendProgress(ctx.getEmitter(), "info", "代码合并完成，正在进行静态校验...");
            log.info("Vue 合并完成，源码长度 {} 字符，开始静态校验", finalVueCode.length());

            String candidateVue = finalVueCode;
            boolean compileRepairAttempted = false;
            boolean published = false;
            int innerValidateAttempts = 0;
            final int maxInnerValidateAttempts = 20;

            validateAndPublish:
            while (true) {
                innerValidateAttempts++;
                if (innerValidateAttempts > maxInnerValidateAttempts) {
                    log.error("Vue 内层校验循环超过 {} 次，强制退出到外层重试", maxInnerValidateAttempts);
                    vueRetry++;
                    break validateAndPublish;
                }
                sseHelper.sendProgress(ctx.getEmitter(), "info", "正在核对 Script 中的数据服务引用...");
                String assembledScript = LowcodeVueTextUtil.extractVueBlock(candidateVue, "script");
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
                String staticValidation = vueCodeValidator.validateGeneratedVue(candidateVue, services, fieldMapping,
                        source, originalVueSource);
                log.info("Vue 静态校验结束，耗时 {} ms，结果: {}", System.currentTimeMillis() - validateStartedAt,
                        LowcodeAgentConstants.VUE_VALIDATE_SUCCESS.equals(staticValidation) ? "通过" : staticValidation);
                if (!LowcodeAgentConstants.VUE_VALIDATE_SUCCESS.equals(staticValidation)) {
                    boolean bindingError = staticValidation.contains("未声明")
                            || staticValidation.contains("getUploadAction")
                            || staticValidation.contains("uploadHeaders");
                    boolean platformCrudError = staticValidation.contains("平台 CRUD 注入失败")
                            || staticValidation.contains("平台标准 CRUD 契约未满足")
                            || staticValidation.contains("缺少 getDetail() 或 loadDetail()")
                            || staticValidation.contains("缺少 submitForm()")
                            || staticValidation.contains("重复声明 const");
                    boolean formReactiveError = staticValidation.contains("form reactive")
                            || staticValidation.contains("reactive 对象字面量内误写入 const")
                            || staticValidation.contains("reactive 未闭合且对象内存在 const")
                            || staticValidation.contains("孤立的对象字段");
                    vueErrorContext = staticValidation;
                    if (bindingError) {
                        vueErrorContext = staticValidation
                                + "（此类错误由平台 Script 合并注入引起，非 AI 图表/Template 产出；"
                                + "自动重试将优先走 Java 绑定修补，请勿手动让 AI 重写完整 Script）";
                    } else if (platformCrudError) {
                        vueErrorContext = staticValidation
                                + "（平台 sfc-generator CRUD 注入问题，重试 AI 无法修复；请检查页面主表绑定与步骤 1.1 mapping_json.tableName）";
                    } else if (formReactiveError) {
                        vueErrorContext = staticValidation
                                + "（reactive 合并语法错误由 Script 合并层修补，重试将跳过 AI 仅走 Java 清理）";
                    }
                    log.warn("Vue 静态校验失败，重试次数: {}, 错误: {}", vueRetry, staticValidation);
                    if (bindingError || formReactiveError) {
                        String patched = vueCodeAssembler.finalSanitizeScript(candidateVue, source,
                                originalVueSource, step11Result);
                        if (!patched.equals(candidateVue)) {
                            candidateVue = patched;
                            log.info("静态校验失败，已就地 Java 修补 Script，重新校验");
                            sseHelper.sendProgress(ctx.getEmitter(), "info", "已就地修补 Script 绑定，重新校验…");
                            continue validateAndPublish;
                        }
                        if (formReactiveError) {
                            String forced = forceRepairReactiveMergeSyntax(candidateVue);
                            if (!forced.equals(candidateVue)) {
                                candidateVue = forced;
                                log.info("form/queryParams reactive 强制 Java 修补，重新校验");
                                sseHelper.sendProgress(ctx.getEmitter(), "info",
                                        "已强制修补 queryParams/form reactive 语法，重新校验…");
                                continue validateAndPublish;
                            }
                        }
                    }
                    if (bindingError && javaPatchRetryCount < maxJavaPatchRetry) {
                        javaBindingRetry = true;
                        javaPatchRetryCount++;
                        sseHelper.sendProgress(ctx.getEmitter(), "warning",
                                "Script/Template 绑定未通过（平台合并层），正在 Java 修补后重试…");
                        break validateAndPublish;
                    }
                    if (formReactiveError && javaPatchRetryCount < maxJavaPatchRetry) {
                        javaFormReactiveRetry = true;
                        javaPatchRetryCount++;
                        sseHelper.sendProgress(ctx.getEmitter(), "warning",
                                "form reactive 合并语法未通过，正在 Java 层清理后重试…");
                        break validateAndPublish;
                    }
                    if (platformCrudError) {
                        if (javaPatchRetryCount < maxJavaPatchRetry) {
                            javaPlatformCrudRetry = true;
                            javaPatchRetryCount++;
                            sseHelper.sendProgress(ctx.getEmitter(), "warning",
                                    "平台 CRUD 注入未通过，正在 Java 层重试修补…");
                            break validateAndPublish;
                        }
                        log.error("平台 CRUD 注入连续失败，停止自纠错重试");
                        abortConversion = true;
                        break validateAndPublish;
                    }
                    if (!compileRepairAttempted
                            && LowcodeAgentScriptStepService.isCompileOrSyntaxError(staticValidation)) {
                        String repaired = attemptAiVueRepair(candidateVue, staticValidation, vueRetry, source,
                                originalVueSource, step11Result, resolvedLayout, ctx);
                        if (repaired != null) {
                            candidateVue = repaired;
                            compileRepairAttempted = true;
                            continue validateAndPublish;
                        }
                    }
                    vueRetry++;
                    sseHelper.sendProgress(ctx.getEmitter(), "warning", "Vue 静态校验未通过：" + staticValidation);
                    break validateAndPublish;
                }

                String fieldMappingHint = vueCodeValidator.detectDataServiceFieldMismatchHint(candidateVue, services,
                        fieldMapping);
                if (StringUtils.isNotEmpty(fieldMappingHint)) {
                    log.info("表格列字段匹配提示（不触发纠错）: {}", fieldMappingHint);
                    sseHelper.sendProgress(ctx.getEmitter(), "info",
                            "【提示】表格列与数据服务字段可能不匹配，请人工核对：" + fieldMappingHint);
                }

                sseHelper.sendProgress(ctx.getEmitter(), "info", "静态校验通过，正在进行 Vite 语法 dry-run...");
                String viteDryRun = buildServiceClient.validateVueSource(candidateVue);
                if (!LowcodeBuildServiceClient.VALIDATE_SUCCESS.equals(viteDryRun)) {
                    vueErrorContext = "Vite 语法 dry-run 失败：" + viteDryRun;
                    log.warn("Vite dry-run 失败，重试次数: {}, 错误: {}", vueRetry, vueErrorContext);
                    String assembledForRepair = LowcodeVueTextUtil.extractVueBlock(candidateVue, "script");
                    String repairedScript = LowcodeVueTextUtil.sanitizeFormReactiveMergeSyntax(assembledForRepair);
                    if (!repairedScript.equals(assembledForRepair)) {
                        String templatePart = LowcodeVueTextUtil.extractVueBlock(candidateVue, "template");
                        String stylePart = LowcodeVueTextUtil.extractStyleBlock(candidateVue);
                        candidateVue = "<template>\n" + templatePart + "\n</template>\n\n<script setup>\n"
                                + repairedScript + "\n</script>"
                                + (StringUtils.isNotEmpty(stylePart) ? "\n\n" + stylePart : "");
                        log.info("Vite dry-run 前已 Java 修补孤立对象字段行，重新校验");
                        continue validateAndPublish;
                    }
                    if (!compileRepairAttempted
                            && LowcodeAgentScriptStepService.isCompileOrSyntaxError(vueErrorContext)) {
                        String repaired = attemptAiVueRepair(candidateVue, vueErrorContext, vueRetry, source,
                                originalVueSource, step11Result, resolvedLayout, ctx);
                        if (repaired != null) {
                            candidateVue = repaired;
                            compileRepairAttempted = true;
                            continue validateAndPublish;
                        }
                    }
                    vueRetry++;
                    sseHelper.sendProgress(ctx.getEmitter(), "warning", vueErrorContext);
                    break validateAndPublish;
                }

                sseHelper.sendProgress(ctx.getEmitter(), "info",
                        "Vite 语法校验通过，正在完整编译（若并发繁忙最多排队 3 分钟）...");
                source.setVueSource(candidateVue);
                sysLcDynamicPageService.saveSource(source);
                try {
                    sysLcDynamicPageService.publishVersion(publishDTO);
                    sseHelper.sendProgress(ctx.getEmitter(), "info", "Vite 编译构建通过！前端热重载已生效。");
                    published = true;
                    break validateAndPublish;
                } catch (ServiceException se) {
                    vueErrorContext = "Vite 编译构建失败：" + se.getMessage();
                    log.warn("Vue 编译自纠错失败，重试次数: {}, 错误: {}", vueRetry, vueErrorContext);
                    if (!compileRepairAttempted
                            && LowcodeAgentScriptStepService.isCompileOrSyntaxError(vueErrorContext)) {
                        String repaired = attemptAiVueRepair(candidateVue, vueErrorContext, vueRetry, source,
                                originalVueSource, step11Result, resolvedLayout, ctx);
                        if (repaired != null) {
                            candidateVue = repaired;
                            compileRepairAttempted = true;
                            continue validateAndPublish;
                        }
                    }
                    vueRetry++;
                    break validateAndPublish;
                } catch (Exception ex) {
                    vueErrorContext = "Vite 编译构建失败：" + ex.getMessage();
                    log.warn("Vue 编译自纠错失败，重试次数: {}, 错误: {}", vueRetry, vueErrorContext);
                    if (!compileRepairAttempted
                            && LowcodeAgentScriptStepService.isCompileOrSyntaxError(vueErrorContext)) {
                        String repaired = attemptAiVueRepair(candidateVue, vueErrorContext, vueRetry, source,
                                originalVueSource, step11Result, resolvedLayout, ctx);
                        if (repaired != null) {
                            candidateVue = repaired;
                            compileRepairAttempted = true;
                            continue validateAndPublish;
                        }
                    }
                    vueRetry++;
                    break validateAndPublish;
                }
            }

            if (published) {
                return true;
            }
            if (abortConversion) {
                break;
            }
        }

        source.setVueSource(originalVueSource);
        sysLcDynamicPageService.saveSource(source);
        sseHelper.sendProgress(ctx.getEmitter(), "error",
                "Vue 代码自纠错尝试达到上限 (" + maxRetry + "次)，最后一次报错: " + vueErrorContext);
        sseHelper.completeEmitter(ctx.getEmitter());
        return false;
    }

    /**
     * 将编译报错与完整页面提交 AI 修复，并重新走 finalize/sanitize。
     */
    private String attemptAiVueRepair(String vueSource, String errorMessage, int attempt, SysLcPageSource source,
            String originalVueSource, String step11Result, String resolvedLayout, LowcodeConversionContext ctx) {
        sseHelper.sendProgress(ctx.getEmitter(), "warning",
                "检测到编译/语法错误，正在将报错与完整页面源码提交 AI 修复（约需 30-90 秒）...");
        log.info("开始 AI 页面编译修复，attempt={}, errorPreview={}", attempt,
                errorMessage != null && errorMessage.length() > 200 ? errorMessage.substring(0, 200) : errorMessage);
        String raw = scriptStepService.repairVueSource(vueSource, errorMessage, attempt);
        String normalized = scriptStepService.normalizeRepairedVueOutput(raw);
        if (normalized == null) {
            log.warn("AI 页面修复输出无效，无法解析为完整 .vue");
            sseHelper.sendProgress(ctx.getEmitter(), "warning", "AI 页面修复未返回有效 .vue，将回退常规重试");
            return null;
        }
        normalized = vueCodeAssembler.finalizeBindings(normalized, source, originalVueSource, step11Result,
                resolvedLayout);
        normalized = vueCodeAssembler.finalSanitizeScript(normalized, source, originalVueSource, step11Result);
        sseHelper.sendProgress(ctx.getEmitter(), "info", "AI 页面修复完成，重新进行静态校验与 Vite dry-run...");
        log.info("AI 页面修复完成，修复后源码长度 {} 字符", normalized.length());
        return normalized;
    }

    /**
     * finalSanitizeScript 未产生 diff 时的兜底：强制剥离畸形 reactive 并重建 queryParams。
     */
    private String forceRepairReactiveMergeSyntax(String vueCode) {
        if (StringUtils.isEmpty(vueCode)) {
            return vueCode;
        }
        String template = LowcodeVueTextUtil.extractVueBlock(vueCode, "template");
        String script = LowcodeVueTextUtil.extractVueBlock(vueCode, "script");
        if (StringUtils.isEmpty(script)) {
            return vueCode;
        }
        script = LowcodeVueTextUtil.removeIncompleteReactiveDeclaration(script, "queryParams");
        script = LowcodeVueTextUtil.removeIncompleteReactiveDeclaration(script, "form");
        script = LowcodeVueTextUtil.sanitizeFormReactiveMergeSyntax(script);
        script = LowcodeVueTextUtil.finalizeQueryParamsBinding(script, template);
        String style = LowcodeVueTextUtil.extractStyleBlock(vueCode);
        String finalTemplate = "<template>\n" + template + "\n</template>";
        String finalScript = "<script setup>\n" + script + "\n</script>";
        return finalTemplate + "\n\n" + finalScript + (StringUtils.isNotEmpty(style) ? "\n\n" + style : "");
    }
}
