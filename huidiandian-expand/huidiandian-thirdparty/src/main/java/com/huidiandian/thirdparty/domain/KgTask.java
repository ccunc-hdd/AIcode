package com.huidiandian.thirdparty.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.io.Serializable;
import java.util.Date;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 异步任务管理实体类 kg_task
 * 
 * @author hdd
 * @date 2024-04-28
 */
public class KgTask implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** ID */
    private Long id;

    /** 任务类型 */
    private String taskType;

    /** 任务名称 */
    private String taskName;

    /** 业务ID */
    private String bizId;

    /** 状态 */
    private String status;

    /** 进度 (0-100) */
    private Integer progress;

    /** 输入参数 (JSON) */
    private String inputParams;

    /** 输出结果 (JSON) */
    private String outputResult;

    /** 错误信息 */
    private String errorMsg;

    /** 服务商任务ID */
    private String providerTaskId;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    /** 更新时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    public void setId(Long id) { this.id = id; }
    public Long getId() { return id; }
    public void setTaskType(String taskType) { this.taskType = taskType; }
    public String getTaskType() { return taskType; }
    public void setTaskName(String taskName) { this.taskName = taskName; }
    public String getTaskName() { return taskName; }
    public void setBizId(String bizId) { this.bizId = bizId; }
    public String getBizId() { return bizId; }
    public void setStatus(String status) { this.status = status; }
    public String getStatus() { return status; }
    public void setProgress(Integer progress) { this.progress = progress; }
    public Integer getProgress() { return progress; }
    public void setInputParams(String inputParams) { this.inputParams = inputParams; }
    public String getInputParams() { return inputParams; }
    public void setOutputResult(String outputResult) { this.outputResult = outputResult; }
    public String getOutputResult() { return outputResult; }
    public void setErrorMsg(String errorMsg) { this.errorMsg = errorMsg; }
    public String getErrorMsg() { return errorMsg; }
    public void setProviderTaskId(String providerTaskId) { this.providerTaskId = providerTaskId; }
    public String getProviderTaskId() { return providerTaskId; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public Date getCreateTime() { return createTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }
    public Date getUpdateTime() { return updateTime; }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("taskType", getTaskType())
            .append("taskName", getTaskName())
            .append("bizId", getBizId())
            .append("status", getStatus())
            .append("progress", getProgress())
            .append("inputParams", getInputParams())
            .append("outputResult", getOutputResult())
            .append("errorMsg", getErrorMsg())
            .append("providerTaskId", getProviderTaskId())
            .append("createTime", getCreateTime())
            .append("updateTime", getUpdateTime())
            .toString();
    }
}
