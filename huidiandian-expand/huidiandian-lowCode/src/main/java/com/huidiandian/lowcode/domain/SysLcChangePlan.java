package com.huidiandian.lowcode.domain;

import java.util.Date;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

import com.huidiandian.common.core.domain.BaseEntity;

/**
 * 低代码变更计划对象 sys_lc_change_plan
 */
public class SysLcChangePlan extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 计划ID */
    private Long id;

    /** 幂等键（调用方提供，唯一） */
    private String idempotencyKey;

    /** 变更操作：delete/update */
    private String operation;

    /** 变更对象类型：data_service */
    private String objectType;

    /** 变更对象标识（服务编码） */
    private String objectKey;

    /** 变更对象名称快照 */
    private String objectName;

    /** 变更内容（update 时为待更新字段） */
    private String payloadJson;

    /** 预检引用分析结果 */
    private String impactJson;

    /** 阻断项（直接强引用） */
    private String blockersJson;

    /** 风险提示（弱引用/间接引用） */
    private String warningsJson;

    /** 变更前完整快照 */
    private String snapshotJson;

    /** 执行/回退结果 */
    private String resultJson;

    /** 状态：pending/executing/executed/failed/rolled_back */
    private String status;

    /** 是否已确认风险（0否 1是） */
    private String confirmRisk;

    /** 执行人 */
    private String executeBy;

    /** 执行时间 */
    private Date executeTime;

    /** 回退人 */
    private String rollbackBy;

    /** 回退时间 */
    private Date rollbackTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public String getOperation() {
        return operation;
    }

    public void setOperation(String operation) {
        this.operation = operation;
    }

    public String getObjectType() {
        return objectType;
    }

    public void setObjectType(String objectType) {
        this.objectType = objectType;
    }

    public String getObjectKey() {
        return objectKey;
    }

    public void setObjectKey(String objectKey) {
        this.objectKey = objectKey;
    }

    public String getObjectName() {
        return objectName;
    }

    public void setObjectName(String objectName) {
        this.objectName = objectName;
    }

    public String getPayloadJson() {
        return payloadJson;
    }

    public void setPayloadJson(String payloadJson) {
        this.payloadJson = payloadJson;
    }

    public String getImpactJson() {
        return impactJson;
    }

    public void setImpactJson(String impactJson) {
        this.impactJson = impactJson;
    }

    public String getBlockersJson() {
        return blockersJson;
    }

    public void setBlockersJson(String blockersJson) {
        this.blockersJson = blockersJson;
    }

    public String getWarningsJson() {
        return warningsJson;
    }

    public void setWarningsJson(String warningsJson) {
        this.warningsJson = warningsJson;
    }

    public String getSnapshotJson() {
        return snapshotJson;
    }

    public void setSnapshotJson(String snapshotJson) {
        this.snapshotJson = snapshotJson;
    }

    public String getResultJson() {
        return resultJson;
    }

    public void setResultJson(String resultJson) {
        this.resultJson = resultJson;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getConfirmRisk() {
        return confirmRisk;
    }

    public void setConfirmRisk(String confirmRisk) {
        this.confirmRisk = confirmRisk;
    }

    public String getExecuteBy() {
        return executeBy;
    }

    public void setExecuteBy(String executeBy) {
        this.executeBy = executeBy;
    }

    public Date getExecuteTime() {
        return executeTime;
    }

    public void setExecuteTime(Date executeTime) {
        this.executeTime = executeTime;
    }

    public String getRollbackBy() {
        return rollbackBy;
    }

    public void setRollbackBy(String rollbackBy) {
        this.rollbackBy = rollbackBy;
    }

    public Date getRollbackTime() {
        return rollbackTime;
    }

    public void setRollbackTime(Date rollbackTime) {
        this.rollbackTime = rollbackTime;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
                .append("id", getId())
                .append("idempotencyKey", getIdempotencyKey())
                .append("operation", getOperation())
                .append("objectType", getObjectType())
                .append("objectKey", getObjectKey())
                .append("objectName", getObjectName())
                .append("status", getStatus())
                .append("confirmRisk", getConfirmRisk())
                .append("executeBy", getExecuteBy())
                .append("executeTime", getExecuteTime())
                .append("rollbackBy", getRollbackBy())
                .append("rollbackTime", getRollbackTime())
                .toString();
    }
}
