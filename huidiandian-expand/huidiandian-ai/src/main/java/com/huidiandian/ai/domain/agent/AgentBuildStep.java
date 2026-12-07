package com.huidiandian.ai.domain.agent;

import java.io.Serializable;

/**
 * 构建结构化步骤（R2）。
 * <p>构建 7 步中每一步的状态记录，序列化后落 ai_agent_build.steps_json，
 * 同时随 R1 构建响应与 R3 /full 回读直接返回，调用方无需再单独查构建日志。
 * <p>status 三值：{@code ok} / {@code skipped} / {@code failed}。
 * <p>code 为机器可判别码，如：{@code MCP_NO_SERVER_URL} / {@code KNOWLEDGE_REUSED} /
 * {@code KNOWLEDGE_LIMIT}；无特定码时为 null。
 *
 * @author huidiandian
 */
public class AgentBuildStep implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 步骤序号 1..7 */
    private Integer no;
    /** 步骤名称 */
    private String name;
    /** 状态：ok / skipped / failed */
    private String status;
    /** 详情摘要，如 "2/2"、"reuse id=91" */
    private String detail;
    /** 机器可判别状态码，可空 */
    private String code;
    /** 人类可读消息（失败原因等），可空 */
    private String message;

    public AgentBuildStep() {
    }

    public AgentBuildStep(Integer no, String name) {
        this.no = no;
        this.name = name;
    }

    public Integer getNo() {
        return no;
    }

    public void setNo(Integer no) {
        this.no = no;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
