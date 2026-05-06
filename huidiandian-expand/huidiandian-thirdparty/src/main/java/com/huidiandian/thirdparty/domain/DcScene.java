package com.huidiandian.thirdparty.domain;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import java.io.Serializable;

import com.huidiandian.common.core.domain.BaseEntity;

/**
 * 创课工程场景片段对象 dc_scene
 * 
 * @author hdd
 * @date 2024-04-28
 */
public class DcScene extends BaseEntity {
    private static final long serialVersionUID = 1L;
    
    /** ID */
    private Long id;

    /** 工程ID */
    private Long projectId;

    /** 场景名称 */
    private String sceneName;

    /** 播报文本 */
    private String contentText;

    /** 背景地址 */
    private String backgroundUrl;

    /** 驱动音频 (可选) */
    private String audioUrl;

    /** 播放顺序 */
    private Integer orderNum;

    /** 局部样式配置 (JSON) */
    private String styleConfig;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public String getSceneName() {
        return sceneName;
    }

    public void setSceneName(String sceneName) {
        this.sceneName = sceneName;
    }

    public String getContentText() {
        return contentText;
    }

    public void setContentText(String contentText) {
        this.contentText = contentText;
    }

    public String getBackgroundUrl() {
        return backgroundUrl;
    }

    public void setBackgroundUrl(String backgroundUrl) {
        this.backgroundUrl = backgroundUrl;
    }

    public String getAudioUrl() {
        return audioUrl;
    }

    public void setAudioUrl(String audioUrl) {
        this.audioUrl = audioUrl;
    }

    public Integer getOrderNum() {
        return orderNum;
    }

    public void setOrderNum(Integer orderNum) {
        this.orderNum = orderNum;
    }

    public String getStyleConfig() {
        return styleConfig;
    }

    public void setStyleConfig(String styleConfig) {
        this.styleConfig = styleConfig;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("projectId", getProjectId())
            .append("sceneName", getSceneName())
            .append("contentText", getContentText())
            .append("backgroundUrl", getBackgroundUrl())
            .append("audioUrl", getAudioUrl())
            .append("orderNum", getOrderNum())
            .append("styleConfig", getStyleConfig())
            .toString();
    }
}
