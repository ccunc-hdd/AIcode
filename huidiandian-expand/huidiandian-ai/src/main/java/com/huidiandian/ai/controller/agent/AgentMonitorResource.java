package com.huidiandian.ai.controller.agent;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import com.huidiandian.ai.client.OctopApiClient;
import com.huidiandian.ai.config.OctopProperties;
import com.huidiandian.ai.domain.agent.AiAgentInfo;
import com.huidiandian.ai.domain.agent.AiAgentMonitor;
import com.huidiandian.ai.service.agent.IAgentMonitorService;
import com.huidiandian.ai.service.agent.IAgentService;
import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.common.utils.sign.Base64;

/**
 * 智能体运行监测Controller
 *
 * @author huidiandian
 */
@RestController
@RequestMapping("/agent/monitor")
public class AgentMonitorResource extends BaseController {

    @Autowired
    private IAgentMonitorService monitorService;

    @Autowired
    private IAgentService agentService;

    @Autowired
    private OctopApiClient octopClient;

    @Autowired
    private OctopProperties octopProps;

    // ============ 查询 ============

    @PreAuthorize("@ss.hasPermi('agent:monitor')")
    @GetMapping("/{agentId}/state")
    public AjaxResult latestState(@PathVariable Long agentId) {
        AiAgentMonitor state = monitorService.selectLatestState(agentId);
        return success(state);
    }

    @PreAuthorize("@ss.hasPermi('agent:monitor')")
    @GetMapping("/{agentId}/history")
    public AjaxResult history(@PathVariable Long agentId) {
        List<AiAgentMonitor> list = monitorService.selectHistory(agentId);
        return success(list);
    }

    /** 列出所有正在运行的智能体最新状态（监测首页用） */
    @PreAuthorize("@ss.hasPermi('agent:monitor')")
    @GetMapping("/overview")
    public AjaxResult overview() {
        List<AiAgentMonitor> list = monitorService.selectOverview();
        return success(list);
    }

    // ============ 手动刷新 ============

    /** 手动触发一次状态同步（绕过定时任务） */
    @PreAuthorize("@ss.hasPermi('agent:monitor')")
    @Log(title = "运行监测", businessType = BusinessType.UPDATE)
    @PostMapping("/{agentId}/refresh")
    public AjaxResult refresh(@PathVariable Long agentId) {
        int rows = monitorService.syncAgentFromOctop(agentId);
        return toAjax(rows);
    }

    /** 刷新所有智能体状态 */
    @PreAuthorize("@ss.hasPermi('agent:monitor')")
    @PostMapping("/refreshAll")
    public AjaxResult refreshAll() {
        int rows = monitorService.syncAllFromOctop();
        return AjaxResult.success("已刷新 " + rows + " 个智能体状态", rows);
    }

    // ============ SSE 实时推送 ============

    /**
     * SSE 实时推送单个智能体状态（前端 monitor.vue 用）
     *
     * 连接后立即推一次当前状态，之后每 15s 推一次，最多 20 分钟自动关闭
     * 前端定时轮询 /refresh 或 SSE 二选一都可
     */
    @PreAuthorize("@ss.hasPermi('agent:monitor')")
    @GetMapping(value = "/{agentId}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@PathVariable Long agentId) {
        SseEmitter emitter = new SseEmitter(20 * 60 * 1000L);
        // 立即推一次
        AiAgentMonitor state = monitorService.selectLatestState(agentId);
        if (state != null) {
            try { emitter.send(SseEmitter.event().name("state").data(state)); } catch (Exception ignored) {}
        }
        // 后台线程定时推
        Thread t = new Thread(() -> {
            try {
                long start = System.currentTimeMillis();
                while (System.currentTimeMillis() - start < 20 * 60 * 1000L) {
                    Thread.sleep(15000);
                    AiAgentMonitor s = monitorService.selectLatestState(agentId);
                    if (s != null) {
                        emitter.send(SseEmitter.event().name("state").data(s));
                    }
                }
                emitter.complete();
            } catch (Exception e) {
                emitter.complete();
            }
        }, "agent-monitor-sse-" + agentId);
        t.setDaemon(true);
        t.start();
        emitter.onCompletion(() -> {});
        emitter.onTimeout(() -> {});
        emitter.onError(e -> {});
        return emitter;
    }
}
