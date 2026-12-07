package com.huidiandian.lowcode.engine;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.lowcode.domain.SysLcComponent;
import groovy.lang.GroovyClassLoader;
import groovy.lang.GroovyObject;
import org.codehaus.groovy.control.CompilerConfiguration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.AutowireCapableBeanFactory;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;

import jakarta.annotation.Resource;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.*;

/**
 * 自定义组件 Groovy 脚本安全执行器
 * 实现了基于脚本 MD5 缓存双重比对机制（防 Metaspace 溢出）、Spring Bean 自动装配和超时/死循环熔断
 * 遵守《阿里巴巴 Java 开发手册》规范
 * 
 * @author Antigravity
 */
@Component
public class GroovyScriptExecutor {

    private static final Logger log = LoggerFactory.getLogger(GroovyScriptExecutor.class);

    // 核心编译 Class 缓存
    private final Map<String, Class<?>> classCache = new ConcurrentHashMap<>();
    // 脚本 MD5 校验和缓存，用于判断内容是否改变
    private final Map<String, String> md5Cache = new ConcurrentHashMap<>();
    // 与 Class 配套的 ClassLoader 必须存活，过早 close 会导致实例化失败
    private final Map<String, GroovyClassLoader> loaderCache = new ConcurrentHashMap<>();

    @Autowired
    private AutowireCapableBeanFactory beanFactory;

    @Resource(name = "componentScriptExecutorPool")
    private ThreadPoolTaskExecutor executorPool;

    @Resource(name = "groovySandboxCompilerConfig")
    private CompilerConfiguration compilerConfig;

    /**
     * 安全执行自定义组件的 Groovy 后端脚本方法
     * 
     * @param component 组件信息
     * @param action    执行动作名称
     * @param params    前端透传参数
     * @return 执行返回值
     */
    public Object execute(SysLcComponent component, String action, Map<String, Object> params) {
        String script = component.getBackendScript();
        if (!StringUtils.hasText(script)) {
            throw new ServiceException("组件 [" + component.getComponentCode() + "] 未配置后端脚本");
        }

        // 前置安全静态扫描防逃逸检查，防范利用全限定名绕过 AST 限制执行恶意指令
        preCheckScript(script);

        String componentCode = component.getComponentCode();
        // 计算当前脚本内容的 MD5
        String currentMd5 = DigestUtils.md5DigestAsHex(script.getBytes(StandardCharsets.UTF_8));
        String cachedMd5 = md5Cache.get(componentCode);

        // 如果脚本发生变更，或者缓存不存在，重新编译类并更新缓存
        if (cachedMd5 == null || !cachedMd5.equals(currentMd5)) {
            synchronized (classCache) {
                // 双重检查锁
                cachedMd5 = md5Cache.get(componentCode);
                if (cachedMd5 == null || !cachedMd5.equals(currentMd5)) {
                    log.info("组件 [{}] 脚本内容更新，触发动态重新编译...", componentCode);
                    Class<?> compiledClass = compile(componentCode, script);
                    classCache.put(componentCode, compiledClass);
                    md5Cache.put(componentCode, currentMd5);
                }
            }
        }

        Class<?> clazz = classCache.get(componentCode);
        if (clazz == null) {
            throw new ServiceException("组件脚本编译类异常");
        }

        // 实例化对象并注入 Spring 依赖
        final GroovyObject groovyObj;
        try {
            groovyObj = (GroovyObject) clazz.getDeclaredConstructor().newInstance();
            // 依赖注入：自动解析装配 @Autowired / @Resource 属性
            beanFactory.autowireBean(groovyObj);
        } catch (Exception e) {
            Throwable root = e;
            while (root.getCause() != null && root.getCause() != root) {
                root = root.getCause();
            }
            log.error("实例化组件脚本对象异常", e);
            String detail = root.getMessage() != null ? root.getMessage() : root.getClass().getName();
            throw new ServiceException("实例化组件脚本失败: " + detail);
        }

        // 将任务提交到全局专用线程池，进行超时和死循环熔断限制
        Future<Object> future = executorPool.submit(() -> {
            try {
                return groovyObj.invokeMethod(action, new Object[]{params});
            } catch (Exception e) {
                log.error("Groovy 脚本内部逻辑执行异常", e);
                throw new ServiceException(e.getMessage());
            }
        });

        try {
            // 超时时间强制限制为 30 秒，防挂死
            return future.get(30, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            // 发送中断标志。结合 ThreadInterrupt AST Customizer，能够彻底中断 while(true) 等死循环
            future.cancel(true);
            log.error("组件 [{}] 执行动作 [{}] 发生 30s 超时并已被安全熔断中断", componentCode, action);
            throw new ServiceException("脚本执行超时已被熔断中止");
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            throw new ServiceException("脚本逻辑执行失败: " + (cause != null ? cause.getMessage() : e.getMessage()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServiceException("脚本执行被系统中断");
        }
    }

    /**
     * 在沙箱编译配置下动态编译 Groovy 脚本。
     * 注意：定义该类的 GroovyClassLoader 必须与 Class 一并缓存并保持存活，
     * 不可在 parseClass 后立即 close，否则实例化阶段会失败且异常 message 常为 null。
     */
    private Class<?> compile(String componentCode, String script) {
        GroovyClassLoader previous = loaderCache.remove(componentCode);
        if (previous != null) {
            try {
                previous.close();
            } catch (IOException e) {
                log.warn("关闭组件 [{}] 旧 GroovyClassLoader 异常: {}", componentCode, e.getMessage());
            }
        }

        // 每次编译采用独立的 ClassLoader 保证类隔离，只持有 compilerConfig 白名单和中断控制配置
        GroovyClassLoader loader = new GroovyClassLoader(Thread.currentThread().getContextClassLoader(), compilerConfig);
        try {
            Class<?> compiled = loader.parseClass(script, componentCode + "Script.groovy");
            loaderCache.put(componentCode, loader);
            return compiled;
        } catch (Exception e) {
            try {
                loader.close();
            } catch (IOException closeEx) {
                log.warn("编译失败后关闭 GroovyClassLoader 异常: {}", closeEx.getMessage());
            }
            log.error("组件 [{}] 脚本编译失败", componentCode, e);
            throw new ServiceException("脚本编译失败: " + e.getMessage());
        }
    }

    /**
     * 静态源码检测：在编译运行前对脚本源码进行敏感词防逃逸检查
     */
    private void preCheckScript(String script) {
        if (!StringUtils.hasText(script)) {
            return;
        }
        // 移除块注释和单行注释，防止攻击者通过注释混淆绕过检测
        String cleanScript = script.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//.*", "");
        
        // 定义高危恶意执行与反射关键字黑名单
        String[] dangerKeywords = {
            "System.", "Runtime", "ProcessBuilder", "Class.forName", "ClassLoader",
            "java.lang.reflect", ".getClass(", "Class.class", "shell", "eval", "GroovyShell"
        };
        
        for (String keyword : dangerKeywords) {
            if (cleanScript.contains(keyword)) {
                log.warn("检测到恶意逃逸关键字 [{}]，已被安全沙箱强行阻断！", keyword);
                throw new ServiceException("组件脚本包含非法危险指令 [" + keyword + "]，已被安全沙箱拦截！");
            }
        }
    }
}
