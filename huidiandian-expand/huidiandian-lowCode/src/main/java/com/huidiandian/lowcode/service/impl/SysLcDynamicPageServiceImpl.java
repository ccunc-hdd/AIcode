package com.huidiandian.lowcode.service.impl;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.domain.SysLcPageSource;
import com.huidiandian.lowcode.domain.SysLcPageRegistry;
import com.huidiandian.lowcode.domain.SysLcPageVersion;
import com.huidiandian.lowcode.mapper.SysLcPageSourceMapper;
import com.huidiandian.lowcode.mapper.SysLcPageRegistryMapper;
import com.huidiandian.lowcode.mapper.SysLcPageVersionMapper;
import com.huidiandian.lowcode.service.SysLcDynamicPageService;
import com.huidiandian.common.utils.http.HttpUtils;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

@Service
public class SysLcDynamicPageServiceImpl implements SysLcDynamicPageService {

    @Autowired
    private SysLcPageSourceMapper sourceMapper;

    @Autowired
    private SysLcPageVersionMapper versionMapper;

    @Autowired
    private SysLcPageRegistryMapper registryMapper;

    @Value("${huidiandian.buildServiceUrl}")
    private String buildServiceUrl;

    @Override
    public void saveSource(SysLcPageSource source) {
        if (!checkPageCodeUnique(source)) {
            throw new ServiceException("保存页面'" + source.getPageName() + "'失败，页面编码'" + source.getPageCode() + "'已存在");
        }
        source.setUpdateTime(new Date());
        if (source.getId() == null) {
            source.setCreateTime(new Date());
            sourceMapper.insert(source);
        } else {
            sourceMapper.update(source);
        }
    }

    @Override
    public List<SysLcPageSource> selectSourceList(SysLcPageSource query) {
        return sourceMapper.selectList(query);
    }

    @Override
    public SysLcPageSource selectSourceById(Long id) {
        return sourceMapper.selectById(id);
    }

    @Override
    @Transactional
    public void publishVersion(String pageCode, String versionNum, String routePath) throws Exception {
        // 校验路由路径唯一性
        SysLcPageRegistry existingRegistry = registryMapper.selectByRoutePath(routePath);
        if (existingRegistry != null && !existingRegistry.getPageCode().equals(pageCode)) {
            throw new ServiceException("路由路径 '" + routePath + "' 已被页面 '" + existingRegistry.getPageCode() + "' 占用");
        }

        SysLcPageSource source = sourceMapper.selectByPageCode(pageCode);
        if (source == null) {
            throw new ServiceException("未找到页面源码信息");
        }

        // Call Node.js build service
        String requestBody = "{\"pageCode\":\"" + pageCode + "\",\"version\":\"" + versionNum + "\",\"vueSource\":\"" +
                escapeJson(source.getVueSource()) + "\"}";

        String response = HttpUtils.sendPost(buildServiceUrl, requestBody, "application/json");
        // Assume response is success for now. Depending on real return, one might parse
        // it via JSON.
        if (response == null || response.isEmpty() || !response.contains("\"success\":true")) {
            throw new RuntimeException("Build failed. Build service response: " + response);
        }

        // 1. Record Version
        SysLcPageVersion existingVersion = versionMapper.selectByCodeAndVersion(pageCode, versionNum);
        if (existingVersion == null) {
            SysLcPageVersion version = new SysLcPageVersion();
            version.setPageCode(pageCode);
            version.setVersionNum(versionNum);
            version.setModulePath("/modules/" + pageCode + "/" + versionNum + "/remoteEntry.js");
            version.setStatus("0");
            version.setCreateTime(new Date());
            versionMapper.insert(version);
        } else {
            existingVersion.setModulePath("/modules/" + pageCode + "/" + versionNum + "/remoteEntry.js");
            existingVersion.setUpdateTime(new Date());
            versionMapper.update(existingVersion);
        }

        // 2. Update Registry
        SysLcPageRegistry registry = registryMapper.selectByPageCode(pageCode);
        if (registry == null) {
            registry = new SysLcPageRegistry();
            registry.setPageCode(pageCode);
            registry.setRoutePath(routePath);
            registry.setCurrentVersion(versionNum);
            registry.setStatus("0");
            registry.setCreateTime(new Date());
            registryMapper.insert(registry);
        } else {
            registry.setRoutePath(routePath);
            registry.setCurrentVersion(versionNum);
            registry.setUpdateTime(new Date());
            registryMapper.update(registry);
        }
    }

    @Override
    @Transactional
    public void rollbackVersion(String pageCode, String versionNum) {
        SysLcPageVersion version = versionMapper.selectByCodeAndVersion(pageCode, versionNum);
        if (version == null) {
            throw new RuntimeException("Version not found");
        }

        SysLcPageRegistry registry = registryMapper.selectByPageCode(pageCode);
        if (registry != null) {
            registry.setCurrentVersion(versionNum);
            registry.setUpdateTime(new Date());
            registryMapper.update(registry);
        }
    }

    @Override
    public SysLcPageRegistry getPageRegistry(String routePath) {
        return registryMapper.selectByRoutePath(routePath);
    }

    @Override
    public boolean checkPageCodeUnique(SysLcPageSource source) {
        Long id = (source.getId() == null) ? -1L : source.getId();
        SysLcPageSource info = sourceMapper.selectByPageCode(source.getPageCode());
        if (info != null && !info.getId().equals(id)) {
            return false;
        }
        return true;
    }

    @Override
    public List<SysLcPageVersion> selectVersionList(String pageCode) {
        SysLcPageVersion query = new SysLcPageVersion();
        query.setPageCode(pageCode);
        return versionMapper.selectList(query);
    }

    @Override
    public String getNextVersion(String pageCode) {
        SysLcPageVersion query = new SysLcPageVersion();
        query.setPageCode(pageCode);
        List<SysLcPageVersion> versions = versionMapper.selectList(query);
        if (versions == null || versions.isEmpty()) {
            return "v1.0.0";
        }

        // Find the latest version by semantic sorting
        String latest = versions.stream()
                .map(SysLcPageVersion::getVersionNum)
                .filter(v -> v != null && v.matches("v?\\d+\\.\\d+\\.\\d+"))
                .max((v1, v2) -> compareVersion(v1, v2))
                .orElse("v1.0.0");

        return incrementPatch(latest);
    }

    private int compareVersion(String v1, String v2) {
        String[] parts1 = v1.replace("v", "").split("\\.");
        String[] parts2 = v2.replace("v", "").split("\\.");
        for (int i = 0; i < Math.min(parts1.length, parts2.length); i++) {
            int n1 = Integer.parseInt(parts1[i]);
            int n2 = Integer.parseInt(parts2[i]);
            if (n1 != n2)
                return n1 - n2;
        }
        return parts1.length - parts2.length;
    }

    private String incrementPatch(String version) {
        String prefix = version.startsWith("v") ? "v" : "";
        String[] parts = version.replace("v", "").split("\\.");
        if (parts.length >= 3) {
            int patch = Integer.parseInt(parts[2]);
            return prefix + parts[0] + "." + parts[1] + "." + (patch + 1);
        }
        return version + ".1"; // Fallback
    }

    // Simple helper to escape JSON string
    private String escapeJson(String src) {
        if (src == null)
            return "";
        return src.replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }
}
