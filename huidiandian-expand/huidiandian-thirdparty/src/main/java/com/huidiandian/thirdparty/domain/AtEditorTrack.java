package com.huidiandian.thirdparty.domain;

import java.io.Serializable;
import java.util.List;

public class AtEditorTrack implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long projectId;
    private String trackType;
    private String trackName;
    private Integer orderNum;
    
    // Clips in this track
    private List<AtEditorClip> clips;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getTrackType() { return trackType; }
    public void setTrackType(String trackType) { this.trackType = trackType; }
    public String getTrackName() { return trackName; }
    public void setTrackName(String trackName) { this.trackName = trackName; }
    public Integer getOrderNum() { return orderNum; }
    public void setOrderNum(Integer orderNum) { this.orderNum = orderNum; }
    public List<AtEditorClip> getClips() { return clips; }
    public void setClips(List<AtEditorClip> clips) { this.clips = clips; }
}
