package com.huidiandian.thirdparty.service;

import java.util.List;
import com.huidiandian.thirdparty.domain.DhTemplate;

/**
 * 数字人模板Service接口
 */
public interface IDhTemplateService 
{
    public DhTemplate selectDhTemplateById(Long id);
    public List<DhTemplate> selectDhTemplateList(DhTemplate dhTemplate);
    public int insertDhTemplate(DhTemplate dhTemplate);
    public int updateDhTemplate(DhTemplate dhTemplate);
    public int deleteDhTemplateByIds(Long[] ids);
}
