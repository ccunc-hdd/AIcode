package com.huidiandian.ai.service.lowcode.pipeline;

/**
 * 结构化流水线 SSE 事件类型（借鉴 Dify 节点事件模型）。
 * <p>
 * 前端应以这些字段驱动进度状态；{@code message} 仅作展示。
 */
public final class PipelineEventType {

    public static final String PIPELINE_STARTED = "pipeline_started";
    public static final String STEP_STARTED = "step_started";
    public static final String STEP_RETRYING = "step_retrying";
    public static final String STEP_SUCCEEDED = "step_succeeded";
    public static final String STEP_FAILED = "step_failed";
    public static final String PIPELINE_FINISHED = "pipeline_finished";

    private PipelineEventType() {
    }
}
