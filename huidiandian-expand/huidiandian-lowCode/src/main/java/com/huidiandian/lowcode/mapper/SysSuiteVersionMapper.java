package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysSuiteVersion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 套件版本明细表 Mapper 接口
 */
@Mapper
public interface SysSuiteVersionMapper {

    SysSuiteVersion selectById(Long id);

    SysSuiteVersion selectLatestBySuiteId(Long suiteId);

    SysSuiteVersion selectBySuiteIdAndVersion(@Param("suiteId") Long suiteId, @Param("versionNum") String versionNum);

    List<SysSuiteVersion> selectListBySuiteId(Long suiteId);

    int insert(SysSuiteVersion sysSuiteVersion);

    int update(SysSuiteVersion sysSuiteVersion);

    int deleteById(Long id);
}
