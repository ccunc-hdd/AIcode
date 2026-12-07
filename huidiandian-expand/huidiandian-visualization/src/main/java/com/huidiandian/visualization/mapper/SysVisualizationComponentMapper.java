package com.huidiandian.visualization.mapper;

import com.huidiandian.visualization.domain.entity.SysVisualizationComponent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 可视化组件 Mapper 接口
 *
 * @author huidiandian
 * @date 2026-11-20
 */
@Mapper
public interface SysVisualizationComponentMapper {

    /**
     * 根据主键查询
     */
    SysVisualizationComponent selectById(@Param("id") String id);

    /**
     * 按类型查询启用组件
     */
    List<SysVisualizationComponent> selectListByType(@Param("type") String type);

    /**
     * 插入组件
     */
    int insert(SysVisualizationComponent entity);

    /**
     * 更新组件
     */
    int update(SysVisualizationComponent entity);

    /**
     * 删除组件
     */
    int deleteById(@Param("id") String id);
}
