package com.huidiandian.file.service;

import com.huidiandian.file.domain.SysFolder;
import java.util.List;

public interface ISysFolderService {
    public List<SysFolder> selectList(SysFolder sysFolder);
    public int insertFolder(SysFolder sysFolder);
    public int updateFolder(SysFolder sysFolder);
    public int deleteFolderById(Long id);
    public SysFolder selectById(Long id);
}
