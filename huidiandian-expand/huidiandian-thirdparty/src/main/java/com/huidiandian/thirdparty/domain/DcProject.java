package com.huidiandian.thirdparty.domain;

import com.huidiandian.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import java.util.List;

/**
 * 数字人创课工程对象 dc_project
 * 
 * @author hdd
 * @date 2024-04-28
 */
public class DcProject extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** ID */
    private Long id;

    /** 工程名称 */
    private String projectName;

    /** 节点ID */
    private Long nodeId;

    /** 模型ID */
    private Long modelId;

    /** JSON 格式配置 (分辨率、字幕样式等) */
    private String videoConfig;

    /** 状态 (0-草稿, 1-合成中, 2-已完成, 3-失败) */
    private Integer status;

    /** 删除标志 */
    private String delFlag;
    
    /** 场景片段列表 */
    private List<DcScene> scenes;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public Long getNodeId() {
        return nodeId;
    }

    public void setNodeId(Long nodeId) {
        this.nodeId = nodeId;
    }

    public Long getModelId() {
        return modelId;
    }

    public void setModelId(Long modelId) {
        this.modelId = modelId;
    }

    public String getVideoConfig() {
        return videoConfig;
    }

    public void setVideoConfig(String videoConfig) {
        this.videoConfig = videoConfig;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getDelFlag() {
        return delFlag;
    }

    public void setDelFlag(String delFlag) {
        this.delFlag = delFlag;
    }

    public List<DcScene> getScenes() {
        return scenes;
    }

    public void setScenes(List<DcScene> scenes) {
        this.scenes = scenes;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("projectName", getProjectName())
            .append("nodeId", getNodeId())
            .append("modelId", getModelId())
            .append("videoConfig", getVideoConfig())
            .append("status", getStatus())
            .append("delFlag", getDelFlag())
            .append("scenes", getScenes())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .toString();
    }
}
