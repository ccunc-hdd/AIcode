package com.huidiandian.common.core.datasource;

import java.util.ArrayDeque;
import java.util.Deque;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 数据源切换处理 (提供栈式管理以支持嵌套切换)
 * 
 * @author huidiandian
 */
public class DynamicDataSourceContextHolder {
    public static final Logger log = LoggerFactory.getLogger(DynamicDataSourceContextHolder.class);

    /**
     * 使用ThreadLocal维护变量，ThreadLocal为每个使用该变量的线程提供独立的变量副本。
     * 使用 Deque 支持嵌套切换。
     */
    private static final ThreadLocal<Deque<String>> CONTEXT_HOLDER = ThreadLocal.withInitial(ArrayDeque::new);

    /**
     * 设置数据源的变量（旧版兼容性方法）
     */
    public static void setDataSourceType(String dsType) {
        log.info("切换到{}数据源", dsType);
        CONTEXT_HOLDER.get().push(dsType);
    }

    /**
     * 获得数据源的变量
     */
    public static String getDataSourceType() {
        return CONTEXT_HOLDER.get().peek();
    }

    /**
     * 清空数据源变量（旧版兼容性方法）
     */
    public static void clearDataSourceType() {
        CONTEXT_HOLDER.get().clear();
    }

    /**
     * PUSH 数据源到当前栈顶
     */
    public static void push(String dsType) {
        log.info("PUSH切换到{}数据源", dsType);
        CONTEXT_HOLDER.get().push(dsType);
    }

    /**
     * POLL 弹出当前栈顶数据源，回退到上一个
     */
    public static String poll() {
        Deque<String> deque = CONTEXT_HOLDER.get();
        String ds = deque.isEmpty() ? null : deque.poll();
        log.info("POLL回退数据源, 当前栈顶: {}", deque.peek());
        return ds;
    }
}
