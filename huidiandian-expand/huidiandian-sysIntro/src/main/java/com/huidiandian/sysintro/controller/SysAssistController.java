package com.huidiandian.sysintro.controller;

import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.sysintro.service.ISysIntroService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * AI 测试助手控制器（向导步骤进度记录）
 * 
 * @author huidiandian
 */
@RestController
@RequestMapping("/sysintro/assist")
public class SysAssistController extends BaseController {

    @Autowired
    private ISysIntroService sysIntroService;

    /**
     * 获取向导各步骤的完成进度（步骤ID -> 进度百分比）
     */
    @GetMapping("/step/progress")
    public AjaxResult stepProgress() {
        Map<String, Integer> progress = sysIntroService.getStepProgress();
        return success(progress);
    }

    /**
     * 标记指定步骤已完成（进度 100）并持久化
     * 
     * @param stepId 步骤ID（1检查关联模块、2设置字段分组、3配置工作流、4添加测试数据）
     */
    @PostMapping("/step/finish/{stepId}")
    public AjaxResult finishStep(@PathVariable Integer stepId) {
        if (stepId == null || stepId < 1 || stepId > 4) {
            return error("步骤ID不合法");
        }
        sysIntroService.markStepFinished(stepId);
        return success();
    }
}
