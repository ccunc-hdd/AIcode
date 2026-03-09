package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcPageSource;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface SysLcPageSourceMapper {
    SysLcPageSource selectById(Long id);

    SysLcPageSource selectByPageCode(String pageCode);

    List<SysLcPageSource> selectList(SysLcPageSource query);

    int insert(SysLcPageSource entity);

    int update(SysLcPageSource entity);

    int deleteById(Long id);
}
