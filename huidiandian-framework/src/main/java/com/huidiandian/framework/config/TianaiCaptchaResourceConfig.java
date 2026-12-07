package com.huidiandian.framework.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import cloud.tianai.captcha.common.constant.CaptchaTypeConstant;
import cloud.tianai.captcha.resource.ResourceStore;
import cloud.tianai.captcha.resource.common.model.dto.Resource;
import cloud.tianai.captcha.resource.impl.LocalMemoryResourceStore;

/**
 * 天爱滑块验证码背景图资源。
 * <p>
 * {@code captcha.init-default-resource=true} 只加载模板，不注册背景图；
 * 项目启用 Redis 时默认使用 {@code RedisResourceStore}，背景图为空会导致
 * 「请求的资源数量超过可用资源总数」，前端表现为 captcha.type 读取失败。
 */
@Configuration
public class TianaiCaptchaResourceConfig {

    private static final String DEFAULT_BG = "META-INF/cut-image/resource/1.jpg";

    @Bean
    public ResourceStore resourceStore() {
        LocalMemoryResourceStore store = new LocalMemoryResourceStore();
        store.addResource(CaptchaTypeConstant.SLIDER, new Resource("classpath", DEFAULT_BG));
        store.addResource(CaptchaTypeConstant.ROTATE, new Resource("classpath", DEFAULT_BG));
        store.addResource(CaptchaTypeConstant.CONCAT, new Resource("classpath", DEFAULT_BG));
        store.addResource(CaptchaTypeConstant.WORD_IMAGE_CLICK, new Resource("classpath", DEFAULT_BG));
        return store;
    }
}
