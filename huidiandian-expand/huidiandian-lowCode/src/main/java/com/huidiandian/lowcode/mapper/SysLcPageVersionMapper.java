package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcPageVersion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysLcPageVersionMapper {
    SysLcPageVersion selectById(Long id);

    SysLcPageVersion selectByCodeAndVersion(@Param("pageCode") String pageCode, @Param("versionNum") String versionNum, 
            @Param("terminalType") String terminalType, @Param("modelId") Long modelId);

    List<SysLcPageVersion> selectList(SysLcPageVersion query);

    int insert(SysLcPageVersion entity);

    int update(SysLcPageVersion entity);

    int deleteById(Long id);
}
