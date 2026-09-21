package com.huidiandian.thirdparty.sms;

import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.huidiandian.common.constant.CacheConstants;
import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.ip.IpUtils;

/**
 * 短信发送频控：同一手机号冷却时间 + 同一 IP 时间窗口次数上限
 */
@Component
public class SmsSendRateLimiter {

    /** 同一手机号发送间隔（秒） */
    public static final int PHONE_COOLDOWN_SECONDS = 60;

    /** 同一 IP 统计窗口（分钟） */
    public static final int IP_WINDOW_MINUTES = 60;

    /** 同一 IP 在窗口内最大发送次数 */
    public static final int IP_MAX_PER_WINDOW = 20;

    @Autowired
    private RedisCache redisCache;

    /**
     * 发送前校验；通过后写入频控标记（失败发送也会占用冷却，防止刷接口）
     */
    public void checkAndAcquire(String phone) {
        if (StringUtils.isEmpty(phone) || !phone.matches("^1\\d{10}$")) {
            throw new ServiceException("手机号格式不正确");
        }
        String phoneKey = CacheConstants.SMS_LIMIT_PHONE_KEY + phone;
        if (Boolean.TRUE.equals(redisCache.hasKey(phoneKey))) {
            long ttl = redisCache.getExpire(phoneKey);
            throw new ServiceException(ttl > 0
                    ? "发送过于频繁，请 " + ttl + " 秒后再试"
                    : "发送过于频繁，请稍后再试");
        }

        String ip = normalizeIp(IpUtils.getIpAddr());
        String ipKey = CacheConstants.SMS_LIMIT_IP_KEY + ip;
        Integer count = redisCache.getCacheObject(ipKey);
        if (count != null && count >= IP_MAX_PER_WINDOW) {
            throw new ServiceException("当前网络发送次数过多，请稍后再试");
        }

        redisCache.setCacheObject(phoneKey, "1", PHONE_COOLDOWN_SECONDS, TimeUnit.SECONDS);
        if (count == null) {
            redisCache.setCacheObject(ipKey, 1, IP_WINDOW_MINUTES, TimeUnit.MINUTES);
        } else {
            long ttl = redisCache.getExpire(ipKey);
            int remain = ttl > 0 ? (int) ttl : IP_WINDOW_MINUTES * 60;
            redisCache.setCacheObject(ipKey, count + 1, remain, TimeUnit.SECONDS);
        }
    }

    static String normalizeIp(String ip) {
        if (StringUtils.isEmpty(ip)) {
            return "unknown";
        }
        // x-forwarded-for 可能带多个，取第一个
        int comma = ip.indexOf(',');
        if (comma > 0) {
            return ip.substring(0, comma).trim();
        }
        return ip.trim();
    }
}
