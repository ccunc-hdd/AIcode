package com.huidiandian.framework.aspectj;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.enums.LimitType;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.ip.IpUtils;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;

/**
 * 限流处理
 *
 * @author huidiandian
 */
@Aspect
@Component
public class RateLimiterAspect {
    private static final Logger log = LoggerFactory.getLogger(RateLimiterAspect.class);

    @Value("${huidiandian.limiter.enabled:true}")
    private boolean enabled;

    private RedisTemplate<Object, Object> redisTemplate;

    private RedisScript<Long> limitScript;

    @Autowired
    public void setRedisTemplate1(RedisTemplate<Object, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Autowired
    public void setLimitScript(RedisScript<Long> limitScript) {
        this.limitScript = limitScript;
    }

    @Before("@within(com.huidiandian.common.annotation.RateLimiter) || @annotation(com.huidiandian.common.annotation.RateLimiter)")
    public void doBefore(JoinPoint point) throws Throwable {
        if (!enabled) {
            return;
        }
        RateLimiter rateLimiter = getAnnotationRateLimiter(point);
        if (rateLimiter == null) {
            return;
        }

        int time = rateLimiter.time();
        int count = rateLimiter.count();

        String combineKey = getCombineKey(rateLimiter, point);
        List<Object> keys = Collections.singletonList(combineKey);
        try {
            Long number = redisTemplate.execute(limitScript, keys, count, time);
            if (StringUtils.isNull(number) || number.intValue() > count) {
                throw new ServiceException("访问过于频繁，请稍候再试");
            }
            log.info("限制请求'{}',当前请求'{}',缓存key'{}'", count, number.intValue(), combineKey);
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("服务器限流异常，请稍候再试");
        }
    }

    public String getCombineKey(RateLimiter rateLimiter, JoinPoint point) {
        String appKey = DynamicDataSourceContextHolder.getDataSourceType();
        
        // 优化：AOP执行早于Controller方法，此时ContextHolder可能尚未设值。需从Request中额外拾取
        if (StringUtils.isEmpty(appKey)) {
            try {
                org.springframework.web.context.request.RequestAttributes attributes = org.springframework.web.context.request.RequestContextHolder.getRequestAttributes();
                if (attributes instanceof org.springframework.web.context.request.ServletRequestAttributes) {
                    jakarta.servlet.http.HttpServletRequest request = ((org.springframework.web.context.request.ServletRequestAttributes) attributes).getRequest();
                    appKey = request.getHeader("appKey");
                    if (StringUtils.isEmpty(appKey)) {
                        @SuppressWarnings("unchecked")
                        java.util.Map<String, String> pathVariables = (java.util.Map<String, String>) request.getAttribute(org.springframework.web.servlet.HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
                        if (pathVariables != null && pathVariables.containsKey("appKey")) {
                            appKey = pathVariables.get("appKey");
                        }
                    }
                }
            } catch (Exception e) {
                // ignore exception during context extraction
            }
        }
        
        StringBuffer stringBuffer = new StringBuffer(StringUtils.isNotEmpty(appKey) && !"master".equals(appKey) ? appKey + ":" : "");
        stringBuffer.append(rateLimiter.key());
        if (rateLimiter.limitType() == LimitType.IP) {
            stringBuffer.append(IpUtils.getIpAddr()).append("-");
        }
        MethodSignature signature = (MethodSignature) point.getSignature();
        Method method = signature.getMethod();
        Class<?> targetClass = method.getDeclaringClass();
        stringBuffer.append(targetClass.getName()).append("-").append(method.getName());
        return stringBuffer.toString();
    }

    /**
     * 获取方法上或类上的限流注解，方法优先
     */
    private RateLimiter getAnnotationRateLimiter(JoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();

        if (method != null) {
            RateLimiter methodAnnotation = method.getAnnotation(RateLimiter.class);
            if (methodAnnotation != null) {
                return methodAnnotation;
            }
        }

        Class<?> targetClass = joinPoint.getTarget().getClass();
        return targetClass.getAnnotation(RateLimiter.class);
    }
}
