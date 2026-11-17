package com.huidiandian.lowcode.service;

import java.util.List;
import java.util.Map;

import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.SysLcDataServiceVersion;

/**
 * 数据服务Service接口
 */
public interface ISysLcDataServiceService {
    /**
     * 查询数据服务
     *
     * @param id 数据服务主键
     * @return 数据服务
     */
    SysLcDataService selectSysLcDataServiceById(Long id);

    /**
     * 根据编码查询数据服务
     *
     * @param code 数据服务编码
     * @return 数据服务
     */
    SysLcDataService selectSysLcDataServiceByCode(String code);

    /**
     * 查询数据服务列表
     *
     * @param sysLcDataService 数据服务
     * @return 数据服务集合
     */
    List<SysLcDataService> selectSysLcDataServiceList(SysLcDataService sysLcDataService);

    /**
     * 新增数据服务
     *
     * @param sysLcDataService 数据服务
     * @return 结果
     */
    int insertSysLcDataService(SysLcDataService sysLcDataService);

    /**
     * 批量新增数据服务
     *
     * @param sysLcDataServiceList 数据服务列表
     * @return 结果
     */
    int batchInsertSysLcDataService(List<SysLcDataService> sysLcDataServiceList);

    /**
     * 修改数据服务
     *
     * @param sysLcDataService 数据服务
     * @return 结果
     */
    int updateSysLcDataService(SysLcDataService sysLcDataService);

    /**
     * 批量删除数据服务
     *
     * @param ids 需要删除的数据服务主键集合
     * @return 结果
     */
    int deleteSysLcDataServiceByIds(Long[] ids);

    /**
     * 删除数据服务信息
     *
     * @param id 数据服务主键
     * @return 结果
     */
    int deleteSysLcDataServiceById(Long id);

    /**
     * 检查服务编码是否唯一
     *
     * @param sysLcDataService 数据服务
     * @return 结果
     */
    boolean checkCodeUnique(SysLcDataService sysLcDataService);

    /**
     * 物理删除指定页面下的 Agent 数据服务（含软删记录）
     */
    int physicalDeleteByPageIdAndType(Long pageId, String type);

    /**
     * 按编码物理删除数据服务（含软删记录）
     */
    int physicalDeleteByCodes(List<String> codes);

    /**
     * 恢复逻辑删除的数据服务（供变更计划回退使用）
     *
     * @param id 数据服务主键
     * @return 结果
     */
    int restoreDeletedById(Long id);

    /**
     * 执行数据服务 (对外API调用)
     *
     * @param code   服务编码
     * @param params 请求参数
     * @return 结果集
     */
    Object executeDataService(String code, java.util.Map<String, Object> params);

    /**
     * 获取指定服务的下一个版本号（v1.0.N）
     *
     * @param serviceCode 服务编码
     * @return 下一个版本号
     */
    String getNextVersion(String serviceCode);

    /**
     * 查询指定服务的历史版本列表
     *
     * @param serviceCode 服务编码
     * @param beginTime   创建时间起（可为空）
     * @param endTime     创建时间止（可为空）
     * @return 版本列表
     */
    List<SysLcDataServiceVersion> selectVersionList(String serviceCode, String beginTime, String endTime);

    /**
     * 查询单个版本详情
     *
     * @param versionId 版本主键
     * @return 版本详情
     */
    SysLcDataServiceVersion selectVersionById(Long versionId);

    /**
     * 对比两个版本的差异
     *
     * @param serviceCode 服务编码
     * @param from        起始版本号
     * @param to          目标版本号
     * @return 差异结果（字段差异 + SQL 行级差异）
     */
    Map<String, Object> diffVersions(String serviceCode, String from, String to);

    /**
     * 回滚到指定历史版本，并生成一条新版本记录
     *
     * @param serviceCode 服务编码
     * @param versionNum  目标历史版本号
     * @return 回滚后生成的新版本号
     */
    String rollbackToVersion(String serviceCode, String versionNum);
}
