# 慧点点统一底座 (huidiandian-starter) 集成与二次开发手册

本手册专为集成「慧点点智能开发平台」底座的各个子项目团队编写，指导如何快速接入底座，并基于底座进行客制化（二次开发、重写与扩展）。

---

## 一、 底座发布与私服配置指南 (发布至 Nexus 仓库)

在开始集成前，底座项目（`base-ry`）需要编译安装到本地，或者一键发布到公司内部的 Maven 私服（Nexus）。

### 1.1 宿主机 settings.xml 账号配置
因为向私服推送包需要身份鉴权，您必须在本地的 Maven 配置文件（通常是 `~/.m2/settings.xml`）中的 `<servers>` 节点下配置 Nexus 的管理员账号密码：

```xml
<servers>
    <!-- 对应 releases 仓库发布权限 -->
    <server>
        <id>nexus-releases</id>
        <username>admin</username>
        <password>您的私服新密码</password>
    </server>
    <!-- 对应 snapshots 仓库发布权限 -->
    <server>
        <id>nexus-snapshots</id>
        <username>admin</username>
        <password>您的私服新密码</password>
    </server>
</servers>
```

### 1.2 底座 POM 默认发布目标（已集成）
底座根 `pom.xml` 中已集成了以下发布属性与节点。如果您的私服地址不是 `http://127.0.0.1:8081`，可以在命令行动态传参覆盖它：

```xml
<!-- 根 pom.xml 声明的配置节点 -->
<properties>
    <nexus.url>http://127.0.0.1:8081</nexus.url>
</properties>

<distributionManagement>
    <repository>
        <id>nexus-releases</id>
        <name>Nexus Release Repository</name>
        <url>${nexus.url}/repository/maven-releases/</url>
    </repository>
    <snapshotRepository>
        <id>nexus-snapshots</id>
        <name>Nexus Snapshot Repository</name>
        <url>${nexus.url}/repository/maven-snapshots/</url>
    </snapshotRepository>
</distributionManagement>
```

### 1.3 触发一键编译并发布
在 `base-ry` 根目录下执行以下命令完成一键全自动打包与私服发布：

```bash
# 方式一：如果使用 pom.xml 中的默认地址 127.0.0.1:8081
mvn clean deploy -DskipTests

# 方式二：如果私服是在其他 IP 服务器上，可动态指定 IP 参数直接发布 🚀
mvn clean deploy -DskipTests -Dnexus.url=http://您的服务器IP:8081
```

---
---

## 二、 引入依赖 (业务项目)

在集成了慧点点底座的业务项目中，仅需在子模块的 `pom.xml` 中引入 `huidiandian-starter` 聚合依赖即可，无需单独引入 `framework`、`system`、`ai` 等零散模块：

```xml
<dependency>
    <groupId>com.huidiandian</groupId>
    <artifactId>huidiandian-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

---

## 三、 配置文件 (Application.yml)

底座内部集成了核心的安全机制、数据源监控、Redis 缓存及 RocketMQ 消息队列，业务项目必须在其 `application.yml` 中补充相应的配置信息。

### 必填配置模板：

```yaml
# 1. Spring 核心配置
spring:
  main:
    # 必须开启！允许同名 Bean 覆盖底座中的默认 Bean（支持二次重写）
    allow-bean-definition-overriding: true

  # 2. 数据库多数据源配置（Druid）
  datasource:
    dynamic:
      datasource:
        master:
          driver-class-name: com.mysql.cj.jdbc.Driver
          url: jdbc:mysql://localhost:3306/huidiandian?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=false&serverTimezone=GMT%2B8
          username: root
          password: yourpassword

  # 3. Redis 缓存配置
  data:
    redis:
      host: localhost
      port: 6379
      password: yourpassword
      database: 0

# 4. RocketMQ 配置（如使用异步文件处理、AI 模块数据同步等功能）
rocketmq:
  name-server: 127.0.0.1:9876
  producer:
    group: huidiandian_group

# 5. MyBatis 配置（底座内部别名与 Mapper 路径扫描，无需更改）
mybatis:
  typeAliasesPackage: com.huidiandian.**.domain
  mapperLocations: classpath*:mapper/**/*Mapper.xml
  configLocation: classpath:mybatis/mybatis-config.xml
