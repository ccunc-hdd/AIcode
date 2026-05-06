package com.huidiandian.thirdparty.domain;

import java.io.Serializable;

public class AtTranscriptSegment implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String taskId;
    private String fileUrl;
    private Integer startMs;
    private Integer endMs;
    private String text;
    private String speakerId;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTaskId() { return taskId; }
    public void setTaskId(String taskId) { this.taskId = taskId; }
    public String getFileUrl() { return fileUrl; }
    public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }
    public Integer getStartMs() { return startMs; }
    public void setStartMs(Integer startMs) { this.startMs = startMs; }
    public Integer getEndMs() { return endMs; }
    public void setEndMs(Integer endMs) { this.endMs = endMs; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public String getSpeakerId() { return speakerId; }
    public void setSpeakerId(String speakerId) { this.speakerId = speakerId; }
}
