package com.huidiandian.visualization.service;

import com.huidiandian.visualization.domain.dto.VisualizationTemplateQueryDTO;
import com.huidiandian.visualization.domain.dto.VisualizationTemplateSaveDTO;
import com.huidiandian.visualization.domain.entity.SysVisualizationTemplate;
import com.huidiandian.visualization.domain.vo.VisualizationTemplateVO;

import java.util.List;

/**
 * 可视化页面设计模板业务接口
 *
 * @author huidiandian
 * @date 2026-11-20
 */
public interface ISysVisualizationTemplateService {

    /**
     * 查询可视化模板列表
     *
     * @param queryDTO 查询条件
     * @return 结果列表
     */
    List<VisualizationTemplateVO> selectList(VisualizationTemplateQueryDTO queryDTO);

    /**
     * 根据ID获取模板详细配置
     *
     * @param id 模板ID
     * @return 模板详情VO
     */
    VisualizationTemplateVO getDetailById(String id);

    /**
     * 保存或更新可视化模板
     *
     * @param saveDTO 保存参数
     * @return 模板ID
     */
    String saveOrUpdateTemplate(VisualizationTemplateSaveDTO saveDTO);

    /**
     * 批量或单条删除模板
     *
     * @param ids 模板ID列表
     * @return 影响行数
     */
    int deleteByIds(List<String> ids);

    /**
     * 编译生成页面（返回编译出的 Vue SFC 代码，并同步生成/更新菜单）
     *
     * @param id 模板ID
     * @return 编译出的页面源码
     */
    String compilePage(String id);

    /**
     * 编译生成页面并同步创建/更新系统访问菜单
     *
     * @param id 模板ID
     * @return 包含源码与菜单信息的同步结果 VO
     */
    com.huidiandian.visualization.domain.vo.VisualizationMenuSyncResultVO compilePageAndSyncMenu(String id);

    /**
     * 查询指定模板的历史发布版本列表
     *
     * @param id 模板ID
     * @return 版本列表
     */
    java.util.List<java.util.Map<String, Object>> getVersionList(String id);

    /**
     * 回滚指定模板到某个历史发布版本
     *
     * @param id         模板ID
     * @param versionNum 目标版本号 (如 v1.0.0)
     */
    void rollbackVersion(String id, String versionNum);
}