```

---

## 四、 启动类配置 (Application.java)

由于底座中的组件、Service 以及 Mapper 的包名前缀为 `com.huidiandian`，业务项目在编写启动类时，**必须明确声明扫描路径**，以确保底座组件能被 Spring 完全托管。

```java
package com.yourcompany.project;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
// 必须：同时扫描业务包 and 底座包！
@ComponentScan(basePackages = {
    "com.yourcompany.project", // 您的业务项目包路径
    "com.huidiandian"          // 慧点点底座包路径
})
public class YourApplication {
    public static void main(String[] args) {
        SpringApplication.run(YourApplication.class, args);
    }
}
```

---

## 五、 二次客制化开发 (重写与扩展底座)

底座设计遵循“低侵入、可拓展”的原则。业务团队在面临以下个性化需求时，可采用对应的推荐姿势：

### 1. 覆盖底座默认的 Service 业务逻辑 (如 SysUserService)

底座已开启 `allow-bean-definition-overriding: true`，如果您需要重写底座中自带的用户管理逻辑（例如自定义登录校验或新增一些逻辑）：

**推荐做法：**
直接在业务项目里编写一个类，继承底座服务并保持 **Bean 名称完全一致**（通常首字母小写），并加上 `@Primary`：

```java
package com.yourcompany.project.service;

import com.huidiandian.system.service.impl.SysUserServiceImpl;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

@Service("sysUserService") // 保持与底座 Bean 名字相同
@Primary
public class CustomSysUserServiceImpl extends SysUserServiceImpl {
    
    @Override
    public String checkPhoneUnique(SysUser user) {
        // 1. 先调用底座原有的校验逻辑
        String result = super.checkPhoneUnique(user);
        
        // 2. 注入您客制化的专属手机号校验逻辑
        if ("NOT_UNIQUE".equals(result)) {
            // ... 自定义拓展逻辑
        }
        return result;
    }
}
```

---

### 2. 对底座已定义的配置（Config）进行重写

例如，如果您想客制化线程池参数、Jackson 序列化格式等配置：

*   因为底座中的 `@Bean` 都已支持自动装配，您只需在您的项目配置类中重新声明同名/同类型的 `@Bean`：

```java
package com.yourcompany.project.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import java.util.concurrent.ThreadPoolExecutor;

@Configuration
public class CustomThreadPoolConfig {

    @Bean(name = "threadPoolTaskExecutor") // 同名覆盖底座默认的线程池
    public ThreadPoolTaskExecutor threadPoolTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setMaxPoolSize(500); // 重写为更适合高并发的 500
        executor.setCorePoolSize(100);
        executor.setQueueCapacity(5000);
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        return executor;
    }
}
```

---

### 3. 重写或拓展底座已有的 API 控制器 (Controller) 路由

如果您需要重写底座自带的控制器（比如重写获取字典数据的 `/system/dict/data/type/{dictType}` 接口）：

*   **方法一 (Spring Boot 内置转发规则 - 推荐)**：
    使用自定义 `HandlerInterceptor` 在过滤器/拦截器层面拦截该请求，并利用转发路由请求将其重定向到业务团队写的新 Controller 接口上。
*   **方法二 (自定义网关层路由匹配)**：
    如果在微服务架构下（或前置 Nginx 负载均衡），直接在网关层将对应的路径匹配规则指向客制化项目的新路由，底座的默认路由将被屏蔽。

---

### 4. 扩展数据库查询并重写 Mapper.xml 逻辑

为了避免因直接更改底座 XML 而导致底座代码在版本升级时被强制覆盖，业务团队**绝对不能**在底座的 `.jar` 文件中进行修改。

**最佳拓展实践：**
1. 在客制化项目中，编写一个继承接口：
   ```java
   package com.yourcompany.project.mapper;
   
   import com.huidiandian.system.mapper.SysUserMapper;
   import org.apache.ibatis.annotations.Mapper;
   
   @Mapper
   public interface CustomSysUserMapper extends SysUserMapper {
       // 追加底座所没有的客制化 SQL 查询
       SysUser selectUserWithAdditionalCustomAttributes(Long userId);
   }
   ```
2. 在本地项目的 `src/main/resources/mapper/` 下创建独立的 `CustomSysUserMapper.xml`：
   ```xml
   <?xml version="1.0" encoding="UTF-8" ?>
   <!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
   <mapper namespace="com.yourcompany.project.mapper.CustomSysUserMapper">
       
       <select id="selectUserWithAdditionalCustomAttributes" resultType="SysUser">
           SELECT u.*, ext.custom_attribute 
           FROM sys_user u
           LEFT JOIN sys_user_ext ext ON u.user_id = ext.user_id
           WHERE u.user_id = #{userId}
       </select>
       
   </mapper>
   ```
   *由于底座中已将 `mybatis.mapperLocations` 默认配置为 `classpath*:mapper/**/*Mapper.xml`（注意带了 `*` 号），Spring Boot 会同时完美加载底座 JAR 内部和您本地工程中的所有 Mapper 配置，做到真正的无缝扩展！*
