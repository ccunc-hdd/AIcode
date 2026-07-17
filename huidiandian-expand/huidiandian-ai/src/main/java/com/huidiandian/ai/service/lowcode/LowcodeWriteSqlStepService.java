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
import com.huidiandian.ai.service.lowcode.helper.LowcodeSqlHelper;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * 一键编写 W2：仅为 api_stats_* / api_chart_* 编写 SQL。
 */
@Service
public class LowcodeWriteSqlStepService {

    private static final Logger log = LoggerFactory.getLogger(LowcodeWriteSqlStepService.class);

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
    private LowcodeSqlHelper sqlHelper;

    /**
     * @return SQL 块文本；无 stats/chart 需求时返回空字符串
     */
    public String run(LowcodeConversionContext ctx, String w1Result) {
        PromptReqVo req = promptFactory.build(LowcodeAgentConstants.PROMPT_ID_WRITE_W2, ctx.getVo(), ctx.getSource());
        String userPrompt = promptService.prompt(req);
        userPrompt = userPrompt.replace(LowcodeAgentConstants.WRITE_W1_PLACEHOLDER, w1Result);

        sseHelper.sendProgress(ctx.getEmitter(), "progress",
                ctx.nextStepLabel() + " 正在为统计/图表区块编写 SQL...");

        String systemPrompt = "你是 MySQL DBA。仅为 api_stats_* / api_chart_* / api_native_* 服务编写 SELECT 查询。"
                + "禁止编写列表分页 SQL。输出 <sql_block> 围栏，并紧跟 <field_mappings> JSON 数组供用户确认字段映射。"
                + "field_mappings 每项含 serviceCode、alias、physicalColumn、expr、mapped、warnReason；物理列不在白名单时 mapped=false。"
                + "物理列名必须逐字来自附录 B，禁止想象英文名；部门字段必须 LEFT JOIN sys_dept 取 dept_name；"
                + "级联/下拉/单选字段必须 LEFT JOIN sys_category_tree 取 node_name（category_type=表_字段）。"
                + "如果收到错误反馈，必须仔细对照附录B的字段白名单修正SQL，绝对禁止臆造不存在的列。";

        int retry = 0;
        String sqlErrorContext = "";
        String lastFailedSql = "";
        while (retry <= retryPolicy.getMaxRetry()) {
            String prompt = userPrompt;
            if (StringUtils.isNotEmpty(sqlErrorContext)) {
                prompt += "\n\n【上次 SQL Dry-run 失败，请根据以下错误信息修正】\n"
                        + "错误信息：" + sqlErrorContext + "\n"
                        + "失败的SQL：\n" + lastFailedSql + "\n"
                        + "⚠️ 修正要求：\n"
                        + "1. 表名规则：物理表名必须 100% 来自附录 A（W1 编排方案）中的 tableName，检查 mapping_json 的 components[]、subTables[]、nativeBlocks[] 里已确认的表名，只能使用这些表名！\n"
                        + "2. 列名规则：物理列名必须 100% 来自附录 B 字段白名单，禁止捏造任何字段！\n"
                        + "3. 如果表名错误，必须替换为附录 A 中正确的表名；如果列名不存在，SELECT 展示列改写为 '' AS 列名，条件列彻底删除。\n"
                        + "请仔细检查上述 SQL，严格按照附录 A 的表名和附录 B 的字段白名单修正所有错误后重新输出。";
            }
            String result = agentLlmClient.generate("write-w2-sql", systemPrompt, prompt, retry);
            String sqlBlock = extractSqlBlock(result);
            if (StringUtils.isEmpty(sqlBlock)) {
                sqlErrorContext = "未输出 <sql_block> 围栏";
                lastFailedSql = "";
                retry++;
                continue;
            }
            SysLcPageSource source = ctx.getSource();
            List<String> sqlList = sqlHelper.extractSqls(sqlBlock);
            if (sqlList.isEmpty()) {
                sqlList = List.of(sqlBlock);
            }
            boolean allPass = true;
            for (String sql : sqlList) {
                String validationResult = sqlHelper.validateSql(sql, source);
                if (!LowcodeAgentConstants.SQL_VALIDATE_SUCCESS.equals(validationResult)) {
                    sqlErrorContext = validationResult;
                    lastFailedSql = sql;
                    allPass = false;
                    break;
                }
            }
            if (!allPass) {
                log.warn("W2 SQL Dry-run 失败，重试 {}/{}: {}", retry, retryPolicy.getMaxRetry(), sqlErrorContext);
                sseHelper.sendProgress(ctx.getEmitter(), "warning",
                        "SQL校验失败，正在自动修正（第" + (retry + 1) + "次尝试）...");
                retry++;
                continue;
            }
            sseHelper.sendProgress(ctx.getEmitter(), "sql", sqlBlock);
            sseHelper.sendProgress(ctx.getEmitter(), "info", "统计/图表 SQL 校验通过。");
            return sqlBlock;
        }

        sseHelper.sendProgress(ctx.getEmitter(), "error", "统计/图表 SQL 生成失败：" + sqlErrorContext);
        sseHelper.completeEmitter(ctx.getEmitter());
        return null;
    }

    private String extractSqlBlock(String text) {
        if (StringUtils.isEmpty(text)) {
            return "";
        }
        int start = text.toLowerCase().indexOf("<sql_block>");
        int end = text.toLowerCase().indexOf("</sql_block>");
        if (start >= 0 && end > start) {
            return text.substring(start + "<sql_block>".length(), end).trim();
        }
        return text.replaceAll("(?i)```sql\\n?", "").replace("```", "").trim();
    }
}
