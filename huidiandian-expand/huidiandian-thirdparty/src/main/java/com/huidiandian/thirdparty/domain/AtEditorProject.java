package com.huidiandian.thirdparty.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

public class AtEditorProject implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String projectName;
    private Integer status;
    private Integer duration;
    private String properties;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    private String createBy;
    
    // Tracks for the project
    private List<AtEditorTrack> tracks;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getProjectName() { return projectName; }
    public void setProjectName(String projectName) { this.projectName = projectName; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public Integer getDuration() { return duration; }
    public void setDuration(Integer duration) { this.duration = duration; }
    public String getProperties() { return properties; }
    public void setProperties(String properties) { this.properties = properties; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }
    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }
    public List<AtEditorTrack> getTracks() { return tracks; }
    public void setTracks(List<AtEditorTrack> tracks) { this.tracks = tracks; }
}
