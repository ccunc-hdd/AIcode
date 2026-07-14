package com.huidiandian.lowcode.engine;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.SysLcDataService;
import com.huidiandian.lowcode.domain.log.SysLcDataServiceLog;
import com.huidiandian.lowcode.service.ISysLcDataService;
import com.huidiandian.lowcode.service.log.ISysLcDataServiceLogService;
import com.alibaba.fastjson2.JSON;
import com.huidiandian.common.utils.ServletUtils;
import com.huidiandian.common.utils.ip.IpUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import com.huidiandian.lowcode.dto.DataServiceLogDTO;
import com.huidiandian.lowcode.helper.DataServiceSqlNormalizer;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

    @Autowired
    private ISysLcDataServiceLogService sysLcDataServiceLogService;

    @Autowired(required = false)
    private RocketMQTemplate rocketMQTemplate;

    @Value("${rocketmq.enabled:false}")
    private boolean mqEnabled;

    @Value("${huidiandian.mq.dataServiceLogTopic:lc_data_service_log}")
    private String dataServiceLogTopic;

    /**
     * 对外公开的执行入口
     *
     * @param serviceConfig 数据服务配置元数据
     * @param params        实际调用传入的参数
     * @return 执行结果（直接来自DB或Cache）
     */
    public Object execute(SysLcDataService serviceConfig, Map<String, Object> params) {
        String code = serviceConfig.getCode();
        long startTime = System.currentTimeMillis();
        String status = "0";
        String errorMsg = null;
        Object result = null;

        try {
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
                    result = cachedData;
                    return result;
                }
            }

            // 3. 底层执行阶段 (Database IO)
            result = doExecuteInternal(serviceConfig, params);

            // 4. 写回缓存阶段
            if ("1".equals(serviceConfig.getIsCache()) && result != null && cacheKey != null) {
                int cacheTime = (serviceConfig.getCacheTime() != null && serviceConfig.getCacheTime() > 0)
                        ? serviceConfig.getCacheTime()
                        : 60;
                redisTemplate.opsForValue().set(cacheKey, result, cacheTime, TimeUnit.SECONDS);
                log.debug("数据服务 [{}] 结果已缓存, 生命周期为 {} 秒", code, cacheTime);
            }
            return result;
        } catch (Exception e) {
            status = "1";
            errorMsg = e.getMessage();
            throw e;
        } finally {
            saveLog(serviceConfig, params, status, errorMsg, System.currentTimeMillis() - startTime);
        }
    }

    /**
     * 保存调用日志
     */
    private void saveLog(SysLcDataService config, Map<String, Object> params, String status, String errorMsg,
            long costTime) {
        try {
            SysLcDataServiceLog serviceLog = new SysLcDataServiceLog();
            serviceLog.setServiceId(config.getId());
            serviceLog.setServiceCode(config.getCode());
            serviceLog.setServiceName(config.getName());
            serviceLog.setRequestParams(JSON.toJSONString(params));
            serviceLog.setStatus(status);
            serviceLog.setErrorMessage(errorMsg);
            serviceLog.setCostTime(costTime);

            // 获取调用者IP
            try {
                HttpServletRequest request = ServletUtils.getRequest();
                if (request != null) {
                    serviceLog.setIpaddr(IpUtils.getIpAddr(request));
                }
            } catch (Exception e) {
                // 忽略非Web环境下的报错
            }

            // 判断是否启用 MQ 异步落库
            if (mqEnabled && rocketMQTemplate != null) {
                try {
                    DataServiceLogDTO logDTO = new DataServiceLogDTO();
                    logDTO.setDataSource(DynamicDataSourceContextHolder.getDataSourceType());
                    logDTO.setLogEntity(serviceLog);
                    rocketMQTemplate.convertAndSend(dataServiceLogTopic, logDTO);
                } catch (Exception mqEx) {
                    log.error("数据服务调用日志发送MQ失败，降级为同步落库", mqEx);
                    sysLcDataServiceLogService.insertSysLcDataServiceLog(serviceLog);
                }
            } else {
                sysLcDataServiceLogService.insertSysLcDataServiceLog(serviceLog);
            }
        } catch (Exception e) {
            log.error("数据服务调用日志保存异常", e);
        }
    }

    /**
     * 限流校验
     */
    private void doRateLimitCheck(SysLcDataService config) {
        int count = (config.getLimitCount() != null && config.getLimitCount() > 0) ? config.getLimitCount() : 100;
        int time = (config.getLimitTime() != null && config.getLimitTime() > 0) ? config.getLimitTime() : 60;

        String appKey = DynamicDataSourceContextHolder.getDataSourceType();
        String combineKey = LIMIT_KEY_PREFIX + config.getCode();
        if (StringUtils.isNotEmpty(appKey) && !"master".equals(appKey)) {
            combineKey = appKey + ":" + combineKey;
        }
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
        String appKey = DynamicDataSourceContextHolder.getDataSourceType();
        StringBuilder sb = new StringBuilder(
                StringUtils.isNotEmpty(appKey) && !"master".equals(appKey) ? appKey + ":" : "");
        sb.append(CACHE_KEY_PREFIX).append(code).append(":");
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
            String tableName = sysLcDataService.getTableName(modelId);
            return sysLcDataService.selectList(tableName, params);
        }
        // 类型 2: 自定义 SQL
        else if ("2".equals(serviceConfig.getType())) {
            String sql = serviceConfig.getCustomSql();
            if (StringUtils.isEmpty(sql)) {
                throw new ServiceException("自定义数据服务[" + code + "]未配置SQL！");
            }
            sql = DataServiceSqlNormalizer.normalize(sql);
            sql = normalizeDataServiceSql(sql);

            // 修正查询判断逻辑：支持括号开头（如 UNION 场景）、SELECT、SHOW、DESC、DESCRIBE、EXPLAIN 等
            String lowSql = sql.trim().toLowerCase();
            boolean isQuery = lowSql.startsWith("select")
                    || lowSql.startsWith("show")
                    || lowSql.startsWith("desc")
                    || lowSql.startsWith("describe")
                    || lowSql.startsWith("explain")
                    || lowSql.startsWith("(");

            if (isQuery) {
                normalizePaginationParams(params);
                // 如果命中分页参数，自动追加 LIMIT
                if (params != null && params.containsKey("page") && params.containsKey("perPage")) {
                    int page = Integer.parseInt(params.get("page").toString());
                    int pageSize = Integer.parseInt(params.get("perPage").toString());
                    int offset = (page - 1) * pageSize;
                    params.put("_limit", pageSize);
                    params.put("_offset", offset);
                    if (!lowSql.contains("limit ")) {
                        sql = sql + " LIMIT :_limit OFFSET :_offset";
                    }
                }

                // 补全参数：防止 SQL 中定义的 :param 在 params Map 中不存在而报错
                fillMissingParams(sql, params);

                return namedParameterJdbcTemplate.queryForList(sql, params);
            } else {
                if (params == null) {
                    params = new HashMap<>();
                }
                // 业务表主键为雪花 ID（无自增），INSERT 使用 :id 时由引擎自动注入
                injectSnowflakeIdIfNeeded(sql, params);
                fillMissingParams(sql, params);
                return namedParameterJdbcTemplate.update(sql, params);
            }
        } else {
            throw new ServiceException("未知的数据服务类型！");
        }
    }

    /**
     * 将 WHERE 中误用 SELECT 别名（camelCase）的冒号入参，规范为对应物理下划线列名
     */
    private String normalizeDataServiceSql(String sql) {
        if (StringUtils.isEmpty(sql)) {
            return sql;
        }
        Map<String, String> paramRename = new LinkedHashMap<>();
        Pattern wherePattern = Pattern.compile(
                "t\\.([a-zA-Z_][a-zA-Z0-9_]*)\\b[^:]*:([a-zA-Z_][a-zA-Z0-9_]*)");
        Matcher matcher = wherePattern.matcher(sql);
        while (matcher.find()) {
            String physicalCol = matcher.group(1);
            String paramName = matcher.group(2);
            if (paramName.equals(physicalCol)) {
                continue;
            }
            String context = matcher.group(0);
            String targetParam;
            if (context.matches("(?i).*(>=|>\\s).*") && isStartDateParam(paramName)) {
                targetParam = physicalCol + "_start";
            } else if (context.matches("(?i).*(<=|<\\s).*") && isEndDateParam(paramName)) {
                targetParam = physicalCol + "_end";
            } else {
                targetParam = physicalCol;
            }
            paramRename.put(paramName, targetParam);
        }
        if (paramRename.isEmpty()) {
            return sql;
        }
        String result = sql;
        for (Map.Entry<String, String> entry : paramRename.entrySet()) {
            result = result.replaceAll(":" + Pattern.quote(entry.getKey()) + "\\b", ":" + entry.getValue());
        }
        return result;
    }

    private boolean isStartDateParam(String paramName) {
        return "startDate".equals(paramName) || paramName.endsWith("Start") || paramName.endsWith("_start");
    }

    private boolean isEndDateParam(String paramName) {
        return "endDate".equals(paramName) || paramName.endsWith("End") || paramName.endsWith("_end");
    }

    /**
     * 兼容前端 pageNum/pageSize 与引擎 page/perPage 两种分页参数命名
     */
    private void normalizePaginationParams(Map<String, Object> params) {
        if (params == null) {
            return;
        }
        if (params.containsKey("pageNum") && !params.containsKey("page")) {
            params.put("page", params.get("pageNum"));
        }
        if (params.containsKey("pageSize") && !params.containsKey("perPage")) {
            params.put("perPage", params.get("pageSize"));
        }
    }

    /**
     * 自动补全 SQL 中使用但 Map 中缺失的参数（设为 null）
     */
    private void fillMissingParams(String sql, Map<String, Object> params) {
        if (params == null)
            return;
        // 匹配冒号开头的合法变量名，排除 ::(PostgreSQL适配)
        Pattern pattern = Pattern.compile("(?<!:):([a-zA-Z_][a-zA-Z0-9_]*)");
        Matcher matcher = pattern.matcher(sql);
        while (matcher.find()) {
            String paramName = matcher.group(1);
            if (!params.containsKey(paramName)) {
                params.put(paramName, null);
            }
        }
    }

    /**
     * INSERT 语句若使用 :id 且调用方未传入有效主键，则注入雪花 ID。
     * 业务表 id 为 BIGINT 主键且无 AUTO_INCREMENT，必须由应用侧生成。
     */
    private void injectSnowflakeIdIfNeeded(String sql, Map<String, Object> params) {
        if (StringUtils.isEmpty(sql) || params == null) {
            return;
        }
        String lowSql = sql.trim().toLowerCase();
        if (!lowSql.startsWith("insert")) {
            return;
        }
        if (!Pattern.compile("(?<!:):id\\b").matcher(sql).find()) {
            return;
        }
        Object existing = params.get("id");
        if (existing == null || StringUtils.isEmpty(String.valueOf(existing))) {
            params.put("id", IdUtils.getSnowflakeId());
        }
    }
}
