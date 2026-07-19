package com.huidiandian.ai.service.lowcode.pipeline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.ai.domain.vo.AgentConvertReqVo;
import com.huidiandian.ai.service.lowcode.helper.LowcodeConversionContext;
import com.huidiandian.ai.service.lowcode.helper.LowcodeArtifactFingerprintHelper;

import java.util.Map;

/**
 * ArtifactStore 指纹失效与选择性 SQL 保留测试。
 */
class ArtifactStoreAndEventSeqTest {

    private final LowcodeArtifactFingerprintHelper fingerprintHelper = new LowcodeArtifactFingerprintHelper();

    @Test
    void artifactStore_invalidatesDownstreamWhenW1Changes() {
        ArtifactStore store = new ArtifactStore();
        MappingPlan plan = new MappingPlan("raw", new JSONObject());
        store.setMappingPlan(plan);
        store.putSqlArtifact(validSql("api_stats_1", "select 1"));
        store.setVueArtifact(validVue("<template></template>"));

        assertEquals(1, store.getSqlArtifacts().size());
        assertNotNull(store.getVueArtifact());

        store.invalidateDownstreamOfW1();
        assertTrue(store.getSqlArtifacts().isEmpty());
        assertNull(store.getVueArtifact());
        assertNotNull(store.getMappingPlan());
    }

    @Test
    void invalidateDownstreamOfW1_keepsDownstreamWhenOutputDigestUnchanged() {
        ArtifactStore store = new ArtifactStore();
        String digest = fingerprintHelper.digest(Map.of("pageType", "classic_list"));
        MappingPlan plan = new MappingPlan("raw", new JSONObject());
        plan.setOutputDigest(digest);
        store.setMappingPlan(plan);
        store.putSqlArtifact(validSql("api_stats_1", "select 1"));
        store.setVueArtifact(validVue("<template></template>"));

        store.invalidateDownstreamOfW1(digest, digest);
        assertEquals(1, store.getSqlArtifacts().size());
        assertNotNull(store.getVueArtifact());
    }

    @Test
    void canReuseSql_requiresValidFingerprints() {
        ArtifactStore store = new ArtifactStore();
        String input = fingerprintHelper.digest(Map.of("serviceCode", "api_stats_1"));
        String output = fingerprintHelper.digestText("select 1");

        SqlArtifact legacy = new SqlArtifact("api_stats_1", "select 1");
        legacy.setValidated(true);
        assertFalse(store.canReuseSql(legacy, input));

        SqlArtifact tagged = validSql("api_stats_1", "select 1");
        tagged.setProducerInputDigest(input);
        tagged.setOutputDigest(output);
        assertTrue(store.canReuseSql(tagged, input));
        assertFalse(store.canReuseSql(tagged, fingerprintHelper.digest(Map.of("serviceCode", "other"))));
    }

    @Test
    void removeSqlArtifactsNotIn_prunesOrphans() {
        ArtifactStore store = new ArtifactStore();
        store.putSqlArtifact(validSql("keep_me", "select 1"));
        store.putSqlArtifact(validSql("drop_me", "select 2"));
        store.removeSqlArtifactsNotIn(java.util.Set.of("keep_me"));
        assertEquals(1, store.getSqlArtifacts().size());
        assertNotNull(store.getSqlArtifact("keep_me"));
        assertNull(store.getSqlArtifact("drop_me"));
    }

    @Test
    void invalidateW3_onlyClearsVue() {
        ArtifactStore store = new ArtifactStore();
        store.putSqlArtifact(validSql("api_stats_1", "select 1"));
        store.setVueArtifact(validVue("<template></template>"));
        store.invalidateW3();
        assertEquals(1, store.getSqlArtifacts().size());
        assertNull(store.getVueArtifact());
    }

    @Test
    void conversionContext_eventSeqIsMonotonic() {
        AgentConvertReqVo vo = new AgentConvertReqVo();
        LowcodeConversionContext ctx = new LowcodeConversionContext(vo, new SseEmitter(), "trace-abc");
        assertEquals("trace-abc", ctx.getTraceId());
        assertEquals(1, ctx.nextEventSeq());
        assertEquals(2, ctx.nextEventSeq());
        assertEquals(3, ctx.nextEventSeq());
        assertEquals(3, ctx.getEventSeq());
        assertNotNull(ctx.getArtifactStore());
    }

    private static SqlArtifact validSql(String code, String sql) {
        SqlArtifact artifact = new SqlArtifact(code, sql);
        artifact.setValidated(true);
        artifact.setProducerInputDigest("v1:" + "a".repeat(64));
        artifact.setOutputDigest("v1:" + "b".repeat(64));
        return artifact;
    }

    private static VueArtifact validVue(String source) {
        VueArtifact artifact = new VueArtifact(source);
        artifact.setCompilePassed(true);
        artifact.setProducerInputDigest("v1:" + "c".repeat(64));
        artifact.setOutputDigest("v1:" + "d".repeat(64));
        return artifact;
    }
}
