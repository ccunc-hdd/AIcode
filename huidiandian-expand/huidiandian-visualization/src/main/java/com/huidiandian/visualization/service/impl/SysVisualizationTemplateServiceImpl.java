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
import com.huidiandian.visualization.service.VisualizationModelFieldSyncService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
    private final VisualizationModelFieldSyncService modelFieldSyncService;
    private final JdbcTemplate jdbcTemplate;

    public SysVisualizationTemplateServiceImpl(SysVisualizationTemplateMapper templateMapper,
                                               IModelMetadataAdapter modelMetadataAdapter,
                                               VisualizationCompilerEngine compilerEngine,
                                               VisualizationMenuSyncService menuSyncService,
                                               VisualizationModelFieldSyncService modelFieldSyncService,
                                               JdbcTemplate jdbcTemplate) {
        this.templateMapper = templateMapper;
        this.modelMetadataAdapter = modelMetadataAdapter;
        this.compilerEngine = compilerEngine;
        this.menuSyncService = menuSyncService;
        this.modelFieldSyncService = modelFieldSyncService;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<VisualizationTemplateVO> selectList(VisualizationTemplateQueryDTO queryDTO) {
        List<SysVisualizationTemplate> list = templateMapper.selectList(queryDTO);
        List<VisualizationTemplateVO> voList = new ArrayList<>();
        for (SysVisualizationTemplate entity : list) {
            VisualizationTemplateVO vo = new VisualizationTemplateVO();
            BeanUtils.copyProperties(entity, vo);
            vo.setModuleName(modelMetadataAdapter.getTableNameByModuleId(entity.getModuleId()));

            // 查询该页面的当前编译发布版本号
            String pageCode = resolvePageCode(entity.getPageName(), entity.getId());
            try {
                List<String> curVersions = jdbcTemplate.queryForList(
                        "SELECT current_version FROM sys_lc_page_registry WHERE page_code = ? AND terminal_type = 'pc' LIMIT 1",
                        String.class, pageCode
                );
                if (!curVersions.isEmpty()) {
                    vo.setCurrentVersion(curVersions.get(0));
                }
            } catch (Exception ignored) {
            }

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

        // 查询当前发布版本号
        String pageCode = resolvePageCode(entity.getPageName(), entity.getId());
        try {
            List<String> curVersions = jdbcTemplate.queryForList(
                    "SELECT current_version FROM sys_lc_page_registry WHERE page_code = ? AND terminal_type = 'pc' LIMIT 1",
                    String.class, pageCode
            );
            if (!curVersions.isEmpty()) {
                vo.setCurrentVersion(curVersions.get(0));
            }
        } catch (Exception ignored) {
        }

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

        // 自动审计并同步创建新组件字段（从组件库拖入的四大类组件自动建表，从模型拖入的直接跳过）
        try {
            modelFieldSyncService.syncModelFieldsFromConfigs(entity);
        } catch (Exception e) {
            log.error("保存模板后同步数据库模型字段异常: {}", e.getMessage(), e);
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
        SysVisualizationTemplate template = templateMapper.selectById(id);
        if (template == null) {
            throw new ServiceException("未找到对应的可视化模板数据");
        }
        return compilerEngine.compileToVueSfc(template);
    }

    @Override
    public VisualizationMenuSyncResultVO compilePageAndSyncMenu(String id) {
        SysVisualizationTemplate template = templateMapper.selectById(id);
        if (template == null) {
            throw new ServiceException("未找到对应的可视化模板数据");
        }
        // 编译发布前先执行模型字段同步（确保物理表和元数据已就绪）
        try {
            modelFieldSyncService.syncModelFieldsFromConfigs(template);
        } catch (Exception e) {
            log.error("编译发布前同步数据库模型字段异常: {}", e.getMessage(), e);
        }
        String sfcCode = compilerEngine.compileToVueSfc(template);
        return menuSyncService.syncMenuAndPageSource(template, sfcCode);
    }

    @Override
    public List<Map<String, Object>> getVersionList(String id) {
        if (StringUtils.isEmpty(id)) {
            throw new ServiceException("模板ID不能为空");
        }
        SysVisualizationTemplate template = templateMapper.selectById(id);
        if (template == null) {
            throw new ServiceException("未找到对应的可视化模板数据");
        }
        String pageCode = resolvePageCode(template.getPageName(), template.getId());
        String sql = "SELECT id, page_code AS pageCode, version_num AS versionNum, module_path AS modulePath, " +
                "status, terminal_type AS terminalType, create_by AS createBy, create_time AS createTime, " +
                "remark, CHAR_LENGTH(vue_source) AS sourceLength, vue_source AS vueSource " +
                "FROM sys_lc_page_version " +
                "WHERE page_code = ? AND terminal_type = 'pc' " +
                "ORDER BY id DESC";
        return jdbcTemplate.queryForList(sql, pageCode);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rollbackVersion(String id, String versionNum) {
        if (StringUtils.isEmpty(id) || StringUtils.isEmpty(versionNum)) {
            throw new ServiceException("模板ID与回滚版本号不能为空");
        }
        SysVisualizationTemplate template = templateMapper.selectById(id);
        if (template == null) {
            throw new ServiceException("未找到对应的可视化模板数据");
        }
        String pageCode = resolvePageCode(template.getPageName(), template.getId());

        // 1. 查询指定历史版本的源码与信息
        List<Map<String, Object>> versions = jdbcTemplate.queryForList(
                "SELECT id, page_code, version_num, module_path, vue_source FROM sys_lc_page_version " +
                        "WHERE page_code = ? AND version_num = ? AND terminal_type = 'pc' LIMIT 1",
                pageCode, versionNum
        );
        if (versions.isEmpty()) {
            throw new ServiceException("未找到指定的历史版本记录: " + versionNum);
        }
        Map<String, Object> verRecord = versions.get(0);
        String vueSource = (String) verRecord.get("vue_source");
        String modulePath = (String) verRecord.get("module_path");

        String username = "admin";
        try {
            username = SecurityUtils.getUsername();
        } catch (Exception ignored) {
        }

        // 2. 更新 sys_lc_page_registry 的 current_version
        jdbcTemplate.update(
                "UPDATE sys_lc_page_registry SET current_version = ?, update_by = ?, update_time = NOW() " +
                        "WHERE page_code = ? AND terminal_type = 'pc'",
                versionNum, username, pageCode
        );

        // 3. 还原 sys_lc_page_source 的 vue_source
        if (StringUtils.isNotEmpty(vueSource)) {
            jdbcTemplate.update(
                    "UPDATE sys_lc_page_source SET vue_source = ?, update_by = ?, update_time = NOW() " +
                            "WHERE page_code = ? AND (terminal_type = 'pc' OR terminal_type IS NULL)",
                    vueSource, username, pageCode
            );
        }

        // 4. 将回退版本的源码重新物理落盘到前端工程中
        String tableName = modelMetadataAdapter.getTableNameByModuleId(template.getModuleId());
        if (StringUtils.isEmpty(tableName)) {
            tableName = "common";
        }
        menuSyncService.writePhysicalVueFile(tableName, pageCode, vueSource);
        log.info("可视化页面 [{}] 成功回退至版本: {}, 操作人: {}", pageCode, versionNum, username);
    }

    private String resolvePageCode(String pageNameRaw, String templateId) {
        if (StringUtils.isEmpty(pageNameRaw)) {
            return "page_" + (templateId != null ? templateId.substring(0, Math.min(8, templateId.length())) : "new");
        }
        return pageNameRaw.replace(".vue", "").trim();
    }
}
