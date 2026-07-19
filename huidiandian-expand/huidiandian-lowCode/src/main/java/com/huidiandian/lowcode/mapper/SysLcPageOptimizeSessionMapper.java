package com.huidiandian.lowcode.mapper;

import org.apache.ibatis.annotations.Param;

import com.huidiandian.lowcode.domain.SysLcPageOptimizeSession;

/**
 * 页面优化会话归属 Mapper
 */
public interface SysLcPageOptimizeSessionMapper {

    SysLcPageOptimizeSession selectBySessionId(@Param("sessionId") String sessionId);

    int insert(SysLcPageOptimizeSession session);

    int updateExpireTime(@Param("sessionId") String sessionId, @Param("expireTime") java.util.Date expireTime);
}
