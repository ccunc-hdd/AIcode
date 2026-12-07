package com.huidiandian.ai.service.lowcode.helper;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.service.lowcode.pipeline.MappingPlan;
import com.huidiandian.ai.service.lowcode.pipeline.PlannedServiceSpec;
import com.huidiandian.ai.service.lowcode.pipeline.SqlArtifact;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.AiSqlGenLog;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.IAiSqlGenLogService;

/**
 * W2 SQL 生成日志安全写入：失败仅 warn，不阻断主流程。
 * <p>
 * 写入时填充 db_dialect 与 schema_fingerprint；review_status 默认 pending，绝不自动入选 Golden。
 */
@Component
public class AiSqlGenLogWriter {

    private static final Logger log = LoggerFactory.getLogger(AiSqlGenLogWriter.class);

    private static final Pattern FROM_TABLE = Pattern.compile(
            "(?is)\\bFROM\\s+`?([a-zA-Z_][a-zA-Z0-9_]*)`?");

    @Autowired
    private IAiSqlGenLogService aiSqlGenLogService;

    @Autowired
    private LowcodeSchemaFingerprintHelper schemaFingerprintHelper;

    /**
     * 按服务落库 W2 最终结果（成功 final_pass=1，放弃 final_pass=0）。
     */
    public void recordW2Outcomes(LowcodeConversionContext ctx, List<PlannedServiceSpec> planned,
            int retryCount) {
        if (ctx == null || planned == null || planned.isEmpty()) {
            return;
        }
        Long templateId = resolveTemplateId(ctx);
        String fallbackTable = resolveFallbackTable(ctx);
        String dialect = LowcodeSchemaFingerprintHelper.DIALECT_MYSQL;
        String fingerprint = resolveFingerprint(ctx);
        for (PlannedServiceSpec spec : planned) {
            if (spec == null || StringUtils.isEmpty(spec.getServiceCode())) {
                continue;
            }
            SqlArtifact artifact = ctx.getArtifactStore().getSqlArtifact(spec.getServiceCode());
            boolean passed = artifact != null && artifact.isValidated()
                    && StringUtils.isNotEmpty(artifact.getSql());
            String sqlText = artifact != null ? artifact.getSql() : null;
            String errorMsg = passed ? null
                    : (artifact != null ? artifact.getValidationSummary() : "SQL 未生成或校验未通过");
            String errorType = passed ? AiSqlGenErrorTypeClassifier.NONE
                    : AiSqlGenErrorTypeClassifier.classify(errorMsg);
            String tableName = resolveTableName(fallbackTable, sqlText);
            safeInsert(templateId, spec.getServiceCode(), tableName, errorType, sqlText, errorMsg,
                    null, retryCount, passed ? 1 : 0, dialect, fingerprint);
        }
    }

    /**
     * 直接写入一条日志（供单测与扩展调用）；异常吞掉。
     *
     * @return true 表示落库成功
     */
    public boolean safeInsert(Long templateId, String serviceCode, String tableName,
            String errorType, String sqlText, String errorMsg, String fixedSql,
            Integer retryCount, int finalPass) {
        return safeInsert(templateId, serviceCode, tableName, errorType, sqlText, errorMsg,
                fixedSql, retryCount, finalPass, LowcodeSchemaFingerprintHelper.DIALECT_MYSQL, null);
    }

    /**
     * 带方言与指纹的写入；review_status 固定 pending。
     *
     * @return true 表示落库成功
     */
    public boolean safeInsert(Long templateId, String serviceCode, String tableName,
            String errorType, String sqlText, String errorMsg, String fixedSql,
            Integer retryCount, int finalPass, String dbDialect, String schemaFingerprint) {
        try {
            AiSqlGenLog row = new AiSqlGenLog();
            row.setTemplateId(templateId);
            row.setServiceCode(serviceCode);
            row.setTableName(tableName);
            row.setErrorType(errorType);
            row.setSqlText(sqlText);
            row.setErrorMsg(errorMsg);
            row.setFixedSql(fixedSql);
            row.setRetryCount(retryCount);
            row.setFinalPass(finalPass);
            row.setReviewStatus(AiSqlGenLog.REVIEW_PENDING);
            row.setDbDialect(StringUtils.isNotEmpty(dbDialect)
                    ? dbDialect : LowcodeSchemaFingerprintHelper.DIALECT_MYSQL);
            row.setSchemaFingerprint(schemaFingerprint);
            int rows = aiSqlGenLogService.insert(row);
            return rows > 0;
        } catch (Exception e) {
            log.warn("写入 ai_sql_gen_log 失败（不影响主流程）: serviceCode={}, err={}",
                    serviceCode, e.getMessage());
            return false;
        }
    }

    /**
     * 基于当前上下文 W1 mapping 计算稳定指纹；不足时返回空串（该记录不可入选 Golden）。
     */
    public String resolveFingerprint(LowcodeConversionContext ctx) {
        if (ctx == null || schemaFingerprintHelper == null) {
            return "";
        }
        try {
            JSONObject mapping = null;
            MappingPlan plan = ctx.getArtifactStore().getMappingPlan();
            if (plan != null) {
                mapping = plan.getMappingJson();
            }
            String fp = schemaFingerprintHelper.fingerprintFromMapping(mapping);
            return fp != null ? fp : "";
        } catch (Exception e) {
            log.warn("计算 schema_fingerprint 失败，置空: {}", e.getMessage());
            return "";
        }
    }

    private Long resolveTemplateId(LowcodeConversionContext ctx) {
        AgentConvertReqVo vo = ctx.getVo();
        if (vo == null || StringUtils.isEmpty(vo.getTemplateId())) {
            SysLcPageSource source = ctx.getSource();
            return source != null ? source.getId() : null;
        }
        try {
            return Long.parseLong(vo.getTemplateId().trim());
        } catch (NumberFormatException ex) {
            SysLcPageSource source = ctx.getSource();
            return source != null ? source.getId() : null;
        }
    }

    private String resolveFallbackTable(LowcodeConversionContext ctx) {
        SysLcPageSource source = ctx.getSource();
        if (source != null && StringUtils.isNotEmpty(source.getModelTableName())) {
            return source.getModelTableName();
        }
        return null;
    }

    private String resolveTableName(String fallbackTable, String sqlText) {
        if (StringUtils.isNotEmpty(fallbackTable)) {
            return fallbackTable;
        }
        if (StringUtils.isEmpty(sqlText)) {
            return null;
        }
        Matcher matcher = FROM_TABLE.matcher(sqlText);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }
}
