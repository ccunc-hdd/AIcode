package com.huidiandian.lowcode.domain;

import java.io.Serializable;
import java.util.Date;

/**
 * 套件版本明细表对象 sys_suite_version
 */
public class SysSuiteVersion implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 版本ID，雪花ID */
    private Long id;

    /** 关联套件表ID */
    private Long suiteId;

    /** 版本号 */
    private String versionNum;

    /** 前端Vue源码包存储路径 */
    private String frontPackagePath;

    /** 数据库SQL脚本存储路径 */
    private String dbScriptPath;

    /** 低代码元数据大JSON文件存储路径 */
    private String metadataPath;

    /** 轻量结构描述 */
    private String suiteMetadata;

    /** 依赖的其他套件编码列表（JSON数组格式） */
    private String dependencies;

    /** 当前版本更新日志说明 */
    private String releaseNote;

    /** 状态：0正常可用，1已失效 */
    private String status;

    /** 发布人 */
    private String createBy;

    /** 发布时间 */
    private Date createTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getSuiteId() {
        return suiteId;
    }

    public void setSuiteId(Long suiteId) {
        this.suiteId = suiteId;
    }

    public String getVersionNum() {
        return versionNum;
    }

    public void setVersionNum(String versionNum) {
        this.versionNum = versionNum;
    }

    public String getFrontPackagePath() {
        return frontPackagePath;
    }

    public void setFrontPackagePath(String frontPackagePath) {
        this.frontPackagePath = frontPackagePath;
    }

    public String getDbScriptPath() {
        return dbScriptPath;
    }

    public void setDbScriptPath(String dbScriptPath) {
        this.dbScriptPath = dbScriptPath;
    }

    public String getMetadataPath() {
        return metadataPath;
    }

    public void setMetadataPath(String metadataPath) {
        this.metadataPath = metadataPath;
    }

    public String getSuiteMetadata() {
        return suiteMetadata;
    }

    public void setSuiteMetadata(String suiteMetadata) {
        this.suiteMetadata = suiteMetadata;
    }

    public String getDependencies() {
        return dependencies;
    }

    public void setDependencies(String dependencies) {
        this.dependencies = dependencies;
    }

    public String getReleaseNote() {
        return releaseNote;
    }

    public void setReleaseNote(String releaseNote) {
        this.releaseNote = releaseNote;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCreateBy() {
        return createBy;
    }

    public void setCreateBy(String createBy) {
        this.createBy = createBy;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    @Override
    public String toString() {
        return "SysSuiteVersion{" +
                "id=" + id +
                ", suiteId=" + suiteId +
                ", versionNum='" + versionNum + '\'' +
                ", frontPackagePath='" + frontPackagePath + '\'' +
                ", dbScriptPath='" + dbScriptPath + '\'' +
                ", metadataPath='" + metadataPath + '\'' +
                ", suiteMetadata='" + suiteMetadata + '\'' +
                ", dependencies='" + dependencies + '\'' +
                ", releaseNote='" + releaseNote + '\'' +
                ", status='" + status + '\'' +
                ", createBy='" + createBy + '\'' +
                ", createTime=" + createTime +
                '}';
    }
}
