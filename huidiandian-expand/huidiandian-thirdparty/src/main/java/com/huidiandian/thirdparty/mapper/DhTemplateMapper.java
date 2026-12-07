package com.huidiandian.thirdparty.mapper;

import java.util.List;
import com.huidiandian.thirdparty.domain.DhTemplate;

/**
 * 数字人模板Mapper接口
 */
public interface DhTemplateMapper 
{
    public DhTemplate selectDhTemplateById(Long id);
    public List<DhTemplate> selectDhTemplateList(DhTemplate dhTemplate);
    public int insertDhTemplate(DhTemplate dhTemplate);
    public int updateDhTemplate(DhTemplate dhTemplate);
    public int deleteDhTemplateById(Long id);
    public int deleteDhTemplateByIds(Long[] ids);
}
