# 慧点点微前端（Vite Module Federation）与 SSO 架构开发运维手册

本手册面向**开发（Dev）**和**运维（Ops）**人员，详细阐述了基于 `huidiandian-starter` 的多子应用接入架构设计、Java 后端单点登录（SSO）鉴权机制、前端 Vite 联邦模块配置，以及生产部署的完整闭环。

---

## 目录
1. [系统总体架构拓扑](#1-系统总体架构拓扑)
2. [后端多应用隔离与 SSO 票据设计](#2-后端多应用隔离与-sso-票据设计)
3. [前端 Vite 模块联邦与 SSO 落地组件](#3-前端-vite-模块联邦与-sso-落地组件)
4. [生产部署运维与 Nginx 规则集](#4-生产部署运维与-nginx-规则集)
5. [常见异常监控与性能优化](#5-常见异常监控与性能优化)

---

## 1. 系统总体架构拓扑

整个体系采用**前端微前端联邦化** + **后端微服务依赖化（基于 Starter 聚合）**的轻量级微前端方案，旨在不引入复杂 Spring Cloud 微服务治理的前提下，实现模块隔离与免登跳转。

```mermaid
sequenceDiagram
    autonumber
    actor User as 用户
    participant HostApp as 主前端 (Vite)
    participant SubApp as 子前端 (CRM)
    participant Gateway as Nginx (1Panel)
    participant Backend as 后端接口 (SpringBoot)
    participant Redis as 共享缓存 (Redis)

    User->>HostApp: 登录主系统成功
    HostApp->>Backend: 请求生成 SSO 票据 (/auth/sso/ticket)
    Backend->>Redis: 存储 UUID 票据 (Expire: 30s)
    Backend-->>HostApp: 返回 ticket
    HostApp->>SubApp: 携带参数跳转 (?ticket=UUID_TKT)
    SubApp->>Backend: 异步校验票据 (/auth/sso/validate?ticket=...)
    Backend->>Redis: 读取并删除票据 (一次性消费)
    Redis-->>Backend: 返回用户信息
    Backend-->>SubApp: 校验通过，发放子应用 Token
    SubApp->>SubApp: 写入 Cookie，渲染后台主页
```

---

## 2. 后端多应用隔离与 SSO 票据设计

### 2.1 依赖架构
子应用不需要直接引用主应用的业务工程代码，而是通过引入 **`huidiandian-starter`** 快速构建独立的 Spring Boot 服务。

```xml
<!-- 子应用 pom.xml 中引入项目核心 Starter -->
<dependency>
    <groupId>com.huidiandian</groupId>
    <artifactId>huidiandian-starter</artifactId>
    <version>1.1.0-RELEASE</version>
</dependency>
```

### 2.2 多应用隔离标识别 (`X-App-Id`)
主/子应用在调用后端时，会在 Request Header 中统一注入 `X-App-Id` 标示。
- **主应用**：`X-App-Id: main-admin`
- **CRM 子应用**：`X-App-Id: sub-crm`

后端 `TokenService.java` 会自动解析该 Header：
```java
// 从请求头获取应用ID
String appId = ServletUtils.getRequest().getHeader("X-App-Id");
```

---

### 2.3 SSO 核心代码实现 (适用于跨域多域名模式)

如果网络部署采用**跨域多域名模式**，需在 `huidiandian-framework` 中添加如下非侵入式代码以支持 Ticket 机制。

#### A. 改造 `TokenService.java`
新增 SSO 票据生成和校验逻辑，存入共享 Redis：

```java
package com.huidiandian.framework.web.service;

import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.core.redis.RedisCache;
import com.huidiandian.common.utils.uuid.IdUtils;

@Component
public class TokenService {

    @Autowired
    private RedisCache redisCache;
    
    private static final String SSO_TICKET_KEY = "sso_ticket:";
    private static final long TICKET_EXPIRATION = 30; // 30秒有效

    /**
     * 为当前登录用户创建一个 SSO 临时票据
     */
    public String createSsoTicket(LoginUser loginUser) {
        String ticket = IdUtils.fastSimpleUUID();
        String redisKey = SSO_TICKET_KEY + ticket;
        // 票据中缓存当前用户的 Token UUID
        redisCache.setCacheObject(redisKey, loginUser.getToken(), TICKET_EXPIRATION, TimeUnit.SECONDS);
        return ticket;
    }

    /**
     * 消费 SSO 票据，返回对应的 Token UUID
     */
    public String consumeSsoTicket(String ticket) {
        String redisKey = SSO_TICKET_KEY + ticket;
        String userTokenUuid = redisCache.getCacheObject(redisKey);
        if (userTokenUuid != null) {
            // 用后即焚，防止重放攻击
            redisCache.deleteObject(redisKey);
        }
        return userTokenUuid;
    }
}
```

#### B. 改造 `SysLoginController.java`
暴露获取票据及校验票据的 API 接口：

```java
package com.huidiandian.admin.controller.system;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.framework.web.service.TokenService;

@RestController
public class SysLoginController {

    @Autowired
    private TokenService tokenService;

    /**
     * 1. 主应用：获取 SSO 跳转临时票据
     */
    @GetMapping("/auth/sso/ticket")
    public AjaxResult getSsoTicket() {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        if (loginUser == null) {
            return AjaxResult.error("未登录或登录已超时");
        }
        String ticket = tokenService.createSsoTicket(loginUser);
        return AjaxResult.success("获取成功", ticket);
    }

    /**
     * 2. 子应用：利用票据校验并下发子应用专属 Token
     */
    @PostMapping("/auth/sso/validate")
    public AjaxResult validateSsoTicket(String ticket) {
        if (ticket == null || ticket.trim().isEmpty()) {
            return AjaxResult.error("票据不能为空");
        }
        String userTokenUuid = tokenService.consumeSsoTicket(ticket);
        if (userTokenUuid == null) {
            return AjaxResult.error("票据无效或已失效");
        }
        
        // 票据合法，直接生成并下发专属 Token 给予前端
        // 注意：此处可根据实际情况返回 JWT 格式的 access_token
        Map<String, Object> tokenMap = tokenService.createTokenByUuid(userTokenUuid);
        return AjaxResult.success(tokenMap);
    }
}
```

---

## 3. 前端 Vite 模块联邦与 SSO 落地组件

### 3.1 主应用 Vite 引入子应用联邦组件配置 (`vite.config.js`)
通过 `@originjs/vite-plugin-federation` 实现微前端集成，主应用声明要拉取的 Remotes：

```javascript
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import federation from '@originjs/vite-plugin-federation'

export default defineConfig({
  plugins: [
    vue(),
    federation({
      name: 'host_app',
      remotes: {
        // 同域部署情况下写相对路径，跨域部署情况下写绝对域名路径
        sub_app_crm: '/sub-crm/assets/remoteEntry.js' 
      },
      shared: ['vue', 'vue-router', 'pinia'] // 共享核心依赖库，减少包体积
    })
  ],
  build: {
    target: 'esnext' // 模块联邦必须指定目标环境为 esnext
  }
})
```

---

### 3.2 子应用打包声明配置 (`vite.config.js`)
子应用必须暴露组件或模块，以供主应用动态拉取：

```javascript
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import federation from '@originjs/vite-plugin-federation'

export default defineConfig({
  base: '/sub-crm/', // 关键：方案一中指定的同域子路径基础前缀
  plugins: [
    vue(),
    federation({
      name: 'sub_app_crm',
      filename: 'remoteEntry.js',
      exposes: {
        // 暴露子应用中的具体页面组件给主应用
        './CrmDashboard': './src/views/dashboard/index.vue' 
      },
      shared: ['vue', 'vue-router', 'pinia']
    })
  ],
  build: {
    target: 'esnext'
  }
})
```

---

### 3.3 子应用 SSO 免登落地组件 (`SsoLogin.vue`)
在跨域模式下，子应用需要建立一个静默授权落地路由（如 `/sso-login`）。它的核心作用是拦截 URL 参数中的 `ticket`，向后端换取 Token 并实现自动跳转。

```vue
<!-- SsoLogin.vue -->
<template>
  <div class="sso-loading-container">
    <div class="spinner"></div>
    <p>正在进行安全接入校验，请稍后...</p>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import axios from 'axios'
import Cookies from 'js-cookie'

const route = useRoute()
const router = useRouter()

onMounted(() => {
  const ticket = route.query.ticket
  if (!ticket) {
    // 无票据则跳转回默认登录页
    router.replace('/login')
    return
  }

  // 1. 调用子应用后端接口校验票据
  axios.post('/prod-api/auth/sso/validate', null, {
    params: { ticket }
  }).then(res => {
    if (res.data.code === 200) {
      const { token } = res.data
      // 2. 将返回的新 Token 写入 Cookie 缓存
      Cookies.set('Admin-Token', token)
      // 3. 免登成功，直接重定向至后台首页
      router.replace('/')
    } else {
      console.error('SSO 校验失败: ', res.data.msg)
      router.replace('/login?error=' + encodeURIComponent(res.data.msg))
    }
  }).catch(err => {
    console.error('SSO 接口通信异常: ', err)
    router.replace('/login?error=network')
  })
})
</script>

<style scoped>
.sso-loading-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  background-color: #0f172a;
  color: #94a3b8;
  font-family: sans-serif;
}
.spinner {
  border: 4px solid rgba(255, 255, 255, 0.1);
  width: 36px;
  height: 36px;
  border-radius: 50%;
  border-left-color: #3b82f6;
  animation: spin 1s linear infinite;
  margin-bottom: 1.5rem;
}
@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}
</style>
```

---

## 4. 生产部署运维与 Nginx 规则集

运维在 1Panel 或原生 Nginx 中，请根据以下场景对配置文件进行加固。

### 4.1 方案一（同域子路径模式）Nginx 生产配置
> 适用：主子应用共用一个域名（如 `app.huidiandian.com`），无跨域，极力推荐。

```nginx
# ========================================================
# 慧点点同域子路径 Nginx 整合配置（支持 History 路由及 API 转发）
# ========================================================

server {
    listen 80;
    server_name app.huidiandian.com;
    
    # 强制所有请求跳转至 HTTPS（可选安全加固）
    # return 301 https://$server_name$request_uri;
}

server {
    listen 443 ssl;
    server_name app.huidiandian.com;
    
    # SSL 证书配置（根据 1Panel 的实际路径填写）
    ssl_certificate     /opt/1panel/apps/openresty/openresty/ssl/app.pem;
    ssl_certificate_key /opt/1panel/apps/openresty/openresty/ssl/app.key;
    
    ssl_session_cache    shared:SSL:1m;
    ssl_session_timeout  5m;
    ssl_ciphers          HIGH:!aNULL:!MD5;
    ssl_prefer_server_ciphers  on;

    # 1. 主应用路由
    location / {
        root   /www/sites/app.huidiandian.com/index;
        index  index.html index.htm;
        try_files $uri $uri/ /index.html;
    }

    # 2. 子应用 CRM 静态路由
    location /sub-crm/ {
        alias  /www/sites/app.huidiandian.com/index/sub-crm/;
        index  index.html index.htm;
        try_files $uri $uri/ /sub-crm/index.html;
    }

    # 3. 后端主应用 API 服务反向代理 (端口 8080)
    location /prod-api/ {
        proxy_pass http://127.0.0.1:8080/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        
        # 针对 WebSocket 的支持（如果有消息通知模块）
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
    }

    # 4. 子应用 CRM 独立后端 API 反向代理 (端口 8081)
    # 依据 Nginx 最长前缀匹配原则，访问 /prod-api/crm/... 会优先匹配到本规则。
    location /prod-api/crm/ {
        # ⚠️ 核心注意点：末尾的 "/" 必不可少！它会指示 Nginx 进行转发时，
        # 将前端请求中的 "/prod-api/crm/" 前缀自动剥离替换。
        # 比如：前端请求 "/prod-api/crm/system/user/list" => 转发至后端 "http://127.0.0.1:8081/system/user/list"
        proxy_pass http://127.0.0.1:8081/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
    }

    # 5. 其他子应用独立后端 (如 OA 端口 8082)
    # location /prod-api/oa/ {
    #     proxy_pass http://127.0.0.1:8082/;
    #     proxy_set_header Host $host;
    #     proxy_set_header X-Real-IP $remote_addr;
    #     proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    #     proxy_set_header X-Forwarded-Proto $scheme;
    # }
}
```

---

### 4.2 方案二（跨域多域名模式）CORS 安全加固配置
> 适用：主应用在 `huidiandian.com`，CRM 子应用在 `crm.com`。

需要在**子应用站点**的 Nginx 配置中对静态 JS 开启跨域，但要**限制 Origin** 防止恶意引用：

```nginx
location / {
    root   /www/sites/crm.huidiandian.com/index;
    index  index.html index.htm;
    try_files $uri $uri/ /index.html;
    
    # ---- 生产级别跨域配置 ----
    # 动态匹配允许的主应用 Origin，相比 * 更加安全
    set $cors_origin "";
    if ($http_origin ~* (https?://(.*\.?huidiandian\.com))) {
        set $cors_origin $http_origin;
    }
    
    if ($cors_origin != "") {
        add_header Access-Control-Allow-Origin $cors_origin;
        add_header Access-Control-Allow-Methods 'GET, POST, OPTIONS';
        add_header Access-Control-Allow-Headers 'DNT,X-Mx-ReqToken,Keep-Alive,User-Agent,X-Requested-With,If-Modified-Since,Cache-Control,Content-Type,Authorization';
        add_header Access-Control-Allow-Credentials 'true';
    }
    
    # OPTIONS 预检请求拦截
    if ($request_method = 'OPTIONS') {
        return 204;
    }
}
```

---

### 4.3 1Panel 后端部署最佳实践

对于微前端架构下具有独立子数据库、独立服务的子系统 Spring Boot (JAR) 后端，在 1Panel 环境中推荐采用以下两种部署模式。

#### 方案一：通过 1Panel Supervisor 进程托管 (官方推荐，最便捷 ⭐)

本模式利用宿主机的 Java 运行环境，并由 Supervisor 实现断电自启、崩溃重启、日志自动分流。

1. **部署包存储规范**：
   在主机 `/opt/` 下建立规范的结构：
   ```text
   /opt/huidiandian/
   ├── main-admin/               # 主应用后端
   │   ├── huidiandian-admin.jar
   │   └── application.yml
   └── sub-crm/                  # CRM子系统后端
       ├── huidiandian-crm.jar
       └── application.yml
   ```
2. **在 1Panel 中配置 Supervisor 守护**：
   - 打开 1Panel 的 **应用商店**，确保已安装 **"Supervisor"**。
   - 点击 **添加进程** 按钮，您可以为主后端与所有子后端**分别创建独立的守护进程**。例如：
     * **主系统后端 (`huidiandian-admin`)**：
       * **运行目录**：`/opt/huidiandian/main-admin/`
       * **启动命令**：`java -jar -Xms512m -Xmx1024m -XX:+UseG1GC -Dfile.encoding=UTF-8 huidiandian-admin.jar --server.port=8080`
     * **CRM子系统后端 (`huidiandian-crm`)**：
       * **运行目录**：`/opt/huidiandian/sub-crm/`
       * **启动命令**：`java -jar -Xms256m -Xmx512m -XX:+UseG1GC -Dfile.encoding=UTF-8 huidiandian-crm.jar --server.port=8081`
     * **OA子系统后端 (`huidiandian-oa`)**：
       * **运行目录**：`/opt/huidiandian/sub-oa/`
       * **启动命令**：`java -jar -Xms256m -Xmx512m -XX:+UseG1GC -Dfile.encoding=UTF-8 huidiandian-oa.jar --server.port=8082`
     * **共同配置**：运行用户选择 `root` 或 `www`，勾选 **自启动**、**自动重启** 以及 **重定向错误日志**。

---

### 4.3.2 进阶运维：原生 Supervisor 配置文件与应用组管理 (CLI 模式)

在纯 Linux 环境下（非 1Panel GUI），如果使用原生的 Supervisor 进程服务，可以通过编写独立的 `.conf` 配置文件，并利用 **`[group:xxx]` (应用组)** 实现主子应用的**一键统一管理**。

在 `/etc/supervisor/conf.d/huidiandian.conf` 中写入：

```ini
# ========================================================
# 1. 主系统后端进程配置
# ========================================================
[program:huidiandian-admin]
directory=/opt/huidiandian/main-admin/
command=java -jar -Xms512m -Xmx1024m -XX:+UseG1GC -Dfile.encoding=UTF-8 huidiandian-admin.jar --server.port=8080
user=root
autostart=true
autorestart=true
stderr_logfile=/var/log/huidiandian-admin.err.log
stdout_logfile=/var/log/huidiandian-admin.out.log

# ========================================================
# 2. CRM子系统后端进程配置
# ========================================================
[program:huidiandian-crm]
directory=/opt/huidiandian/sub-crm/
command=java -jar -Xms256m -Xmx512m -XX:+UseG1GC -Dfile.encoding=UTF-8 huidiandian-crm.jar --server.port=8081
user=root
autostart=true
autorestart=true
stderr_logfile=/var/log/huidiandian-crm.err.log
stdout_logfile=/var/log/huidiandian-crm.out.log

# ========================================================
# 3. OA子系统后端进程配置
# ========================================================
[program:huidiandian-oa]
directory=/opt/huidiandian/sub-oa/
command=java -jar -Xms256m -Xmx512m -XX:+UseG1GC -Dfile.encoding=UTF-8 huidiandian-oa.jar --server.port=8082
user=root
autostart=true
autorestart=true
stderr_logfile=/var/log/huidiandian-oa.err.log
stdout_logfile=/var/log/huidiandian-oa.out.log

# ========================================================
# 4. 关键：将上述进程聚合成一个统一管理的应用组 (Group)
# ========================================================
[group:hdd-group]
programs=huidiandian-admin,huidiandian-crm,huidiandian-oa
```

#### 应用组 (Group) 常用维护指令：
```bash
# 1. 一键重新启动组内的所有后端 Jar 服务 (主应用与所有子应用同步重启)
supervisorctl restart hdd-group:*

# 2. 一键停止整个组的所有应用
supervisorctl stop hdd-group:*

# 3. 独立控制组内的某个应用
supervisorctl restart hdd-group:huidiandian-crm

# 4. 查看组内所有进程的运行状态
supervisorctl status hdd-group:*
```

#### 方案二：通过 Docker 容器化构建与部署 (高隔离度，云原生)

如果客户环境要求强进程隔离，或者需要进行持续集成 (CI/CD) 自动分发，可以利用 1Panel 的 Docker 管理工具进行云原生部署。

1. **编写轻量级 Dockerfile**：
   在 `/opt/huidiandian/sub-crm/` 下，创建一个 `Dockerfile`：
   ```dockerfile
   FROM openjdk:17-slim
   WORKDIR /app
   
   # 复制运行 Jar 包和配置
   COPY huidiandian-crm.jar /app/app.jar
   COPY application.yml /app/application.yml
   
   # 设置 JVM 优化参数
   ENV JAVA_OPTS="-Xms512m -Xmx1024m -XX:+UseG1GC -Dfile.encoding=UTF-8"
   EXPOSE 8081
   
   ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar --server.port=8081"]
   ```
2. **利用 1Panel 编译并拉起容器**：
   - **构建镜像**：登录 1Panel 面板 -> **容器 -> 镜像 -> 点击 "构建镜像"**。选择上面创建的 Dockerfile 目录，镜像名称填入 `huidiandian-crm:latest`，点击确认编译。
   - **启动容器**：进入 **容器 -> 容器 -> 点击 "创建容器"**：
     * **容器名称**：`huidiandian-crm`
     * **镜像**：选择 `huidiandian-crm:latest`
     * **端口映射**：宿主机端口 `8081` -> 容器端口 `8081` (此宿主机端口需与 Nginx Nginx 反代保持一致)
     * **挂载卷** (可选)：挂载宿主机的 `/opt/huidiandian/sub-crm/logs/` 到容器内的 `/app/logs/`，确保日志能落盘到宿主机，方便故障分析。
     * **重启策略**：选择 `Always`。

---

## 5. 常见异常监控与性能优化

### 5.1 监控指标：SSO 失败率告警
运维应通过日志分析（或接入 Kibana）重点监控 `/auth/sso/validate` 状态：
- **状态码 401/500 频繁出现**：说明票据超时（超过 30 秒用户未落地），或主/子应用系统时间不同步。
- **排查手段**：确保所有物理服务器/容器均开启 NTP 时间同步（`ntpdate cn.pool.ntp.org`）。

### 5.2 性能优化：微前端静态资源缓存
由于 `remoteEntry.js` 是动态拉取，Vite 编译会带上 Hash，因此其加载性能决定了微前端的流畅度。

在 Nginx 中，可以配置**协商缓存**：
```nginx
location ~ .*\.js$ {
    # remoteEntry.js 使用协商缓存
    if ($request_filename ~* "remoteEntry.js") {
        add_header Cache-Control "no-cache, must-revalidate";
    }
    # 其他带 Hash 的普通 JS 开启强缓存 (1年)
    if ($request_filename !~* "remoteEntry.js") {
        expires 365d;
    }
}
```

---

### 5.3 故障容灾与降级方案：子系统异常关闭处理

在多子应用微前端体系下，一旦某个子应用后端出现异常关闭（如 OOM、报错闪退），我们需要确保：
1. **后端层（自愈）**：能够在毫秒级自动拉起恢复。
2. **网关层（分流）**：后端重启过程中的请求被正确识别与拦截，不发生僵死。
3. **前端层（防雪崩与友好反馈）**：
   - 正在访问该子系统的用户不会看到白屏，而是获得友好的“系统维护/正在自动重连”提示。
   - 主应用与其他健康的子系统（如 OA、ERP）不受任何波及，继续正常运转。

#### 5.3.1 后端进程自愈恢复时效
- **自愈机制**：得益于 1Panel 中配置的 Supervisor 守护进程（设置了 `autorestart=true`）或 Docker 容器（设置了 `restart: always`），一旦子应用后端挂掉，宿主机/Docker 守护进程会在 **100ms 内** 监测到并重新执行启动命令。
- **网关过渡期**：Spring Boot 应用从重新启动到监听端口就绪，通常需要 **8~15秒** 的初始化时间。在这十几秒内，用户发起 API 请求到该子应用时，Nginx (OpenResty) 无法连接上游端口，会立即向前端返回 **`502 Bad Gateway`** 或 **`504 Gateway Timeout`**。

---

#### 5.3.2 前端容错设计一：Axios 请求自动静默重试机制

为了在用户无感知的情况下渡过后端重启的 10 秒空窗期，建议在子应用的前端 `request.js`（Axios 拦截器）中配置 **自动重试（Request Retry）** 机制。

当遇到 `502` / `504` 等服务暂时不可用状态时，自动延迟重试 3 次：

```javascript
import axios from 'axios';
import { Message } from 'element-ui'; // 假设使用 Element UI

const service = axios.create({
  baseURL: process.env.VITE_APP_BASE_API,
  timeout: 10000 // 10秒超时
});

// 响应拦截器
service.interceptors.response.use(
  response => response.data,
  async error => {
    const { config, response } = error;
    
    // 如果没有配置重试或者不是 502/504 错误，直接返回异常
    if (!config || !response || (response.status !== 502 && response.status !== 504)) {
      return Promise.reject(error);
    }
    
    // 初始化重试配置
    config.__retryCount = config.__retryCount || 0;
    const MAX_RETRY = 3;         // 最大重试次数
    const RETRY_DELAY = 3000;    // 每次重试间隔 3 秒
    
    if (config.__retryCount >= MAX_RETRY) {
      Message.error({
        message: '子系统暂时失去响应，工程师正在紧急维护中，请稍后再试。',
        duration: 5000
      });
      return Promise.reject(error);
    }
    
    config.__retryCount += 1;
    
    // 友情提示用户正在尝试重新连接
    if (config.__retryCount === 1) {
      Message.warning({
        message: '检测到连接不稳定，正在自动为您尝试重连，请稍候...',
        duration: 3000
      });
    }
    
    // 创建延时 promise 执行重试
    const backoff = new Promise(resolve => {
      setTimeout(() => resolve(), RETRY_DELAY);
    });
    
    await backoff;
    return service(config); // 重新发起请求
  }
);

export default service;
```
> 💡 **效果**：后端在挂掉被 Supervisor 自动拉起时，前端遇到 502 错误会自动在 3s、6s、9s 后重试。一旦后端在 10 秒左右完成重启，用户的后续点击将**无缝恢复正常**，体验极佳！

---

#### 5.3.3 前端容错设计二：微前端模块动态加载兜底（Host 级防雪崩）

如果子应用**彻底挂掉无法恢复**（如宿主机资源耗尽），在主应用中，如果直接静态导入子应用组件，会导致主应用白屏雪崩。

**解决策略**：使用 Vue 的 `defineAsyncComponent` 和 `catch` 捕获动态导入错误，渲染一个友好的“服务维护中”的兜底组件，而不是让整个主应用崩溃。

```vue
<!-- 主应用引用子应用组件的组件 -->
<template>
  <div class="sub-app-wrapper">
    <!-- 动态渲染子应用模块 -->
    <CrmDashboardComponent />
  </div>
</template>

<script setup>
import { defineAsyncComponent, h } from 'vue';

// 兜底提示组件 (当 CRM 子系统加载失败时呈现)
const FallbackComponent = {
  render() {
    return h('div', { 
      style: 'padding: 40px; text-align: center; color: #94a3b8; background: #1e293b; border-radius: 8px; border: 1px solid rgba(255,255,255,0.08);' 
    }, [
      h('h3', { style: 'color: white; margin-bottom: 10px;' }, '🛠️ 模块临时维护中'),
      h('p', '该业务模块正在进行系统升级或临时维护，主系统及其他模块不受影响。请稍后再试。')
    ]);
  }
};

// 动态载入 CRM 组件，并进行异常捕获
const CrmDashboardComponent = defineAsyncComponent({
  loader: () => import('sub_app_crm/CrmDashboard').catch(err => {
    console.error("加载子系统模块失败，已启动熔断兜底:", err);
    // 加载失败时，返回兜底的 FallbackComponent，防止主应用崩溃白屏
    return FallbackComponent;
  }),
  loadingComponent: { template: '<div>正在加载业务模块...</div>' },
  delay: 200,
  timeout: 8000 // 8秒加载超时则熔断
});
</script>
```
