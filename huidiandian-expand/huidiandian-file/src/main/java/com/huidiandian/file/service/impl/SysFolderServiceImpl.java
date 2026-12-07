package com.huidiandian.file.service.impl;

import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.file.domain.SysFolder;
import com.huidiandian.file.domain.SysFileEntity;
import com.huidiandian.file.mapper.SysFolderMapper;
import com.huidiandian.file.mapper.SysFileMapper;
import com.huidiandian.file.service.ISysFolderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SysFolderServiceImpl implements ISysFolderService {
    @Autowired
    private SysFolderMapper sysFolderMapper;

    @Autowired
    private SysFileMapper sysFileMapper;

    @Override
    public List<SysFolder> selectList(SysFolder sysFolder) {
        return sysFolderMapper.selectList(sysFolder);
    }

    @Override
    public int insertFolder(SysFolder sysFolder) {
        String username = "admin";
        try {
            username = SecurityUtils.getUsername();
        } catch (Exception e) {
            System.err.println("Warning: Could not get username for folder creation, using admin. Error: " + e.getMessage());
        }
        sysFolder.setCreateBy(username);
        sysFolder.setId(IdUtils.getSnowflakeId());
        sysFolder.setCreateTime(DateUtils.getNowDate());
        return sysFolderMapper.insert(sysFolder);
    }

    @Override
    public int updateFolder(SysFolder sysFolder) {
        String username = "admin";
        try {
            username = SecurityUtils.getUsername();
        } catch (Exception e) {
            System.err.println("Warning: Could not get username for folder update, using admin. Error: " + e.getMessage());
        }
        sysFolder.setUpdateBy(username);
        sysFolder.setUpdateTime(DateUtils.getNowDate());
        return sysFolderMapper.update(sysFolder);
    }

    @Override
    @Transactional
    public int deleteFolderById(Long id) {
        SysFolder subQuery = new SysFolder();
        subQuery.setParentId(id);
        if (!sysFolderMapper.selectList(subQuery).isEmpty()) {
            throw new RuntimeException("该文件夹下包含子文件夹，不允许删除");
        }

        SysFileEntity fileQuery = new SysFileEntity();
        fileQuery.setFolderId(id);
        if (!sysFileMapper.selectList(fileQuery).isEmpty()) {
            throw new RuntimeException("该文件夹下包含文件，不允许删除");
        }

        return sysFolderMapper.deleteById(id);
    }

    @Override
    public SysFolder selectById(Long id) {
        return sysFolderMapper.selectById(id);
    }
}
