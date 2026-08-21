package com.huidiandian.ai.domain.vo;

import java.util.List;

/**
 * 一键编写用户确认闸门请求（分区表映射 / SQL 字段映射）。
 *
 * @author huidiandian
 */
public class AgentConfirmReqVo {

    /** Agent 会话 ID（SSE confirm 事件 payload 下发） */
    private String sessionId;

    /** 页面模板 ID */
    private String templateId;

    /** 确认阶段：zone_mapping | sql_fields */
    private String stage;

    /** 是否同意继续（false=中止流水线） */
    private boolean approved;

    /** 用户修正后的分区表映射 */
    private List<ZoneTableMappingItem> zones;

    /** 用户确认/修正后的 SQL 字段映射（可选） */
    private List<SqlFieldMappingItem> fieldMappings;

    /** 用户修正后的完整 SQL 文本（可选，含 sql_block） */
    private String sqlResult;

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getTemplateId() {
        return templateId;
    }

    public void setTemplateId(String templateId) {
        this.templateId = templateId;
    }

    public String getStage() {
        return stage;
    }

    public void setStage(String stage) {
        this.stage = stage;
    }

    public boolean isApproved() {
        return approved;
    }

    public void setApproved(boolean approved) {
        this.approved = approved;
    }

    public List<ZoneTableMappingItem> getZones() {
        return zones;
    }

    public void setZones(List<ZoneTableMappingItem> zones) {
        this.zones = zones;
    }

    public List<SqlFieldMappingItem> getFieldMappings() {
        return fieldMappings;
    }

    public void setFieldMappings(List<SqlFieldMappingItem> fieldMappings) {
        this.fieldMappings = fieldMappings;
    }

    public String getSqlResult() {
        return sqlResult;
    }

    public void setSqlResult(String sqlResult) {
        this.sqlResult = sqlResult;
    }

    public static class ZoneTableMappingItem {
        private String slot;
        private String tableName;
        private String source;
        /** 仅服务码、表可选的 native 行 */
        private Boolean optionalTable;

        public String getSlot() {
            return slot;
        }

        public void setSlot(String slot) {
            this.slot = slot;
        }

        public String getTableName() {
            return tableName;
        }

        public void setTableName(String tableName) {
            this.tableName = tableName;
        }

        public String getSource() {
            return source;
        }

        public void setSource(String source) {
            this.source = source;
        }

        public Boolean getOptionalTable() {
            return optionalTable;
        }

        public void setOptionalTable(Boolean optionalTable) {
            this.optionalTable = optionalTable;
        }
    }

    public static class SqlFieldMappingItem {
        private String serviceCode;
        private String alias;
        private String physicalColumn;
        private Boolean mapped;
        private String warnReason;

        public String getServiceCode() {
            return serviceCode;
        }

        public void setServiceCode(String serviceCode) {
            this.serviceCode = serviceCode;
        }

        public String getAlias() {
            return alias;
        }

        public void setAlias(String alias) {
            this.alias = alias;
        }

        public String getPhysicalColumn() {
            return physicalColumn;
        }

        public void setPhysicalColumn(String physicalColumn) {
            this.physicalColumn = physicalColumn;
        }

        public Boolean getMapped() {
            return mapped;
        }

        public void setMapped(Boolean mapped) {
            this.mapped = mapped;
        }

        public String getWarnReason() {
            return warnReason;
        }

        public void setWarnReason(String warnReason) {
            this.warnReason = warnReason;
        }
    }
}
