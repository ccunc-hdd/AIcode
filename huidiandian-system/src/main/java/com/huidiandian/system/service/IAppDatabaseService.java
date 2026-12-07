package com.huidiandian.system.service;

import com.huidiandian.system.domain.SysApp;

/**
 * 子应用数据库核心管理服务接口
 * 包含物理建库、脚本初始化、运行时动态挂载等核心逻辑
 *
 * @author huidiandian
 */
public interface IAppDatabaseService
{
    /**
     * 核心方法：构建子应用数据库并挂载
     *
     * @param appKey    子应用标识（例如 app_a），将作为数据库名
     * @param appName   子应用名称
     * @param initSqlPath 初始化脚本路径(例如 sql/init.sql)
     */
    public void createAndMountAppDatabase(String appKey, String appName, String initSqlPath) throws Exception;

    /**
     * 复制源应用数据库的全部数据表并挂载目标应用数据源。
     *
     * @param sourceAppKey 源应用标识
     * @param targetAppKey 目标应用标识
     */
    void copyAndMountAppDatabase(String sourceAppKey, String targetAppKey) throws Exception;
    
    /**
     * 清理应用物理数据库、卸载数据源上下文
     *
     * @param appKey 子应用标识
     */
    public void dropAppDatabase(String appKey) throws Exception;
    
    /**
     * 系统启动时，加载所有已启用的应用数据源到动态数据源池中
     */
    void loadAllAppDatasources();

    /**
     * 显式加载单个应用的数据源到动态连接池
     *
     * @param app 应用实体
     */
    void loadAppDatasource(SysApp app);

    /**
     * 判断应用对应的物理数据库当前是否可连接
     *
     * @param app 应用实体
     * @return true 表示数据库存在且可连接
     */
    boolean isAppDatabaseAvailable(SysApp app);
}
