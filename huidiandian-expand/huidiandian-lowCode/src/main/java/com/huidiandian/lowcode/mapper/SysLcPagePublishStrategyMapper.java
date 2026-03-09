package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcPagePublishStrategy;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface SysLcPagePublishStrategyMapper {
    SysLcPagePublishStrategy selectById(Long id);

    List<SysLcPagePublishStrategy> selectList(SysLcPagePublishStrategy query);

    int insert(SysLcPagePublishStrategy entity);

    int update(SysLcPagePublishStrategy entity);

    int deleteById(Long id);
}
