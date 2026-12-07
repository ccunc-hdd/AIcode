package com.huidiandian.ai.service;

import com.huidiandian.ai.domain.AuxiliaryRule;

/**
 * 辅助规则Service接口
 * 
 * @author huidiandian
 */
public interface IAuxiliaryRuleService {
    /**
     * 获取辅助规则（不存在则创建）
     * 
     * @return 辅助规则
     */
    public AuxiliaryRule selectOrCreate();

    /**
     * 更新辅助规则
     * 
     * @param aiAuxiliaryRule 辅助规则
     * @return 结果
     */
    public int update(AuxiliaryRule aiAuxiliaryRule);
}
