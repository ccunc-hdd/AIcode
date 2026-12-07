# Java 项目规范

> yubao 自动加载。**调度规则 + 团队选型**。Java 通用语法 / 命名 / 框架用法
> **不下放 静态分析工具 / IDE / 训练数据**——agent 自行处理。

## 版本（团队选型）

- **新项目**：Java 17 LTS（最稳 / 工具链全）
- **激进项目**：Java 21 LTS（虚拟线程 / Scoped Values）
- 老项目沿用现状；不要混版本
- 工具链：Maven `<source>17</source>` / Gradle `JavaVersion.VERSION_17`

## 分层（业务约束）

- **业务层**（Service）：核心业务规则，事务边界在这里
- **数据访问层**（DAO / Repository）：只做数据访问，不写业务判断
- **入口层**（Controller）：参数校验 + 调用 Service + 返回响应
- **禁止**：Controller 调 DAO；Service 不感知 HTTP 框架

## 注释（业务约束）

**新建类**（**仅新建**——**已存在的类不修改类注释**，包括 `@date` 保持创建日期）：

```java
/**
 * <一句话类功能描述>
 * @author zhuzc
 * @date yyyy-MM-dd
 */
public class Xxx { }
```

**新建 public 方法**（**已存在的方法不修改方法注释**，除非业务语义变化）：

```java
/**
 * <一句话方法功能描述>
 * @param <name> <说明>
 * @return <响应说明>
 */
public Xxx method(...) { }
```

**核心约束**：
- **类注释是"创建时"的**：`@date` 记创建日期，**不是最后修改日期**——每次修改类**不更新**类注释
- **方法注释是"创建时"的**：后续修改方法**不更新**注释（除非业务含义变了）
- **不写 HTML 标签**（`<p>` / `<br>`）——只写纯文字 javadoc 段落
- **行内注释解释 why 而非 what**

## 工具链命令（agent 不知道）

```bash
mvn test                              # 单元测试
mvn verify -Pintegration             # 集成测试（IT 后缀）
mvn compile                           # 编译
mvn package -DskipTests               # 打包
mvn dependency:tree                   # 依赖树
```

> Gradle：`./gradlew test/build/dependencies` 替换

## yubao test 映射

```bash
yubao test                  # 等价 mvn test
yubao test --integration    # 等价 mvn verify -Pintegration
yubao test --coverage       # 等价 mvn verify -Pcoverage
```

## TDD 流程

- 单元测试：JUnit 5 + Mockito（`@ExtendWith(MockitoExtension.class)`）
- 命名：单元 `XxxServiceTest` / 集成 `XxxIT`（maven-failsafe 约定）
- 测试不相互依赖；必须可重复执行
- 修复 Bug 必加回归测试；不删测试规避失败
- 调 `superpowers:test-driven-development` 后**必须**跑 `yubao skill invoked`

## 异常 / 错误处理

- 业务异常自定义 `BusinessException extends RuntimeException`，带错误码 + 国际化 key
- 全局异常处理器（`@ControllerAdvice`）统一兜底
- **不吞异常**：catch 后必须 rethrow / 显式处理 / 注释说明为何静默

## 通用规范下放（agent 自行处理）

下列规范**不写进 yubao 模板**——agent 在训练数据 / 静态分析工具 / IDE 中可查：

- 命名规范（UpperCamelCase / lowerCamelCase）→ 静态分析工具
- 注释格式细节（行长 / 空行 / 标签顺序）→ 静态分析工具 / spotless
- 包结构命名（feature 分 vs layer 分）→ 项目规约
- Optional / Stream / null 检查 / Lombok 用法 → JDK 文档 / IDE 提示
- 集合初始化 / BigDecimal / 字符串拼接性能 → 训练数据 + spotbugs
- 通用并发 / 锁 / 线程池 → 训练数据 + spotbugs
- 实战陷阱（N+1 查询 / 集合并发修改 ConcurrentModificationException / 自动拆箱 NPE / 包装类型 null 拆箱） → 训练数据 + 静态分析工具 + spotbugs
