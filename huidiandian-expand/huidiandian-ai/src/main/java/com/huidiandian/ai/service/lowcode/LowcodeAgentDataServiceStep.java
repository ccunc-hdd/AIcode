package com.huidiandian.ai.service.lowcode;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.huidiandian.ai.domain.vo.PromptReqVo;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentPromptFactory;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodeDataServiceHelper;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizeDataServicePersister;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizeDataServicePersister.DraftSaveResult;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 低代码 Agent 数据服务 JSON 生成与草稿持久化。
 * <p>
 * 生成阶段只写 {@code sys_lc_data_service_draft}；正式表由
 * {@link LowcodeWriteFinalCommitService} 在流水线门禁全部通过后随 Vue 一起提交。
 *
 * @author huidiandian
 */
@Service
public class LowcodeAgentDataServiceStep {

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private LowcodeDataServiceHelper dataServiceHelper;

    @Autowired
    private IPromptService promptService;

    @Autowired
    private LowcodeAgentLlmClient agentLlmClient;

    @Autowired
    private LowcodeAgentPromptFactory promptFactory;

    @Autowired
    private PageOptimizeDataServicePersister draftPersister;

    public List<SysLcDataService> run(LowcodeConversionContext ctx, String step12Result) {
        return run(ctx, step12Result, null);
    }

    public List<SysLcDataService> run(LowcodeConversionContext ctx, String step12Result, String progressLabelOverride) {
        String label = (progressLabelOverride != null && !progressLabelOverride.isEmpty())
                ? progressLabelOverride
                : ctx.nextStepLabel();
        sseHelper.sendProgress(ctx.getEmitter(), "progress", label + " 正在生成数据服务 JSON 配置...");

        List<SysLcDataService> services = dataServiceHelper.buildDataServicesFromSqlDesign(step12Result);
        if (!services.isEmpty()) {
            sseHelper.sendProgress(ctx.getEmitter(), "json", JSON.toJSONString(services));
            sseHelper.sendProgress(ctx.getEmitter(), "info",
                    "已从 SQL 设计结果直接解析 " + services.size() + " 个数据服务配置（规则化主路径）。");
            return services;
        }

        sseHelper.sendProgress(ctx.getEmitter(), "info", "规则化解析无结果，降级调用 LLM 生成数据服务 JSON...");
        PromptReqVo step13Req = promptFactory.build(LowcodeAgentConstants.PROMPT_ID_DATA_SERVICE_JSON, ctx.getVo(), ctx.getSource());
        String step13Prompt = promptService.prompt(step13Req);
        step13Prompt = step13Prompt.replace("[此处粘贴阶段1.2生成的SQL设计结果]", step12Result)
                .replace("[请在此处粘贴阶段1.2生成的SQL设计结果]", step12Result);

        String step13Result = agentLlmClient.generate("step-1.3-data-service-json",
                "你是一个 JSON 数据解析器。请只输出可被 JSON.parse 解析的纯 JSON 数组，禁止包含 markdown 围栏或其它说明文字。若无需数据服务请输出 []。",
                step13Prompt);

        String jsonText = step13Result.replaceAll("(?i)```(json)?", "").replace("```", "").trim();
        services = dataServiceHelper.parseDataServiceJson(jsonText);

        if (services.isEmpty()) {
            sseHelper.sendProgress(ctx.getEmitter(), "json", "[]");
            sseHelper.sendProgress(ctx.getEmitter(), "info", "该页面无需注册自定义数据服务。");
        } else {
            sseHelper.sendProgress(ctx.getEmitter(), "json", JSON.toJSONString(services));
            sseHelper.sendProgress(ctx.getEmitter(), "info",
                    "数据服务 JSON 配置生成成功（LLM 兜底），共解析出 " + services.size() + " 个数据服务。");
        }
        return services;
    }

    /**
     * 将内存中的数据服务写入草稿表（不写正式表）。
     * <p>
     * 纯增量：正式表已存在的 code 跳过；同 batch(=sessionId)+code pending 幂等 upsert。
     *
     * @return 成功写入草稿条数
     */
    public int saveDrafts(LowcodeConversionContext ctx, List<SysLcDataService> services) {
        SysLcPageSource source = ctx.getSource();
        if (services == null || services.isEmpty()) {
            sseHelper.sendProgress(ctx.getEmitter(), "info", "无需写入数据服务草稿。");
            return 0;
        }
        if (source == null || source.getId() == null || StringUtils.isEmpty(ctx.getSessionId())) {
            throw new ServiceException("缺少 pageId/sessionId，无法写入数据服务草稿");
        }
        sseHelper.sendProgress(ctx.getEmitter(), "progress", "正在将数据服务写入草稿（不写正式表）...");

        for (SysLcDataService service : services) {
            if (service == null || StringUtils.isEmpty(service.getCode())) {
                continue;
            }
            service.setName(dataServiceHelper.resolveChineseServiceName(service.getCode(), service.getName()));
        }

        String username = source.getCreateBy() != null ? source.getCreateBy() : "admin";
        // 一键编写显式 batchId = sessionId
        String batchId = ctx.getSessionId();
        DraftSaveResult result = draftPersister.saveDraftsFromServicesWithResult(
                services, ctx.getSessionId(), source.getId(), batchId,
                username, true, msg -> sseHelper.sendProgress(ctx.getEmitter(), "info", msg));
        int saved = result.getSavedCount();
        if (!result.isComplete()) {
            throw new ServiceException("本轮数据服务草稿未完整写入，拒绝继续生成页面");
        }
        if (result.isAllSkippedExisting()) {
            sseHelper.sendProgress(ctx.getEmitter(), "info",
                    "本轮数据服务均已存在于正式表，按纯增量语义无需写入草稿。");
            return 0;
        }
        sseHelper.sendProgress(ctx.getEmitter(), "info",
                "数据服务草稿写入完成：pending " + saved + " 个（同 batch 重试幂等覆盖）。");
        return saved;
    }

    /**
     * 流水线失败、取消或提交异常时将 pending 标记 rejected，保留历史、不写正式表。
     */
    public void discardDrafts(LowcodeConversionContext ctx) {
        if (ctx == null || ctx.getSource() == null || ctx.getSource().getId() == null
                || StringUtils.isEmpty(ctx.getSessionId())) {
            return;
        }
        try {
            int discarded = draftPersister.rejectDrafts(
                    ctx.getSessionId(), ctx.getSource().getId(), ctx.getSessionId());
            if (discarded > 0) {
                sseHelper.sendProgress(ctx.getEmitter(), "info",
                        "已标记 rejected 数据服务草稿 " + discarded + " 条（未写入正式表）。");
            }
        } catch (Exception ex) {
            sseHelper.sendProgress(ctx.getEmitter(), "warning",
                    "清理数据服务草稿失败（正式表未写入）: " + ex.getMessage());
        }
    }
}
