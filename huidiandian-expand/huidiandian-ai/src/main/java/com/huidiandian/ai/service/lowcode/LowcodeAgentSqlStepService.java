package com.huidiandian.ai.service.lowcode;

import java.util.List;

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
import com.huidiandian.ai.service.lowcode.helper.LowcodePageFieldHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeSqlAliasCoverageValidator;
import com.huidiandian.ai.service.lowcode.helper.LowcodeSqlHelper;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 低代码 Agent 步骤 1.2：SQL 设计与 Dry-run 自纠错
 *
 * @author huidiandian
 */
@Service
public class LowcodeAgentSqlStepService {

    private static final Logger log = LoggerFactory.getLogger(LowcodeAgentSqlStepService.class);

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
    private LowcodePageFieldHelper pageFieldHelper;

    @Autowired
    private LowcodeSqlHelper sqlHelper;

    @Autowired
    private LowcodeSqlAliasCoverageValidator sqlAliasCoverageValidator;

    public String run(LowcodeConversionContext ctx, String step11Result) {
        return run(ctx, step11Result, null);
    }

    /**
     * @return SQL 设计结果；失败时返回 null 并已推送 error 事件
     */
    public String run(LowcodeConversionContext ctx, String step11Result, String progressLabelOverride) {
        SysLcPageSource source = ctx.getSource();
        String label = (progressLabelOverride != null && !progressLabelOverride.isEmpty())
                ? progressLabelOverride
                : ctx.nextStepLabel();
        sseHelper.sendProgress(ctx.getEmitter(), "progress",
                label + " 正在设计 SQL，并执行数据库 Dry-run 自纠错验证...");
        PromptReqVo step12Req = promptFactory.build(LowcodeAgentConstants.PROMPT_ID_AGENT_12, ctx.getVo(), ctx.getSource());
        String step12Prompt = promptService.prompt(step12Req);
        step12Prompt = step12Prompt.replace(LowcodeAgentConstants.STEP11_PLACEHOLDER_A, step11Result)
                .replace(LowcodeAgentConstants.STEP11_PLACEHOLDER_B, step11Result);
        String vueSource = source != null ? source.getVueSource() : null;
        step12Prompt = pageFieldHelper.enhanceSqlPromptForPhysicalTables(step12Prompt, source, ctx.getVo());
        step12Prompt = pageFieldHelper.enhanceSqlPromptForPortalWorkbench(step12Prompt, vueSource, source, ctx.getVo());
        step12Prompt = pageFieldHelper.enhanceSqlPromptForListProps(step12Prompt, vueSource);
        step12Prompt = pageFieldHelper.enhanceSqlPromptForSubTableBlocks(step12Prompt, vueSource);

        int sqlRetry = 0;
        String sqlErrorContext = "";
        String step12Result = "";

        int maxRetry = retryPolicy.getMaxRetry();
        while (sqlRetry < maxRetry) {
            String finalUserPrompt = step12Prompt;
            if (sqlRetry > 0) {
                finalUserPrompt += "\n\n【系统提醒：上一次生成的 SQL 验证失败，请根据以下数据库报错进行修正】\n" + sqlErrorContext;
            }

            step12Result = agentLlmClient.generate("step-1.2-sql",
                    "你是一个高级 MySQL DBA。硬性约束：① 禁止 delete 等11个敏感词；② 多表仅 LEFT JOIN 且列带表别名；"
                            + "③ 前端可选入参必须用三件套 ( :col IS NULL OR :col = '' OR t.col = :col )，禁止裸写 t.col = :col；"
                            + "④ 物理表中不存在的列绝对禁止在 WHERE/JOIN/ORDER BY 等条件中使用。若前端展示需要，SELECT 中必须改写为 '' AS 列名 或 NULL AS 列名，或直接从 SELECT 中删除该列。",
                    finalUserPrompt,
                    sqlRetry);

            List<String> sqlList = sqlHelper.extractSqls(step12Result);
            if (sqlList.isEmpty()) {
                if (!sqlHelper.step11RequiresCustomSql(step11Result)
                        || sqlHelper.isExplicitNoSqlResponse(step12Result)) {
                    String normalized = normalizeNoSqlResponse(step12Result);
                    sseHelper.sendProgress(ctx.getEmitter(), "sql", normalized);
                    sseHelper.sendProgress(ctx.getEmitter(), "info", "系统判定该页面无需自定义 SQL 服务。");
                    return normalized;
                }
                sqlErrorContext = "未检测到有效的 SQL 语句，请以 <sqls> 围栏输出，并在其中包含 SQL 语句。"
                        + "若步骤 1.1 全部数据区域「是否需要自定义服务 = 否」，请输出："
                        + "<sqls>\\n### 无需自定义 SQL\\n本页面使用平台默认列表/通用 CRUD/详情接口。\\n</sqls>";
                sqlRetry++;
                sseHelper.sendProgress(ctx.getEmitter(), "warning",
                        "未检测到 SQL 语句，正在重新尝试生成 (第 " + sqlRetry + " 次)...");
                continue;
            }

            boolean allPass = true;
            for (String sql : sqlList) {
                String validationResult = sqlHelper.validateSql(sql, source);
                if (!LowcodeAgentConstants.SQL_VALIDATE_SUCCESS.equals(validationResult)) {
                    sqlErrorContext = "SQL 校验失败！原因: " + validationResult + "\nSQL 语句: " + sql;
                    allPass = false;
                    break;
                }
            }

            if (allPass) {
                String aliasCoverageError = sqlAliasCoverageValidator.validateListSqlCoversTableProps(step12Result,
                        vueSource);
                if (StringUtils.isNotEmpty(aliasCoverageError)) {
                    ctx.setSqlAliasCoverageError(aliasCoverageError);
                    log.warn("SQL 别名覆盖校验有不匹配（已记录，跳过重试）：{}", aliasCoverageError);
                    sseHelper.sendProgress(ctx.getEmitter(), "info",
                            "检测到 SQL 别名与表格 prop 不完全对齐，已记录（将在后续 Template 步骤中由 AI 进行自动修正对齐）。");
                } else {
                    ctx.setSqlAliasCoverageError(null);
                }
                step12Result = sqlHelper.applyAutoFixToSqlBlock(step12Result, source);
                sseHelper.sendProgress(ctx.getEmitter(), "sql", step12Result);
                sseHelper.sendProgress(ctx.getEmitter(), "info", "SQL 语句自校验（物理列）全部通过！");
                return step12Result;
            }

            sqlRetry++;
            log.warn("SQL 自纠错失败，重试次数: {}, 错误: {}", sqlRetry, sqlErrorContext);
            sseHelper.sendProgress(ctx.getEmitter(), "warning", "SQL 编译校验失败，正在进行第 " + sqlRetry + " 次自动修复...");
        }

        sseHelper.sendProgress(ctx.getEmitter(), "error",
                "SQL 自纠错尝试达到上限 (" + maxRetry + "次)，最后一次报错: " + sqlErrorContext);
        sseHelper.completeEmitter(ctx.getEmitter());
        return null;
    }

    private String normalizeNoSqlResponse(String step12Result) {
        if (StringUtils.isNotEmpty(step12Result) && step12Result.contains("<sqls>")) {
            return step12Result;
        }
        return "<sqls>\n### 无需自定义 SQL\n本页面使用平台默认列表/通用 CRUD/详情接口，无需编写自定义 SQL。\n</sqls>";
    }
}
