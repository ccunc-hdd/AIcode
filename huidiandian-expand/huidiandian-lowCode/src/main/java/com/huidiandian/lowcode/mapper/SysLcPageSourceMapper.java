package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcPageSource;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysLcPageSourceMapper {
    SysLcPageSource selectById(Long id);

    SysLcPageSource selectByPageCode(String pageCode);

    SysLcPageSource selectByPageCodeAndTerminal(@Param("pageCode") String pageCode, @Param("terminalType") String terminalType, @Param("modelId") Long modelId);

    List<SysLcPageSource> selectList(SysLcPageSource query);

    int insert(SysLcPageSource entity);

    int update(SysLcPageSource entity);

    int deleteById(Long id);

    int deleteByPageCode(String pageCode);

    int countByModelId(Long modelId);
}
