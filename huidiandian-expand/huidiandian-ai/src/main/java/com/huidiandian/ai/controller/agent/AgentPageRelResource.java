package com.huidiandian.ai.controller.agent;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.huidiandian.ai.client.OctopApiClient;
import com.huidiandian.ai.domain.agent.AiAgentInfo;
import com.huidiandian.ai.domain.agent.AiAgentPageRel;
import com.huidiandian.ai.service.agent.IAgentPageRelService;
import com.huidiandian.ai.service.agent.IAgentService;
import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.common.utils.sign.Base64;

/**
 * 智能体页面关联Controller（伴随时调用）
 *
 * 核心接口分两类：
 *  1. CRUD（管理员配置哪些页面关联哪些智能体）
 *  2. byPage（前端业务页面动态查询当前页面可用的智能体，无需权限注解，登录即可访问）
 *
 * @author huidiandian
 */
@RestController
@RequestMapping("/agent/pageRel")
public class AgentPageRelResource extends BaseController {

    @Autowired
    private IAgentPageRelService pageRelService;

    @Autowired
    private IAgentService agentService;

    @Autowired
    private OctopApiClient octopClient;

    // ============ 前端伴随时调用（登录即可访问，不做细粒度权限） ============

    /**
     * 查询当前页面启用的智能体列表
     * 前端业务页面加载时自动调用，渲染 AgentEntryButton 入口
     */
    @GetMapping("/byPage/{pageId}")
    public AjaxResult byPage(@PathVariable Long pageId) {
        List<AiAgentPageRel> list = pageRelService.selectEnabledByPageId(pageId);
        return success(list);
    }

    /**
     * 按页面编码查询当前页面启用的智能体列表（伴随时调用）
     * 低代码页面渲染器用 route 的 pageCode 调本接口，无需 pageId。
     */
    @GetMapping("/byPageCode/{pageCode}")
    public AjaxResult byPageCode(@PathVariable String pageCode) {
        List<AiAgentPageRel> list = pageRelService.selectEnabledByPageCode(pageCode);
        return success(list);
    }

    /**
     * 生成 OCTOP 免登录嵌入参数
     * 前端 iframe src = octopBase + "/chat/{slug}?huidiandian_token={xxx}"
     * 注意：OCTOP 原生不支持 query-token SSO，当前返回的是直链 URL；
     *       后续可在 OCTOP 加自定义 cookie 注入后升级为真正的免登录嵌入。
     */
    @GetMapping("/embed-url/{relId}")
    public AjaxResult embedUrl(@PathVariable Long relId) {
        AiAgentPageRel rel = pageRelService.selectById(relId);
        if (rel == null) {
            return AjaxResult.error("页面关联配置不存在");
        }
        AiAgentInfo agent = agentService.selectById(rel.getAgentId());
        if (agent == null || agent.getOctopAgentSlug() == null) {
            return AjaxResult.error("智能体未构建或无智能体AI中台 slug");
        }
        String url = octopClient.buildAgentUrl(agent.getOctopAgentSlug());
        AjaxResult ajax = success();
        ajax.put("url", url);
        ajax.put("octopAgentSlug", agent.getOctopAgentSlug());
        ajax.put("octopAgentId", agent.getOctopAgentId());
        ajax.put("agentName", agent.getAgentName());
        return ajax;
    }

    // ============ 管理员 CRUD ============

    @PreAuthorize("@ss.hasPermi('agent:query')")
    @GetMapping("/byAgent/{agentId}")
    public AjaxResult byAgent(@PathVariable Long agentId) {
        return success(pageRelService.selectByAgentId(agentId));
    }

    @PreAuthorize("@ss.hasPermi('agent:edit')")
    @Log(title = "智能体页面关联", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody AiAgentPageRel entity) {
        return toAjax(pageRelService.insert(entity));
    }

    @PreAuthorize("@ss.hasPermi('agent:edit')")
    @Log(title = "智能体页面关联", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody AiAgentPageRel entity) {
        return toAjax(pageRelService.update(entity));
    }

    @PreAuthorize("@ss.hasPermi('agent:edit')")
    @Log(title = "智能体页面关联", businessType = BusinessType.DELETE)
    @DeleteMapping("/{id}")
    public AjaxResult remove(@PathVariable Long id) {
        return toAjax(pageRelService.deleteById(id));
    }
}
