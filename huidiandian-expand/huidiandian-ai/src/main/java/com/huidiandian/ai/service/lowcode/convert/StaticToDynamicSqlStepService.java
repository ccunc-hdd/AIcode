package com.huidiandian.ai.service.lowcode.convert;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.huidiandian.ai.config.LowcodeAgentProperties;
import com.huidiandian.ai.domain.vo.PromptReqVo;
import com.huidiandian.ai.domain.vo.convert.DataSourceDecision;
import com.huidiandian.ai.domain.vo.convert.DegradedNode;
import com.huidiandian.ai.domain.vo.convert.NewServiceIntent;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.ai.service.lowcode.LowcodeAgentLlmClient;
import com.huidiandian.ai.service.lowcode.LowcodeAgentRetryPolicy;
import com.huidiandian.ai.service.lowcode.StaticToDynamicContext;
import com.huidiandian.ai.service.lowcode.convert.StaticToDynamicConvertConfirmHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentConstants;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentPromptFactory;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeDataServiceHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodePageFieldHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeSqlHelper;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * S2：多表 custom_sql 节点 SQL 生成与 validateSql（单表零产出）。
 */
@Service
public class StaticToDynamicSqlStepService {

    private static final String PROMPT_ID_CONVERT_SQL = "320000000000000002";

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private LowcodeSqlHelper sqlHelper;

    @Autowired
    private LowcodeDataServiceHelper dataServiceHelper;

    @Autowired
    private BindableNodeScanService scanService;

    @Autowired
    private IPromptService promptService;

    @Autowired
    private LowcodeAgentLlmClient agentLlmClient;

    @Autowired
    private LowcodeAgentPromptFactory promptFactory;

    @Autowired
    private LowcodeAgentRetryPolicy retryPolicy;

    @Autowired
    private LowcodeAgentProperties agentProperties;

    @Autowired
    private LowcodePageFieldHelper pageFieldHelper;

    public List<SysLcDataService> run(StaticToDynamicContext ctx) {
        sseHelper.sendProgress(ctx.getEmitter(), "progress", "S2 正在编写/校验多表业务 SQL...");
        List<SysLcDataService> services = new ArrayList<>();
        if (ctx.getConfirmedDecisions() == null) {
            return services;
        }
        SysLcPageSource source = ctx.getSource();
        boolean strict = agentProperties.getConvert().isStrict();
        for (DataSourceDecision decision : ctx.getConfirmedDecisions()) {
            if (decision == null || !StaticToDynamicConvertConfirmHelper.ACTION_BIND.equals(decision.getAction())) {
                continue;
            }
            if (!"custom_sql".equals(decision.getSource())) {
                continue;
            }
            NewServiceIntent intent = decision.getNewService();
            int bizCount = intent != null && intent.getTables() != null
                    ? scanService.countBusinessTables(intent.getTables()) : 1;
            if (bizCount < 2 && intent != null) {
                ctx.getWarnings().add("节点 " + decision.getNodePath() + " 业务表<2，跳过 S2 SQL");
                continue;
            }
            String serviceCode = decision.getServiceCode();
            if (StringUtils.isEmpty(serviceCode)) {
                degrade(ctx, decision.getNodePath(), "缺少 serviceCode", strict);
                continue;
            }
            String sql = resolveSql(ctx, decision, source);
            if (StringUtils.isEmpty(sql)) {
                degrade(ctx, decision.getNodePath(), "未能生成 SQL", strict);
                continue;
            }
            String validateResult = sqlHelper.validateSql(sql, source);
            int attempt = 0;
            while (!LowcodeAgentConstants.SQL_VALIDATE_SUCCESS.equals(validateResult)
                    && attempt < retryPolicy.getMaxRetry()) {
                attempt++;
                sseHelper.sendProgress(ctx.getEmitter(), "info",
                        "SQL 校验失败，重试 " + attempt + "/" + retryPolicy.getMaxRetry()
                                + ": " + validateResult);
                sql = regenerateSql(ctx, decision, source, validateResult);
                if (StringUtils.isEmpty(sql)) {
                    break;
                }
                validateResult = sqlHelper.validateSql(sql, source);
            }
            if (!LowcodeAgentConstants.SQL_VALIDATE_SUCCESS.equals(validateResult)) {
                sseHelper.sendProgress(ctx.getEmitter(), "warning",
                        "节点 " + decision.getNodePath() + " SQL 校验失败: " + validateResult);
                Map<String, Object> warnPayload = Map.of(
                        "nodePath", decision.getNodePath(),
                        "code", LowcodeAgentConstants.CODE_SQL_VALIDATE_FAILED,
                        "reason", validateResult);
                sseHelper.sendEvent(ctx.getEmitter(), "warning", "SQL 校验失败", warnPayload);
                degrade(ctx, decision.getNodePath(), validateResult, strict);
                continue;
            }
            ctx.getPassedSqlByCode().put(serviceCode, sql);
            SysLcDataService service = buildService(decision, serviceCode, sql, source);
            services.add(service);
        }
        return services;
    }

