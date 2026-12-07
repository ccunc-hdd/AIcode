package com.huidiandian.lowcode.service;

import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcPageRegistry;
import com.huidiandian.lowcode.domain.SysLcPageVersion;
import com.huidiandian.lowcode.dto.PagePublishDTO;
import com.huidiandian.lowcode.dto.PageRollbackDTO;

import java.util.List;

/**
 * 动态Vue页面服务接口
 */
public interface SysLcDynamicPageService {

    /**
     * 保存页面源码
     */
    int saveSource(SysLcPageSource source);

    /**
     * 查询源码记录内容
     */
    List<SysLcPageSource> selectSourceList(SysLcPageSource query);

    /**
     * 根据ID查询源码
     */
    SysLcPageSource selectSourceById(Long id);

    /**
     * 根据ID查询源码（不含 vueSource，供工作台首屏）
     */
    SysLcPageSource selectSourceByIdLite(Long id);

    /**
     * 发布新版本
     * 
     * @param publishDTO 发布请求对象
     * @return boolean true表示走异步MQ，false表示同步发布完成
     */
    boolean publishVersion(PagePublishDTO publishDTO) throws Exception;

    /**
     * 执行实际的发布逻辑（包括编译和记录版本）
     */
    void executePublish(PagePublishDTO publishDTO) throws Exception;

/**
     * 秒级回滚/切换版本
     * 
     * @param rollbackDTO 回滚请求对象
     */
    void rollbackVersion(PageRollbackDTO rollbackDTO);

    /**
     * 校验页面编码是否唯一
     * 
     * @param source 页面源码信息
     * @return 结果
     */
    boolean checkPageCodeUnique(SysLcPageSource source);

    /**
     * 获取页面所有发布版本
     * 
     * @param pageCode 页面编码
     * @param terminalType 终端类型
     * @return 版本列表
     */
    List<SysLcPageVersion> selectVersionList(String pageCode, String terminalType, Long modelId);

    /**
     * 根据编码和终端类型查询
     */
    SysLcPageSource selectByPageCodeAndTerminal(String pageCode, String terminalType, Long modelId);

    /**
     * 获取建议的下一个版本号
     * 
     * @param pageCode 页面编码
     * @param terminalType 终端类型
     * @return 建议的版本号（如 v1.0.1）
     */
    String getNextVersion(String pageCode, String terminalType, Long modelId);

    /**
     * 获取页面注册信息（前端路由守护查询用）
     * 
     * @param routePath 路由地址
     * @return 注册信息包含真实应加载的模块地址
     */
    SysLcPageRegistry getPageRegistry(String routePath);

    /**
     * 根据主键删除源码
     */
    int removeSourceById(Long id);

    /**
     * 根据主键删除源码（支持物理删除/逻辑删除）
     */
    default int removeSourceById(Long id, Boolean isPhysical) {
        return removeSourceById(id);
    }

    /**
     * 根据编码删除源码（级联删除所有终端）
     */
    int removeSourceByPageCode(String pageCode);

    /**
     * 根据编码删除源码（支持物理删除/逻辑删除）
     */
    default int removeSourceByPageCode(String pageCode, Boolean isPhysical) {
        return removeSourceByPageCode(pageCode);
    }


    /**
     * 自动创建/更新页面关联的菜单
     */
    void autoCreateMenu(SysLcPageSource source, String routePath, String oldRoutePath);

    /**
     * 标记/取消「子应用定制」：套件升级时按该标记跳过页面覆盖
     *
     * @param id    页面源码主键
     * @param value 1-标记为定制；其它值-取消定制
     * @return 影响行数
     */
    int markCustomized(Long id, String value);
}
