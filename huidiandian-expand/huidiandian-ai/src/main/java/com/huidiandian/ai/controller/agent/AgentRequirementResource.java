package com.huidiandian.ai.controller.agent;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.huidiandian.ai.domain.agent.AiAgentRequirement;
import com.huidiandian.ai.service.agent.IAgentRequirementService;
import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.enums.BusinessType;

/**
 * 智能体需求分析Controller
 *
 * 供「智能体开发」步骤按 agent_id 落库/回读需求记录：
 * 先建 ai_agent_info（DRAFT），再写 ai_agent_requirement（agent_id 非空）。
 *
 * @author huidiandian
 */
@RestController
@RequestMapping("/agent/requirement")
public class AgentRequirementResource extends BaseController {

    @Autowired
    private IAgentRequirementService requirementService;

    /** 分页查询需求记录（可按 appId / subsystemId / analysisStatus 过滤） */
    @PreAuthorize("@ss.hasPermi('agent:query')")
    @GetMapping("/list")
    public TableDataInfo list(AiAgentRequirement query) {
        startPage();
        List<AiAgentRequirement> list = requirementService.selectList(query);
        return getDataTable(list);
    }

    /** 按智能体查需求记录 */
    @PreAuthorize("@ss.hasPermi('agent:query')")
    @GetMapping("/byAgent/{agentId}")
    public AjaxResult byAgent(@PathVariable Long agentId) {
        return success(requirementService.selectByAgentId(agentId));
    }

    /** 按主键查需求记录 */
    @PreAuthorize("@ss.hasPermi('agent:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(requirementService.selectById(id));
    }

    /** 新增需求记录 */
    @PreAuthorize("@ss.hasPermi('agent:edit')")
    @Log(title = "智能体需求分析", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody AiAgentRequirement entity) {
        return toAjax(requirementService.insert(entity));
    }

    /** 修改需求记录 */
    @PreAuthorize("@ss.hasPermi('agent:edit')")
    @Log(title = "智能体需求分析", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody AiAgentRequirement entity) {
        return toAjax(requirementService.update(entity));
    }

    /** 删除需求记录 */
    @PreAuthorize("@ss.hasPermi('agent:edit')")
    @Log(title = "智能体需求分析", businessType = BusinessType.DELETE)
    @DeleteMapping("/{id}")
    public AjaxResult remove(@PathVariable Long id) {
        return toAjax(requirementService.deleteById(id));
    }

    /** 按智能体删除需求记录 */
    @PreAuthorize("@ss.hasPermi('agent:edit')")
    @Log(title = "智能体需求分析", businessType = BusinessType.DELETE)
    @DeleteMapping("/byAgent/{agentId}")
    public AjaxResult removeByAgent(@PathVariable Long agentId) {
        return toAjax(requirementService.deleteByAgentId(agentId));
    }
}
