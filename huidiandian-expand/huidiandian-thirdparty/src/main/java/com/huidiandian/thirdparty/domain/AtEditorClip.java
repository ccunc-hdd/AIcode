package com.huidiandian.thirdparty.domain;

import java.io.Serializable;

public class AtEditorClip implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long trackId;
    private Long projectId;
    private String clipType;
    private String clipName;
    private String fileUrl;
    private Integer startTime;
    private Integer duration;
    private Integer offsetTime;
    private String textContent;
    private String extraData;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTrackId() { return trackId; }
    public void setTrackId(Long trackId) { this.trackId = trackId; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getClipType() { return clipType; }
    public void setClipType(String clipType) { this.clipType = clipType; }
    public String getClipName() { return clipName; }
    public void setClipName(String clipName) { this.clipName = clipName; }
    public String getFileUrl() { return fileUrl; }
    public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }
    public Integer getStartTime() { return startTime; }
    public void setStartTime(Integer startTime) { this.startTime = startTime; }
    public Integer getDuration() { return duration; }
    public void setDuration(Integer duration) { this.duration = duration; }
    public Integer getOffsetTime() { return offsetTime; }
    public void setOffsetTime(Integer offsetTime) { this.offsetTime = offsetTime; }
    public String getTextContent() { return textContent; }
    public void setTextContent(String textContent) { this.textContent = textContent; }
    public String getExtraData() { return extraData; }
    public void setExtraData(String extraData) { this.extraData = extraData; }
}
