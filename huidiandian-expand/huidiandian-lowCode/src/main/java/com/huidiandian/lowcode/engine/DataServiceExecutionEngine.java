package com.huidiandian.lowcode.engine;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.service.ISysLcDataService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 低代码数据服务执行引擎
 * 负责接收外部调用请求，串接限流、缓存与底层 SQL/模型执行
 */
@Component
public class DataServiceExecutionEngine {

    private static final Logger log = LoggerFactory.getLogger(DataServiceExecutionEngine.class);

    private static final String CACHE_KEY_PREFIX = "lc:api:cache:";
    private static final String LIMIT_KEY_PREFIX = "lc:api:limit:";

    @Autowired
    private NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    @Autowired
    private ISysLcDataService sysLcDataService;

    @Autowired
    private RedisTemplate<Object, Object> redisTemplate;

    @Autowired
    private RedisScript<Long> limitScript;

    /**
     * 对外公开的执行入口
     *
     * @param serviceConfig 数据服务配置元数据
     * @param params        实际调用传入的参数
     * @return 执行结果（直接来自DB或Cache）
     */
    public Object execute(SysLcDataService serviceConfig, Map<String, Object> params) {
        String code = serviceConfig.getCode();

        // 1. 流量控制阶段 (Rate Limiting)
        if ("1".equals(serviceConfig.getIsLimit())) {
            doRateLimitCheck(serviceConfig);
        }

        // 2. 缓存穿透阶段 (Cache check)
        String cacheKey = null;
        if ("1".equals(serviceConfig.getIsCache())) {
            cacheKey = buildCacheKey(code, params);
            Object cachedData = redisTemplate.opsForValue().get(cacheKey);
            if (cachedData != null) {
                log.debug("数据服务 [{}] 命中缓存, key: {}", code, cacheKey);
                return cachedData;
            }
        }

        // 3. 底层执行阶段 (Database IO)
        Object result = doExecuteInternal(serviceConfig, params);

        // 4. 写回缓存阶段
        if ("1".equals(serviceConfig.getIsCache()) && result != null && cacheKey != null) {
            int cacheTime = (serviceConfig.getCacheTime() != null && serviceConfig.getCacheTime() > 0)
                    ? serviceConfig.getCacheTime()
                    : 60;
            redisTemplate.opsForValue().set(cacheKey, result, cacheTime, TimeUnit.SECONDS);
            log.debug("数据服务 [{}] 结果已缓存, 生命周期为 {} 秒", code, cacheTime);
        }

        return result;
    }

    /**
     * 限流校验
     */
    private void doRateLimitCheck(SysLcDataService config) {
        int count = (config.getLimitCount() != null && config.getLimitCount() > 0) ? config.getLimitCount() : 100;
        int time = (config.getLimitTime() != null && config.getLimitTime() > 0) ? config.getLimitTime() : 60;

        String combineKey = LIMIT_KEY_PREFIX + config.getCode();
        List<Object> keys = Collections.singletonList(combineKey);
        try {
            Long number = redisTemplate.execute(limitScript, keys, count, time);
            if (StringUtils.isNull(number) || number.intValue() > count) {
                log.warn("数据服务 [{}] 触发限流拦截：在 {} 秒内容许 {} 次，当前达到 {} 次", config.getCode(), time, count,
                        number != null ? number.intValue() : 0);
                throw new ServiceException("当前接口访问过于频繁，请稍候再试");
            }
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("数据服务执行引擎：Redis 限流脚本执行异常", e);
            throw new RuntimeException("服务器限流异常，请稍候再试");
        }
    }

    /**
     * 根据请求参数和 API Code 生成唯一 Cache Key
     */
    private String buildCacheKey(String code, Map<String, Object> params) {
        StringBuilder sb = new StringBuilder(CACHE_KEY_PREFIX).append(code).append(":");
        if (params == null || params.isEmpty()) {
            sb.append("no_params");
        } else {
            // 参数哈希。为了防止 Map 顺序不同导致哈希不同，此处做了简单的 hashCode 处理。
            // 对于深层嵌套结构可能不够严谨，但在一般扁平化的 API 调用参数中已经足够
            sb.append(params.hashCode());
        }
        return sb.toString();
    }

    /**
     * 底层的真实执行逻辑（解耦自原来的 ServiceImpl）
     */
    private Object doExecuteInternal(SysLcDataService serviceConfig, Map<String, Object> params) {
        String code = serviceConfig.getCode();

        // 类型 1: 基于模型配置
        if ("1".equals(serviceConfig.getType())) {
            Long modelId = serviceConfig.getModelId();
            if (modelId == null) {
                throw new ServiceException("基于模型配置的数据服务[" + code + "]未指定模型ID！");
            }
            return sysLcDataService.selectList(modelId, params);
        }
        // 类型 2: 自定义 SQL
        else if ("2".equals(serviceConfig.getType())) {
            String sql = serviceConfig.getCustomSql();
            if (StringUtils.isEmpty(sql)) {
                throw new ServiceException("自定义数据服务[" + code + "]未配置SQL！");
            }

            String trimmedSql = sql.trim().toLowerCase();
            boolean isQuery = trimmedSql.startsWith("select") || trimmedSql.startsWith("show")
                    || trimmedSql.startsWith("desc");

            // 支持分页参数（仅限查询类SQL）
            if (isQuery && params != null && params.containsKey("page") && params.containsKey("perPage")) {
                int page = Integer.parseInt(params.get("page").toString());
                int pageSize = Integer.parseInt(params.get("perPage").toString());
                int offset = (page - 1) * pageSize;
                params.put("limit", pageSize);
                params.put("offset", offset);
                if (!sql.toLowerCase().contains("limit ")) {
                    sql = sql + " LIMIT :limit OFFSET :offset";
                }
            }

            if (isQuery) {
                return namedParameterJdbcTemplate.queryForList(sql, params);
            } else {
                return namedParameterJdbcTemplate.update(sql, params);
            }
        } else {
            throw new ServiceException("未知的数据服务类型！");
        }
    }
}
