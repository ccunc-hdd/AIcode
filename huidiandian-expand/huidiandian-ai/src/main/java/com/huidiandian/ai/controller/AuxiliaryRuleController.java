package com.huidiandian.ai.controller;

import com.huidiandian.ai.domain.AuxiliaryRule;
import com.huidiandian.ai.service.IAuxiliaryRuleService;
import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.R;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 辅助规则Controller
 * 
 * @author huidiandian
 */
@RestController
@RequestMapping("/ai/auxiliaryRule")
public class AuxiliaryRuleController extends BaseController {
    @Autowired
    private IAuxiliaryRuleService auxiliaryRuleService;

    /**
     * 获取辅助规则详情
     */
    @GetMapping("/detail")
    public R<AuxiliaryRule> detail() {
        return R.ok(auxiliaryRuleService.selectOrCreate());
    }

    /**
     * 更新辅助规则
     */
    @PreAuthorize("@ss.hasPermi('ai:auxiliaryRule:edit')")
    @PutMapping
    public R<Integer> update(@RequestBody AuxiliaryRule aiAuxiliaryRule) {
        return R.ok(auxiliaryRuleService.update(aiAuxiliaryRule));
    }
}
