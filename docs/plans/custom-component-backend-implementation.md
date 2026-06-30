# 自定义组件后端接口实施方案

> 状态：起草 | 日期：2026-06-30 | 下一动作：按优先级逐层实现

## 一、背景与目标

低代码平台中，自定义组件除了前端 Vue 页面外，有时需要配套的后端逻辑。当前项目已具备成熟的**数据服务执行引擎**（`DataServiceExecutionEngine`），可覆盖 90% 的 CRUD 取数需求。本方案解决剩余 10% —— 需要复杂业务逻辑（调用第三方 API、复杂计算、多步骤流程编排）的场景。

**核心设计原则**：不替换已有引擎，而是在其之上分层扩展，保持架构向后兼容。

## 二、当前基础设施盘点

| 设施 | 位置 | 能力 | 状态 |
|------|------|------|------|
| `DataServiceExecutionEngine` | `huidiandian-lowCode` | 动态 SQL 执行、限流、缓存、分页 | ✅ 已投产 |
| `SysLcDataApiController` | `huidiandian-lowCode` | 统一数据服务入口 `GET/POST /api/lc/data-service/{code}` | ✅ 已投产 |
| `SysLcComponentController` | `huidiandian-lowCode` | 组件元数据 CRUD | ✅ 已投产 |
| `huidiandian-ai` 三阶段 Pipeline | `huidiandian-ai` | W1 编排 → W2 SQL → W3 Vue 代码生成 | ✅ 已投产 |
| warm-flow 工作流引擎 | `huidiandian-admin` | 8 种流程类型、监听器扩展、SQL 审批人 | ✅ 已投产 |
| Groovy / 动态脚本 | — | 无 | ❌ 不存在 |
| RequestMappingHandlerMapping 动态注册 | — | 无 (前端路由已动态) | ❌ 不存在 |

## 三、总体架构

```
前端: getLcData(code, action, params)
        │
        ▼
统一入口: POST /api/lc/component/execute/{componentCode}/{actionName}
        │
        │  sys_lc_component.backend_type 决定分发
        │
  ┌─────┼─────┬──────────────┐
  ▼     ▼     ▼              ▼
 SQL  Groovy  Java编译    warm-flow
(已有) (新增)  (备选)      (编排)
```

只在 `sys_lc_component` 表新增两个字段即可开启分层能力：

```sql
-- 分层标识
ALTER TABLE sys_lc_component
    ADD COLUMN backend_type VARCHAR(32) DEFAULT 'SQL'
        COMMENT '后端类型: SQL | GROOVY | JAVA | WORKFLOW | NONE';

-- 后端代码（SQL 脚本复用已有 dataService，GROOVY/JAVA 存此处）
ALTER TABLE sys_lc_component
    ADD COLUMN backend_script LONGTEXT DEFAULT NULL
        COMMENT '后端脚本代码 (GROOVY 或 Java 源码)';
```

**向后兼容**：默认值 `SQL`，已有组件无需任何修改。

## 四、分层实现计划

### L1：SQL 配置（已完成，无需开发）

直接复用 `DataServiceExecutionEngine`。前端调用 `getLcData(code, params)` 即可。

- 类型 1 (type=1)：基于模型配置的动态表查询
- 类型 2 (type=2)：自定义 SQL，支持命名参数、自动分页、危险 SQL 拦截

### L2：Groovy 动态脚本引擎（本期实现）

#### 4.1 目标

允许组件上传一段 Groovy 脚本（语法与 Java 99% 兼容），由后端动态加载执行，无需重启服务。

#### 4.2 依赖

```xml
<!-- pom.xml -->
<dependency>
    <groupId>org.apache.groovy</groupId>
    <artifactId>groovy-all</artifactId>
    <version>4.0.22</version>
    <type>pom</type>
</dependency>
```

#### 4.3 核心类设计

##### 4.3.1 统一执行网关 `SysLcComponentApiController`

```java
@RestController
@RequestMapping("/api/lc/component")
public class SysLcComponentApiController {

    @Resource
    private ComponentExecutionDispatcher dispatcher;

    /**
     * 自定义组件统一后端网关
     */
    @PostMapping("/execute/{componentCode}/{actionName}")
    public AjaxResult execute(
            @PathVariable String componentCode,
            @PathVariable String actionName,
            @RequestBody Map<String, Object> params) {
        Object result = dispatcher.dispatch(componentCode, actionName, params);
        return AjaxResult.success(result);
    }
}
```

##### 4.3.2 执行分发器 `ComponentExecutionDispatcher`

根据 `sys_lc_component.backend_type` 分发到不同执行器：

