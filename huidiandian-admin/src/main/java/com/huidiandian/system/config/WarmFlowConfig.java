package com.huidiandian.system.config;

import com.huidiandian.system.handle.CustomPermissionHandler;
import com.huidiandian.system.handle.CustomDataFillHandler;
import org.dromara.warm.flow.core.handler.PermissionHandler;
import org.dromara.warm.flow.core.handler.DataFillHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * warm-flow配置文件
 *
 * @author warm
 */
@Configuration
@org.springframework.context.annotation.Import(org.dromara.warm.plugin.modes.sb.config.BeanConfig.class)
public class WarmFlowConfig implements org.springframework.beans.factory.SmartInitializingSingleton {

    @Autowired
    private org.springframework.context.ApplicationContext applicationContext;

    @Autowired
    private org.dromara.warm.plugin.modes.sb.utils.SpringUtil springUtil;

    @Override
    public void afterSingletonsInstantiated() {
        // 显式为遮蔽的 SpringUtil 设置上下文
        springUtil.setApplicationContext(applicationContext);
        
        // 手动初始化 warm-flow 的数据源类型
        try {
            org.apache.ibatis.session.SqlSessionFactory sqlSessionFactory = applicationContext.getBean(org.apache.ibatis.session.SqlSessionFactory.class);
            org.dromara.warm.flow.core.config.WarmFlow warmFlow = applicationContext.getBean(org.dromara.warm.flow.core.config.WarmFlow.class);
            org.dromara.warm.flow.orm.utils.CommonUtil.setDataSourceType(warmFlow, sqlSessionFactory.getConfiguration());
        } catch (Exception e) {
            // 容错处理
        }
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
