package com.huidiandian.ai.domain;

import com.huidiandian.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 辅助规则对象 ai_auxiliary_rule
 * 
 * @author huidiandian
 */
public class AuxiliaryRule extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 规则内容 */
    private String ruleContent;

    /** 关联数据服务ID */
    private Long dataServiceId;

    public void setId(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public void setRuleContent(String ruleContent) {
        this.ruleContent = ruleContent;
    }

    public String getRuleContent() {
        return ruleContent;
    }

    public void setDataServiceId(Long dataServiceId) {
        this.dataServiceId = dataServiceId;
    }

    public Long getDataServiceId() {
        return dataServiceId;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
                .append("id", getId())
                .append("ruleContent", getRuleContent())
                .append("dataServiceId", getDataServiceId())
                .append("createBy", getCreateBy())
                .append("createTime", getCreateTime())
                .append("updateBy", getUpdateBy())
                .append("updateTime", getUpdateTime())
                .append("remark", getRemark())
                .toString();
    }
}
