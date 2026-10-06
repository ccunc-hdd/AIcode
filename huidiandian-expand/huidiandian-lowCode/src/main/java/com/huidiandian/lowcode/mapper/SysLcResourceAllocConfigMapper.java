package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcResourceAllocConfig;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 资源分配工作台配置Mapper
 */
public interface SysLcResourceAllocConfigMapper {

    List<SysLcResourceAllocConfig> selectList(SysLcResourceAllocConfig query);

    SysLcResourceAllocConfig selectById(@Param("id") Long id);

    int insert(SysLcResourceAllocConfig config);

    int update(SysLcResourceAllocConfig config);

    int deleteByIds(@Param("ids") Long[] ids);
}
