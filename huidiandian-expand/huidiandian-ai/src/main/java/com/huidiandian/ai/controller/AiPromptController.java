package com.huidiandian.ai.controller;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.huidiandian.common.annotation.Log;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.enums.BusinessType;
import com.huidiandian.ai.domain.AiPrompt;
import com.huidiandian.ai.service.IAiPromptService;
import com.huidiandian.common.utils.poi.ExcelUtil;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.enums.LimitType;

/**
 * AI提示词Controller
 * 
 * @author huidiandian
 */
@RateLimiter(time = 60, count = 60, limitType = LimitType.IP)
@RestController
@RequestMapping("/ai/prompt")
public class AiPromptController extends BaseController
{
    @Autowired
    private IAiPromptService aiPromptService;

    /**
     * 查询AI提示词列表
     */
    @PreAuthorize("@ss.hasPermi('ai:prompt:list')")
    @GetMapping("/list")
    public TableDataInfo list(AiPrompt aiPrompt)
    {
        startPage();
        List<AiPrompt> list = aiPromptService.selectAiPromptList(aiPrompt);
        return getDataTable(list);
    }

    /**
     * 获取AI提示词详细信息
     */
    @PreAuthorize("@ss.hasPermi('ai:prompt:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(aiPromptService.selectAiPromptById(id));
    }

    /**
     * 新增AI提示词
     */
    @PreAuthorize("@ss.hasPermi('ai:prompt:add')")
    @Log(title = "AI提示词", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody AiPrompt aiPrompt)
    {
        return toAjax(aiPromptService.insertAiPrompt(aiPrompt));
    }

    /**
     * 修改AI提示词
     */
    @PreAuthorize("@ss.hasPermi('ai:prompt:edit')")
    @Log(title = "AI提示词", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody AiPrompt aiPrompt)
    {
        return toAjax(aiPromptService.updateAiPrompt(aiPrompt));
    }

    /**
     * 删除AI提示词
     */
    @PreAuthorize("@ss.hasPermi('ai:prompt:remove')")
    @Log(title = "AI提示词", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(aiPromptService.deleteAiPromptByIds(ids));
    }
}
