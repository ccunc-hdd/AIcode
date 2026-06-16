package com.huidiandian.ai.service.lowcode;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.domain.vo.PromptReqVo;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentPromptFactory;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAnalysisValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeBuildServiceClient;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodeFieldMappingHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodePageContextHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueCodeValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeVueTextUtil;
import com.huidiandian.ai.service.lowcode.helper.LowcodeWritePromptAssembler;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;

/**
 * 一键编写 W3：生成 lc-* 原生 Vue 页面并校验编译（不合并/不替换旧页面）。
 */
@Service
public class LowcodeWriteVueBuildService {

    private static final Logger log = LoggerFactory.getLogger(LowcodeWriteVueBuildService.class);

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private IPromptService promptService;

    @Autowired
    private LowcodeAgentLlmClient agentLlmClient;

    @Autowired
    private LowcodeAgentRetryPolicy retryPolicy;

    @Autowired
    private LowcodeAgentPromptFactory promptFactory;

    @Autowired
    private LowcodeAnalysisValidator analysisValidator;

    @Autowired
    private LowcodeWritePromptAssembler writePromptAssembler;

    @Autowired
    private LowcodePageContextHelper pageContextHelper;

    @Autowired
    private LowcodeVueCodeValidator vueCodeValidator;

    @Autowired
    private LowcodeFieldMappingHelper fieldMappingHelper;

    @Autowired
    private LowcodeBuildServiceClient buildServiceClient;

    @Autowired
    private SysLcDynamicPageService sysLcDynamicPageService;

    /**
     * @return 是否成功
     */
    public boolean run(LowcodeConversionContext ctx, String w1Result, List<SysLcDataService> services) {
        SysLcPageSource source = ctx.getSource();
        JSONObject mapping = analysisValidator.extractMappingJson(w1Result);
        String jsonText = services == null || services.isEmpty() ? "[]" : JSON.toJSONString(services);

        PromptReqVo req = promptFactory.build(LowcodeAgentConstants.PROMPT_ID_WRITE_W3, ctx.getVo(), source);
        String basePrompt = promptService.prompt(req);
        basePrompt = basePrompt.replace(LowcodeAgentConstants.WRITE_W1_PLACEHOLDER, w1Result)
                .replace("{generated_json_config}", jsonText);
        String userPrompt = writePromptAssembler.assembleVuePrompt(basePrompt, mapping);

        sseHelper.sendProgress(ctx.getEmitter(), "progress",
                ctx.nextStepLabel() + " 正在生成低代码组件原生 Vue 页面...");

        String systemPrompt = "你是 Vue 3 低代码页面专家。直接生成布局壳 + lc-list/lc-form/lc-stats/lc-chart 组合页面。"
                + "禁止 Mock 数据区 el-table/el-input。禁止参考任何已有 Vue 源码。"
                + "输出完整 .vue 单文件，不要 Markdown。";

        Map<String, String> fieldMapping = fieldMappingHelper.parseFieldMapping(w1Result);
        int retry = 0;
        String lastError = "";
        while (retry <= retryPolicy.getMaxRetry()) {
            String prompt = userPrompt;
            if (StringUtils.isNotEmpty(lastError)) {
                prompt += "\n\n【上次生成未通过校验，请修正】\n" + lastError;
            }
            String raw = agentLlmClient.generate("write-w3-vue", systemPrompt, prompt, retry);
            String vueCode = LowcodeVueTextUtil.cleanCodeBlock(raw);
            if (StringUtils.isEmpty(vueCode) || !vueCode.toLowerCase().contains("<template")) {
                lastError = "未返回有效 Vue 组件";
                retry++;
                continue;
            }

            String staticError = vueCodeValidator.validateGeneratedVue(vueCode, services, fieldMapping, source, "");
            if (!LowcodeAgentConstants.VUE_VALIDATE_SUCCESS.equals(staticError)) {
                lastError = staticError;
                retry++;
                sseHelper.sendProgress(ctx.getEmitter(), "warning", "Vue 静态校验未通过，正在重试...");
                continue;
            }

            sseHelper.sendProgress(ctx.getEmitter(), "info", "静态校验通过，正在进行 Vite dry-run...");
            String viteResult = buildServiceClient.validateVueSource(vueCode);
            if (!LowcodeBuildServiceClient.VALIDATE_SUCCESS.equals(viteResult)) {
                lastError = "Vite dry-run 失败：" + viteResult;
                retry++;
                continue;
            }

            source.setVueSource(vueCode);
            sysLcDynamicPageService.saveSource(source);
            sseHelper.sendProgress(ctx.getEmitter(), "dynamicPage", vueCode);

            PagePublishDTO publishDTO = pageContextHelper.buildPublishDto(source);
            try {
                sysLcDynamicPageService.publishVersion(publishDTO);
                sseHelper.sendProgress(ctx.getEmitter(), "info", "Vite 编译构建通过！");
                return true;
            } catch (ServiceException se) {
                lastError = "Vite 编译失败：" + se.getMessage();
                retry++;
            } catch (Exception ex) {
                lastError = "Vite 编译失败：" + ex.getMessage();
                retry++;
            }
        }

        log.error("W3 Vue 生成失败: {}", lastError);
        sseHelper.sendProgress(ctx.getEmitter(), "error", "Vue 页面生成失败：" + lastError);
        sseHelper.completeEmitter(ctx.getEmitter());
        return false;
    }
}
