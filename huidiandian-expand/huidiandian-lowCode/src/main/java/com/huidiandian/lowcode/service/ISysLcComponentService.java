package com.huidiandian.lowcode.service;

import java.util.List;
import com.huidiandian.lowcode.domain.SysLcComponent;

/**
 * 低代码组件管理Service接口
 *
 * @author Antigravity
 */
public interface ISysLcComponentService {

    /**
     * 查询低代码组件管理
     *
     * @param id 低代码组件管理主键
     * @return 低代码组件管理
     */
    SysLcComponent selectSysLcComponentById(Long id);

    /**
     * 查询低代码组件管理列表
     *
     * @param sysLcComponent 低代码组件管理
     * @return 低代码组件管理集合
     */
    List<SysLcComponent> selectSysLcComponentList(SysLcComponent sysLcComponent);

    /**
     * 新增低代码组件管理
     *
     * @param sysLcComponent 低代码组件管理
     * @return 结果
     */
    int insertSysLcComponent(SysLcComponent sysLcComponent);

    /**
     * 修改低代码组件管理
     *
     * @param sysLcComponent 低代码组件管理
     * @return 结果
     */
    int updateSysLcComponent(SysLcComponent sysLcComponent);

    /**
     * 批量删除低代码组件管理
     *
     * @param ids 需要删除的低代码组件管理主键集合
     * @return 结果
     */
    int deleteSysLcComponentByIds(Long[] ids);

    /**
     * 删除低代码组件管理信息
     *
     * @param id 低代码组件管理主键
     * @return 结果
     */
    int deleteSysLcComponentById(Long id);

    /**
     * 校验组件编码是否唯一
     *
     * @param sysLcComponent 组件信息
     * @return 结果
     */
    boolean checkComponentCodeUnique(SysLcComponent sysLcComponent);
}