```java
@Component
public class ComponentExecutionDispatcher {

    private final Map<String, ScriptExecutor> executors = new HashMap<>();

    @PostConstruct
    void init() {
        executors.put("GROOVY", new GroovyScriptExecutor());
        executors.put("JAVA",   new JavaCompileExecutor());
        // "SQL" 直接走已有的 DataServiceExecutionEngine，此处不干预
    }

    public Object dispatch(String code, String action, Map<String, Object> params) {
        SysLcComponent component = findComponent(code);
        if ("SQL".equals(component.getBackendType())) {
            return dataServiceEngine.execute(code, params);
        }
        ScriptExecutor executor = executors.get(component.getBackendType());
        if (executor == null) throw new ServiceException("不支持的后端类型");
        return executor.execute(component, action, params);
    }
}
```

##### 4.3.3 Groovy 脚本执行器 `GroovyScriptExecutor`

```java
public class GroovyScriptExecutor implements ScriptExecutor {

    // LRU 缓存，上限 200 个编译类，防止元空间溢出
    private final Map<String, Class<?>> cache =
        Collections.synchronizedMap(new LinkedHashMap<>(200, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Class<?>> eldest) {
                return size() > 200;
            }
        });

    @Override
    public Object execute(SysLcComponent component, String action,
                          Map<String, Object> params) {
        String script = component.getBackendScript();
        if (StringUtils.isEmpty(script)) {
            throw new ServiceException("组件未配置后端脚本");
        }
        String cacheKey = component.getComponentCode() + "_" + component.getVersionNum();

        Class<?> clazz = cache.computeIfAbsent(cacheKey, k -> compile(k, script));
        GroovyObject obj = (GroovyObject) clazz.getDeclaredConstructor().newInstance();

        // 超时控制：30s
        Future<Object> future = Executors.newSingleThreadExecutor()
            .submit(() -> obj.invokeMethod(action, new Object[]{params}));
        try {
            return future.get(30, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            throw new ServiceException("脚本执行超时");
        }
    }

    private Class<?> compile(String key, String script) {
        GroovyClassLoader loader = new GroovyClassLoader();
        try {
            return loader.parseClass(script);
        } catch (Exception e) {
            throw new ServiceException("脚本编译失败", e);
        }
    }
}
```

**关键设计点**：

| 设计项 | 实现 | 原因 |
|--------|------|------|
| **LRU 缓存** | `LinkedHashMap` 200 上限 | 防止数百个脚本撑爆 Metaspace |
| **超时控制** | `Future.get(30s)` | 防止死循环阻塞请求线程 |
| **版本号参与 Key** | `code + versionNum` | 更新组件后旧缓存自动失效 |
| **独立 ClassLoader** | 每次编译新建 `GroovyClassLoader` | 类隔离，允许同名类不同版本共存 |

##### 4.3.4 安全沙箱 `SecureASTCustomizer`（可选增强）

如果安全审计要求严格，可在编译阶段加入：

```java
private CompilerConfiguration buildSecureConfig() {
    SecureASTCustomizer secure = new SecureASTCustomizer();
    secure.setImportsBlacklist(List.of(
        "java.lang.System",
        "java.lang.Runtime",
        "java.lang.ProcessBuilder"
    ));
    secure.setStaticStarImportsWhitelist(List.of(
        "com.huidiandian.common.utils.SpringUtils"
    ));
    CompilerConfiguration config = new CompilerConfiguration();
    config.addCompilationCustomizers(secure);
    return config;
}
```

> 注：此部分可在第一期仅做黑名单拦截，第二期再完善白名单。

#### 4.4 前端组件编辑页改造

在页面编辑器中，当组件选择 `backend_type = GROOVY` 时，增加一个"后端脚本"编辑 Tab：

1. 代码编辑器（Monaco Editor）展示和编辑 Groovy 代码
2. 提供"测试运行"按钮，调用 `/api/lc/component/test` 进行沙箱测试
3. 保存时写入 `sys_lc_component.backend_script`

#### 4.5 Groovy 脚本编写规范

