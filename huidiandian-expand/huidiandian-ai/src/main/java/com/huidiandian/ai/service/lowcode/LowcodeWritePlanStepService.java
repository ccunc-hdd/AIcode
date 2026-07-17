package com.huidiandian.ai.service.lowcode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.domain.vo.PromptReqVo;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentPromptFactory;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAnalysisValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeComponentDocHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodePageContextHelper;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 一键编写 W1：基于页面设计说明规划组件编排（不扫描已有 Vue）。
 */
@Service
public class LowcodeWritePlanStepService {

    private static final Logger log = LoggerFactory.getLogger(LowcodeWritePlanStepService.class);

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
    private LowcodeComponentDocHelper componentDocHelper;

    @Autowired
    private LowcodePageContextHelper pageContextHelper;

    /**
     * @return W1 编排结果（含 analysis + mapping_json）；失败返回 null
     */
    public String run(LowcodeConversionContext ctx) {
        SysLcPageSource source = ctx.getSource();
        if (source == null || StringUtils.isEmpty(source.getPageDescription())) {
            sseHelper.sendProgress(ctx.getEmitter(), "error", "页面设计说明为空，无法执行一键编写。请先填写需求方案。");
            sseHelper.completeEmitter(ctx.getEmitter());
            return null;
        }

        sseHelper.sendProgress(ctx.getEmitter(), "progress",
                ctx.nextStepLabel() + " 正在分析页面设计说明，规划低代码组件编排...");

        PromptReqVo req = promptFactory.build(LowcodeAgentConstants.PROMPT_ID_WRITE_W1, ctx.getVo(), source);
        String userPrompt = promptService.prompt(req);
        // 动态拼接 lc 自定义组件文档（来自 sys_lc_component 表管理）
        userPrompt = userPrompt.replace("{lc_component_docs}", componentDocHelper.getWritePipelineComponentDocs());

        String systemPrompt = "你是低代码页面编排专家。当前任务属于「AI一键编写 / 低代码一键编写」流水线，必须按 lc-* 组件编排，禁止按静态演示页（纯 el-table/假数据、不写自定义组件）规划。"
                + "仅依据页面设计说明与物理表结构规划 lc-* 组件组合方案。"
                + "禁止输出 Vue/HTML/SQL 代码。"
                + "必须在 <analysis> 后输出 <mapping_json>，含 pageType、layoutShell、layoutNotes、layoutZones、visualStyle、components、services、zoneTableMappings 字段。"
                + "需绑表分区必须输出 tableResolved/requiredFields/candidates/warnReason；附录 B 无匹配表时 tableResolved=false 且禁止用无关表顶替。"
                + "字段英文名必须逐字来自附录 B 白名单，禁止想象生成；部门字段须规划关联 sys_dept，级联/下拉/单选须规划关联 sys_category_tree 并写入 categoryTypes。"
                + "layoutNotes/layoutZones/visualStyle 必须从页面设计说明提取本页专属结构与视觉意图，禁止输出泛化模板描述。"
                + "每个 layoutZones/components/nativeBlocks 必须有稳定 slot（[a-z0-9_]+）与中文 label，供下游 LC_BLOCK 标注与页面优化识别。"
                + "若设计说明写明静态页面，仍须映射为等价 lc-* 实现。";
        if (source.getPageFunctionType() != null) {
            systemPrompt += "当前页面功能类型已确定为："
                    + pageContextHelper.resolvePageTypeLabel(source, "")
                    + "，mapping_json.pageType 必须与该类型一致（classic_list / master_detail / standalone_form / portal 之一）。";
        }

        int retry = 0;
        String lastError = "";
        while (retry <= retryPolicy.getMaxRetry()) {
            String result = agentLlmClient.generate("write-w1-plan", systemPrompt, userPrompt, retry);
            result = analysisValidator.ensureAnalysisWithMappingJson(result, source);
            result = analysisValidator.correctWritePageTypeFromMetadata(result, source);
            JSONObject mapping = analysisValidator.extractMappingJson(result);
            if (mapping == null) {
                lastError = "W1 未输出有效的 <mapping_json> 块";
                retry++;
                continue;
            }
            if (StringUtils.isEmpty(mapping.getString("pageType"))) {
                lastError = "mapping_json 缺少 pageType 字段";
                retry++;
                continue;
            }
            sseHelper.sendProgress(ctx.getEmitter(), "analysis", result);
            sseHelper.sendProgress(ctx.getEmitter(), "info", "页面编排方案生成成功，pageType="
                    + mapping.getString("pageType"));
            return result;
        }

        log.error("W1 编排失败: {}", lastError);
        sseHelper.sendProgress(ctx.getEmitter(), "error", "页面编排分析失败：" + lastError);
        sseHelper.completeEmitter(ctx.getEmitter());
        return null;
    }

    /**
     * 判断 W1 方案是否包含需要自定义 SQL 的 stats/chart 服务。
     */
    public boolean needsStatsChartSql(String w1Result) {
        JSONObject mapping = analysisValidator.extractMappingJson(w1Result);
        if (mapping == null) {
            return false;
        }
        JSONArray services = mapping.getJSONArray("services");
        return services != null && !services.isEmpty();
    }
}