    private SysLcDataService buildService(DataSourceDecision decision, String serviceCode,
            String sql, SysLcPageSource source) {
        SysLcDataService service = new SysLcDataService();
        service.setCode(serviceCode);
        service.setName(dataServiceHelper.resolveChineseServiceName(serviceCode,
                decision.getNewService() != null ? decision.getNewService().getPurpose() : serviceCode));
        service.setType("2");
        service.setCustomSql(sql);
        if (source != null && source.getModelId() != null) {
            service.setModelId(source.getModelId());
        }
        return service;
    }

    private String resolveSql(StaticToDynamicContext ctx, DataSourceDecision decision, SysLcPageSource source) {
        if (ctx.getPassedSqlByCode().containsKey(decision.getServiceCode())) {
            return ctx.getPassedSqlByCode().get(decision.getServiceCode());
        }
        return generateSql(ctx, decision, source, null);
    }

    private String regenerateSql(StaticToDynamicContext ctx, DataSourceDecision decision,
            SysLcPageSource source, String error) {
        return generateSql(ctx, decision, source, error);
    }

    private String generateSql(StaticToDynamicContext ctx, DataSourceDecision decision,
            SysLcPageSource source, String previousError) {
        NewServiceIntent intent = decision.getNewService();
        String purpose = intent != null ? intent.getPurpose() : decision.getNodePath();
        List<String> tables = intent != null ? intent.getTables() : List.of();
        PromptReqVo req = promptFactory.build(PROMPT_ID_CONVERT_SQL, ctx.getVo(), source);
        String userPrompt = promptService.prompt(req);
        userPrompt = userPrompt.replace("[请在此处粘贴阶段1生成的映射分析结果]",
                "节点: " + decision.getNodePath() + "\n用途: " + purpose
                        + "\n涉及表: " + String.join(", ", tables));
        userPrompt = pageFieldHelper.enhanceSqlPromptForPhysicalTables(userPrompt, source, ctx.getVo());
        if (StringUtils.isNotEmpty(previousError)) {
            userPrompt += "\n\n【上次校验失败原因】\n" + previousError;
        }
        String system = "你是 SQL 生成器。仅输出单条 SELECT 语句，禁止 markdown。服务编码: "
                + decision.getServiceCode();
        String llmResult = agentLlmClient.generate("convert-s2-sql-" + decision.getNodePath(), system, userPrompt);
        if (StringUtils.isEmpty(llmResult)) {
            return fallbackSql(decision, tables);
        }
        String cleaned = llmResult.replaceAll("(?i)```sql", "").replace("```", "").trim();
        if (cleaned.toLowerCase().startsWith("select")) {
            return cleaned;
        }
        List<SysLcDataService> parsed = dataServiceHelper.buildDataServicesFromSqlDesign(cleaned);
        if (!parsed.isEmpty() && StringUtils.isNotEmpty(parsed.get(0).getCustomSql())) {
            return parsed.get(0).getCustomSql();
        }
        return fallbackSql(decision, tables);
    }

    private String fallbackSql(DataSourceDecision decision, List<String> tables) {
        if (tables == null || tables.isEmpty()) {
            return null;
        }
        String main = tables.get(0);
        String alias = "t";
        return "SELECT COUNT(1) AS total FROM " + main + " " + alias + " WHERE " + alias + ".del_flag = '0'";
    }

    private void degrade(StaticToDynamicContext ctx, String nodePath, String reason, boolean strict) {
        DegradedNode degraded = new DegradedNode();
        degraded.setNodePath(nodePath);
        degraded.setReason(reason);
        ctx.getDegradedNodes().add(degraded);
        if (strict) {
            throw new com.huidiandian.common.exception.ServiceException(
                    LowcodeAgentConstants.CODE_SQL_VALIDATE_FAILED + ": " + reason);
        }
    }
}