```groovy
/**
 * 组件名称: PaymentButton
 * 组件编码: cmp_payment_button
 *
 * 可用的 Spring Bean:
 *   SpringUtils.getBean(ClassName.class)  获取任意 Bean
 *   SpringUtils.getBean("beanName")        按名称获取
 *
 * 方法签名约定:
 *   每个对外暴露的方法都接收 (Map<String, Object> params)
 *   返回 Object (建议返回 Map)
 */
class PaymentButtonScript {

    /**
     * 支付下单 (对应前端 getLcData('cmp_payment_button', 'createOrder', params))
     */
    Object createOrder(Map<String, Object> params) {
        String bizId = (String) params.get("businessId");
        Double amount = Double.valueOf(params.get("amount").toString());

        JdbcTemplate jdbc = SpringUtils.getBean(JdbcTemplate.class);
        jdbc.update("INSERT INTO lc_payment_log (business_id, amount, status) VALUES (?, ?, '0')",
            bizId, amount);

        // 调用外部 API
        String qrUrl = callPaymentGateway(bizId, amount);

        return [status: "ok", qrCode: qrUrl];
    }

    private String callPaymentGateway(String bizId, Double amount) {
        // 实际调用支付 SDK ...
        return "https://pay.example.com/qr/" + bizId;
    }
}
```

### L3：纯 Java 编译执行器（备选）

如果团队对 Groovy 有顾虑（GString 陷阱、额外依赖），可启用纯 JDK 编译方案：

```java
public class JavaCompileExecutor implements ScriptExecutor {

    @Override
    public Object execute(SysLcComponent component, String action,
                          Map<String, Object> params) {
        String sourceCode = component.getBackendScript();
        // 1. 写临时 .java 文件
        // 2. javax.tools.JavaCompiler 编译
        // 3. URLClassLoader 加载
        // 4. 反射调用方法
    }
}
```

零额外依赖，JDK 自带 `javax.tools.JavaCompiler`，但无闭包/DSL 能力。

### L4：warm-flow 工作流编排（远期）

当组件后端逻辑涉及**多步骤状态流转 + 审批**时，不写 Groovy，直接配置 warm-flow 流程：

1. 在 `sys_lc_component.backend_type = 'WORKFLOW'` 时，关联 warm-flow 的流程定义 ID
2. 统一网关将请求转发到 warm-flow 的任务启动 API
3. 流程节点的自定义 SQL、监听器扩展处理业务逻辑
4. 最终结果回调到前端组件

## 五、AI 辅助生成（差异化优势）

`huidiandian-ai` 模块已有的三阶段 Pipeline 可扩展为 **四阶段**：

```
W1 组件编排 → W2 SQL 生成 → W2.5 Groovy 脚本生成 → W3 Vue 代码生成
                                     ↑ 本期扩展
```

Prompt 模板：

```
你是一个 Java 后端开发专家。根据以下需求生成 Groovy 脚本：

需求：{user_input}
组件编码：{componentCode}
可用的 Spring Bean 列表：{availableBeans}

要求：
1. 类名为 {ComponentName}Script
2. 每个方法签名: Object methodName(Map<String, Object> params)
3. 通过 SpringUtils.getBean() 获取 Bean
4. 禁止使用 System、Runtime、ProcessBuilder
5. 返回 Map 格式

输出完整 Groovy 代码：
```

## 六、实施优先级与估时

| 阶段 | 内容 | 估时 | 优先级 |
|------|------|------|--------|
| Phase 0 | `sys_lc_component` 表结构变更 | 0.5h | P0 前置 |
| Phase 1 | `ComponentExecutionDispatcher` 分发器 | 1h | P0 |
| Phase 2 | `GroovyScriptExecutor` (含 LRU 缓存 + 超时) | 2h | P0 |
| Phase 3 | `SysLcComponentApiController` 统一网关 | 0.5h | P0 |
| Phase 4 | 安全沙箱 `SecureASTCustomizer` | 1h | P1 |
| Phase 5 | 前端组件编辑页"后端脚本"Tab | 3h | P1 |
| Phase 6 | 前端"测试运行"功能 | 2h | P1 |
| Phase 7 | AI Pipeline 扩展 (W2.5 Groovy 生成) | 2h | P2 |
| Phase 8 | `JavaCompileExecutor` 备选方案 | 1.5h | P3 |
| Phase 9 | warm-flow 编排集成 | 4h | P3 |

## 七、风险与对策

| 风险 | 等级 | 对策 |
|------|------|------|
| Groovy 脚本死循环 | 高 | `Future.get(30s)` 超时 + `cancel(true)` |
| 脚本 Metaspace 溢出 | 中 | LRU 200 上限 + 独立 ClassLoader |
| GString 类型陷阱 | 低 | 文档明确要求使用 `String` 而非 `GString`，或改用纯 Java 编译方案 |
| 脚本中调用 System.exit | 高 | `SecureASTCustomizer` 黑名单 + (远期) 子进程隔离 |
| 脚本访问敏感文件/网络 | 中 | 沙箱白名单 + 代码审查 |
