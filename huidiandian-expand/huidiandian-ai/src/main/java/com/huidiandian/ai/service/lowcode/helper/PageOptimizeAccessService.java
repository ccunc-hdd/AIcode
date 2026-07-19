package com.huidiandian.ai.service.lowcode.helper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageOptimizeSession;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.ISysLcModelRoleService;
import com.huidiandian.lowcode.service.ISysLcPageOptimizeSessionService;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;

/**
 * 页面优化资源级访问门禁：session-owner 绑定 + 可选模型权限。
 */
@Service
public class PageOptimizeAccessService {

    @Autowired
    private ISysLcPageOptimizeSessionService optimizeSessionService;

    @Autowired
    private SysLcDynamicPageService sysLcDynamicPageService;

    @Autowired(required = false)
    private ISysLcModelRoleService modelRoleService;

    /**
     * 优化开始时绑定或校验会话归属；modelId 非空时校验 edit。
     */
    public SysLcPageOptimizeSession bindSessionForOptimize(String sessionId, Long pageId, Long ownerUserId,
            String ownerUsername) {
        SysLcPageOptimizeSession session = optimizeSessionService.bindOrValidate(
                sessionId, pageId, ownerUserId, ownerUsername);
        assertModelPermission(pageId, "edit");
        return session;
    }

    /**
     * Diff / 结果读取：要求会话归属；modelId 非空时校验 view。
     */
    public SysLcPageOptimizeSession assertCanView(String sessionId, Long pageId, Long currentUserId) {
        SysLcPageOptimizeSession session = optimizeSessionService.requireOwnedSession(
                sessionId, pageId, currentUserId, SecurityUtils.isDataAdmin());
        assertModelPermission(pageId, "view");
        return session;
    }

    /**
     * Accept / Reject：要求会话归属；modelId 非空时校验 edit。
     */
    public SysLcPageOptimizeSession assertCanEdit(String sessionId, Long pageId, Long currentUserId) {
        SysLcPageOptimizeSession session = optimizeSessionService.requireOwnedSession(
                sessionId, pageId, currentUserId, SecurityUtils.isDataAdmin());
        assertModelPermission(pageId, "edit");
        return session;
    }

    /**
     * 校验缓存结果归属（optimize-result）。
     */
    public void assertResultOwner(Long cachedOwnerUserId, Long currentUserId) {
        if (cachedOwnerUserId == null || currentUserId == null) {
            throw new ServiceException("无权访问该优化结果", 403);
        }
        if (SecurityUtils.isDataAdmin()) {
            return;
        }
        if (!cachedOwnerUserId.equals(currentUserId)) {
            throw new ServiceException("无权访问该优化结果", 403);
        }
    }

    private void assertModelPermission(Long pageId, String action) {
        if (modelRoleService == null || pageId == null) {
            return;
        }
        SysLcPageSource page = sysLcDynamicPageService.selectSourceById(pageId);
        if (page == null || page.getModelId() == null) {
            return;
        }
        if (!modelRoleService.hasModelPermission(page.getModelId(), action)) {
            throw new ServiceException("没有该页面所属模型的" + action + "权限", 403);
        }
    }

    public static void requireNonEmpty(String value, String field) {
        if (StringUtils.isEmpty(value)) {
            throw new ServiceException(field + " 不能为空");
        }
    }
}
