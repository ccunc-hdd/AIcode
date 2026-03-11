package com.huidiandian.ai.mapper;

import com.huidiandian.ai.domain.AuxiliaryRule;
import java.util.List;

/**
 * 辅助规则Mapper接口
 * 
 * @author huidiandian
 */
public interface AuxiliaryRuleMapper {
    /**
     * 查询辅助规则
     * 
     * @param id 辅助规则主键
     * @return 辅助规则
     */
    public AuxiliaryRule selectAuxiliaryRuleById(Long id);

    /**
     * 查询辅助规则列表
     * 
     * @param aiAuxiliaryRule 辅助规则
     * @return 辅助规则集合
     */
    public List<AuxiliaryRule> selectAuxiliaryRuleList(AuxiliaryRule aiAuxiliaryRule);

    /**
     * 新增辅助规则
     * 
     * @param aiAuxiliaryRule 辅助规则
     * @return 结果
     */
    public int insertAuxiliaryRule(AuxiliaryRule aiAuxiliaryRule);

    /**
     * 修改辅助规则
     * 
     * @param aiAuxiliaryRule 辅助规则
     * @return 结果
     */
    public int updateAuxiliaryRule(AuxiliaryRule aiAuxiliaryRule);

    /**
     * 删除辅助规则
     * 
     * @param id 辅助规则主键
     * @return 结果
     */
    public int deleteAuxiliaryRuleById(Long id);
}
