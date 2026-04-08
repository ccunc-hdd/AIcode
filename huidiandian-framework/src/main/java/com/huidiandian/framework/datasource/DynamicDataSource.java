package com.huidiandian.framework.datasource;

import java.util.Map;
import javax.sql.DataSource;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;

/**
 * 动态数据源
 * 
 * @author huidiandian
 */
public class DynamicDataSource extends AbstractRoutingDataSource
{
    private Map<Object, Object> targetDataSources;

    public DynamicDataSource(DataSource defaultTargetDataSource, Map<Object, Object> targetDataSources)
    {
        super.setDefaultTargetDataSource(defaultTargetDataSource);
        super.setTargetDataSources(targetDataSources);
        this.targetDataSources = targetDataSources;
        super.afterPropertiesSet();
    }

    @Override
    protected Object determineCurrentLookupKey()
    {
        return DynamicDataSourceContextHolder.getDataSourceType();
    }

    /**
     * 动态添加数据源
     */
    public synchronized void addDataSource(String key, DataSource dataSource)
    {
        this.targetDataSources.put(key, dataSource);
        super.setTargetDataSources(this.targetDataSources);
        super.afterPropertiesSet();
    }

    /**
     * 检查数据源是否存在
     */
    public boolean containsDataSource(String key)
    {
        return this.targetDataSources.containsKey(key);
    }
    
    /**
     * 动态移除数据源
     */
    public synchronized void removeDataSource(String key)
    {
        if (this.targetDataSources.containsKey(key)) {
            // Close Druid data source if it is a druid data source to release active connections
            Object dataSource = this.targetDataSources.get(key);
            if (dataSource instanceof com.alibaba.druid.pool.DruidDataSource) {
                ((com.alibaba.druid.pool.DruidDataSource) dataSource).close();
            }
            this.targetDataSources.remove(key);
            super.setTargetDataSources(this.targetDataSources);
            super.afterPropertiesSet();
        }
    }
}