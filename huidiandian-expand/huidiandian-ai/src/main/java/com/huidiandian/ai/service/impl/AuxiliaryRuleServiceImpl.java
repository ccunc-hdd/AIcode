package com.huidiandian.ai.service.impl;

import com.huidiandian.ai.domain.AuxiliaryRule;
import com.huidiandian.ai.mapper.AuxiliaryRuleMapper;
import com.huidiandian.ai.service.IAuxiliaryRuleService;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 辅助规则Service业务层处理
 * 
 * @author huidiandian
 */
@Service
public class AuxiliaryRuleServiceImpl implements IAuxiliaryRuleService {
    @Autowired
    private AuxiliaryRuleMapper aiAuxiliaryRuleMapper;

    /**
     * 获取辅助规则（不存在则创建）
     * 
     * @return 辅助规则
     */
    @Override
    public AuxiliaryRule selectOrCreate() {
        AuxiliaryRule rule = aiAuxiliaryRuleMapper.selectAuxiliaryRuleById(1L);
        if (rule == null) {
            rule = new AuxiliaryRule();
            rule.setId(1L);
            rule.setCreateTime(DateUtils.getNowDate());
            rule.setCreateBy(SecurityUtils.getUsername());
            aiAuxiliaryRuleMapper.insertAuxiliaryRule(rule);
        }
        return rule;
    }

    /**
     * 更新辅助规则
     * 
     * @param aiAuxiliaryRule 辅助规则
     * @return 结果
     */
    @Override
    public int update(AuxiliaryRule aiAuxiliaryRule) {
        aiAuxiliaryRule.setId(1L);
        aiAuxiliaryRule.setUpdateBy(SecurityUtils.getUsername());
        aiAuxiliaryRule.setUpdateTime(DateUtils.getNowDate());
        return aiAuxiliaryRuleMapper.updateAuxiliaryRule(aiAuxiliaryRule);
    }
}
