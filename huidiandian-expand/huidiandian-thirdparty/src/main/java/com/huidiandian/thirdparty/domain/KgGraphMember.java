package com.huidiandian.thirdparty.domain;

import com.huidiandian.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 知识图谱成员对象 kg_graph_member
 */
public class KgGraphMember extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long graphId;
    private Long userId;
    private String userName;
    private String role;

    public void setId(Long id) { this.id = id; }
    public Long getId() { return id; }
    public void setGraphId(Long graphId) { this.graphId = graphId; }
    public Long getGraphId() { return graphId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getUserId() { return userId; }
    public void setUserName(String userName) { this.userName = userName; }
    public String getUserName() { return userName; }
    public void setRole(String role) { this.role = role; }
    public String getRole() { return role; }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("graphId", getGraphId())
            .append("userId", getUserId())
            .append("userName", getUserName())
            .append("role", getRole())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .toString();
    }
}
