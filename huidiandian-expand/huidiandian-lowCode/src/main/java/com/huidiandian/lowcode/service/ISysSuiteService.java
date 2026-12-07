package com.huidiandian.lowcode.service;

import com.huidiandian.lowcode.domain.SysSuite;
import com.huidiandian.lowcode.domain.SysSuiteSubApp;
import com.huidiandian.lowcode.domain.SysSuiteVersion;
import java.util.List;

/**
 * 应用套件生命周期及核心管理服务接口
 */
public interface ISysSuiteService {

    SysSuite selectById(Long id);

    SysSuite selectByCode(String suiteCode);

    List<SysSuite> selectList(SysSuite sysSuite);

    List<SysSuite> selectMarketList(String subAppId, String suiteName, String suiteCode);

    /**
     * 打包自检并提交上架申请
     */
    SysSuiteVersion applyUpload(String suiteCode, String suiteName, String description, String icon,
                                List<String> dependencies, String versionNum, String releaseNote,
                                List<Long> modelTableIds, List<Long> pageIds);

    /**
     * 同意发布上架
     */
    void publish(Long suiteId);

    /**
     * 安装前置校验（防物理表冲突、验证依赖项）
     * @param isUpgrade 是否为升级操作，升级时跳过表冲突检查（表已存在是预期行为）
     */
    void preCheck(String subAppId, Long suiteId, String versionNum, boolean isUpgrade);

    /**
     * 下载并执行安装
     */
    void install(String subAppId, Long suiteId, String versionNum);

    /**
     * 升级更新套件
     */
    void upgrade(String subAppId, Long suiteId, String versionNum);

    /**
     * 卸载套件
     * @param isHard true物理删除（DROP TABLE且删数据），false逻辑软卸载（隐藏菜单与路由）
     */
    void uninstall(String subAppId, Long suiteId, boolean isHard);



    /**
     * 获取指定套件的安装记录列表
     */
    List<SysSuiteSubApp> selectInstallList(SysSuiteSubApp query);

    /**
     * 查询当前子应用下的安装记录（不分页），专供套件市场页一次性匹配安装状态
     */
    List<SysSuiteSubApp> selectAllInstallList(String subAppId);

    /**
     * 获取指定套件的版本明细列表
     */
    List<SysSuiteVersion> selectVersionList(Long suiteId);

    /**
     * 套件市场详情：基础信息 + 安装状态 + 最新版本模块字段清单
     *
     * @param suiteId  套件 ID
     * @param subAppId 当前子应用 ID（用于匹配安装状态）
     */
    java.util.Map<String, Object> selectMarketDetail(Long suiteId, String subAppId);

    /**
     * 根据模型 ID 列表查询关联页面（包含模型直接绑定的页面以及模型关联分类节点下的页面）
     */
    List<com.huidiandian.lowcode.domain.SysLcPageSource> selectRelatedPagesByModelIds(List<Long> modelIds);
}
