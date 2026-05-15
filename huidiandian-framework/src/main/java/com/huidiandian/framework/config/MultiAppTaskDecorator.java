package com.huidiandian.framework.config;

import org.slf4j.MDC;
import org.springframework.core.task.TaskDecorator;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import java.util.Map;

/**
 * 多应用并发高可用上下文装饰器
 * 用于在 @Async 异步调用或线程池提交任务时，完美复制主线程的动态数据源、安全上下文（LoginUser）及日志 MDC TraceId。
 * 并在任务执行完毕后强制清空子线程 ThreadLocal，绝对防止高并发下线程复用造成的“串租户/串数据”安全事故。
 *
 * @author Antigravity
 */
public class MultiAppTaskDecorator implements TaskDecorator {

    @Override
    public Runnable decorate(Runnable runnable) {
        // 1. 在主线程中捕获核心上下文状态
        String mainDataSourceType = DynamicDataSourceContextHolder.getDataSourceType();
        SecurityContext mainSecurityContext = SecurityContextHolder.getContext();
        Map<String, String> mainMdcContext = MDC.getCopyOfContextMap();

        return () -> {
            try {
                // 2. 将捕获的上下文安全绑定至子线程
                if (mainDataSourceType != null) {
                    DynamicDataSourceContextHolder.setDataSourceType(mainDataSourceType);
                }
                
                if (mainSecurityContext != null && mainSecurityContext.getAuthentication() != null) {
                    SecurityContextHolder.setContext(mainSecurityContext);
                }

                if (mainMdcContext != null) {
                    MDC.setContextMap(mainMdcContext);
                }

                // 执行真实的异步业务逻辑
                runnable.run();

            } finally {
                // 3. 【核心防线】在子线程被放回线程池复用前，彻底、绝对地清理所有本地 ThreadLocal 变量
                DynamicDataSourceContextHolder.clearDataSourceType();
                SecurityContextHolder.clearContext();
                MDC.clear();
            }
        };
    }
}
