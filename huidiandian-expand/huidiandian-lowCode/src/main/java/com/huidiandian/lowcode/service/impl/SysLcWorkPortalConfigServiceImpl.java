package com.huidiandian.lowcode.service.impl;

import com.alibaba.fastjson2.JSON;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcWorkPortalBizStage;
import com.huidiandian.lowcode.domain.SysLcWorkPortalConfig;
import com.huidiandian.lowcode.domain.SysLcWorkPortalStatStage;
import com.huidiandian.lowcode.dto.WorkPortalConfigDTO;
import com.huidiandian.lowcode.mapper.SysLcWorkPortalBizStageMapper;
import com.huidiandian.lowcode.mapper.SysLcWorkPortalConfigMapper;
import com.huidiandian.lowcode.mapper.SysLcWorkPortalStatStageMapper;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.lowcode.service.ISysLcWorkPortalConfigService;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import com.huidiandian.lowcode.service.impl.helper.WorkPortalPageGenerator;
import com.huidiandian.lowcode.constant.LowCodeConstants;
import com.huidiandian.lowcode.service.impl.helper.WorkPortalRelateHelper;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 通用工作门户配置Service实现
 */
@Service
public class SysLcWorkPortalConfigServiceImpl implements ISysLcWorkPortalConfigService {

    private static final List<String> SELECT_COMPONENT_TYPES = Arrays.asList(
            "select", "radio", "checkbox", "tree-select", "cascader");

    @Autowired
    private SysLcWorkPortalConfigMapper configMapper;

    @Autowired
    private SysLcWorkPortalBizStageMapper bizStageMapper;

    @Autowired
    private SysLcWorkPortalStatStageMapper statStageMapper;

    @Autowired
    private ISysLcModelService modelService;

    @Autowired
    private WorkPortalRelateHelper relateHelper;

    @Autowired
    private WorkPortalPageGenerator pageGenerator;

    @Autowired
    private SysLcDynamicPageService dynamicPageService;

    @Override
    public WorkPortalConfigDTO selectById(Long id) {
        SysLcWorkPortalConfig config = configMapper.selectById(id);
        if (config == null) {
            return null;
        }
        WorkPortalConfigDTO dto = new WorkPortalConfigDTO();
        BeanUtils.copyProperties(config, dto);
        dto.setBizStages(bizStageMapper.selectByPortalConfigId(id));
        dto.setStatStages(statStageMapper.selectByPortalConfigId(id));
        return dto;
    }

