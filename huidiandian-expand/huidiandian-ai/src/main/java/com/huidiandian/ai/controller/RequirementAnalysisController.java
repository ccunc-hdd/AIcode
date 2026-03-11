package com.huidiandian.ai.controller;

import com.huidiandian.ai.domain.RequirementAnalysis;
import com.huidiandian.ai.service.IRequirementAnalysisService;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 需求分析 Controller
 */
@RestController
@RequestMapping("/ai/requirementAnalysis")
public class RequirementAnalysisController extends BaseController {

    @Autowired
    private IRequirementAnalysisService requirementAnalysisService;

    /**
     * 获取详情
     */
    @GetMapping("/detail")
    public AjaxResult getDetail() {
        return success(requirementAnalysisService.getOrCreate());
    }

    /**
     * 提交/更新记录
     */
    @PostMapping
    public AjaxResult update(@RequestBody RequirementAnalysis requirementAnalysis) {
        return toAjax(requirementAnalysisService.save(requirementAnalysis));
    }
}
