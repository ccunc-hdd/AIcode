package com.huidiandian.file.mapper;

import com.huidiandian.file.domain.SysFolder;
import java.util.List;

public interface SysFolderMapper {
    public SysFolder selectById(Long id);
    public List<SysFolder> selectList(SysFolder sysFolder);
    public int insert(SysFolder sysFolder);
    public int update(SysFolder sysFolder);
    public int deleteById(Long id);
}
