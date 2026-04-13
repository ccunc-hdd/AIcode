package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcPageRegistry;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysLcPageRegistryMapper {
    SysLcPageRegistry selectById(Long id);

    SysLcPageRegistry selectByPageCode(@Param("pageCode") String pageCode, 
            @Param("terminalType") String terminalType,
            @Param("modelId") Long modelId,
            @Param("pageCategory") String pageCategory);

    SysLcPageRegistry selectByRoutePath(String routePath);

    List<SysLcPageRegistry> selectList(SysLcPageRegistry query);

    int insert(SysLcPageRegistry entity);

    int update(SysLcPageRegistry entity);

    int deleteById(Long id);
}
