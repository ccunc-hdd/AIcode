package com.huidiandian.file.mapper;

import com.huidiandian.file.domain.SysFileEntity;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SysFileMapper {
    public SysFileEntity selectById(Long id);

    public SysFileEntity selectByPath(String filePath);

    public List<SysFileEntity> selectList(SysFileEntity sysFile);

    public int insert(SysFileEntity sysFile);

    public int update(SysFileEntity sysFile);

    public int deleteById(Long id);

    public int deleteByPaths(@Param("paths") List<String> paths);

    public int bindRecord(@Param("recordId") String recordId, @Param("ids") List<Long> ids);

    public int unbindRecordByIds(@Param("ids") List<Long> ids);

    public List<SysFileEntity> selectExpiredFiles();
}
