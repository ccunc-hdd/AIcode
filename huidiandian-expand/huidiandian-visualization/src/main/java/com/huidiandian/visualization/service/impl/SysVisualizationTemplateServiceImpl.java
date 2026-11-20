package com.huidiandian.visualization.service.impl;

import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.visualization.adapter.IModelMetadataAdapter;
import com.huidiandian.visualization.domain.dto.VisualizationTemplateQueryDTO;
import com.huidiandian.visualization.domain.dto.VisualizationTemplateSaveDTO;
import com.huidiandian.visualization.domain.entity.SysVisualizationTemplate;
import com.huidiandian.visualization.domain.vo.VisualizationMenuSyncResultVO;
import com.huidiandian.visualization.domain.vo.VisualizationTemplateVO;
import com.huidiandian.visualization.engine.VisualizationCompilerEngine;
import com.huidiandian.visualization.mapper.SysVisualizationTemplateMapper;
import com.huidiandian.visualization.service.ISysVisualizationTemplateService;
import com.huidiandian.visualization.service.VisualizationMenuSyncService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 可视化页面设计模板业务实现类
 *
 * @author huidiandian
 * @date 2026-11-20
 */
@Service
public class SysVisualizationTemplateServiceImpl implements ISysVisualizationTemplateService {

    private static final Logger log = LoggerFactory.getLogger(SysVisualizationTemplateServiceImpl.class);

    private final SysVisualizationTemplateMapper templateMapper;
    private final IModelMetadataAdapter modelMetadataAdapter;
    private final VisualizationCompilerEngine compilerEngine;
    private final VisualizationMenuSyncService menuSyncService;

    public SysVisualizationTemplateServiceImpl(SysVisualizationTemplateMapper templateMapper,
                                               IModelMetadataAdapter modelMetadataAdapter,
                                               VisualizationCompilerEngine compilerEngine,
                                               VisualizationMenuSyncService menuSyncService) {
        this.templateMapper = templateMapper;
        this.modelMetadataAdapter = modelMetadataAdapter;
        this.compilerEngine = compilerEngine;
        this.menuSyncService = menuSyncService;
    }

    @Override
    public List<VisualizationTemplateVO> selectList(VisualizationTemplateQueryDTO queryDTO) {
        List<SysVisualizationTemplate> list = templateMapper.selectList(queryDTO);
        List<VisualizationTemplateVO> voList = new ArrayList<>();
        for (SysVisualizationTemplate entity : list) {
            VisualizationTemplateVO vo = new VisualizationTemplateVO();
            BeanUtils.copyProperties(entity, vo);
            vo.setModuleName(modelMetadataAdapter.getTableNameByModuleId(entity.getModuleId()));
            voList.add(vo);
        }
        return voList;
    }

    @Override
    public VisualizationTemplateVO getDetailById(String id) {
        if (StringUtils.isEmpty(id)) {
            throw new ServiceException("模板ID不能为空");
        }
        SysVisualizationTemplate entity = templateMapper.selectById(id);
        if (entity == null) {
            throw new ServiceException("未找到对应的可视化模板数据");
        }
        VisualizationTemplateVO vo = new VisualizationTemplateVO();
        BeanUtils.copyProperties(entity, vo);
        vo.setModuleName(modelMetadataAdapter.getTableNameByModuleId(entity.getModuleId()));
        vo.setConfigs(entity.getConfigs());

        if (StringUtils.isNotEmpty(entity.getConfigs())) {
            try {
                vo.setResult(JSONObject.parseObject(entity.getConfigs()));
            } catch (Exception e) {
                log.warn("解析 configs JSON 异常: {}", e.getMessage());
            }
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String saveOrUpdateTemplate(VisualizationTemplateSaveDTO saveDTO) {
        if (saveDTO == null) {
            throw new ServiceException("保存参数不能为空");
        }
        if (StringUtils.isEmpty(saveDTO.getName())) {
            throw new ServiceException("模板名称不能为空");
        }

        String username = "system";
        try {
            username = SecurityUtils.getUsername();
        } catch (Exception ignored) {
        }

        SysVisualizationTemplate entity = new SysVisualizationTemplate();
        BeanUtils.copyProperties(saveDTO, entity);

        if (StringUtils.isNotEmpty(saveDTO.getConfigs())) {
            entity.setConfigs(saveDTO.getConfigs());
        } else if (saveDTO.getResult() != null) {
            entity.setConfigs(saveDTO.getResult().toJSONString());
        }

        entity.setUpdateBy(username);

        if (StringUtils.isEmpty(entity.getId())) {
            entity.setId(UUID.randomUUID().toString().replace("-", ""));
            entity.setCreateBy(username);
            templateMapper.insert(entity);
        } else {
            SysVisualizationTemplate exist = templateMapper.selectById(entity.getId());
            if (exist == null) {
                entity.setCreateBy(username);
                templateMapper.insert(entity);
            } else {
                templateMapper.update(entity);
            }
        }

        return entity.getId();
    }

    @Override
    public int deleteByIds(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        return templateMapper.deleteByIds(ids);
    }

    @Override
    public String compilePage(String id) {
        VisualizationMenuSyncResultVO syncResult = compilePageAndSyncMenu(id);
        SysVisualizationTemplate template = templateMapper.selectById(id);
        return compilerEngine.compileToVueSfc(template);
    }

    @Override
    public VisualizationMenuSyncResultVO compilePageAndSyncMenu(String id) {
        SysVisualizationTemplate template = templateMapper.selectById(id);
        if (template == null) {
            throw new ServiceException("未找到对应的可视化模板数据");
        }
        String sfcCode = compilerEngine.compileToVueSfc(template);
        return menuSyncService.syncMenuAndPageSource(template, sfcCode);
    }
}
