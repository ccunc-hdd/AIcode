package com.huidiandian.system.service;

import java.util.List;
import com.huidiandian.system.domain.SysApp;

public interface ISysAppService {
    public SysApp selectSysAppByAppId(Long appId);
    public List<SysApp> selectSysAppList(SysApp sysApp);
    public int insertSysApp(SysApp sysApp) throws Exception;
    public int updateSysApp(SysApp sysApp);
    public int deleteSysAppByAppIds(Long[] appIds);
}
