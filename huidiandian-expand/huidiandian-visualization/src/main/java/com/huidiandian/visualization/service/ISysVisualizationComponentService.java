package com.huidiandian.visualization.service;

import com.huidiandian.visualization.domain.entity.SysVisualizationComponent;
import com.huidiandian.visualization.domain.entity.SysVisualizationComponentConfig;

import java.util.List;

/**
 * 可视化组件业务接口
 *
 * @author huidiandian
 * @date 2026-11-20
 */
public interface ISysVisualizationComponentService {

    /**
     * 根据主键查询组件
     *
     * @param id 组件ID
     * @return 组件实体
     */
    SysVisualizationComponent selectById(String id);

    /**
     * 根据组件类型查询所有启用的组件列表
     *
     * @param type 组件类型
     * @return 组件列表
     */
    List<SysVisualizationComponent> listByType(String type);

    /**
     * 获取组件的高级配置与 SQL
     *
     * @param componentId 组件ID
     * @return 配置实体
     */
    SysVisualizationComponentConfig getComponentConfig(String componentId);

    /**
     * 保存或更新组件及其高级配置
     *
     * @param component 组件实体
     * @param config    高级配置实体
     */
    void saveOrUpdateComponentWithConfig(SysVisualizationComponent component, SysVisualizationComponentConfig config);

    /**
     * 删除组件
     *
     * @param id 组件ID
     * @return 影响行数
     */
    int deleteById(String id);
}