    @Override
    public List<SysLcWorkPortalConfig> selectList(SysLcWorkPortalConfig query) {
        return configMapper.selectList(query);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int save(WorkPortalConfigDTO dto) {
        if (dto.getMainModelId() != null && dto.getCategoryId() == null) {
            SysLcModelTable mainModel = modelService.getModelTableById(dto.getMainModelId());
            if (mainModel != null) {
                dto.setCategoryId(mainModel.getCategoryId());
            }
        }
        boolean isNew = dto.getId() == null;
        if (isNew) {
            dto.setId(IdUtils.getSnowflakeId());
            dto.setCreateTime(DateUtils.getNowDate());
            dto.setCreateBy(SecurityUtils.getUsername());
            if (dto.getStatus() == null) {
                dto.setStatus("0");
            }
            if (dto.getShowTodoMsg() == null) {
                dto.setShowTodoMsg("1");
            }
            if (dto.getPublishStatus() == null) {
                dto.setPublishStatus("0");
            }
            configMapper.insert(dto);
        } else {
            dto.setUpdateTime(DateUtils.getNowDate());
            dto.setUpdateBy(SecurityUtils.getUsername());
            configMapper.update(dto);
            bizStageMapper.deleteByPortalConfigId(dto.getId());
            statStageMapper.deleteByPortalConfigId(dto.getId());
        }

        saveBizStages(dto);
        saveStatStages(dto);
        return 1;
    }

    private void saveBizStages(WorkPortalConfigDTO dto) {
        if (dto.getBizStages() == null) {
            return;
        }
        int order = 0;
        for (SysLcWorkPortalBizStage stage : dto.getBizStages()) {
            stage.setId(IdUtils.getSnowflakeId());
            stage.setPortalConfigId(dto.getId());
            if (stage.getOrderNum() == null) {
                stage.setOrderNum(order++);
            }
            if (stage.getShowMainPagination() == null) {
                stage.setShowMainPagination("1");
            }
            if (stage.getShowMainQuery() == null) {
                stage.setShowMainQuery("1");
            }
            if (stage.getShowSubBadge() == null) {
                stage.setShowSubBadge("0");
            }
            if (stage.getShowProgressBar() == null) {
                stage.setShowProgressBar("0");
            }
            if (stage.getSubLinkType() == null) {
                stage.setSubLinkType("0");
            }
            if (stage.getSubModelIds() != null && !(stage.getSubModelIds().startsWith("["))) {
                stage.setSubModelIds(JSON.toJSONString(stage.getSubModelIds().split(",")));
            }
            if (stage.getOtherModelIds() != null && !(stage.getOtherModelIds().startsWith("["))) {
                stage.setOtherModelIds(JSON.toJSONString(stage.getOtherModelIds().split(",")));
            }
            stage.setCreateTime(DateUtils.getNowDate());
            stage.setCreateBy(SecurityUtils.getUsername());
            bizStageMapper.insert(stage);
        }
    }

    private void saveStatStages(WorkPortalConfigDTO dto) {
        if (dto.getStatStages() == null) {
            return;
        }
        for (SysLcWorkPortalStatStage stage : dto.getStatStages()) {
            stage.setId(IdUtils.getSnowflakeId());
            stage.setPortalConfigId(dto.getId());
            if (stage.getOrderNum() == null) {
                stage.setOrderNum(1);
            }
            stage.setCreateTime(DateUtils.getNowDate());
            stage.setCreateBy(SecurityUtils.getUsername());
            statStageMapper.insert(stage);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteByIds(Long[] ids) {
        for (Long id : ids) {
            bizStageMapper.deleteByPortalConfigId(id);
            statStageMapper.deleteByPortalConfigId(id);
        }
        return configMapper.deleteByIds(ids);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long generatePortalPage(Long configId, String vueSource) throws Exception {
        WorkPortalConfigDTO dto = selectById(configId);
        if (dto == null) {
            throw new com.huidiandian.common.exception.ServiceException("配置不存在");
        }
        Long pageId = pageGenerator.generate(dto, vueSource);

        SysLcWorkPortalConfig update = new SysLcWorkPortalConfig();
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
        WorkPortalConfigDTO dto = selectById(configId);
        if (dto == null) {
            throw new com.huidiandian.common.exception.ServiceException("配置不存在");
        }
        SysLcModelTable mainModel = modelService.getModelTableById(dto.getMainModelId());
        if (mainModel == null) {
            throw new com.huidiandian.common.exception.ServiceException("主模块不存在");
        }
        return pageGenerator.buildConfigJsonPublic(dto, mainModel);
    }

    @Override
    public List<SysLcModelTable> listModelsByCategory(Long categoryId) {
        SysLcModelTable query = new SysLcModelTable();
        if (categoryId != null) {
            query.setCategoryId(categoryId);
        }
        return modelService.selectModelTableListWithParam(query);
    }

    @Override
    public List<SysLcModelTable> listSubModels(Long mainModelId) {
        return relateHelper.listRelatedSubModels(mainModelId);
    }

    @Override
    public List<SysLcPageSource> listPagesByCategory(Long categoryId) {
        SysLcPageSource query = new SysLcPageSource();
        query.setPageCategory(categoryId);
        return dynamicPageService.selectSourceList(query);
    }

    @Override
    public List<SysLcPageSource> listPages(Long categoryId, Long mainModelId, String type) {
        Long resolvedCategoryId = categoryId;
        if (resolvedCategoryId == null && mainModelId != null) {
            SysLcModelTable model = modelService.getModelTableById(mainModelId);
            if (model != null) {
                resolvedCategoryId = model.getCategoryId();
            }
        }
        if (resolvedCategoryId == null) {
            return new ArrayList<>();
        }
        SysLcPageSource query = new SysLcPageSource();
        query.setPageCategory(resolvedCategoryId);
        if ("workbench".equals(type)) {
            query.setPageFunctionType(LowCodeConstants.PAGE_FUNC_ID_WORKBENCH);
        }
        return dynamicPageService.selectSourceList(query);
    }

    @Override
    public List<SysLcModelColumn> listSelectFields(Long modelId) {
        List<SysLcModelColumn> columns = modelService.selectModelColumnList(modelId);
        if (columns == null) {
            return new ArrayList<>();
        }
        return columns.stream()
                .filter(c -> c.getComponentType() != null
                        && SELECT_COMPONENT_TYPES.contains(c.getComponentType()))
                .collect(Collectors.toList());
    }
}
