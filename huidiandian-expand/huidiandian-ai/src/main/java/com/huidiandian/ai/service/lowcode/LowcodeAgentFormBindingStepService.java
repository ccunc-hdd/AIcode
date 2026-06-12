package com.huidiandian.ai.service.lowcode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.huidiandian.ai.domain.vo.PromptReqVo;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentPromptFactory;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodePageLayoutCompiler;
import com.huidiandian.ai.service.lowcode.helper.LowcodePageLayoutDescriptor;
import com.huidiandian.ai.service.lowcode.helper.LowcodePageLayoutParser;
import com.huidiandian.ai.service.lowcode.helper.LowcodePageContextHelper;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 步骤 1.1b：AI 标记页面区域布局（表单字段 + 默认列表），组件由 sfc-generator 生成。
 */
@Service
public class LowcodeAgentFormBindingStepService {

    private static final Logger log = LoggerFactory.getLogger(LowcodeAgentFormBindingStepService.class);

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private IPromptService promptService;

    @Autowired
    private LowcodeAgentLlmClient agentLlmClient;

    @Autowired
    private LowcodeAgentPromptFactory promptFactory;

    @Autowired
    private LowcodePageContextHelper pageContextHelper;

    @Autowired
    private LowcodePageLayoutParser layoutParser;

    @Autowired
    private LowcodePageLayoutCompiler layoutCompiler;

    /**
     * @return 页面布局 JSON（&lt;page-layout&gt; 围栏）
     */
    public String run(LowcodeConversionContext ctx, String step11Result) {
        SysLcPageSource source = ctx.getSource();
        String vueSource = source != null ? source.getVueSource() : null;
        if (source == null || StringUtils.isEmpty(vueSource)) {
            return "";
        }
        boolean hasLayoutRegion = vueSource.contains("data-lc-type=\"form\"")
                || vueSource.contains("data-lc-type=\"table\"")
                || vueSource.contains("LC_DYNAMIC_START");
        if (!hasLayoutRegion) {
            log.info("页面无表单/列表布局区块，跳过 1.1b");
            return "";
        }

        sseHelper.sendProgress(ctx.getEmitter(), "progress",
                "[1.1b/7] 正在分析页面区域布局（表单字段标记 + 默认列表）...");

        PromptReqVo req = promptFactory.build(LowcodeAgentConstants.PROMPT_ID_AGENT_11B, ctx.getVo());
        String prompt = promptService.prompt(req);
        prompt = prompt.replace(LowcodeAgentConstants.STEP11_PLACEHOLDER_A, step11Result)
                .replace(LowcodeAgentConstants.STEP11_PLACEHOLDER_B, step11Result);
        prompt = pageContextHelper.injectAnalysisResult(prompt, step11Result);

        String result = agentLlmClient.generate("step-1.1b-page-layout",
                "你是页面布局分析专家。只输出 <page-layout> 围栏内 JSON。"
                        + "禁止 Vue/HTML。表单只标 columnName；列表只标 tableName + useDefault:true；"
                        + "子表（data-lc-var-prefix）须 listBlocks 条目含 subTable:true、varPrefix、parentKey。",
                prompt);

        LowcodePageLayoutDescriptor layout = layoutParser.parse(result);
        if (layout.getFormBlocks().isEmpty() && layout.getListBlocks().isEmpty()) {
            String defaultTable = source.getModelTableName();
            layout = layoutCompiler.deriveFromTemplate(vueSource, defaultTable);
            if (!layout.getFormBlocks().isEmpty() || !layout.getListBlocks().isEmpty()) {
                sseHelper.sendProgress(ctx.getEmitter(), "warning",
                        "AI 未输出有效布局 JSON，已从静态页 LC_DYNAMIC 标记自动推导。");
                result = wrapPageLayoutJson(layout);
            } else {
                sseHelper.sendProgress(ctx.getEmitter(), "warning", "未解析到页面布局，将沿用 Template 占位符。");
                return "";
            }
        } else {
            int formFields = layout.getFormBlocks().stream()
                    .mapToInt(b -> b.getFields().size()).sum();
            sseHelper.sendProgress(ctx.getEmitter(), "info",
                    "页面布局解析成功：表单字段 " + formFields + " 个，列表区块 "
                            + layout.getListBlocks().size() + " 个（组件由 sfc-generator 生成）。");
        }

        String defaultTable = source.getModelTableName();
        layoutCompiler.normalizeListBlockContracts(layout, vueSource, defaultTable);
        result = wrapPageLayoutJson(layout);

        sseHelper.sendProgress(ctx.getEmitter(), "page-layout", result);
        ctx.setPageLayoutResult(result);
        ctx.setFormBindingsResult(result);
        return result;
    }

    private String wrapPageLayoutJson(LowcodePageLayoutDescriptor layout) {
        return "<page-layout>\n" + JSON.toJSONString(
                java.util.Map.of("pageLayout", layout)) + "\n</page-layout>";
    }
}
