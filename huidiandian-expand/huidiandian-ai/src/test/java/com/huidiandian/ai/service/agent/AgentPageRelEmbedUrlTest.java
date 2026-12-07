// 【占位符说明】本文件中的服务器地址、密钥、Token 与密码均为模拟占位值，非真实可用凭据，部署时请自行配置
package com.huidiandian.ai.service.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.huidiandian.ai.client.OctopApiClient;
import com.huidiandian.ai.config.OctopProperties;
import com.huidiandian.ai.domain.agent.AiAgentInfo;
import com.huidiandian.ai.domain.agent.AiAgentPageRel;
import com.huidiandian.ai.mapper.agent.AiAgentInfoMapper;
import com.huidiandian.ai.mapper.agent.AiAgentPageRelMapper;
import com.huidiandian.ai.service.agent.impl.AgentPageRelServiceImpl;

/**
 * 页面关联 embedUrl 由平台 OCTOP 配置生成，slug 为空时下发空串。
 *
 * @author huidiandian
 */
class AgentPageRelEmbedUrlTest {

    private static final String OCTOP_BASE_URL = "http://YOUR_SERVER_IP:8088";

    @Test
    void selectEnabledByPageCodeFillsEmbedUrlFromConfig() throws Exception {
        Map<Long, AiAgentInfo> agents = new HashMap<>();
        agents.put(1L, agent("75ZVRA"));
        agents.put(2L, agent(null));

        List<AiAgentPageRel> rels = new ArrayList<>();
        rels.add(rel(1L));
        rels.add(rel(2L));
        rels.add(rel(3L));

        AgentPageRelServiceImpl service = service(rels, agents);
        List<AiAgentPageRel> result = service.selectEnabledByPageCode("topic-apply");

        assertEquals(OCTOP_BASE_URL + "/chat/75ZVRA", result.get(0).getEmbedUrl());
        assertEquals("", result.get(1).getEmbedUrl());
        assertEquals("", result.get(2).getEmbedUrl());
    }

    @Test
    void selectEnabledByPageIdFillsEmbedUrl() throws Exception {
        Map<Long, AiAgentInfo> agents = new HashMap<>();
        agents.put(1L, agent("228FCP"));

        List<AiAgentPageRel> rels = new ArrayList<>();
        rels.add(rel(1L));

        AgentPageRelServiceImpl service = service(rels, agents);
        List<AiAgentPageRel> result = service.selectEnabledByPageId(100L);

        assertEquals(OCTOP_BASE_URL + "/chat/228FCP", result.get(0).getEmbedUrl());
    }

    @Test
    void octopUrlsUseConfiguredBaseUrl() throws Exception {
        OctopApiClient client = octopClient();

        assertEquals(OCTOP_BASE_URL + "/chat/75ZVRA", client.buildAgentUrl("75ZVRA"));
        assertEquals(OCTOP_BASE_URL + "/agents/48", client.buildAgentConsoleUrl(48L));
    }

    private AgentPageRelServiceImpl service(List<AiAgentPageRel> rels, Map<Long, AiAgentInfo> agents) throws Exception {
        AiAgentPageRelMapper relMapper = proxy(AiAgentPageRelMapper.class, (p, method, args) -> {
            if ("selectByPageCode".equals(method.getName()) || "selectByPageId".equals(method.getName())) {
                return rels;
            }
            return null;
        });
        AiAgentInfoMapper agentMapper = proxy(AiAgentInfoMapper.class, (p, method, args) -> {
            if ("selectAiAgentInfoById".equals(method.getName())) {
                return agents.get((Long) args[0]);
            }
            return null;
        });
        AgentPageRelServiceImpl service = new AgentPageRelServiceImpl();
        inject(service, "pageRelMapper", relMapper);
        inject(service, "agentInfoMapper", agentMapper);
        inject(service, "octopClient", octopClient());
        return service;
    }

    private OctopApiClient octopClient() throws Exception {
        OctopProperties props = new OctopProperties();
        props.setBaseUrl(OCTOP_BASE_URL);
        OctopApiClient client = new OctopApiClient();
        inject(client, "props", props);
        return client;
    }

    private AiAgentInfo agent(String slug) {
        AiAgentInfo agent = new AiAgentInfo();
        agent.setOctopAgentSlug(slug);
        return agent;
    }

    private AiAgentPageRel rel(Long agentId) {
        AiAgentPageRel rel = new AiAgentPageRel();
        rel.setAgentId(agentId);
        return rel;
    }

    private void inject(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    @SuppressWarnings("unchecked")
    private <T> T proxy(Class<T> type, java.lang.reflect.InvocationHandler handler) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler);
    }
}
