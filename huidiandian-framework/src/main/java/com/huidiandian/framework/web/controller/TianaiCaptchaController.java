package com.huidiandian.framework.web.controller;

import java.util.Collections;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.alibaba.fastjson2.JSON;
import com.huidiandian.common.annotation.Anonymous;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.enums.LimitType;
import com.huidiandian.common.utils.StringUtils;

import cloud.tianai.captcha.application.ImageCaptchaApplication;
import cloud.tianai.captcha.common.constant.CaptchaTypeConstant;
import cloud.tianai.captcha.common.response.ApiResponse;
import cloud.tianai.captcha.validator.common.model.dto.ImageCaptchaTrack;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 天爱行为验证码（供 TAC Web SDK 调用，返回原生 ApiResponse）
 */
@Tag(name = "行为验证码")
@Anonymous
@RateLimiter(time = 60, count = 60, limitType = LimitType.IP)
@RestController
@RequestMapping("/captcha")
public class TianaiCaptchaController {

    @Autowired
    private ImageCaptchaApplication imageCaptchaApplication;

    @Operation(summary = "生成滑块验证码")
    @PostMapping("/gen")
    public ApiResponse<?> gen(@RequestParam(value = "type", required = false) String type,
            @RequestBody(required = false) Map<String, Object> body) {
        String captchaType = type;
        if (StringUtils.isEmpty(captchaType) && body != null && body.get("type") != null) {
            captchaType = String.valueOf(body.get("type"));
        }
        if (StringUtils.isEmpty(captchaType)) {
            captchaType = CaptchaTypeConstant.SLIDER;
        }
        return imageCaptchaApplication.generateCaptcha(captchaType);
    }

    @Operation(summary = "校验滑块验证码")
    @PostMapping("/check")
    public ApiResponse<?> check(@RequestBody Map<String, Object> body) {
        if (body == null || body.get("id") == null) {
            return ApiResponse.ofError("验证码参数不完整");
        }
        String id = String.valueOf(body.get("id"));
        Object data = body.get("data");
        ImageCaptchaTrack track;
        if (data instanceof ImageCaptchaTrack) {
            track = (ImageCaptchaTrack) data;
        } else if (data != null) {
            track = JSON.parseObject(JSON.toJSONString(data), ImageCaptchaTrack.class);
        } else {
            track = JSON.parseObject(JSON.toJSONString(Collections.emptyMap()), ImageCaptchaTrack.class);
        }
        return imageCaptchaApplication.matching(id, track);
    }
}
