package com.huidiandian.visualization.mapper;

import com.huidiandian.visualization.domain.dto.VisualizationTemplateQueryDTO;
import com.huidiandian.visualization.domain.entity.SysVisualizationTemplate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 可视化页面设计模板 Mapper 接口
 *
 * @author huidiandian
 * @date 2026-11-20
 */
@Mapper
public interface SysVisualizationTemplateMapper {

    /**
     * 根据主键查询
     */
    SysVisualizationTemplate selectById(@Param("id") String id);

    /**
     * 条件查询列表
     */
    List<SysVisualizationTemplate> selectList(VisualizationTemplateQueryDTO query);

    /**
     * 插入模板
     */
    int insert(SysVisualizationTemplate entity);

    /**
     * 更新模板
     */
    int update(SysVisualizationTemplate entity);

    /**
     * 单条删除
     */
    int deleteById(@Param("id") String id);

    /**
     * 批量删除
     */
    int deleteByIds(@Param("ids") List<String> ids);
}
