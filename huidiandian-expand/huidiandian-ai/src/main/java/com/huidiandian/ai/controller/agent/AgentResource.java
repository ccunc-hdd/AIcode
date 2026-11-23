package com.huidiandian.ai.controller.agent;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.github.pagehelper.PageHelper;
import com.huidiandian.ai.client.OctopApiClient;
import com.huidiandian.ai.domain.agent.AiAgentInfo;
import com.huidiandian.ai.domain.dto.agent.AgentBundleRequest;
import com.huidiandian.ai.service.agent.IAgentBundleService;
import com.huidiandian.ai.service.agent.IAgentFullService;
import com.huidiandian.ai.service.agent.IAgentService;
import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.page.PageDomain;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.core.page.TableSupport;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.sql.SqlUtil;

/**
 * 智能体管理Controller
 *
 * @author huidiandian
 */
@RestController
@RequestMapping("/agent")
public class AgentResource extends BaseController {

    @Autowired
    private IAgentService agentService;

    @Autowired
    private OctopApiClient octopClient;

    @Autowired
    private IAgentBundleService bundleService;

    @Autowired
    private IAgentFullService fullService;

    /** 分页查询智能体列表 */
    @PreAuthorize("@ss.hasPermi('agent:list')")
    @GetMapping("/list")
    public TableDataInfo list(AiAgentInfo query) {
        PageDomain pageDomain = TableSupport.buildPageRequest();
        if (StringUtils.isEmpty(pageDomain.getOrderByColumn())) {
            pageDomain.setOrderByColumn("id");
            pageDomain.setIsAsc("descending");
        }
        PageHelper.startPage(pageDomain.getPageNum(), pageDomain.getPageSize(),
            SqlUtil.escapeOrderBySql(pageDomain.getOrderBy())).setReasonable(pageDomain.getReasonable());
        List<AiAgentInfo> list = agentService.selectList(query);
        return getDataTable(list);
    }

    /** 查询所有智能体（不分页） */
    @PreAuthorize("@ss.hasPermi('agent:list')")
    @GetMapping("/all")
    public AjaxResult all(AiAgentInfo query) {
        List<AiAgentInfo> list = agentService.selectList(query);
        return success(list);
    }

    /** 查询智能体详情 */
    @PreAuthorize("@ss.hasPermi('agent:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return success(agentService.selectById(id));
    }

    /**
     * R1 批量落库：一次事务提交一个智能体的全部落库内容，成功后按需触发构建并直接返回构建结果。
     */
    @PreAuthorize("@ss.hasPermi('agent:edit')")
    @Log(title = "智能体批量落库", businessType = BusinessType.INSERT)
    @PostMapping("/bundle")
    public AjaxResult bundle(@RequestBody AgentBundleRequest request) {
        return success(bundleService.bundle(request));
    }

    /**
     * R3 合并回读：一次请求返回一个智能体的全部状态（七表 + 构建历史 + octop 实况）。
     */
    @PreAuthorize("@ss.hasPermi('agent:list')")
    @GetMapping("/{id}/full")
    public AjaxResult full(@PathVariable("id") Long id) {
        return success(fullService.getFull(id));
    }

    /** 按agentCode查询 */
    @GetMapping("/code/{agentCode}")
    public AjaxResult byCode(@PathVariable String agentCode) {
        return success(agentService.selectByCode(agentCode));
    }

    /** 查询智能体的 OCTOP 对话页/控制台地址，避免前端硬编码 OCTOP 服务地址 */
    @GetMapping("/octop-url/{id}")
    public AjaxResult octopUrl(@PathVariable("id") Long id) {
        AiAgentInfo agent = agentService.selectById(id);
        if (agent == null) {
            return AjaxResult.error("智能体不存在");
        }
        AjaxResult ajax = success();
        String slug = agent.getOctopAgentSlug();
        ajax.put("chatUrl", StringUtils.isEmpty(slug) ? "" : octopClient.buildAgentUrl(slug));
        ajax.put("consoleUrl", agent.getOctopAgentId() == null ? "" : octopClient.buildAgentConsoleUrl(agent.getOctopAgentId()));
        return ajax;
    }

    /** 按页面ID查询可伴随时调用的智能体（登录用户即可访问） */
    @GetMapping("/byPage/{pageId}")
    public AjaxResult byPage(@PathVariable Long pageId) {
        List<AiAgentInfo> list = agentService.selectByPageId(pageId);
        return success(list);
    }

    /** 新增智能体 */
    @PreAuthorize("@ss.hasPermi('agent:add')")
    @Log(title = "智能体管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody AiAgentInfo entity) {
        return toAjax(agentService.insert(entity));
    }

    /** 修改智能体 */
    @PreAuthorize("@ss.hasPermi('agent:edit')")
    @Log(title = "智能体管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody AiAgentInfo entity) {
        return toAjax(agentService.update(entity));
    }

    /** 删除智能体 */
    @PreAuthorize("@ss.hasPermi('agent:remove')")
    @Log(title = "智能体管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{id}")
    public AjaxResult remove(@PathVariable Long id) {
        return toAjax(agentService.deleteById(id));
    }

    /** 批量删除 */
    @PreAuthorize("@ss.hasPermi('agent:remove')")
    @Log(title = "智能体管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/batch")
    public AjaxResult removeBatch(@RequestBody Long[] ids) {
        return toAjax(agentService.deleteByIds(ids));
    }
}
