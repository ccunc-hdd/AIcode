package com.huidiandian.lowcode.service.impl;

import com.huidiandian.lowcode.domain.SysLcModelColumn;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.mapper.SysLcModelColumnMapper;
import com.huidiandian.lowcode.mapper.SysLcModelTableMapper;
import com.huidiandian.lowcode.service.ISysLcModelService;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.List;

/**
 * 低代码模型接口实现类
 */
@Service
public class SysLcModelServiceImpl implements ISysLcModelService {

    @Resource
    private SysLcModelTableMapper sysLcModelTableMapper;

    @Resource
    private SysLcModelColumnMapper sysLcModelColumnMapper;

    @Override
    public List<SysLcModelTable> selectModelTableList() {
        return sysLcModelTableMapper.selectList();
    }

    @Override
    public List<SysLcModelColumn> selectModelColumnList(Long tableId) {
        return sysLcModelColumnMapper.selectByTableId(tableId);
    }

    @Override
    public List<SysLcModelTable> selectModelTableListWithParam(SysLcModelTable sysLcModelTable) {
        return sysLcModelTableMapper.selectListWithParam(sysLcModelTable);
    }

    @Override
    public List<SysLcModelColumn> selectModelColumnListWithParam(SysLcModelColumn sysLcModelColumn) {
        return sysLcModelColumnMapper.selectListWithParam(sysLcModelColumn);
    }

    @Override
    public SysLcModelTable getModelTableById(Long id) {
        return sysLcModelTableMapper.selectById(id);
    }

    @Override
    public SysLcModelColumn getModelColumnById(Long id) {
        return sysLcModelColumnMapper.selectById(id);
    }

    @Override
    public int updateModelTable(SysLcModelTable modelTable) {
        return sysLcModelTableMapper.updateSysLcModelTable(modelTable);
    }

    @Override
    public int updateModelColumn(SysLcModelColumn modelColumn) {
        return sysLcModelColumnMapper.updateSysLcModelColumn(modelColumn);
    }

    @Override
    public int deleteModelTableById(Long id) {
        // 删除模型表的同时联动删除它管理的所有字段定义
        List<SysLcModelColumn> columns = sysLcModelColumnMapper.selectByTableId(id);
        if (columns != null) {
            for (SysLcModelColumn col : columns) {
                sysLcModelColumnMapper.deleteById(col.getId());
            }
        }
        return sysLcModelTableMapper.deleteById(id);
    }

    @Override
    public int deleteModelColumnById(Long id) {
        return sysLcModelColumnMapper.deleteById(id);
    }
}
