package com.huidiandian.ai.controller.agent;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.huidiandian.ai.domain.agent.AiAgentBuild;
import com.huidiandian.ai.service.agent.IAgentBuildService;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;

/**
 * 智能体构建部署Controller
 *
 * @author huidiandian
 */
@RestController
@RequestMapping("/agent/build")
public class AgentBuildResource extends BaseController {

    @Autowired
    private IAgentBuildService buildService;

    /** 一键构建智能体 */
    @PostMapping("/{agentId}")
    public AjaxResult build(@PathVariable Long agentId) {
        AiAgentBuild build = buildService.buildAgent(agentId);
        return success(build);
    }

    /** 查询构建记录 */
    @GetMapping("/{agentId}/records")
    public AjaxResult records(@PathVariable Long agentId) {
        List<AiAgentBuild> list = buildService.selectBuildRecordsByAgentId(agentId);
        return success(list);
    }

    /** 查询最新构建记录 */
    @GetMapping("/{agentId}/latest")
    public AjaxResult latest(@PathVariable Long agentId) {
        AiAgentBuild build = buildService.selectLatestBuild(agentId);
        return success(build);
    }

    /** 停止智能体 */
    @PostMapping("/{agentId}/stop")
    public AjaxResult stop(@PathVariable Long agentId) {
        buildService.stopAgent(agentId);
        return success();
    }

    /** 重载智能体 */
    @PostMapping("/{agentId}/reload")
    public AjaxResult reload(@PathVariable Long agentId) {
        buildService.reloadAgent(agentId);
        return success();
    }
}
