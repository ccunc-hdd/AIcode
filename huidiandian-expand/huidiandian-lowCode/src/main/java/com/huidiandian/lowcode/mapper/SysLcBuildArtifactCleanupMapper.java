package com.huidiandian.lowcode.mapper;

import java.util.Date;
import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.huidiandian.lowcode.domain.SysLcBuildArtifactCleanup;

/**
 * 构建产物补偿清理 Mapper
 */
public interface SysLcBuildArtifactCleanupMapper {

    int insert(SysLcBuildArtifactCleanup row);

    int markDone(@Param("id") Long id, @Param("updateTime") Date updateTime);

    int bumpRetry(@Param("id") Long id, @Param("lastError") String lastError,
            @Param("updateTime") Date updateTime);

    List<SysLcBuildArtifactCleanup> selectPending(@Param("limit") int limit);
}
