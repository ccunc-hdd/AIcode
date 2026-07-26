package com.huidiandian.ai.domain.vo;

import java.util.List;

import com.huidiandian.ai.domain.vo.convert.AdditionalBindableNode;
import com.huidiandian.ai.domain.vo.convert.ConvertFieldMapping;
import com.huidiandian.ai.domain.vo.convert.DataSourceDecision;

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

    /** 缺省 / write → 编写链路；convert → 静态转动态 */
    private String mode;

    /** convert 专用字段映射（勿复用 fieldMappings） */
    private List<ConvertFieldMapping> convertFieldMappings;

    /** convert 专用数据源决策 */
    private List<DataSourceDecision> decisions;

    /** convert 可选：人工补充节点 */
    private List<AdditionalBindableNode> additionalNodes;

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

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public List<ConvertFieldMapping> getConvertFieldMappings() {
        return convertFieldMappings;
    }

    public void setConvertFieldMappings(List<ConvertFieldMapping> convertFieldMappings) {
        this.convertFieldMappings = convertFieldMappings;
    }

    public List<DataSourceDecision> getDecisions() {
        return decisions;
    }

    public void setDecisions(List<DataSourceDecision> decisions) {
        this.decisions = decisions;
    }

    public List<AdditionalBindableNode> getAdditionalNodes() {
        return additionalNodes;
    }

    public void setAdditionalNodes(List<AdditionalBindableNode> additionalNodes) {
        this.additionalNodes = additionalNodes;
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
