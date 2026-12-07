package com.huidiandian.web.controller.common;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import jakarta.annotation.Resource;
import javax.imageio.ImageIO;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.FastByteArrayOutputStream;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import com.google.code.kaptcha.Producer;
import com.huidiandian.common.config.Config;
import com.huidiandian.common.constant.CacheConstants;
import com.huidiandian.common.constant.Constants;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.common.utils.sign.Base64;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.system.service.ISysConfigService;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.annotation.Anonymous;
import com.huidiandian.common.enums.LimitType;

/**
 * 验证码操作处理
 * 
 * @author huidiandian
 */
@RateLimiter(time = 60, count = 120, limitType = LimitType.IP)
@RestController
public class CaptchaController {
    @Resource(name = "captchaProducer")
    private Producer captchaProducer;

    @Resource(name = "captchaProducerMath")
    private Producer captchaProducerMath;

    @Autowired
    private RedisCache redisCache;

    @Autowired
    private ISysConfigService configService;

    /**
     * 生成验证码。
     * <p>始终返回图片与 uuid；captchaEnabled 仅供登录等场景决定是否展示/校验。
     * 自定义注册等场景可强制使用图形验证码。</p>
     */
    @Anonymous
    @GetMapping("/captchaImage")
    public AjaxResult getCode(HttpServletResponse response) throws IOException {
        AjaxResult ajax = AjaxResult.success();
        boolean captchaEnabled = configService.selectCaptchaEnabled();
        ajax.put("captchaEnabled", captchaEnabled);

        // 保存验证码信息
        String uuid = IdUtils.simpleUUID();
        String verifyKey = CacheConstants.CAPTCHA_CODE_KEY + uuid;

        String capStr = null, code = null;
        BufferedImage image = null;

        // 生成验证码
        String captchaType = Config.getCaptchaTypeStatic();
        if ("math".equals(captchaType)) {
            String capText = captchaProducerMath.createText();
            capStr = capText.substring(0, capText.lastIndexOf("@"));
            code = capText.substring(capText.lastIndexOf("@") + 1);
            image = captchaProducerMath.createImage(capStr);
        } else {
            // char 或未识别类型：统一按字符验证码生成，避免 image 为空
            capStr = code = captchaProducer.createText();
            image = captchaProducer.createImage(capStr);
        }

        redisCache.setCacheObject(verifyKey, code, Constants.CAPTCHA_EXPIRATION, TimeUnit.MINUTES);
        // 转换流信息写出
        FastByteArrayOutputStream os = new FastByteArrayOutputStream();
        try {
            ImageIO.write(image, "jpg", os);
        } catch (IOException e) {
            return AjaxResult.error(e.getMessage());
        }

        ajax.put("uuid", uuid);
        ajax.put("img", Base64.encode(os.toByteArray()));
        // 未开启系统验证码时仍返回标题，兼容登录页旧逻辑
        if (!captchaEnabled) {
            ajax.put("title", configService.selectConfigByKey("sys.index.title"));
        }
        return ajax;
    }
}
