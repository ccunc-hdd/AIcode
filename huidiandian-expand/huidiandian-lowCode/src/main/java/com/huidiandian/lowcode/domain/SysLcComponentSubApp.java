package com.huidiandian.lowcode.domain;

import java.io.Serializable;
import java.util.Date;

/**
 * 子应用低代码组件启用关系对象 sys_lc_component_sub_app
 * 
 * @author Antigravity
 */
public class SysLcComponentSubApp implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 组件编码 */
    private String componentCode;

    /** 子应用ID */
    private String subAppId;

    /** 启用状态: 0禁用 1启用 */
    private String status;

    /** 创建时间 */
    private Date createTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getComponentCode() {
        return componentCode;
    }

    public void setComponentCode(String componentCode) {
        this.componentCode = componentCode;
    }

    public String getSubAppId() {
        return subAppId;
    }

    public void setSubAppId(String subAppId) {
        this.subAppId = subAppId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    @Override
    public String toString() {
        return "SysLcComponentSubApp{" +
                "id=" + id +
                ", componentCode='" + componentCode + '\'' +
                ", subAppId='" + subAppId + '\'' +
                ", status='" + status + '\'' +
                ", createTime=" + createTime +
                '}';
    }
}
