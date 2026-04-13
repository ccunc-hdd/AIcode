package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysLcSubsystem;
import java.util.List;

/**
 * 子系统Mapper接口
 * 
 * @author huidiandian
 */
public interface SysLcSubsystemMapper {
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
     * 删除子系统
     * 
     * @param id 子系统主键
     * @return 结果
     */
    public int deleteSysLcSubsystemById(Long id);

    /**
     * 批量删除子系统
     * 
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteSysLcSubsystemByIds(Long[] ids);

    public int deleteByCategoryId(Long categoryId);
}
