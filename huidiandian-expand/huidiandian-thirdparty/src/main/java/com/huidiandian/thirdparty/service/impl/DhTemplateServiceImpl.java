package com.huidiandian.thirdparty.service.impl;

import java.util.List;
import com.huidiandian.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.thirdparty.mapper.DhTemplateMapper;
import com.huidiandian.thirdparty.domain.DhTemplate;
import com.huidiandian.thirdparty.service.IDhTemplateService;

/**
 * 数字人模板Service业务层处理
 */
@Service
public class DhTemplateServiceImpl implements IDhTemplateService 
{
    @Autowired
    private DhTemplateMapper dhTemplateMapper;

    @Override
    public DhTemplate selectDhTemplateById(Long id) {
        return dhTemplateMapper.selectDhTemplateById(id);
    }

    @Override
    public List<DhTemplate> selectDhTemplateList(DhTemplate dhTemplate) {
        return dhTemplateMapper.selectDhTemplateList(dhTemplate);
    }

    @Override
    public int insertDhTemplate(DhTemplate dhTemplate) {
        dhTemplate.setCreateTime(DateUtils.getNowDate());
        return dhTemplateMapper.insertDhTemplate(dhTemplate);
    }

    @Override
    public int updateDhTemplate(DhTemplate dhTemplate) {
        dhTemplate.setUpdateTime(DateUtils.getNowDate());
        return dhTemplateMapper.updateDhTemplate(dhTemplate);
    }

    @Override
    public int deleteDhTemplateByIds(Long[] ids) {
        return dhTemplateMapper.deleteDhTemplateByIds(ids);
    }
}
