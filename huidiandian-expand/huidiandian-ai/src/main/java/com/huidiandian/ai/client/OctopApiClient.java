package com.huidiandian.ai.client;

import java.net.http.HttpClient;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import com.huidiandian.ai.config.OctopProperties;
import com.huidiandian.common.exception.ServiceException;

/**
 * OCTOP 智能体平台 REST 客户端
 *
 * 关键发现：OCTOP 的 Agent REST API 路由参数是 agent_id 字符串 slug（如 "8XCBBJ"），
 * 不是数据库数字型 id（如 14）。创建 POST 返回 {id:14, agent_id:"8XCBBJ"}，
 * 后续所有 PATCH/START/STOP/RELOAD/STATUS 都要用 agent_id。
 *
 * @author huidiandian
 */
@Component
public class OctopApiClient {

    private static final Logger log = LoggerFactory.getLogger(OctopApiClient.class);

    @Autowired
    private OctopProperties props;

    // JDK HttpClient 支持 PATCH；强制 HTTP/1.1，避免 OCTOP Uvicorn 不接受默认的 HTTP/2 升级请求
    private final RestTemplate restTemplate = new RestTemplate(new JdkClientHttpRequestFactory(
            HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build()));

    // ---- Token 缓存 ----
    private volatile String cachedToken;
    private volatile long tokenExpireAt = 0;

    // ==================== 公共方法 ====================

    /** 健康检查 */
    public boolean healthCheck() {
        try {
            String url = props.getBaseUrl() + props.getApiPrefix() + "/health";
            ResponseEntity<Map> resp = restTemplate.getForEntity(url, Map.class);
            return resp.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            log.warn("OCTOP health check failed: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 获取可调用 OCTOP API 的 Bearer Token
     *
     * 优先级（从高到低）：
     *  1. staticToken  — yml/octop.static-token 或 OCTOP_STATIC_TOKEN 环境变量
     *     （生产环境推荐，完全跳过 login，零密码依赖）
     *  2. cachedToken  — 内存缓存，未过期直接返回（有效期内只换一次）
     *  3. login()       — username + password 换 JWT（本地开发）
     *     若 password 也为空，抛出明确异常提示用户配置方式
     */
    public String getAccessToken() {
        // 1) 预置静态 Token — 直接返回，跳过一切
        if (props.getStaticToken() != null && !props.getStaticToken().isBlank()) {
            return props.getStaticToken();
        }
        // 2) 内存缓存
        long now = System.currentTimeMillis();
        if (cachedToken != null && now < tokenExpireAt - 60_000) {
            return cachedToken;
        }
        // 3) login
        return login();
    }

    // ==================== Auth ====================

    /** POST /api/auth/login */
    @SuppressWarnings("unchecked")
    public String login() {
        if (props.getUsername() == null || props.getUsername().isBlank()) {
            throw new ServiceException(
                "智能体AI中台认证未配置：请设置 OCTOP_STATIC_TOKEN（推荐）或 OCTOP_USERNAME + OCTOP_PASSWORD 环境变量");
        }
        if (props.getPassword() == null || props.getPassword().isBlank()) {
            throw new ServiceException(
                "智能体AI中台密码未配置：请设置环境变量 OCTOP_PASSWORD，或改用 OCTOP_STATIC_TOKEN 免密模式");
        }

        String url = props.getBaseUrl() + props.getApiPrefix() + "/auth/login";
        Map<String, String> body = new HashMap<>();
        body.put("username", props.getUsername());
        body.put("password", props.getPassword());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map> req = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<Map> resp = restTemplate.exchange(url, HttpMethod.POST, req, Map.class);
            if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) {
                Object token = resp.getBody().get("access_token");
                if (token != null) {
                    cachedToken = token.toString();
                    tokenExpireAt = System.currentTimeMillis() + (props.getTokenCacheSeconds() - 60) * 1000L;
                    log.info("OCTOP login success, token will expire at {}", new Date(tokenExpireAt));
                    return cachedToken;
                }
            }
        } catch (Exception e) {
            log.error("OCTOP login failed: {}", e.getMessage());
        }
        throw new ServiceException("智能体AI中台登录失败，请检查用户名密码及网络");
    }

    // ==================== Agents ====================

    /** POST /api/agents — 创建 Agent */
    @SuppressWarnings("unchecked")
    public Map<String, Object> createAgent(Map<String, Object> agentBody) {
        String url = props.getBaseUrl() + props.getApiPrefix() + "/agents";
        HttpHeaders headers = authHeaders();
        HttpEntity<Map> req = new HttpEntity<>(agentBody, headers);
        ResponseEntity<Map> resp = restTemplate.exchange(url, HttpMethod.POST, req, Map.class);
        checkResponse(resp, "创建智能体AI中台智能体");
        return resp.getBody();
    }

    /** PATCH /api/agents/{slug} — 用 slug 路由 */
    @SuppressWarnings("unchecked")
    public Map<String, Object> updateAgent(String slug, Map<String, Object> patchBody) {
        String url = props.getBaseUrl() + props.getApiPrefix() + "/agents/" + slug;
        HttpHeaders headers = authHeaders();
        HttpEntity<Map> req = new HttpEntity<>(patchBody, headers);
        ResponseEntity<Map> resp = restTemplate.exchange(url, HttpMethod.PATCH, req, Map.class);
        checkResponse(resp, "更新智能体AI中台智能体(" + slug + ")");
        return resp.getBody();
    }

    /** POST /api/agents/{slug}/start */
    public void startAgent(String slug) {
        String url = props.getBaseUrl() + props.getApiPrefix() + "/agents/" + slug + "/start";
        ResponseEntity<String> resp = restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(authHeaders()), String.class);
        checkResponse(resp, "启动智能体AI中台智能体(" + slug + ")");
    }

