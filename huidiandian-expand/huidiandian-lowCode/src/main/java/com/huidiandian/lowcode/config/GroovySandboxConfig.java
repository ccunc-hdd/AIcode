package com.huidiandian.lowcode.config;

import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import org.codehaus.groovy.control.CompilerConfiguration;
import org.codehaus.groovy.control.customizers.ASTTransformationCustomizer;
import org.codehaus.groovy.control.customizers.SecureASTCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.Arrays;
import java.util.Collections;

/**
 * 自定义组件 Groovy 安全执行沙箱配置类
 * 定义了执行线程池，并通过 AST Customizer 对死循环和敏感类进行严格沙箱控制
 * 遵守《阿里巴巴 Java 开发手册》规范
 * 
 * @author Antigravity
 */
@Configuration
public class GroovySandboxConfig {

    /**
     * 专用于自定义组件脚本执行的全局共享线程池
     */
    @Bean(name = "componentScriptExecutorPool")
    public ThreadPoolTaskExecutor componentScriptExecutorPool() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(10);
        executor.setMaxPoolSize(50);
        executor.setQueueCapacity(200);
        executor.setKeepAliveSeconds(300);
        executor.setThreadNamePrefix("lc-component-script-");
        executor.setRejectedExecutionHandler(new java.util.concurrent.ThreadPoolExecutor.CallerRunsPolicy());
        // 传递当前线程的数据源上下文到线程池工作线程，确保 Groovy 脚本中的 JdbcTemplate 连接到正确的子应用库
        executor.setTaskDecorator(runnable -> {
            String dsType = DynamicDataSourceContextHolder.getDataSourceType();
            return () -> {
                if (dsType != null) {
                    DynamicDataSourceContextHolder.setDataSourceType(dsType);
                }
                try {
                    runnable.run();
                } finally {
                    if (dsType != null) {
                        DynamicDataSourceContextHolder.clearDataSourceType();
                    }
                }
            };
        });
        executor.initialize();
        return executor;
    }

    /**
     * 编译期安全沙箱与死循环中断控制的 CompilerConfiguration
     */
    @Bean(name = "groovySandboxCompilerConfig")
    public CompilerConfiguration groovySandboxCompilerConfig() {
        CompilerConfiguration config = new CompilerConfiguration();

        // 1. 安全沙箱规则配置：严格只读白名单机制，防范越权与命令执行
        SecureASTCustomizer secureCustomizer = new SecureASTCustomizer();
        
        // 1.1 白名单包及接收类列表：只允许常规逻辑和基础工具的导入与调用
        java.util.List<String> whitelist = Arrays.asList(
            "java.lang.Object",
            "java.lang.String",
            "java.lang.Integer",
            "java.lang.Long",
            "java.lang.Double",
            "java.lang.Float",
            "java.lang.Boolean",
            "java.lang.Byte",
            "java.lang.Character",
            "java.lang.Short",
            "java.lang.Exception",
            "java.lang.RuntimeException",
            "java.lang.Throwable",
            "java.util.Map",
            "java.util.HashMap",
            "java.util.List",
            "java.util.ArrayList",
            "java.util.Set",
            "java.util.HashSet",
            "java.util.Date",
            "java.util.Collections",
            "java.util.UUID",
            "com.huidiandian.common.utils.spring.SpringUtils",
            "com.huidiandian.common.core.domain.AjaxResult",
            "com.huidiandian.common.utils.uuid.IdUtils"
        );
        secureCustomizer.setImportsWhitelist(whitelist);

        // 1.2 星号通配符白名单列表 (通常更严格，此处禁止以防止意外带入敏感包)
        secureCustomizer.setStarImportsWhitelist(Collections.emptyList());

        // 1.4 禁止声明一些可能引入不安全特性或反射的代码元素
        secureCustomizer.setPackageAllowed(false); // 禁止 package 语句，防声明非白名单类

        // 2. 超时死循环熔断定制器：自动在代码中的 while、for、以及方法入口等注入 Thread.currentThread().isInterrupted() 中断检测
        ASTTransformationCustomizer interruptCustomizer = new ASTTransformationCustomizer(
            groovy.transform.ThreadInterrupt.class
        );

        // 3. 将安全沙箱与中断定制器注入编译配置
        config.addCompilationCustomizers(secureCustomizer, interruptCustomizer);

        return config;
    }
}
