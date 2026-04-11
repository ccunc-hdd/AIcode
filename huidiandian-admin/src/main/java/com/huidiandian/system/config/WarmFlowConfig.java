package com.huidiandian.system.config;

import com.huidiandian.system.handle.CustomPermissionHandler;
import com.huidiandian.system.handle.CustomDataFillHandler;
import org.dromara.warm.flow.core.handler.PermissionHandler;
import org.dromara.warm.flow.core.handler.DataFillHandler;
import org.dromara.warm.plugin.modes.sb.config.WarmFlowProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * warm-flow配置文件
 *
 * @author warm
 */
@Configuration
public class WarmFlowConfig {

    /**
     * 策略：双重覆盖。
     * 同时通过名称覆盖官方两个冲突的定义，确保带 Bug 的官方 initFlow 不会被调用。
     */
    @Bean("warm-flow-org.dromara.warm.plugin.modes.sb.config.WarmFlowProperties")
    @Primary
    @ConfigurationProperties(prefix = "warm-flow")
    public WarmFlowProperties warmFlowProperties() {
        return new WarmFlowProperties();
    }

    @Bean("initFlow")
    public WarmFlowProperties warmFlowPropertiesAlias() {
        return warmFlowProperties();
    }


    /**
     * 自定义填充 （可配置文件注入，也可用@Bean/@Component方式）
     */
    @Bean
    public DataFillHandler dataFillHandler() {
        return new CustomDataFillHandler();
    }

    /**
     * 权限校验器 （可配置文件注入，也可用@Bean/@Component方式）
     */
    @Bean
    public PermissionHandler permissionHandler() {
        return new CustomPermissionHandler();
    }

//    /**
//     * 全局租户处理器（可配置文件注入，也可用@Bean/@Component方式）
//     */
//    @Bean
//    public TenantHandler tenantHandler() {
//        return new CustomTenantHandler();
//    }
}
