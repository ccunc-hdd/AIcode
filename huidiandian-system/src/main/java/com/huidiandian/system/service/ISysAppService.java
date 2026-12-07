package com.huidiandian.system.service;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;
import com.huidiandian.system.domain.SysApp;

/**
 * 应用信息管理 Service 接口
 * 
 * @author huidiandian
 */
public interface ISysAppService {
    /**
     * 根据应用ID查询应用信息
     * 
     * @param appId 应用ID
     * @return 应用信息
     */
    public SysApp selectSysAppByAppId(Long appId);

    /**
     * 查询应用列表
     * 
     * @param sysApp 应用查询条件
     * @return 应用信息集合
     */
    public List<SysApp> selectSysAppList(SysApp sysApp);

    /**
     * 查询全部应用列表（不做所有者过滤，供全部应用管理页使用）
     *
     * @param sysApp 应用查询条件
     * @return 应用信息集合
     */
    public List<SysApp> selectSysAppListAll(SysApp sysApp);

    /**
     * 修改应用所有者（归属人）
     *
     * @param appId   应用ID
     * @param ownerId 新所有者用户ID
     * @return 结果
     */
    public int changeAppOwner(Long appId, Long ownerId);

    /**
     * 修改应用负责人（支持多人）
     *
     * @param appId      应用ID
     * @param managerIds 负责人用户ID，逗号分隔
     * @return 结果
     */
    public int changeAppManager(Long appId, String managerIds);

    /**
     * 新增应用
     * 
     * @param sysApp 应用信息
     * @return 结果
     * @throws Exception 异常
     */
    public int insertSysApp(SysApp sysApp) throws Exception;

    /**
     * 复制应用数据库、配置和前端页面产物。
     *
     * @param sourceAppId 源应用ID
     * @param targetAppName 目标应用名称
     * @return 结果
     */
    int copySysApp(Long sourceAppId, String targetAppName);

    /**
     * 构建应用开发（DeepSeek Harness 工作台）跳转地址。
     * <p>
     * 由服务端携带集成 Token 调用 DSH 的 /integration/launch 注册工作区，取回带 Token 的深链；
     * Token 不出服务端。
     *
     * @param appId           应用ID
     * @param platformBaseUrl 平台访问地址（scheme://host:port），用于 DSH 侧返回平台
     * @return DSH 工作台跳转地址
     */
    public String buildAppDevUrl(Long appId, String platformBaseUrl);

    /**
     * 构建 AI 开发（Octop 工作台）跳转地址。
     * <p>
     * 深链携带 appKey、appId 与返回地址，Octop 用 appKey 访问 db_{appKey}，
     * 用 appId 调用平台接口；不包含任何凭证。
     *
     * @param appId           应用ID
     * @param platformBaseUrl 平台访问地址（scheme://host:port），用于开发完成后返回
     * @return Octop 工作台跳转地址
     */
    public String buildAppAiDevUrl(Long appId, String platformBaseUrl);

    /**
     * 修改应用
     * 
     * @param sysApp 应用信息
     * @return 结果
     */
    public int updateSysApp(SysApp sysApp);

    /**
     * 批量删除应用
     * 
     * @param appIds 待删除的应用主键集合
     * @return 结果
     */
    public int deleteSysAppByAppIds(Long[] appIds);

    /**
     * 加载应用缓存
     */
    public void loadingAppCache();

    /**
     * 清理应用缓存
     */
    public void clearAppCache();

    /**
     * 重置应用缓存
     */
    public void resetAppCache();

    /**
     * 初始化应用数据库及配置（用于同步模式或 MQ 消费者调用）
     * 
     * @param sysApp 应用信息
     */
    public void initAppDatabase(SysApp sysApp);

    /**
     * 根据应用标识查询应用信息
     *
     * @param appKey 应用标识
     * @return 应用信息
     */
    public SysApp selectSysAppByAppKey(String appKey);

    /**
     * 从缓存中获取所有正常的微应用列表
     *
     * @return 应用信息集合
     */
    public List<SysApp> selectActiveAppList();

    /**
     * 导出应用（包含数据库 SQL 脚本与前端文件夹打包为 ZIP）
     *
     * @param appId    应用ID
     * @param response HTTP响应对象
     * @throws Exception 异常
     */
    public void exportSysApp(Long appId, HttpServletResponse response) throws Exception;

    /**
     * 导入应用预检（解析压缩包内应用标识与名称，校验合法性与重复冲突）
     *
     * @param file 上传的 ZIP 压缩包
     * @return 预检分析结果（包含 appKey, appName, industryField, dbType, hasConflict, conflictType 等）
     * @throws Exception 异常
     */
    public java.util.Map<String, Object> preCheckImportApp(MultipartFile file) throws Exception;

    /**
     * 导入应用（支持模式选择：DIRECT, OVERWRITE, CREATE_NEW）
     *
     * @param file 上传的 ZIP 压缩包
     * @param importMode 导入模式：DIRECT-直接导入（不存在时）, OVERWRITE-覆盖已有应用, CREATE_NEW-创建新应用
     * @return 导入生成的应用实体
     * @throws Exception 异常
     */
    public SysApp importSysApp(MultipartFile file, String importMode) throws Exception;

    /**
     * 导入应用（根据 ZIP 文件创建应用系统、恢复数据库并覆盖前端文件夹）
     *
     * @param file 上传的 ZIP 压缩包
     * @return 新创建的应用实体
     * @throws Exception 异常
     */
    public SysApp importSysApp(MultipartFile file) throws Exception;
}
