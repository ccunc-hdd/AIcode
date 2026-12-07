package com.huidiandian.ai.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.ai.domain.Prompt;
import com.huidiandian.ai.domain.vo.PromptReqVo;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.enums.LimitType;
import com.github.pagehelper.PageHelper;
import com.huidiandian.common.core.page.PageDomain;
import com.huidiandian.common.core.page.TableSupport;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.sql.SqlUtil;

/**
 * AI提示词Controller
 * 
 * @author huidiandian
 */
@RateLimiter(time = 60, count = 120, limitType = LimitType.IP)
@RestController
@RequestMapping("/ai/prompt")
public class PromptController extends BaseController {
    @Autowired
    private IPromptService promptService;

    /**
     * 查询AI提示词列表
     */
    @PreAuthorize("@ss.hasPermi('ai:prompt:list')")
    @GetMapping("/list")
    public TableDataInfo list(Prompt aiPrompt) {
        PageDomain pageDomain = TableSupport.buildPageRequest();
        if (StringUtils.isEmpty(pageDomain.getOrderByColumn())) {
            pageDomain.setOrderByColumn("id");
            pageDomain.setIsAsc("descending");
        }
        PageHelper.startPage(pageDomain.getPageNum(), pageDomain.getPageSize(), SqlUtil.escapeOrderBySql(pageDomain.getOrderBy())).setReasonable(pageDomain.getReasonable());
        List<Prompt> list = promptService.selectPromptList(aiPrompt);
        return getDataTable(list);
    }

    /**
     * 获取AI提示词详细信息
     */
    @PreAuthorize("@ss.hasPermi('ai:prompt:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return success(promptService.selectPromptById(id));
    }

    /**
     * 新增AI提示词
     */
    @PreAuthorize("@ss.hasPermi('ai:prompt:add')")
    @Log(title = "AI提示词", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody Prompt aiPrompt) {
        return toAjax(promptService.insertPrompt(aiPrompt));
    }

    /**
     * 修改AI提示词
     */
    @PreAuthorize("@ss.hasPermi('ai:prompt:edit')")
    @Log(title = "AI提示词", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody Prompt aiPrompt) {
        return toAjax(promptService.updatePrompt(aiPrompt));
    }

    /**
     * 删除AI提示词
     */
    @PreAuthorize("@ss.hasPermi('ai:prompt:remove')")
    @Log(title = "AI提示词", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(promptService.deletePromptByIds(ids));
    }

    /**
     * 获取AI提示词详细信息
     */
    @GetMapping("/detail")
    public AjaxResult detail(PromptReqVo vo) {
        String result = promptService.detail(vo);
        AjaxResult ajax = AjaxResult.success();
        ajax.put("content", result);
        return ajax;
    }

    /**
     * 获取AI提示词详细信息
     */
    @GetMapping(value = "/link", produces = "text/plain;charset=UTF-8")
    @ResponseBody
    public String link(PromptReqVo vo) {
        String result = promptService.prompt(vo);
        return result;
    }

    /**
     * 从主库同步全量提示词
     */
    @PreAuthorize("@ss.hasPermi('ai:prompt:edit')")
    @Log(title = "AI提示词同步", businessType = BusinessType.UPDATE)
    @PostMapping("/syncFromMaster")
    public AjaxResult syncFromMaster() {
        promptService.syncFromMaster();
        return success();
    }
}
