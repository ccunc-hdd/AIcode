package com.huidiandian.lowcode.mapper;

import com.huidiandian.lowcode.domain.SysSuiteAllowedApps;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 套件白名单允许访问的子应用表 Mapper 接口
 */
@Mapper
public interface SysSuiteAllowedAppsMapper {

    SysSuiteAllowedApps selectById(Long id);

    List<SysSuiteAllowedApps> selectListBySuiteId(Long suiteId);

    int insert(SysSuiteAllowedApps sysSuiteAllowedApps);

    int deleteBySuiteId(Long suiteId);

    int deleteBySuiteAndApp(@Param("suiteId") Long suiteId, @Param("subAppId") String subAppId);
}
