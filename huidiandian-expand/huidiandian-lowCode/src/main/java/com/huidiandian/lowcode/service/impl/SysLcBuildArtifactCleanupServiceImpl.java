package com.huidiandian.lowcode.service.impl;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.SysLcBuildArtifactCleanup;
import com.huidiandian.lowcode.mapper.SysLcBuildArtifactCleanupMapper;
import com.huidiandian.lowcode.service.ISysLcBuildArtifactCleanupService;

/**
 * 构建产物回滚补偿清理实现
 */
@Service
public class SysLcBuildArtifactCleanupServiceImpl implements ISysLcBuildArtifactCleanupService {

    private static final org.slf4j.Logger log =
            org.slf4j.LoggerFactory.getLogger(SysLcBuildArtifactCleanupServiceImpl.class);

    @Autowired
    private SysLcBuildArtifactCleanupMapper cleanupMapper;

    @Value("${huidiandian.buildServiceUrl:}")
    private String buildServiceUrl;

    @Value("${huidiandian.buildServiceToken:}")
    private String buildServiceToken;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int insertPending(String artifactId, String modulePath, String lastError) {
        if (StringUtils.isEmpty(artifactId)) {
            return 0;
        }
        SysLcBuildArtifactCleanup row = new SysLcBuildArtifactCleanup();
        row.setId(IdUtils.getSnowflakeId());
        row.setArtifactId(artifactId);
        row.setModulePath(modulePath);
        row.setStatus(SysLcBuildArtifactCleanup.STATUS_PENDING);
        row.setRetryCount(0);
        if (lastError != null && lastError.length() > 1000) {
            row.setLastError(lastError.substring(0, 1000));
        } else {
            row.setLastError(lastError);
        }
        Date now = new Date();
        row.setCreateTime(now);
        row.setUpdateTime(now);
        return cleanupMapper.insert(row);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int markDone(Long id) {
        if (id == null) {
            return 0;
        }
        return cleanupMapper.markDone(id, new Date());
    }

    /**
     * 调用构建服务 DELETE /artifacts/{artifactId}；失败抛异常。
     *
     * @param artifactId 产物 ID
     */
    @Override
    public void deleteRemoteArtifact(String artifactId) throws Exception {
        if (StringUtils.isEmpty(artifactId)) {
            return;
        }
        String url = resolveArtifactDeleteUrl(artifactId);
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestMethod("DELETE");
        conn.setRequestProperty("x-build-token", buildServiceToken);
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(30000);
        int code = conn.getResponseCode();
        StringBuilder body = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(
                code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream(),
                StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                body.append(line);
            }
        }
        if (code < 200 || code >= 300) {
            throw new IllegalStateException("DELETE artifact HTTP " + code + ": " + body);
        }
        if (body.length() > 0 && body.indexOf("\"success\":false") >= 0) {
            throw new IllegalStateException("DELETE artifact failed: " + body);
        }
    }

    @Override
    public int retryPendingCleanups(int limit) {
        if (limit <= 0) {
            return 0;
        }
        List<SysLcBuildArtifactCleanup> pending = cleanupMapper.selectPending(limit);
        if (pending == null || pending.isEmpty()) {
            return 0;
        }
        int done = 0;
        for (SysLcBuildArtifactCleanup row : pending) {
            try {
                deleteRemoteArtifact(row.getArtifactId());
                markDone(row.getId());
                done++;
            } catch (Exception e) {
                log.warn("重试清理构建产物失败 id={} artifactId={}: {}",
                        row.getId(), row.getArtifactId(), e.getMessage());
                try {
                    cleanupMapper.bumpRetry(row.getId(),
                            truncate(e.getMessage(), 1000), new Date());
                } catch (Exception bumpEx) {
                    log.warn("更新补偿重试计数失败 id={}", row.getId(), bumpEx);
                }
            }
        }
        return done;
    }

    private String resolveArtifactDeleteUrl(String artifactId) {
        if (StringUtils.isEmpty(buildServiceUrl)) {
            throw new IllegalStateException("未配置 huidiandian.buildServiceUrl");
        }
        String base = buildServiceUrl;
        if (base.endsWith("/build")) {
            base = base.substring(0, base.length() - "/build".length());
        } else if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/artifacts/" + artifactId;
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max);
    }
}
