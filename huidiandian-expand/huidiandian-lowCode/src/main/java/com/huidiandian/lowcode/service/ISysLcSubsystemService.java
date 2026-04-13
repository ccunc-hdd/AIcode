package com.huidiandian.lowcode.service;

import com.huidiandian.lowcode.domain.SysLcSubsystem;
import java.util.List;

/**
 * 子系统Service接口
 * 
 * @author huidiandian
 */
public interface ISysLcSubsystemService {
    /**
     * 查询子系统
     * 
     * @param id 子系统主键
     * @return 子系统
     */
    public SysLcSubsystem selectSysLcSubsystemById(Long id);

    /**
     * 查询子系统列表
     * 
     * @param sysLcSubsystem 子系统
     * @return 子系统集合
     */
    public List<SysLcSubsystem> selectSysLcSubsystemList(SysLcSubsystem sysLcSubsystem);

    /**
     * 新增子系统
     * 
     * @param sysLcSubsystem 子系统
     * @return 结果
     */
    public int insertSysLcSubsystem(SysLcSubsystem sysLcSubsystem);

    /**
     * 修改子系统
     * 
     * @param sysLcSubsystem 子系统
     * @return 结果
     */
    public int updateSysLcSubsystem(SysLcSubsystem sysLcSubsystem);

    /**
     * 批量删除子系统
     * 
     * @param ids 需要删除的子系统主键集合
     * @return 结果
     */
    public int deleteSysLcSubsystemByIds(Long[] ids);

    /**
     * 删除子系统信息
     * 
     * @param id 子系统主键
     * @return 结果
     */
    public int deleteSysLcSubsystemById(Long id);

    public int deleteByCategoryId(Long categoryId);
}
