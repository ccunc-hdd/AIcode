package com.huidiandian.thirdparty.mapper;

import java.util.List;
import com.huidiandian.thirdparty.domain.DhModel;

/**
 * 数字人模型Mapper接口
 */
public interface DhModelMapper 
{
    public DhModel selectDhModelById(Long id);
    public List<DhModel> selectDhModelList(DhModel dhModel);
    public int insertDhModel(DhModel dhModel);
    public int updateDhModel(DhModel dhModel);
    public int deleteDhModelById(Long id);
    public int deleteDhModelByIds(Long[] ids);
}
