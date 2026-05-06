package com.huidiandian.thirdparty.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 实时通知推送 Controller
 */
@Tag(name = "实时通知接口")
@RestController
@RequestMapping("/ai/notify")
public class NotificationController extends BaseController
{
    private final ConcurrentHashMap<String, SseEmitter> emitters = new ConcurrentHashMap<>();

    /**
     * 基于 SSE 的单向推送通道
     */
    @Operation(summary = "建立SSE连接")
    @GetMapping("/sse/{clientId}")
    public SseEmitter connectSse(@PathVariable("clientId") String clientId)
    {
        SseEmitter emitter = new SseEmitter(3600000L); // 1小时超时
        emitters.put(clientId, emitter);
        
        emitter.onCompletion(() -> emitters.remove(clientId));
        emitter.onTimeout(() -> emitters.remove(clientId));
        
        try {
            emitter.send(SseEmitter.event().name("connect").data("SSE 连接成功"));
        } catch (IOException e) {
            emitters.remove(clientId);
        }
        
        return emitter;
    }

    /**
     * 兜底的轮询接口，获取任务进度百分比
     */
    @GetMapping("/tasks/{taskId}/progress")
    public AjaxResult getTaskProgress(@PathVariable("taskId") Long taskId)
    {
        // 模拟返回任务进度
        return success("查询进度成功").put("progress", 50);
    }
}
