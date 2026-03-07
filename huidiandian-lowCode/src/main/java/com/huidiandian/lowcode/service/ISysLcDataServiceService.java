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
    public SysLcDataService selectSysLcDataServiceById(Long id);

    /**
     * 根据编码查询数据服务
     *
     * @param code 数据服务编码
     * @return 数据服务
     */
    public SysLcDataService selectSysLcDataServiceByCode(String code);

    /**
     * 查询数据服务列表
     *
     * @param sysLcDataService 数据服务
     * @return 数据服务集合
     */
    public List<SysLcDataService> selectSysLcDataServiceList(SysLcDataService sysLcDataService);

    /**
     * 新增数据服务
     *
     * @param sysLcDataService 数据服务
     * @return 结果
     */
    public int insertSysLcDataService(SysLcDataService sysLcDataService);

    /**
     * 修改数据服务
     *
     * @param sysLcDataService 数据服务
     * @return 结果
     */
    public int updateSysLcDataService(SysLcDataService sysLcDataService);

    /**
     * 批量删除数据服务
     *
     * @param ids 需要删除的数据服务主键集合
     * @return 结果
     */
    public int deleteSysLcDataServiceByIds(Long[] ids);

    /**
     * 删除数据服务信息
     *
     * @param id 数据服务主键
     * @return 结果
     */
    public int deleteSysLcDataServiceById(Long id);

    /**
     * 检查服务编码是否唯一
     *
     * @param sysLcDataService 数据服务
     * @return 结果
     */
    public boolean checkCodeUnique(SysLcDataService sysLcDataService);

    /**
     * 执行数据服务 (对外API调用)
     *
     * @param code   服务编码
     * @param params 请求参数
     * @return 结果集
     */
    public Object executeDataService(String code, java.util.Map<String, Object> params);
}
