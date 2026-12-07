package com.huidiandian.thirdparty.sms;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SmsSendRateLimiterTest {

    @Test
    void normalizeIp_takesFirstFromForwarded() {
        assertEquals("1.2.3.4", SmsSendRateLimiter.normalizeIp("1.2.3.4, 5.6.7.8"));
        assertEquals("unknown", SmsSendRateLimiter.normalizeIp(null));
        assertEquals("10.0.0.1", SmsSendRateLimiter.normalizeIp(" 10.0.0.1 "));
    }
}
