package com.huidiandian.lowcode.service;

import java.util.List;
import com.huidiandian.lowcode.domain.SysLcDataService;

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
     * 执行数据服务 (对外API调用)
     *
     * @param code   服务编码
     * @param params 请求参数
     * @return 结果集
     */
    Object executeDataService(String code, java.util.Map<String, Object> params);
}
