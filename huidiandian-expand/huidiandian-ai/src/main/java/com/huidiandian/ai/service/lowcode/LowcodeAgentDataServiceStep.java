package com.huidiandian.ai.service.lowcode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.adapter.DeepSeekAiAdapter;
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
 * 低代码 Agent 步骤 1.3：数据服务 JSON 生成与持久化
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
    private DeepSeekAiAdapter deepSeekAiAdapter;

    @Autowired
    private LowcodeAgentPromptFactory promptFactory;

    @Autowired
    private ISysLcDataServiceService sysLcDataServiceService;

    @Value("${ai.deepseek.model:deepseek-v4-pro}")
    private String modelName;

    public List<SysLcDataService> run(LowcodeConversionContext ctx, String step12Result) {
        return run(ctx, step12Result, "[3/7]");
    }

    public List<SysLcDataService> run(LowcodeConversionContext ctx, String step12Result, String progressLabel) {
        sseHelper.sendProgress(ctx.getEmitter(), "progress", progressLabel + " 正在生成数据服务 JSON 配置...");

        List<SysLcDataService> services = dataServiceHelper.buildDataServicesFromSqlDesign(step12Result);
        if (!services.isEmpty()) {
            sseHelper.sendProgress(ctx.getEmitter(), "json", JSON.toJSONString(services));
            sseHelper.sendProgress(ctx.getEmitter(), "info",
                    "已从 SQL 设计结果直接解析 " + services.size() + " 个数据服务配置（规则化主路径）。");
            return services;
        }

        sseHelper.sendProgress(ctx.getEmitter(), "info", "规则化解析无结果，降级调用 LLM 生成数据服务 JSON...");
        PromptReqVo step13Req = promptFactory.build(LowcodeAgentConstants.PROMPT_ID_AGENT_13, ctx.getVo());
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
            sseHelper.sendProgress(ctx.getEmitter(), "json", "[]");
            sseHelper.sendProgress(ctx.getEmitter(), "info", "该页面无需注册自定义数据服务。");
        } else {
            sseHelper.sendProgress(ctx.getEmitter(), "json", JSON.toJSONString(services));
            sseHelper.sendProgress(ctx.getEmitter(), "info",
                    "数据服务 JSON 配置生成成功（LLM 兜底），共解析出 " + services.size() + " 个数据服务。");
        }
        return services;
    }

    public void persist(LowcodeConversionContext ctx, List<SysLcDataService> services) {
        SysLcPageSource source = ctx.getSource();
        if (services == null || services.isEmpty()) {
            sysLcDataServiceService.physicalDeleteByPageIdAndType(source.getId(), "2");
            sseHelper.sendProgress(ctx.getEmitter(), "info", "该页面无需注册自定义数据服务。");
            sseHelper.sendProgress(ctx.getEmitter(), "dataServiceSaved", "0");
            return;
        }
        sseHelper.sendProgress(ctx.getEmitter(), "progress", "正在清理并批量注册自定义数据服务...");

        Map<String, SysLcDataService> uniqueByCode = new LinkedHashMap<>();
        for (SysLcDataService service : services) {
            if (service != null && StringUtils.isNotEmpty(service.getCode())) {
                uniqueByCode.put(service.getCode(), service);
            }
        }
        services = new ArrayList<>(uniqueByCode.values());
        List<String> codes = services.stream().map(SysLcDataService::getCode).collect(Collectors.toList());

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
        sseHelper.sendProgress(ctx.getEmitter(), "info", "数据服务接口批量注册成功！");
        sseHelper.sendProgress(ctx.getEmitter(), "dataServiceSaved", String.valueOf(services.size()));
    }
}
