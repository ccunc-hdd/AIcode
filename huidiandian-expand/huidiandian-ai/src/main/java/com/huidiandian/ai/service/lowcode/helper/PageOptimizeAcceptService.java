package com.huidiandian.ai.service.lowcode.helper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;

/**
 * 页面优化 Accept：Vue 源码保存与数据服务草稿合并在同一事务中完成。
 */
@Service
public class PageOptimizeAcceptService {

    @Autowired
    private SysLcDynamicPageService sysLcDynamicPageService;

    @Autowired
    private PageOptimizeDataServicePersister dataServicePersister;

    /**
     * 原子采纳：先写正式 Vue 源码，再合并当前批次 pending 数据服务草稿；任一步失败整单回滚。
     *
     * @return 成功合并的数据服务草稿条数（可为 0）
     */
    @Transactional(rollbackFor = Exception.class)
    public int acceptVueAndDrafts(String sessionId, Long pageId, String batchId, String vueSource,
            String username) {
        return acceptVueAndDrafts(sessionId, pageId, batchId, vueSource, username, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public int acceptVueAndDrafts(String sessionId, Long pageId, String batchId, String vueSource,
            String username, Long ownerUserId) {
        if (StringUtils.isEmpty(sessionId)) {
            throw new ServiceException("sessionId 不能为空");
        }
        if (pageId == null) {
            throw new ServiceException("templateId 不能为空");
        }
        if (StringUtils.isEmpty(batchId)) {
            throw new ServiceException("batchId 不能为空");
        }
        if (StringUtils.isEmpty(vueSource)) {
            throw new ServiceException("vueSource 不能为空");
        }

        SysLcPageSource page = sysLcDynamicPageService.selectSourceById(pageId);
        if (page == null) {
            throw new ServiceException("未找到页面模板（ID: " + pageId + "）");
        }

        page.setVueSource(vueSource);
        page.setUpdateBy(username);
        int affectedRows = sysLcDynamicPageService.saveSource(page);
        if (affectedRows <= 0) {
            throw new ServiceException("页面源码保存失败，未更新任何数据");
        }

        return dataServicePersister.acceptDrafts(sessionId, pageId, batchId, username, ownerUserId);
    }
}
