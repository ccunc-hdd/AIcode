package com.huidiandian.ai.service.lowcode.pipeline;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import com.huidiandian.ai.service.lowcode.helper.LowcodeArtifactFingerprintHelper;
import com.huidiandian.common.utils.StringUtils;

/**
 * 类型化中间产物仓（借鉴 Dify VariablePool）。
 * <p>
 * 挂在 {@code LowcodeConversionContext} 上，供 W1/W2/W3 读写，避免长字符串整段替换。
 */
public class ArtifactStore {

    /** W0 输入摘要（脱敏后的关键字段） */
    private Map<String, Object> w0Input;

    /** W1 类型化规划 */
    private MappingPlan mappingPlan;

    /** W2 按 serviceCode 隔离的 SQL 产物 */
    private final Map<String, SqlArtifact> sqlArtifacts = new LinkedHashMap<>();

    /** W3 Vue 产物 */
    private VueArtifact vueArtifact;

    /** 最近一次硬校验报告 */
    private ValidationResult lastValidation;

    public Map<String, Object> getW0Input() {
        return w0Input;
    }

    public void setW0Input(Map<String, Object> w0Input) {
        this.w0Input = w0Input;
    }

    public MappingPlan getMappingPlan() {
        return mappingPlan;
    }

    public void setMappingPlan(MappingPlan mappingPlan) {
        this.mappingPlan = mappingPlan;
    }

    public Map<String, SqlArtifact> getSqlArtifacts() {
        return Collections.unmodifiableMap(sqlArtifacts);
    }

    public void putSqlArtifact(SqlArtifact artifact) {
        if (artifact == null || artifact.getServiceCode() == null) {
            return;
        }
        sqlArtifacts.put(artifact.getServiceCode(), artifact);
    }

    public SqlArtifact getSqlArtifact(String serviceCode) {
        return sqlArtifacts.get(serviceCode);
    }

    public void clearSqlArtifacts() {
        sqlArtifacts.clear();
    }

    /**
     * 删除不在保留集合中的 SQL 产物（服务规划缩减时的孤儿清理）。
     */
    public void removeSqlArtifactsNotIn(Collection<String> keepServiceCodes) {
        if (keepServiceCodes == null || keepServiceCodes.isEmpty()) {
            sqlArtifacts.clear();
            return;
        }
        sqlArtifacts.keySet().removeIf(code -> !keepServiceCodes.contains(code));
    }

    public void removeSqlArtifact(String serviceCode) {
        if (serviceCode != null) {
            sqlArtifacts.remove(serviceCode);
        }
    }

    public VueArtifact getVueArtifact() {
        return vueArtifact;
    }

    public void setVueArtifact(VueArtifact vueArtifact) {
        this.vueArtifact = vueArtifact;
    }

    public ValidationResult getLastValidation() {
        return lastValidation;
    }

    public void setLastValidation(ValidationResult lastValidation) {
        this.lastValidation = lastValidation;
    }

    /**
     * 仅使 W3 Vue 缓存失效。
     */
    public void invalidateW3() {
        vueArtifact = null;
    }

    /**
     * 当上游 MappingPlan 输出指纹变化时，使下游 SQL/Vue 缓存失效。
     * <p>
     * 若新旧 outputDigest 均有效且相同，则保留下游产物。
     */
    public void invalidateDownstreamOfW1(String previousOutputDigest, String newOutputDigest) {
        if (LowcodeArtifactFingerprintHelper.matches(previousOutputDigest, newOutputDigest)) {
            return;
        }
        invalidateDownstreamOfW1();
    }

    /**
     * 无条件使 W2/W3 缓存失效（兼容旧调用；缺指纹的旧产物不得复用）。
     */
    public void invalidateDownstreamOfW1() {
        sqlArtifacts.clear();
        vueArtifact = null;
    }

    /**
     * 是否可复用已验证 SQL（缺指纹的旧产物一律 cache miss）。
     */
    public boolean canReuseSql(SqlArtifact artifact, String expectedInputDigest) {
        if (artifact == null || !artifact.isValidated() || StringUtils.isEmpty(expectedInputDigest)) {
            return false;
        }
        if (!LowcodeArtifactFingerprintHelper.isValidDigest(artifact.getProducerInputDigest())
                || !LowcodeArtifactFingerprintHelper.isValidDigest(artifact.getOutputDigest())) {
            return false;
        }
        return artifact.getProducerInputDigest().equals(expectedInputDigest);
    }

    /**
     * 是否可复用已通过编译门禁的 Vue（缺指纹的旧产物一律 cache miss）。
     */
    public boolean canReuseVue(VueArtifact artifact, String expectedInputDigest) {
        if (artifact == null || !artifact.isCompilePassed() || StringUtils.isEmpty(expectedInputDigest)) {
            return false;
        }
        if (!LowcodeArtifactFingerprintHelper.isValidDigest(artifact.getProducerInputDigest())
                || !LowcodeArtifactFingerprintHelper.isValidDigest(artifact.getOutputDigest())) {
            return false;
        }
        return artifact.getProducerInputDigest().equals(expectedInputDigest);
    }

    /**
     * 收集各服务 SQL outputDigest（仅含有效指纹）。
     */
    public Map<String, String> collectSqlOutputDigests() {
        Map<String, String> digests = new LinkedHashMap<>();
        for (Map.Entry<String, SqlArtifact> entry : sqlArtifacts.entrySet()) {
            SqlArtifact artifact = entry.getValue();
            if (artifact != null && artifact.isValidated()
                    && LowcodeArtifactFingerprintHelper.isValidDigest(artifact.getOutputDigest())) {
                digests.put(entry.getKey(), artifact.getOutputDigest());
            }
        }
        return digests;
    }

    /**
     * SQL 聚合 outputDigest 是否变化（用于用户确认后决定是否失效 Vue）。
     */
    public boolean sqlAggregateDigestChanged(String previousAggregateDigest, String newAggregateDigest) {
        if (!LowcodeArtifactFingerprintHelper.isValidDigest(previousAggregateDigest)
                && !LowcodeArtifactFingerprintHelper.isValidDigest(newAggregateDigest)) {
            return true;
        }
        return !LowcodeArtifactFingerprintHelper.matches(previousAggregateDigest, newAggregateDigest);
    }
}
