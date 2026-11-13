package com.huidiandian.ai.controller.agent;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.huidiandian.ai.domain.agent.*;
import com.huidiandian.ai.service.agent.IAgentDesignService;
import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.BusinessType;

/**
 * 智能体详细设计Controller
 *
 * @author huidiandian
 */
@RestController
@RequestMapping("/agent/design")
public class AgentDesignResource extends BaseController {

    @Autowired
    private IAgentDesignService designService;

    // ============ 智能体设计 ============

    /** 查询智能体设计（不传version则返回最新） */
    @PreAuthorize("@ss.hasPermi('agent:query')")
    @GetMapping("/{agentId}")
    public AjaxResult getDesign(@PathVariable Long agentId,
                                @RequestParam(required = false) Integer version) {
        return success(designService.selectDesign(agentId, version));
    }

    /** 保存设计（新增或更新） */
    @PreAuthorize("@ss.hasPermi('agent:edit')")
    @Log(title = "智能体详细设计", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult saveDesign(@RequestBody AiAgentDesign entity) {
        if (entity.getId() == null) {
            return toAjax(designService.insertDesign(entity));
        }
        return toAjax(designService.updateDesign(entity));
    }

    // ============ Skill ============

    /** 查询智能体所有Skill */
    @PreAuthorize("@ss.hasPermi('agent:query')")
    @GetMapping("/{agentId}/skills")
    public AjaxResult listSkills(@PathVariable Long agentId) {
        return success(designService.selectSkillsByAgentId(agentId));
    }

    @PreAuthorize("@ss.hasPermi('agent:edit')")
    @Log(title = "智能体Skill", businessType = BusinessType.INSERT)
    @PostMapping("/skill")
    public AjaxResult addSkill(@RequestBody AiAgentSkill entity) {
        return toAjax(designService.insertSkill(entity));
    }

    @PreAuthorize("@ss.hasPermi('agent:edit')")
    @Log(title = "智能体Skill", businessType = BusinessType.UPDATE)
    @PutMapping("/skill")
    public AjaxResult editSkill(@RequestBody AiAgentSkill entity) {
        return toAjax(designService.updateSkill(entity));
    }

    @PreAuthorize("@ss.hasPermi('agent:edit')")
    @Log(title = "智能体Skill", businessType = BusinessType.DELETE)
    @DeleteMapping("/skill/{id}")
    public AjaxResult removeSkill(@PathVariable Long id) {
        return toAjax(designService.deleteSkillById(id));
    }

    // ============ MCP ============

    @PreAuthorize("@ss.hasPermi('agent:query')")
    @GetMapping("/{agentId}/mcps")
    public AjaxResult listMcps(@PathVariable Long agentId) {
        return success(designService.selectMcpsByAgentId(agentId));
    }

    @PreAuthorize("@ss.hasPermi('agent:edit')")
    @Log(title = "智能体MCP", businessType = BusinessType.INSERT)
    @PostMapping("/mcp")
    public AjaxResult addMcp(@RequestBody AiAgentMcp entity) {
        return toAjax(designService.insertMcp(entity));
    }

    @PreAuthorize("@ss.hasPermi('agent:edit')")
    @Log(title = "智能体MCP", businessType = BusinessType.UPDATE)
    @PutMapping("/mcp")
    public AjaxResult editMcp(@RequestBody AiAgentMcp entity) {
        return toAjax(designService.updateMcp(entity));
    }

    @PreAuthorize("@ss.hasPermi('agent:edit')")
    @Log(title = "智能体MCP", businessType = BusinessType.DELETE)
    @DeleteMapping("/mcp/{id}")
    public AjaxResult removeMcp(@PathVariable Long id) {
        return toAjax(designService.deleteMcpById(id));
    }

    // ============ Knowledge ============

    @PreAuthorize("@ss.hasPermi('agent:query')")
    @GetMapping("/{agentId}/knowledge")
    public AjaxResult listKnowledge(@PathVariable Long agentId) {
        return success(designService.selectKnowledgeByAgentId(agentId));
    }

    @PreAuthorize("@ss.hasPermi('agent:edit')")
    @Log(title = "智能体知识库", businessType = BusinessType.INSERT)
    @PostMapping("/knowledge")
    public AjaxResult addKnowledge(@RequestBody AiAgentKnowledge entity) {
        return toAjax(designService.insertKnowledge(entity));
    }

    @PreAuthorize("@ss.hasPermi('agent:edit')")
    @Log(title = "智能体知识库", businessType = BusinessType.UPDATE)
    @PutMapping("/knowledge")
    public AjaxResult editKnowledge(@RequestBody AiAgentKnowledge entity) {
        return toAjax(designService.updateKnowledge(entity));
    }

    @PreAuthorize("@ss.hasPermi('agent:edit')")
    @Log(title = "智能体知识库", businessType = BusinessType.DELETE)
    @DeleteMapping("/knowledge/{id}")
    public AjaxResult removeKnowledge(@PathVariable Long id) {
        return toAjax(designService.deleteKnowledgeById(id));
    }
}
