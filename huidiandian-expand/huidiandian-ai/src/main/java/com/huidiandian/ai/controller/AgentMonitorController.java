package com.huidiandian.ai.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.huidiandian.ai.service.agent.AgentTaskQueueManager;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;

/**
 * AI Agent 任务监控
 *
 * @author huidiandian
 */
@RestController
@RequestMapping("/ai/agentMonitor")
public class AgentMonitorController extends BaseController {

    @Autowired
    @Qualifier("agentRedisTemplate")
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private AgentTaskQueueManager taskQueueManager;

    /**
     * 查询进行中的任务（PENDING / RUNNING）
     */
    @GetMapping("/running-tasks")
    public AjaxResult getRunningTasks() {
        List<Map<Object, Object>> tasks = new ArrayList<>();
        try (Cursor<String> cursor = redisTemplate.scan(
                ScanOptions.scanOptions()
                        .match(AgentTaskQueueManager.KEY_TASK_STATUS_PREFIX + "*")
                        .count(100)
                        .build())) {
            while (cursor.hasNext()) {
                Map<Object, Object> entry = redisTemplate.opsForHash().entries(cursor.next());
                Object status = entry.get("status");
                if ("RUNNING".equals(status) || "PENDING".equals(status)
                        || "WAITING_USER_INPUT".equals(status)) {
                    tasks.add(entry);
                }
            }
        } catch (Exception e) {
            return error("查询运行中任务失败: " + e.getMessage());
        }
        return success(tasks);
    }

    /**
     * 任务与锁统计
     */
    @GetMapping("/stats")
    public AjaxResult getStats() {
        long total = 0;
        long running = 0;
        long locks = 0;
        try (Cursor<String> cursor = redisTemplate.scan(
                ScanOptions.scanOptions()
                        .match(AgentTaskQueueManager.KEY_TASK_STATUS_PREFIX + "*")
                        .count(100)
                        .build())) {
            while (cursor.hasNext()) {
                total++;
                if ("RUNNING".equals(redisTemplate.opsForHash().get(cursor.next(), "status"))) {
                    running++;
                }
            }
        } catch (Exception e) {
            return error("统计任务失败: " + e.getMessage());
        }
        try (Cursor<String> cursor = redisTemplate.scan(
                ScanOptions.scanOptions()
                        .match(AgentTaskQueueManager.KEY_PAGE_LOCK_PREFIX + "*")
                        .count(100)
                        .build())) {
            while (cursor.hasNext()) {
                cursor.next();
                locks++;
            }
        } catch (Exception e) {
            return error("统计页面锁失败: " + e.getMessage());
        }
        Map<String, Object> stats = new HashMap<>(taskQueueManager.getMetrics());
        stats.put("totalTasks24h", total);
        stats.put("runningTasks", running);
        stats.put("activeLocks", locks);
        return success(stats);
    }
}
