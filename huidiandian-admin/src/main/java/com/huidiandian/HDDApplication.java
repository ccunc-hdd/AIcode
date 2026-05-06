package com.huidiandian;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 启动程序
 * 
 * @author huidiandian
 */
@EnableScheduling
@SpringBootApplication(exclude = { DataSourceAutoConfiguration.class,
        org.dromara.warm.flow.spring.boot.config.FlowAutoConfig.class }, scanBasePackages = { "org.jeecg",
        "com.huidiandian" })
public class HDDApplication {
    public static void main(String[] args) {
        System.setProperty("spring.devtools.restart.enabled", "false");
        SpringApplication.run(HDDApplication.class, args);
        System.out.println("慧点点智能开发平台启动成功");
    }
}
