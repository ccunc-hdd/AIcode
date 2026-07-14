package com.huidiandian.ai.service.lowcode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.domain.vo.PromptReqVo;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentPromptFactory;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodeDataServiceHelper;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.ISysLcDataServiceService;

/**
 * 低代码 Agent 数据服务 JSON 生成与持久化。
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
    private ISysLcDataServiceService sysLcDataServiceService;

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
     * 纯增量落库：不删不替；code 已存在则跳过；仅 insert 新服务。
     */
    public void persist(LowcodeConversionContext ctx, List<SysLcDataService> services) {
        SysLcPageSource source = ctx.getSource();
        if (services == null || services.isEmpty()) {
            sseHelper.sendProgress(ctx.getEmitter(), "info", "无需新增数据服务。");
            sseHelper.sendProgress(ctx.getEmitter(), "dataServiceSaved", "0");
            return;
        }
        sseHelper.sendProgress(ctx.getEmitter(), "progress", "正在增量注册自定义数据服务...");

        Map<String, SysLcDataService> uniqueByCode = new LinkedHashMap<>();
        for (SysLcDataService service : services) {
            if (service != null && StringUtils.isNotEmpty(service.getCode())) {
                uniqueByCode.put(service.getCode(), service);
            }
        }

        List<SysLcDataService> toInsert = new ArrayList<>();
        int skipped = 0;
        for (SysLcDataService s : uniqueByCode.values()) {
            if (sysLcDataServiceService.selectSysLcDataServiceByCode(s.getCode()) != null) {
                skipped++;
                continue;
            }
            toInsert.add(s);
        }

        if (toInsert.isEmpty()) {
            sseHelper.sendProgress(ctx.getEmitter(), "info",
                    "数据服务均为已存在编码，已跳过 " + skipped + " 个，未做删除或覆盖。");
            sseHelper.sendProgress(ctx.getEmitter(), "dataServiceSaved", "0");
            return;
        }

        for (SysLcDataService s : toInsert) {
            s.setId(IdUtils.getSnowflakeId());
            s.setPageId(source.getId());
            s.setType("2");
            s.setStatus("0");
            s.setDelFlag("0");
            s.setCreateBy(source.getCreateBy() != null ? source.getCreateBy() : "admin");
            s.setUpdateBy(source.getUpdateBy() != null ? source.getUpdateBy() : "admin");
            s.setName(dataServiceHelper.resolveChineseServiceName(s.getCode(), s.getName()));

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
        sysLcDataServiceService.batchInsertSysLcDataService(toInsert);
        sseHelper.sendProgress(ctx.getEmitter(), "info",
                "数据服务增量注册成功：新增 " + toInsert.size() + " 个"
                        + (skipped > 0 ? "，跳过已存在 " + skipped + " 个" : "") + "。");
        sseHelper.sendProgress(ctx.getEmitter(), "dataServiceSaved", String.valueOf(toInsert.size()));
    }
}
