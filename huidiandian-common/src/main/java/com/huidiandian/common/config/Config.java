package com.huidiandian.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.spring.SpringUtils;

/**
 * 读取项目相关配置
 *
 * @author huidiandian
 */
@Component
@ConfigurationProperties(prefix = "huidiandian")
public class Config {
    /** 项目名称 */
    private String name;

    /** 版本 */
    private String version;

    /** 版权年份 */
    private String copyrightYear;

    /** 上传路径 */
    private String profile;

    /** 获取地址开关 */
    private boolean addressEnabled;

    /** 验证码类型 */
    private String captchaType;

    /** 单例引用，供静态工具方法使用 */
    private static Config instance;

    public Config() {
        instance = this;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getCopyrightYear() {
        return copyrightYear;
    }

    public void setCopyrightYear(String copyrightYear) {
        this.copyrightYear = copyrightYear;
    }

    public String getProfile() {
        return profile;
    }

    public void setProfile(String profile) {
        this.profile = profile;
    }

    public boolean isAddressEnabled() {
        return addressEnabled;
    }

    public void setAddressEnabled(boolean addressEnabled) {
        this.addressEnabled = addressEnabled;
    }

    public String getCaptchaType() {
        return captchaType;
    }

    public void setCaptchaType(String captchaType) {
        this.captchaType = captchaType;
    }

    // ==================== 静态工具方法（通过单例访问实例属性）====================

    /**
     * 获取上传根路径：优先读取系统参数 sys.lowCode.uploadAction，未配置时回退到 application.yml。
     * 通过反射调用 system 模块的配置服务，避免 common 模块硬依赖 system 模块；
     * 兜住启动早期 BeanFactory 尚未就绪的场景。
     */
    public static String getProfilePath() {
        try {
            Class<?> svcClass = Class.forName("com.huidiandian.system.service.ISysConfigService");
            Object svc = SpringUtils.getBean(svcClass);
            String val = (String) svcClass.getMethod("selectConfigByKey", String.class)
                    .invoke(svc, "sys.lowCode.uploadAction");
            if (StringUtils.isNotEmpty(val)) {
                return val.trim();
            }
        } catch (Exception ignored) {
            // 未引入 system 模块或容器未就绪时回退到 yml 配置
        }
        return instance != null ? instance.profile : null;
    }

    public static boolean isAddressEnabledStatic() {
        return instance != null && instance.addressEnabled;
    }

    public static String getCaptchaTypeStatic() {
        return instance != null ? instance.captchaType : null;
    }

    /**
     * 获取应用隔离的上传路径
     */
    public static String getUploadPath() {
        return getAppProfilePath() + "/upload";
    }

    /**
     * 获取应用隔离的基础路径 (带 appKey)
     */
    public static String getAppProfilePath() {
        String appKey = DynamicDataSourceContextHolder.getDataSourceType();
        if (StringUtils.isEmpty(appKey) || "master".equals(appKey) || "main".equals(appKey)) {
            return getProfilePath();
        }
        return getProfilePath() + "/" + appKey;
    }

    /**
     * 获取应用隔离的下载路径
     */
    public static String getDownloadPath() {
        return getAppProfilePath() + "/download/";
    }

    /**
     * 获取应用隔离的导入路径
     */
    public static String getImportPath() {
        return getAppProfilePath() + "/import";
    }

    /**
     * 获取应用隔离的头像路径
     */
    public static String getAvatarPath() {
        return getAppProfilePath() + "/avatar";
    }
}
