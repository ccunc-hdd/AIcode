package com.huidiandian.ai.domain.vo;

/**
 * 数据服务草稿 Diff 看板最小 VO（不含审计无关敏感字段）
 */
public class PageOptimizeDraftDiffVo {

    private Long draftId;

    private Integer versionNo;

    private String batchId;

    private String serviceCode;

    private String action;

    private String status;

    private Snapshot before;

    private Snapshot after;

    public Long getDraftId() {
        return draftId;
    }

    public void setDraftId(Long draftId) {
        this.draftId = draftId;
    }

    public Integer getVersionNo() {
        return versionNo;
    }

    public void setVersionNo(Integer versionNo) {
        this.versionNo = versionNo;
    }

    public String getBatchId() {
        return batchId;
    }

    public void setBatchId(String batchId) {
        this.batchId = batchId;
    }

    public String getServiceCode() {
        return serviceCode;
    }

    public void setServiceCode(String serviceCode) {
        this.serviceCode = serviceCode;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Snapshot getBefore() {
        return before;
    }

    public void setBefore(Snapshot before) {
        this.before = before;
    }

    public Snapshot getAfter() {
        return after;
    }

    public void setAfter(Snapshot after) {
        this.after = after;
    }

    /**
     * Diff 字段快照（正式表 before / 草稿 after）
     */
    public static class Snapshot {

        private String name;

        private String requirementDesc;

        private String customSql;

        private String reqParamsJson;

        private String resParamsJson;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getRequirementDesc() {
            return requirementDesc;
        }

        public void setRequirementDesc(String requirementDesc) {
            this.requirementDesc = requirementDesc;
        }

        public String getCustomSql() {
            return customSql;
        }

        public void setCustomSql(String customSql) {
            this.customSql = customSql;
        }

        public String getReqParamsJson() {
            return reqParamsJson;
        }

        public void setReqParamsJson(String reqParamsJson) {
            this.reqParamsJson = reqParamsJson;
        }

        public String getResParamsJson() {
            return resParamsJson;
        }

        public void setResParamsJson(String resParamsJson) {
            this.resParamsJson = resParamsJson;
        }
    }
}
