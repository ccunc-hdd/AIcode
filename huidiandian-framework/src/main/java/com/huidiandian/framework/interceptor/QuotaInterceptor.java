package com.huidiandian.framework.interceptor;

import java.sql.Connection;
import java.util.Properties;

import org.apache.ibatis.executor.statement.StatementHandler;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Plugin;
import org.apache.ibatis.plugin.Signature;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.reflection.SystemMetaObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;

import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.common.exception.ServiceException;

/**
 * 物理应用配额管控插件（MyBatis 拦截器）
 * 拦截所有数据库写入操作，如发现超出配额（从 Redis 中获取当前配额与使用量），则抛出异常阻止操作。
 */
@Component
@Intercepts({
    @Signature(type = StatementHandler.class, method = "prepare", args = {Connection.class, Integer.class})
})
public class QuotaInterceptor implements Interceptor {

    private static final Logger log = LoggerFactory.getLogger(QuotaInterceptor.class);

    @Autowired
    private RedisCache redisCache;

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        // 当前是在哪个应用数据源上下文中运行
        String currentAppId = DynamicDataSourceContextHolder.getDataSourceType();
        
        // 如果是主库或者未设置数据源，不进行配额控制
        if (currentAppId == null || currentAppId.isEmpty() || "master".equals(currentAppId)) {
            return invocation.proceed();
        }

        StatementHandler statementHandler = (StatementHandler) invocation.getTarget();
        MetaObject metaObject = SystemMetaObject.forObject(statementHandler);
        
        // 剥离代理反射类的包装
        while (metaObject.hasGetter("h")) {
            Object object = metaObject.getValue("h");
            metaObject = SystemMetaObject.forObject(object);
        }
        while (metaObject.hasGetter("target")) {
            Object object = metaObject.getValue("target");
            metaObject = SystemMetaObject.forObject(object);
        }

        BoundSql boundSql = (BoundSql) metaObject.getValue("delegate.boundSql");
        String sql = boundSql.getSql().trim().toLowerCase();
        
        // 核心配额逻辑：拦截 INSERT 和 CREATE TABLE 等操作
        if (sql.startsWith("create table")) {
            // 获取该应用的配额上限与当前使用量
            Integer maxTables = redisCache.getCacheObject("app_quota:" + currentAppId + ":maxTables");
            Integer currentTablesCount = redisCache.getCacheObject("app_quota:" + currentAppId + ":currentTables");

            // currentTables 可能为 null（Redis 未初始化），视为 0 处理
            int curr = currentTablesCount != null ? currentTablesCount : 0;
            
            if (maxTables != null && curr >= maxTables) {
                log.error("应用[{}]超出建表数量配额，当前: {}, 最大: {}", currentAppId, curr, maxTables);
                throw new ServiceException("当前微应用的建表数量已达到上限，请联系管理员扩容配额");
            }
            
            // 执行原始操作，成功后才更新计数
            Object result = invocation.proceed();
            // CREATE TABLE 成功后计数 +1
            redisCache.setCacheObject("app_quota:" + currentAppId + ":currentTables", curr + 1);
            log.info("应用[{}] 建表成功，当前已建表数: {}/{}", currentAppId, curr + 1, maxTables);
            return result;
        }
        
        // INSERT 操作的单表行数限制（主要针对低代码生成的业务表 lc_*）
        if (sql.startsWith("insert into ")) {
            String tableName = extractTableName(sql);
            if (tableName != null && (tableName.startsWith("lc_") || tableName.startsWith("sys_user"))) {
                Integer maxLimit = null;
                String redisKey = null;
                String errorMsg = null;
                
                if (tableName.startsWith("lc_")) {
                    maxLimit = redisCache.getCacheObject("app_quota:" + currentAppId + ":maxRowsPerTable");
                    redisKey = "app_quota:" + currentAppId + ":rows:" + tableName;
                    errorMsg = "当前表数据量已达到上限，请联系管理员扩容配额";
                } else if (tableName.startsWith("sys_user")) {
                    maxLimit = redisCache.getCacheObject("app_quota:" + currentAppId + ":maxUsers");
                    redisKey = "app_quota:" + currentAppId + ":currentUsers";
                    errorMsg = "应用用户数量已达到上限，请联系管理员扩容配额";
                }
                
                if (maxLimit != null && redisKey != null) {
                    Integer currentObj = redisCache.getCacheObject(redisKey);
                    int curr = currentObj != null ? currentObj : 0;
                    if (curr >= maxLimit) {
                        log.error("应用[{}] 操作表[{}]超出配额，当前: {}, 最大: {}", currentAppId, tableName, curr, maxLimit);
                        throw new ServiceException(errorMsg + " (最大限制: " + maxLimit + ")");
                    }
                    Object result = invocation.proceed();
                    redisCache.setCacheObject(redisKey, curr + 1);
                    return result;
                }
            }
        }
        
        return invocation.proceed();
    }

    private String extractTableName(String sql) {
        try {
            String[] parts = sql.split("\\s+");
            for (int i = 0; i < parts.length; i++) {
                if ("into".equalsIgnoreCase(parts[i]) && i + 1 < parts.length) {
                    String table = parts[i + 1];
                    // 处理可能带有的 () 或者反引号
                    return table.replace("`", "").split("\\(")[0].trim().toLowerCase();
                }
            }
        } catch (Exception e) {
            log.warn("解析 SQL 表名失败: {}", sql);
        }
        return null;
    }

    @Override
    public Object plugin(Object target) {
        if (target instanceof StatementHandler) {
            return Plugin.wrap(target, this);
        }
        return target;
    }

    @Override
    public void setProperties(Properties properties) {
    }
}
