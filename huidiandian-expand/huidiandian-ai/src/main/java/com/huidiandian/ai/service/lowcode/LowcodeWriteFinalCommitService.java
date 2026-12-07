package com.huidiandian.ai.service.lowcode;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.huidiandian.ai.service.lowcode.helper.LowcodePageContextHelper;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizeDataServicePersister;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;

/**
 * 一键编写最终提交：页面源码、数据服务草稿和测试版本数据库记录共用一个事务。
 * <p>
 * {@code publishVersion} 内的远端构建 HTTP 调用不是数据库事务资源；调用失败会回滚本地数据库，
 * 但远端已生成的构建文件无法由 Spring 事务撤销。
 * <p>
 * 一键编写以 sessionId 作为 batchId，显式批次 Accept。
 */
@Service
public class LowcodeWriteFinalCommitService {

    @Autowired
    private SysLcDynamicPageService sysLcDynamicPageService;

    @Autowired
    private PageOptimizeDataServicePersister dataServicePersister;

    @Autowired
    private LowcodePageContextHelper pageContextHelper;

    /**
     * 按顺序保存候选 Vue、合并 pending 草稿、同步发布测试版本。
     *
     * @return 成功合并的数据服务草稿数
     */
    @Transactional(rollbackFor = Exception.class)
    public int commit(String sessionId, Long pageId, String vueSource, String username) throws Exception {
        if (StringUtils.isEmpty(sessionId)) {
            throw new ServiceException("sessionId 不能为空");
        }
        if (pageId == null) {
            throw new ServiceException("pageId 不能为空");
        }
        if (StringUtils.isEmpty(vueSource)) {
            throw new ServiceException("候选 Vue 源码不能为空");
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

        // 一键编写：batchId = sessionId
        String batchId = sessionId;
        boolean hadPendingDrafts = dataServicePersister.hasPendingDrafts(sessionId, pageId, batchId);
        int committed = dataServicePersister.acceptDrafts(sessionId, pageId, batchId, username);
        if (hadPendingDrafts && committed <= 0) {
            throw new ServiceException("存在待提交数据服务草稿，但没有任何草稿成功提交");
        }

        PagePublishDTO publishDTO = pageContextHelper.buildPublishDto(page);
        sysLcDynamicPageService.publishVersion(publishDTO);
        return committed;
    }
}
