package com.huidiandian.lowcode.service.impl;

import java.util.List;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.huidiandian.lowcode.mapper.SysLcSubsystemMapper;
import com.huidiandian.lowcode.domain.SysLcSubsystem;
import com.huidiandian.lowcode.service.ISysLcSubsystemService;

/**
 * 子系统Service业务层处理
 * 
 * @author huidiandian
 */
@Service
public class SysLcSubsystemServiceImpl implements ISysLcSubsystemService {
    @Autowired
    private SysLcSubsystemMapper sysLcSubsystemMapper;

    /**
     * 查询子系统
     * 
     * @param id 子系统主键
     * @return 子系统
     */
    @Override
    public SysLcSubsystem selectSysLcSubsystemById(Long id) {
        return sysLcSubsystemMapper.selectSysLcSubsystemById(id);
    }

    /**
     * 查询子系统列表
     * 
     * @param sysLcSubsystem 子系统
     * @return 子系统
     */
    @Override
    public List<SysLcSubsystem> selectSysLcSubsystemList(SysLcSubsystem sysLcSubsystem) {
        return sysLcSubsystemMapper.selectSysLcSubsystemList(sysLcSubsystem);
    }

    /**
     * 新增子系统
     * 
     * @param sysLcSubsystem 子系统
     * @return 结果
     */
    @Override
    public int insertSysLcSubsystem(SysLcSubsystem sysLcSubsystem) {
        sysLcSubsystem.setId(IdUtils.getSnowflakeId());
        sysLcSubsystem.setCreateTime(DateUtils.getNowDate());
        sysLcSubsystem.setCreateBy(SecurityUtils.getUsername());
        return sysLcSubsystemMapper.insertSysLcSubsystem(sysLcSubsystem);
    }

    /**
     * 修改子系统
     * 
     * @param sysLcSubsystem 子系统
     * @return 结果
     */
    @Override
    public int updateSysLcSubsystem(SysLcSubsystem sysLcSubsystem) {
        sysLcSubsystem.setUpdateTime(DateUtils.getNowDate());
        sysLcSubsystem.setUpdateBy(SecurityUtils.getUsername());
        return sysLcSubsystemMapper.updateSysLcSubsystem(sysLcSubsystem);
    }

    /**
     * 批量删除子系统
     * 
     * @param ids 需要删除的子系统主键
     * @return 结果
     */
    @Override
    public int deleteSysLcSubsystemByIds(Long[] ids) {
        return sysLcSubsystemMapper.deleteSysLcSubsystemByIds(ids);
    }

    /**
     * 删除子系统信息
     * 
     * @param id 子系统主键
     * @return 结果
     */
    @Override
    public int deleteSysLcSubsystemById(Long id) {
        return sysLcSubsystemMapper.deleteSysLcSubsystemById(id);
    }

    @Override
    public int deleteByCategoryId(Long categoryId) {
        return sysLcSubsystemMapper.deleteByCategoryId(categoryId);
    }
}
