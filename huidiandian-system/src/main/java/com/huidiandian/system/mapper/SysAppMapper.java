package com.huidiandian.system.mapper;

import java.util.List;
import com.huidiandian.system.domain.SysApp;

public interface SysAppMapper {
    public SysApp selectSysAppByAppId(Long appId);
    public List<SysApp> selectSysAppList(SysApp sysApp);
    public int insertSysApp(SysApp sysApp);
    public int updateSysApp(SysApp sysApp);
    public int deleteSysAppByAppId(Long appId);
    public int deleteSysAppByAppIds(Long[] appIds);
    public SysApp checkAppKeyUnique(String appKey);
    public SysApp checkAppNameUnique(String appName);
}
