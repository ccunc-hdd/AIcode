package com.huidiandian.lowcode.controller;

import java.util.Date;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.page.TableDataInfo;
import com.huidiandian.lowcode.domain.AiLowcodeStepQualityLog;
import com.huidiandian.lowcode.service.IAiLowcodeStepQualityLogService;

/**
 * AI 步骤质量遥测看板入口。
 */
@RestController
@RequestMapping("/lowcode/aiStepQuality")
public class AiLowcodeStepQualityLogController extends BaseController {

    @Autowired
    private IAiLowcodeStepQualityLogService qualityLogService;

    /**
     * 分页查询质量明细。
     */
    @PreAuthorize("@ss.hasPermi('lowcode:aiStepQuality:list')")
    @GetMapping("/list")
    public TableDataInfo list(AiLowcodeStepQualityLog query) {
        startPage();
        List<AiLowcodeStepQualityLog> rows = qualityLogService.selectList(query);
        return getDataTable(rows);
    }

    /**
     * 按 step / model / prompt_version 聚合，含首轮/最终通过率与 P50/P95。
     */
    @PreAuthorize("@ss.hasPermi('lowcode:aiStepQuality:list')")
    @GetMapping("/aggregate")
    public AjaxResult aggregate(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date beginTime,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date endTime,
            @RequestParam(required = false) String stepId,
            @RequestParam(required = false) String model) {
        List<Map<String, Object>> rows = qualityLogService.aggregateByStepModelPromptVersion(
                beginTime, endTime, stepId, model);
        return success(rows);
    }
}
