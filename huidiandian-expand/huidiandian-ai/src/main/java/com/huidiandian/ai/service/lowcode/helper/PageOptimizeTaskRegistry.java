package com.huidiandian.ai.service.lowcode.helper;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.stereotype.Component;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;

/**
 * 页面优化进行中任务取消标记（按 templateId）。
 * 客户端断开 SSE 或主动调用 cancel 时置位；流水线在关键步骤检查并中止。
 */
@Component
public class PageOptimizeTaskRegistry {

    public static final String CANCEL_MESSAGE = "优化已取消";

    private final ConcurrentHashMap<String, AtomicBoolean> cancelledByTemplateId = new ConcurrentHashMap<>();

    /**
     * 开始一轮优化；覆盖同页残留标记。
     */
    public void begin(String templateId) {
        if (StringUtils.isEmpty(templateId)) {
            return;
        }
        cancelledByTemplateId.put(templateId, new AtomicBoolean(false));
    }

    /**
     * 用户主动取消或客户端断开。
     *
     * @return true 表示成功置为取消（此前未取消）
     */
    public boolean cancel(String templateId) {
        if (StringUtils.isEmpty(templateId)) {
            return false;
        }
        AtomicBoolean flag = cancelledByTemplateId.get(templateId);
        if (flag == null) {
            return false;
        }
        return flag.compareAndSet(false, true);
    }

    public boolean isCancelled(String templateId) {
        if (StringUtils.isEmpty(templateId)) {
            return false;
        }
        AtomicBoolean flag = cancelledByTemplateId.get(templateId);
        return flag != null && flag.get();
    }

    /**
     * 若已取消则抛出业务异常，供流水线统一捕获。
     */
    public void abortIfCancelled(String templateId) {
        if (isCancelled(templateId)) {
            throw new ServiceException(CANCEL_MESSAGE);
        }
    }

    /**
     * 优化结束（成功/失败/取消）后清理。
     */
    public void finish(String templateId) {
        if (StringUtils.isEmpty(templateId)) {
            return;
        }
        cancelledByTemplateId.remove(templateId);
    }
}
