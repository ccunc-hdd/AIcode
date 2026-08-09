package com.huidiandian.ai.controller;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.huidiandian.ai.domain.dto.AgentTaskSubmitRequest;
import com.huidiandian.ai.service.agent.AgentTaskQueueManager;
import com.huidiandian.ai.service.agent.AgentTaskSseManager;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;

/**
 * AI Agent 任务提交 / 状态 / SSE 日志
 *
 * @author huidiandian
 */
@RestController
@RequestMapping("/ai/agentTask")
public class AgentTaskController extends BaseController {

    @Autowired
    private AgentTaskQueueManager taskQueueManager;

    @Autowired
    private AgentTaskSseManager sseManager;

    /**
     * 提交 AI 任务，返回 taskId
     */
    @PostMapping("/submit")
    public AjaxResult submitTask(@RequestBody AgentTaskSubmitRequest req) {
        if (req == null) {
            return error("请求体不能为空");
        }
        String taskId = taskQueueManager.submitTask(
                req.getAppKey(), req.getPageCode(), req.getVuePath(), req.getTaskType());
        return success(Map.of("taskId", taskId));
    }

    /**
     * 前端订阅实时日志（SSE 长连接）
     */
    @GetMapping(value = "/{taskId}/logs", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribeTaskLogs(@PathVariable String taskId) {
        return sseManager.createEmitter(taskId);
    }

    /**
     * 前端轮询查询任务状态（兜底）
     */
    @GetMapping("/status/{taskId}")
    public AjaxResult getStatus(@PathVariable String taskId) {
        return success(taskQueueManager.getTaskStatus(taskId));
    }
}
