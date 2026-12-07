package com.huidiandian.framework.web.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;

import cloud.tianai.captcha.application.ImageCaptchaApplication;
import cloud.tianai.captcha.spring.plugins.secondary.SecondaryVerificationApplication;

/**
 * 天爱滑块验证码二次校验（发短信等业务前消费 token）
 */
@Service
public class TianaiCaptchaService {

    @Autowired(required = false)
    private ImageCaptchaApplication imageCaptchaApplication;

    /**
     * 消费二次校验 token，成功返回 true（token 一次性）
     */
    public void consumeSecondaryToken(String captchaToken) {
        if (StringUtils.isEmpty(captchaToken)) {
            throw new ServiceException("请先完成滑块验证");
        }
        if (imageCaptchaApplication == null) {
            throw new ServiceException("滑块验证码服务未就绪");
        }
        if (!(imageCaptchaApplication instanceof SecondaryVerificationApplication)) {
            throw new ServiceException("滑块二次验证未开启");
        }
        boolean ok = ((SecondaryVerificationApplication) imageCaptchaApplication)
                .secondaryVerification(captchaToken);
        if (!ok) {
            throw new ServiceException("滑块验证已失效，请重新验证");
        }
    }
}
