package com.huidiandian.lowcode.service.impl;

import java.util.Date;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.SysLcPageOptimizeSession;
import com.huidiandian.lowcode.mapper.SysLcPageOptimizeSessionMapper;
import com.huidiandian.lowcode.service.ISysLcPageOptimizeSessionService;

/**
 * 页面优化会话归属：首次绑定，复用时校验 page 与 owner。
 */
@Service
public class SysLcPageOptimizeSessionServiceImpl implements ISysLcPageOptimizeSessionService {

    @Autowired
    private SysLcPageOptimizeSessionMapper sessionMapper;

    @Override
    public SysLcPageOptimizeSession selectBySessionId(String sessionId) {
        if (StringUtils.isEmpty(sessionId)) {
            return null;
        }
        return sessionMapper.selectBySessionId(sessionId);
    }

    @Override
    public SysLcPageOptimizeSession bindOrValidate(String sessionId, Long pageId, Long ownerUserId,
            String ownerUsername) {
        if (StringUtils.isEmpty(sessionId) || pageId == null || ownerUserId == null) {
            throw new ServiceException("sessionId/pageId/ownerUserId 不能为空");
        }
        if (StringUtils.isEmpty(ownerUsername)) {
            throw new ServiceException("ownerUsername 不能为空");
        }
        SysLcPageOptimizeSession existing = sessionMapper.selectBySessionId(sessionId);
        if (existing == null) {
            return insertNew(sessionId, pageId, ownerUserId, ownerUsername);
        }
        assertPageAndOwner(existing, pageId, ownerUserId, false);
        return existing;
    }

    @Override
    public SysLcPageOptimizeSession requireOwnedSession(String sessionId, Long pageId, Long currentUserId,
            boolean dataAdmin) {
        if (StringUtils.isEmpty(sessionId) || pageId == null || currentUserId == null) {
            throw new ServiceException("无权访问该页面优化会话", 403);
        }
        SysLcPageOptimizeSession existing = sessionMapper.selectBySessionId(sessionId);
        if (existing == null) {
            throw new ServiceException("页面优化会话不存在或已失效", 403);
        }
        assertPageAndOwner(existing, pageId, currentUserId, dataAdmin);
        return existing;
    }

    private SysLcPageOptimizeSession insertNew(String sessionId, Long pageId, Long ownerUserId,
            String ownerUsername) {
        Date now = new Date();
        SysLcPageOptimizeSession session = new SysLcPageOptimizeSession();
        session.setId(IdUtils.getSnowflakeId());
        session.setSessionId(sessionId);
        session.setPageId(pageId);
        session.setOwnerUserId(ownerUserId);
        session.setOwnerUsername(ownerUsername);
        session.setCreateTime(now);
        session.setUpdateTime(now);
        try {
            sessionMapper.insert(session);
            return session;
        } catch (DuplicateKeyException ex) {
            SysLcPageOptimizeSession raced = sessionMapper.selectBySessionId(sessionId);
            if (raced == null) {
                throw new ServiceException("页面优化会话绑定冲突，请重试");
            }
            assertPageAndOwner(raced, pageId, ownerUserId, false);
            return raced;
        }
    }

    private void assertPageAndOwner(SysLcPageOptimizeSession existing, Long pageId, Long currentUserId,
            boolean dataAdmin) {
        if (existing.getPageId() == null || !existing.getPageId().equals(pageId)) {
            throw new ServiceException("会话与页面不匹配，拒绝访问", 403);
        }
        if (dataAdmin) {
            return;
        }
        if (existing.getOwnerUserId() == null || !existing.getOwnerUserId().equals(currentUserId)) {
            throw new ServiceException("无权访问该页面优化会话", 403);
        }
    }
}
