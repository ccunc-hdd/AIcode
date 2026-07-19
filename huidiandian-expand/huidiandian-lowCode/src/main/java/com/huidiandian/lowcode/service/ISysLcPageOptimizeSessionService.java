package com.huidiandian.lowcode.service;

import com.huidiandian.lowcode.domain.SysLcPageOptimizeSession;

/**
 * 页面优化会话归属 Service
 */
public interface ISysLcPageOptimizeSessionService {

    SysLcPageOptimizeSession selectBySessionId(String sessionId);

    /**
     * 首次绑定会话所有者；已存在则校验 page 与 owner，不匹配抛 403。
     *
     * @return 绑定后的会话记录
     */
    SysLcPageOptimizeSession bindOrValidate(String sessionId, Long pageId, Long ownerUserId,
            String ownerUsername);

    /**
     * 校验会话归属：存在、page 一致、当前用户为 owner（或管理员绕过由调用方处理）。
     */
    SysLcPageOptimizeSession requireOwnedSession(String sessionId, Long pageId, Long currentUserId,
            boolean dataAdmin);
}
