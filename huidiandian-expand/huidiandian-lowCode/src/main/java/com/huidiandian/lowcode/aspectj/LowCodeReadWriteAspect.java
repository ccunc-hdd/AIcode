package com.huidiandian.lowcode.aspectj;

import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.framework.datasource.DynamicDataSource;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 低代码模块读写分离切面
 * <p>
 * 拦截 SysLcDataServiceImpl 的查询方法，在满足以下条件时将查询路由到从库：
 * 1. 当前微应用配置了从库（即 dynamicDataSource 中存在 {appKey}_slave 连接池）
 * 2. 当前线程不存在活跃的 Spring 事务（防止事务内主从延迟导致数据不一致）
 * </p>
 * <p>
 * 注意：@Order(2) 必须在 DataSourceAspect(@Order=1) 之后执行，
 * 确保 appKey 已由 DynamicAppDataSourceInterceptor 设置到栈顶后再做从库路由判断。
 * </p>
 *
 * @author huidiandian
 */
@Aspect
@Order(2)
@Component
public class LowCodeReadWriteAspect {

    private static final Logger log = LoggerFactory.getLogger(LowCodeReadWriteAspect.class);

    /** 从库 Key 后缀约定 */
    private static final String SLAVE_SUFFIX = "_slave";

    @Autowired
    private DynamicDataSource dynamicDataSource;

    /**
     * 切点：SysLcDataServiceImpl 中所有以 select 或 get 开头的查询方法
     */
    @Pointcut("execution(* com.huidiandian.lowcode.service.impl.SysLcDataServiceImpl.select*(..))"
            + " || execution(* com.huidiandian.lowcode.service.impl.SysLcDataServiceImpl.get*(..))")
    public void readPointcut() {
    }

    @Around("readPointcut()")
    public Object aroundRead(ProceedingJoinPoint pjp) throws Throwable {
        // 1. 获取当前栈顶数据源（由 DynamicAppDataSourceInterceptor 设置的 appKey）
        String currentDs = DynamicDataSourceContextHolder.getDataSourceType();

        // 2. 判断是否满足切换到从库的条件：
        //    a. 当前已有数据源标识（排除主系统直接访问场景）
        //    b. 存在对应的从库连接池
        //    c. 当前线程无活跃 Spring 事务（避免事务内主从延迟问题）
        boolean shouldUseSlave = StringUtils.isNotEmpty(currentDs)
                && dynamicDataSource.containsDataSource(currentDs + SLAVE_SUFFIX)
                && !TransactionSynchronizationManager.isActualTransactionActive();

        if (shouldUseSlave) {
            String slaveKey = currentDs + SLAVE_SUFFIX;
            log.debug("低代码读写分离：切换到从库 [{}]", slaveKey);
            DynamicDataSourceContextHolder.setDataSourceType(slaveKey);
        }

        try {
            return pjp.proceed();
        } finally {
            // 3. 还原到主库（从 Deque 栈顶弹出从库 Key，恢复为原 appKey）
            if (shouldUseSlave) {
                DynamicDataSourceContextHolder.poll();
            }
        }
    }
}
