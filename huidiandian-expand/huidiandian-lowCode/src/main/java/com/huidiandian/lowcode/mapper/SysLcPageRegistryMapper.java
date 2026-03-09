package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcPageRegistry;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface SysLcPageRegistryMapper {
    SysLcPageRegistry selectById(Long id);

    SysLcPageRegistry selectByPageCode(String pageCode);

    SysLcPageRegistry selectByRoutePath(String routePath);

    List<SysLcPageRegistry> selectList(SysLcPageRegistry query);

    int insert(SysLcPageRegistry entity);

    int update(SysLcPageRegistry entity);

    int deleteById(Long id);
}
