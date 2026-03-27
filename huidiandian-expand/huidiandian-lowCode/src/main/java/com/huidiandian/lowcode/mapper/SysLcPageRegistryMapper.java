package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcPageRegistry;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface SysLcPageRegistryMapper {
    SysLcPageRegistry selectById(Long id);

    SysLcPageRegistry selectByPageCode(@org.apache.ibatis.annotations.Param("pageCode") String pageCode, 
            @org.apache.ibatis.annotations.Param("terminalType") String terminalType,
            @org.apache.ibatis.annotations.Param("modelId") Long modelId);

    SysLcPageRegistry selectByRoutePath(String routePath);

    List<SysLcPageRegistry> selectList(SysLcPageRegistry query);

    int insert(SysLcPageRegistry entity);

    int update(SysLcPageRegistry entity);

    int deleteById(Long id);
}
