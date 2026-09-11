package com.huidiandian.lowcode.service.impl;

import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.SysLcWorkbenchCategory;
import com.huidiandian.lowcode.domain.SysLcWorkbenchConfig;
import com.huidiandian.lowcode.dto.WorkbenchConfigDTO;
import com.huidiandian.lowcode.mapper.SysLcWorkbenchBizRuleMapper;
import com.huidiandian.lowcode.mapper.SysLcWorkbenchCategoryMapper;
import com.huidiandian.lowcode.mapper.SysLcWorkbenchConfigMapper;
import com.huidiandian.lowcode.service.ISysLcWorkbenchConfigService;
import com.huidiandian.lowcode.service.impl.helper.WorkbenchPageGenerator;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 通用工作台配置Service实现
 */
@Service
public class SysLcWorkbenchConfigServiceImpl implements ISysLcWorkbenchConfigService {

    @Autowired
    private SysLcWorkbenchConfigMapper configMapper;

    @Autowired
    private SysLcWorkbenchBizRuleMapper bizRuleMapper;

    @Autowired
    private SysLcWorkbenchCategoryMapper categoryMapper;

    @Autowired
    private WorkbenchPageGenerator pageGenerator;

    @Override
    public List<SysLcWorkbenchConfig> selectList(SysLcWorkbenchConfig query) {
        return configMapper.selectList(query);
    }

    @Override
    public WorkbenchConfigDTO selectById(Long id) {
        SysLcWorkbenchConfig config = configMapper.selectById(id);
        if (config == null) {
            return null;
        }
        WorkbenchConfigDTO dto = new WorkbenchConfigDTO();
        BeanUtils.copyProperties(config, dto);
        // 数据服务改由生成页 pageId 关联，配置侧不再维护业务规则
        dto.setCategories(categoryMapper.selectByWorkbenchId(id));
        return dto;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int save(WorkbenchConfigDTO dto) {
        boolean isNew = dto.getId() == null;
        if (dto.getCategoryEnabled() == null) {
            dto.setCategoryEnabled("0");
        }
        dto.getParams().put("updateLeftRight", true);
        if (isNew) {
            dto.setId(IdUtils.getSnowflakeId());
            dto.setCreateTime(DateUtils.getNowDate());
            dto.setCreateBy(SecurityUtils.getUsername());
            if (dto.getStatus() == null) {
                dto.setStatus("0");
            }
            if (dto.getPublishStatus() == null) {
                dto.setPublishStatus("0");
            }
            configMapper.insert(dto);
        } else {
            dto.setUpdateTime(DateUtils.getNowDate());
            dto.setUpdateBy(SecurityUtils.getUsername());
            configMapper.update(dto);
            categoryMapper.deleteByWorkbenchId(dto.getId());
        }
        saveCategories(dto);
        return 1;
    }

    private void saveCategories(WorkbenchConfigDTO dto) {
        if (!"1".equals(dto.getCategoryEnabled()) || dto.getCategories() == null) {
            return;
        }
        int order = 0;
        for (SysLcWorkbenchCategory category : dto.getCategories()) {
            category.setId(IdUtils.getSnowflakeId());
            category.setWorkbenchId(dto.getId());
            if (category.getOrderNum() == null) {
                category.setOrderNum(order++);
            }
            category.setCreateBy(SecurityUtils.getUsername());
            category.setCreateTime(DateUtils.getNowDate());
            categoryMapper.insert(category);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteByIds(Long[] ids) {
        for (Long id : ids) {
            bizRuleMapper.deleteByWorkbenchId(id);
            categoryMapper.deleteByWorkbenchId(id);
        }
        return configMapper.deleteByIds(ids);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long generateWorkbench(Long configId, String vueSource) throws Exception {
        WorkbenchConfigDTO dto = selectById(configId);
        if (dto == null) {
            throw new com.huidiandian.common.exception.ServiceException("配置不存在");
        }
        Long pageId = pageGenerator.generate(dto, vueSource);

        SysLcWorkbenchConfig update = new SysLcWorkbenchConfig();
        update.setId(configId);
        update.setPageId(pageId);
        update.setPublishStatus("1");
        update.setUpdateTime(DateUtils.getNowDate());
        update.setUpdateBy(SecurityUtils.getUsername());
        configMapper.update(update);
        return pageId;
    }

    @Override
    public Object buildConfigJson(Long configId) {
        WorkbenchConfigDTO dto = selectById(configId);
        if (dto == null) {
            throw new com.huidiandian.common.exception.ServiceException("配置不存在");
        }
        return pageGenerator.buildConfigJsonPublic(dto);
    }
}
