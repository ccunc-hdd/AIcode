package com.huidiandian.lowcode.service.impl;

import com.alibaba.fastjson2.JSON;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcWorkPortalBizStage;
import com.huidiandian.lowcode.domain.SysLcWorkPortalConfig;
import com.huidiandian.lowcode.dto.WorkPortalConfigDTO;
import com.huidiandian.lowcode.mapper.SysLcWorkPortalBizStageMapper;
import com.huidiandian.lowcode.mapper.SysLcWorkPortalConfigMapper;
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
import java.util.List;

/**
 * 通用工作门户配置Service实现
 */
@Service
public class SysLcWorkPortalConfigServiceImpl implements ISysLcWorkPortalConfigService {

    @Autowired
    private SysLcWorkPortalConfigMapper configMapper;

    @Autowired
    private SysLcWorkPortalBizStageMapper bizStageMapper;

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
            if (dto.getPublishStatus() == null) {
                dto.setPublishStatus("0");
            }
            configMapper.insert(dto);
        } else {
            dto.setUpdateTime(DateUtils.getNowDate());
            dto.setUpdateBy(SecurityUtils.getUsername());
            configMapper.update(dto);
            bizStageMapper.deleteByPortalConfigId(dto.getId());
        }

        saveBizStages(dto);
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
            if (stage.getSubLinkType() == null) {
                stage.setSubLinkType("0");
            }
            if (stage.getMainListStyle() == null || stage.getMainListStyle().isEmpty()) {
                stage.setMainListStyle("card");
            }
            if (stage.getMainButtons() == null) {
                stage.setMainButtons("[]");
            } else if (!stage.getMainButtons().startsWith("[")) {
                stage.setMainButtons(JSON.toJSONString(stage.getMainButtons().split(",")));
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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteByIds(Long[] ids) {
        for (Long id : ids) {
            bizStageMapper.deleteByPortalConfigId(id);
        }
        return configMapper.deleteByIds(ids);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long generatePortalPage(Long configId, String vueSource) throws Exception {
        return generatePortalPage(configId, vueSource, LowCodeConstants.TERMINAL_PC);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long generatePortalPage(Long configId, String vueSource, String terminalType) throws Exception {
        WorkPortalConfigDTO dto = selectById(configId);
        if (dto == null) {
            throw new com.huidiandian.common.exception.ServiceException("配置不存在");
        }
        Long pageId = pageGenerator.generate(dto, vueSource, terminalType);

        // 配置表只记录电脑版页面 id，生成手机版不回写 pageId
        if (!LowCodeConstants.TERMINAL_MOBILE.equals(terminalType)) {
            SysLcWorkPortalConfig update = new SysLcWorkPortalConfig();
            update.setId(configId);
            update.setPageId(pageId);
            update.setPublishStatus("1");
            update.setUpdateTime(DateUtils.getNowDate());
            update.setUpdateBy(SecurityUtils.getUsername());
            configMapper.update(update);
        }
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
        // 工作台生成页只写 model_id + page_function_type，不写 page_category
        if ("workbench".equals(type)) {
            if (mainModelId == null) {
                return new ArrayList<>();
            }
            SysLcPageSource query = new SysLcPageSource();
            query.setModelId(mainModelId);
            query.setPageFunctionType(LowCodeConstants.PAGE_FUNC_ID_WORKBENCH);
            return dynamicPageService.selectSourceList(query);
        }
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
        return dynamicPageService.selectSourceList(query);
    }
}
