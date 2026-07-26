package com.huidiandian.ai.service.lowcode.convert;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.huidiandian.ai.service.lowcode.StaticToDynamicContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodeAgentSseHelper;
import com.huidiandian.ai.service.lowcode.helper.LowcodeDataServiceHelper;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizeDataServicePersister;
import com.huidiandian.ai.service.lowcode.helper.PageOptimizeDataServicePersister.DraftSaveResult;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcPageSource;

/**
 * S3：数据服务草稿持久化（仅草稿，不写正式表）。
 */
@Service
public class StaticToDynamicDataServiceStep {

    @Autowired
    private LowcodeAgentSseHelper sseHelper;

    @Autowired
    private LowcodeDataServiceHelper dataServiceHelper;

    @Autowired
    private PageOptimizeDataServicePersister draftPersister;

    public int saveDrafts(StaticToDynamicContext ctx, List<SysLcDataService> services) {
        SysLcPageSource source = ctx.getSource();
        if (services == null || services.isEmpty()) {
            sseHelper.sendProgress(ctx.getEmitter(), "info", "S3 无需写入数据服务草稿。");
            ctx.setServiceDrafts(services);
            return 0;
        }
        if (source == null || source.getId() == null || StringUtils.isEmpty(ctx.getSessionId())) {
            throw new ServiceException("缺少 pageId/sessionId，无法写入数据服务草稿");
        }
        sseHelper.sendProgress(ctx.getEmitter(), "progress", "S3 正在将数据服务写入草稿（不写正式表）...");
        for (SysLcDataService service : services) {
            if (service == null || StringUtils.isEmpty(service.getCode())) {
                continue;
            }
            service.setName(dataServiceHelper.resolveChineseServiceName(service.getCode(), service.getName()));
        }
        String username = source.getUpdateBy() != null ? source.getUpdateBy()
                : (source.getCreateBy() != null ? source.getCreateBy() : "admin");
        DraftSaveResult result = draftPersister.saveDraftsFromServicesWithResult(
                services, ctx.getSessionId(), source.getId(), ctx.getSessionId(),
                username, true, msg -> sseHelper.sendProgress(ctx.getEmitter(), "info", msg));
        if (!result.isComplete()) {
            throw new ServiceException("数据服务草稿未完整写入");
        }
        ctx.setServiceDrafts(services);
        sseHelper.sendProgress(ctx.getEmitter(), "info",
                "S3 数据服务草稿写入完成：pending " + result.getSavedCount() + " 个。");
        return result.getSavedCount();
    }

    public void discardDrafts(StaticToDynamicContext ctx) {
        if (ctx == null || ctx.getSource() == null || ctx.getSource().getId() == null
                || StringUtils.isEmpty(ctx.getSessionId())) {
            return;
        }
        try {
            int discarded = draftPersister.rejectDrafts(
                    ctx.getSessionId(), ctx.getSource().getId(), ctx.getSessionId());
            if (discarded > 0) {
                sseHelper.sendProgress(ctx.getEmitter(), "info",
                        "已标记 rejected 数据服务草稿 " + discarded + " 条。");
            }
        } catch (Exception ex) {
            sseHelper.sendProgress(ctx.getEmitter(), "warning",
                    "清理数据服务草稿失败: " + ex.getMessage());
        }
    }
}
