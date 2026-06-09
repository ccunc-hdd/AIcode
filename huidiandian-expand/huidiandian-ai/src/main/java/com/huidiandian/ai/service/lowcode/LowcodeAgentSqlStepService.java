package com.huidiandian.ai.service.lowcode;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.huidiandian.ai.adapter.DeepSeekAiAdapter;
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
    private DeepSeekAiAdapter deepSeekAiAdapter;

    @Autowired
    private LowcodeAgentPromptFactory promptFactory;

    @Autowired
    private LowcodePageFieldHelper pageFieldHelper;

    @Autowired
    private LowcodeSqlHelper sqlHelper;

    @Autowired
    private LowcodeSqlAliasCoverageValidator sqlAliasCoverageValidator;

    @Value("${ai.deepseek.model:deepseek-v4-pro}")
    private String modelName;

    public String run(LowcodeConversionContext ctx, String step11Result) {
        return run(ctx, step11Result, "[2/7]");
    }

    /**
     * @return SQL 设计结果；失败时返回 null 并已推送 error 事件
     */
    public String run(LowcodeConversionContext ctx, String step11Result, String progressLabel) {
        SysLcPageSource source = ctx.getSource();
        sseHelper.sendProgress(ctx.getEmitter(), "progress",
                progressLabel + " 正在设计 SQL，并执行数据库 Dry-run 自纠错验证...");
        PromptReqVo step12Req = promptFactory.build(LowcodeAgentConstants.PROMPT_ID_AGENT_12, ctx.getVo());
        String step12Prompt = promptService.prompt(step12Req);
        step12Prompt = step12Prompt.replace(LowcodeAgentConstants.STEP11_PLACEHOLDER_A, step11Result)
                .replace(LowcodeAgentConstants.STEP11_PLACEHOLDER_B, step11Result);
        step12Prompt = pageFieldHelper.enhanceSqlPromptForListProps(step12Prompt,
                source != null ? source.getVueSource() : null);

        int sqlRetry = 0;
        String sqlErrorContext = "";
        String step12Result = "";

        while (sqlRetry < LowcodeAgentConstants.MAX_RETRY) {
            String finalUserPrompt = step12Prompt;
            if (sqlRetry > 0) {
                finalUserPrompt += "\n\n【系统提醒：上一次生成的 SQL 验证失败，请根据以下数据库报错进行修正】\n" + sqlErrorContext;
            }

            step12Result = deepSeekAiAdapter.generateText(
                    "你是一个高级 MySQL DBA。硬性约束：① 禁止 delete 等11个敏感词；② 多表仅 LEFT JOIN 且列带表别名；"
                            + "③ 前端可选入参必须用三件套 ( :col IS NULL OR :col = '' OR t.col = :col )，禁止裸写 t.col = :col。",
                    finalUserPrompt,
                    modelName);

            List<String> sqlList = sqlHelper.extractSqls(step12Result);
            if (sqlList.isEmpty()) {
                String lowerRes = step12Result.toLowerCase();
                if (lowerRes.contains("无需") || lowerRes.contains("no sql") || lowerRes.contains("无sql")
                        || lowerRes.contains("none") || lowerRes.contains("不需")) {
                    sseHelper.sendProgress(ctx.getEmitter(), "sql", step12Result);
                    sseHelper.sendProgress(ctx.getEmitter(), "info", "系统判定该页面无需自定义 SQL 服务。");
                    return step12Result;
                }
                sqlErrorContext = "未检测到有效的 SQL 语句，请以 <sqls> 围栏输出，并在其中包含 SQL 语句。";
                sqlRetry++;
                sseHelper.sendProgress(ctx.getEmitter(), "warning",
                        "未检测到 SQL 语句，正在重新尝试生成 (第 " + sqlRetry + " 次)...");
                continue;
            }

            boolean allPass = true;
            for (String sql : sqlList) {
                String validationResult = sqlHelper.validateSql(sql);
                if (!LowcodeAgentConstants.SQL_VALIDATE_SUCCESS.equals(validationResult)) {
                    sqlErrorContext = "SQL 校验失败！原因: " + validationResult + "\nSQL 语句: " + sql;
                    allPass = false;
                    break;
                }
            }

            if (allPass) {
                String vueSource = source != null ? source.getVueSource() : null;
                String aliasCoverageError = sqlAliasCoverageValidator.validateListSqlCoversTableProps(step12Result,
                        vueSource);
                if (StringUtils.isNotEmpty(aliasCoverageError)) {
                    sqlErrorContext = aliasCoverageError;
                    sqlRetry++;
                    log.warn("SQL 别名覆盖校验失败，重试次数: {}, 错误: {}", sqlRetry, sqlErrorContext);
                    sseHelper.sendProgress(ctx.getEmitter(), "warning",
                            "SQL 别名与表格 prop 未对齐，正在进行第 " + sqlRetry + " 次自动修复...");
                    continue;
                }
                step12Result = sqlHelper.applyAutoFixToSqlBlock(step12Result);
                sseHelper.sendProgress(ctx.getEmitter(), "sql", step12Result);
                sseHelper.sendProgress(ctx.getEmitter(), "info", "SQL 语句自校验全部通过！");
                return step12Result;
            }

            sqlRetry++;
            log.warn("SQL 自纠错失败，重试次数: {}, 错误: {}", sqlRetry, sqlErrorContext);
            sseHelper.sendProgress(ctx.getEmitter(), "warning", "SQL 编译校验失败，正在进行第 " + sqlRetry + " 次自动修复...");
        }

        sseHelper.sendProgress(ctx.getEmitter(), "error",
                "SQL 自纠错尝试达到上限 (3次)，最后一次报错: " + sqlErrorContext);
        sseHelper.completeEmitter(ctx.getEmitter());
        return null;
    }
}
