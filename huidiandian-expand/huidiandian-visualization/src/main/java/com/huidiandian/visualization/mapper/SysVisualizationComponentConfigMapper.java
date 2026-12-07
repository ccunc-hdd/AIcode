package com.huidiandian.visualization.mapper;

import com.huidiandian.visualization.domain.entity.SysVisualizationComponentConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 可视化组件高级配置与SQL Mapper 接口
 *
 * @author huidiandian
 * @date 2026-11-20
 */
@Mapper
public interface SysVisualizationComponentConfigMapper {

    /**
     * 根据主键查询
     */
    SysVisualizationComponentConfig selectById(@Param("id") String id);

    /**
     * 插入配置
     */
    int insert(SysVisualizationComponentConfig entity);

    /**
     * 更新配置
     */
    int update(SysVisualizationComponentConfig entity);

    /**
     * 删除配置
     */
    int deleteById(@Param("id") String id);
}