    /** POST /api/agents/{slug}/stop */
    public void stopAgent(String slug) {
        String url = props.getBaseUrl() + props.getApiPrefix() + "/agents/" + slug + "/stop";
        ResponseEntity<String> resp = restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(authHeaders()), String.class);
        checkResponse(resp, "停止智能体AI中台智能体(" + slug + ")");
    }

    /** POST /api/agents/{slug}/reload */
    public void reloadAgent(String slug) {
        String url = props.getBaseUrl() + props.getApiPrefix() + "/agents/" + slug + "/reload";
        ResponseEntity<String> resp = restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(authHeaders()), String.class);
        checkResponse(resp, "重载智能体AI中台智能体(" + slug + ")");
    }

    /** GET /api/agents/{slug}/status */
    @SuppressWarnings("unchecked")
    public Map<String, Object> getAgentStatus(String slug) {
        String url = props.getBaseUrl() + props.getApiPrefix() + "/agents/" + slug + "/status";
        ResponseEntity<Map> resp = restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(authHeaders()), Map.class);
        if (resp.getStatusCode().is2xxSuccessful()) return resp.getBody();
        return null;
    }

    /**
     * GET /api/agents/{slug} — 读取 Agent 完整配置（system_prompt / skills / mcp_servers /
     * knowledge_base_ids / default_model 等），用于 R3 /full 的 octop 实况回读。
     * 不可达或非 2xx 返回 null，由调用方降级为 octop.error（HTTP 仍 200）。
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> getAgent(String slug) {
        if (slug == null || slug.isBlank()) {
            return null;
        }
        try {
            String url = props.getBaseUrl() + props.getApiPrefix() + "/agents/" + slug;
            ResponseEntity<Map> resp = restTemplate.exchange(url, HttpMethod.GET,
                    new HttpEntity<>(authHeaders()), Map.class);
            if (resp.getStatusCode().is2xxSuccessful()) {
                return resp.getBody();
            }
            log.warn("OCTOP getAgent({}) 返回 HTTP {}", slug, resp.getStatusCode().value());
            return null;
        } catch (Exception e) {
            log.warn("OCTOP getAgent({}) 失败: {}", slug, e.getMessage());
            return null;
        }
    }

    // ==================== Custom MCP ====================

    /** GET /api/connectors/custom-mcp — 读取当前用户的 custom MCP servers */
    @SuppressWarnings("unchecked")
    public Map<String, Object> getCustomMcpServers() {
        String url = props.getBaseUrl() + props.getApiPrefix() + "/connectors/custom-mcp";
        ResponseEntity<Map> resp = restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(authHeaders()), Map.class);
        checkResponse(resp, "读取智能体AI中台自定义MCP");
        Map<String, Object> body = resp.getBody();
        if (body == null) return new HashMap<>();
        Object servers = body.get("servers");
        return servers instanceof Map ? (Map<String, Object>) servers : new HashMap<>();
    }

    /**
     * PUT /api/connectors/custom-mcp — 全量替换当前用户的 custom MCP servers。
     * 注意：OCTOP 该接口是 Replace 语义，调用方必须先 GET 合并再 PUT，
     * 否则会覆盖掉用户手工添加的其他 MCP server。
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> saveCustomMcp(Map<String, Object> mcpServers) {
        String url = props.getBaseUrl() + props.getApiPrefix() + "/connectors/custom-mcp";
        Map<String, Object> body = new HashMap<>();
        body.put("servers", mcpServers);
        HttpHeaders headers = authHeaders();
        HttpEntity<Map> req = new HttpEntity<>(body, headers);
        ResponseEntity<Map> resp = restTemplate.exchange(url, HttpMethod.PUT, req, Map.class);
        checkResponse(resp, "保存智能体AI中台自定义MCP");
        return resp.getBody();
    }

    /**
     * 合并式保存：先 GET 现有 servers，把 newServers 合并进去再 PUT（同名覆盖）。
     * OCTOP 要求同一用户的 display_name 唯一，因此合并前先移除 display_name 相同但 key 已变化的旧条目。
     */
    public Map<String, Object> mergeCustomMcpServers(Map<String, Object> newServers) {
        Map<String, Object> existing = getCustomMcpServers();
        Set<Object> newDisplayNames = new HashSet<>();
        for (Object spec : newServers.values()) {
            if (spec instanceof Map) {
                Object dn = ((Map<?, ?>) spec).get("display_name");
                if (dn != null) newDisplayNames.add(dn);
            }
        }
        existing.entrySet().removeIf(e -> !newServers.containsKey(e.getKey())
                && e.getValue() instanceof Map
                && newDisplayNames.contains(((Map<?, ?>) e.getValue()).get("display_name")));
        existing.putAll(newServers);
        return saveCustomMcp(existing);
    }

    // ==================== Skills ====================

    /**
     * POST /api/agents/{slug}/skills — 在 Agent workspace 下创建技能
     * body: {name, content(SKILL.md完整内容), overwrite}
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> createSkill(String slug, String skillName, String skillContent) {
        String url = props.getBaseUrl() + props.getApiPrefix() + "/agents/" + slug + "/skills";
        Map<String, Object> body = new HashMap<>();
        body.put("name", skillName);
        body.put("content", skillContent == null ? "" : skillContent);
        body.put("overwrite", true);
        HttpEntity<Map> req = new HttpEntity<>(body, authHeaders());
        ResponseEntity<Map> resp = restTemplate.exchange(url, HttpMethod.POST, req, Map.class);
        checkResponse(resp, "创建智能体AI中台技能(" + skillName + ")");
        return resp.getBody();
    }

    // ==================== Knowledge Bases ====================

    /**
     * POST /api/knowledge-bases — 创建知识库
     * body: {name, description, visibility:"owner"}
     * 返回 body 中含知识库 id（字符串 ULID）
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> createKnowledgeBase(String name, String description) {
        String url = props.getBaseUrl() + props.getApiPrefix() + "/knowledge-bases";
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("description", description == null ? "" : description);
        body.put("visibility", "owner");
        HttpEntity<Map> req = new HttpEntity<>(body, authHeaders());
        ResponseEntity<Map> resp = restTemplate.exchange(url, HttpMethod.POST, req, Map.class);
        checkResponse(resp, "创建智能体AI中台知识库(" + name + ")");
        return resp.getBody();
    }

    /**
     * POST /api/knowledge-bases/{kbId}/documents/text — 创建文本文档（自动触发向量化索引）
     * body: {name, format:"md"|"txt", content}
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> uploadKnowledgeText(String kbId, String docName, String format, String content) {
        String url = props.getBaseUrl() + props.getApiPrefix() + "/knowledge-bases/" + kbId + "/documents/text";
        Map<String, Object> body = new HashMap<>();
        body.put("name", docName);
        body.put("format", "txt".equalsIgnoreCase(format) ? "txt" : "md");
        body.put("content", content == null ? "" : content);
        HttpEntity<Map> req = new HttpEntity<>(body, authHeaders());
        ResponseEntity<Map> resp = restTemplate.exchange(url, HttpMethod.POST, req, Map.class);
        checkResponse(resp, "上传知识库文档(" + docName + ")");
        return resp.getBody();
    }

    /** GET /api/knowledge-bases — 列出当前用户可见的知识库 */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> listKnowledgeBases() {
        String url = props.getBaseUrl() + props.getApiPrefix() + "/knowledge-bases";
        ResponseEntity<List> resp = restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(authHeaders()), List.class);
        if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) return resp.getBody();
        return new ArrayList<>();
    }

    /** GET /api/agents — 列出当前用户所有 Agent */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> listAgents() {
        String url = props.getBaseUrl() + props.getApiPrefix() + "/agents";
        ResponseEntity<List> resp = restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(authHeaders()), List.class);
        if (resp.getStatusCode().is2xxSuccessful()) return resp.getBody();
        return new ArrayList<>();
    }

    // ==================== 辅助 ====================

    private HttpHeaders authHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + getAccessToken());
        return headers;
    }

    private void checkResponse(ResponseEntity<?> resp, String action) {
        if (!resp.getStatusCode().is2xxSuccessful()) {
            String msg = String.format("智能体AI中台 %s 失败: HTTP %d", action, resp.getStatusCode().value());
            log.error(msg);
            throw new ServiceException(msg);
        }
    }

    /** 拼接 OCTOP 对话页 URL（dashboard 路由是 /chat/{slug}，不是 /agents/{slug}） */
    public String buildAgentUrl(String slug) {
        return props.getBaseUrl() + "/chat/" + slug;
    }

    /** 拼接 OCTOP 控制台智能体详情页 URL */
    public String buildAgentConsoleUrl(Long octopAgentId) {
        return props.getBaseUrl() + "/agents/" + octopAgentId;
    }
}
