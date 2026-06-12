package com.huidiandian.framework.filter;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

/**
 * warm-flow-ui 静态资源本地优先过滤器
 * 在 DispatcherServlet 之前拦截静态资源请求，优先从本地文件系统加载
 * 本地文件不存在时放行给 warm-flow 插件自身的资源处理器兜底
 */
public class WarmFlowStaticResourceFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(WarmFlowStaticResourceFilter.class);
    private static final String WARM_FLOW_URI_PREFIX = "/warm-flow-ui/";
    private static final String COMMON_WARM_FLOW_URI_PREFIX = "/common/warm-flow-ui/";
    private static final String HTML_MIME = "text/html;charset=UTF-8";

    /** 相对于工作目录的本地静态资源路径 */
    private File baseDir;

    @Override
    public void init(FilterConfig filterConfig) {
        baseDir = new File("huidiandian-admin/src/main/resources/static/warm-flow-ui/");
        log.info("WarmFlowStaticResourceFilter 初始化完成, 本地资源目录: {}, 是否存在: {}",
                baseDir.getAbsolutePath(), baseDir.exists());
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        String requestURI = httpRequest.getRequestURI();

        // 提取相对路径
        String relativePath = null;
        if (requestURI.contains(WARM_FLOW_URI_PREFIX)) {
            relativePath = requestURI.substring(
                    requestURI.indexOf(WARM_FLOW_URI_PREFIX) + WARM_FLOW_URI_PREFIX.length());
        } else if (requestURI.contains(COMMON_WARM_FLOW_URI_PREFIX)) {
            relativePath = requestURI.substring(
                    requestURI.indexOf(COMMON_WARM_FLOW_URI_PREFIX) + COMMON_WARM_FLOW_URI_PREFIX.length());
        }

        if (relativePath == null || relativePath.isEmpty() || relativePath.contains("..")) {
            // 路径不安全或无法提取，继续 Filter 链
            chain.doFilter(request, response);
            return;
        }

        // 尝试从本地文件系统加载
        File localFile = new File(baseDir, relativePath);
        if (localFile.exists() && localFile.isFile()) {
            // 设置正确的 Content-Type
            String mimeType = Files.probeContentType(localFile.toPath());
            if (mimeType == null) {
                // probeContentType 可能返回 null（如无扩展名文件）
                String fileName = localFile.getName().toLowerCase();
                if (fileName.endsWith(".js")) {
                    mimeType = "application/javascript";
                } else if (fileName.endsWith(".css")) {
                    mimeType = "text/css";
                } else if (fileName.endsWith(".html") || fileName.endsWith(".htm")) {
                    mimeType = HTML_MIME;
                } else if (fileName.endsWith(".json")) {
                    mimeType = "application/json";
                } else if (fileName.endsWith(".png")) {
                    mimeType = "image/png";
                } else if (fileName.endsWith(".jpg") || fileName.endsWith(".jpeg")) {
                    mimeType = "image/jpeg";
                } else if (fileName.endsWith(".gif")) {
                    mimeType = "image/gif";
                } else if (fileName.endsWith(".svg")) {
                    mimeType = "image/svg+xml";
                } else if (fileName.endsWith(".ico")) {
                    mimeType = "image/x-icon";
                } else if (fileName.endsWith(".woff2")) {
                    mimeType = "font/woff2";
                } else if (fileName.endsWith(".woff")) {
                    mimeType = "font/woff";
                } else if (fileName.endsWith(".ttf")) {
                    mimeType = "font/ttf";
                } else {
                    mimeType = "application/octet-stream";
                }
            } else if (mimeType.equals("text/html")) {
                mimeType = HTML_MIME;
            }
            httpResponse.setContentType(mimeType);
            httpResponse.setContentLengthLong(localFile.length());
            Files.copy(localFile.toPath(), httpResponse.getOutputStream());
            httpResponse.getOutputStream().flush();
            log.debug("warm-flow-ui 本地资源: {} -> {}", relativePath, mimeType);
            return;
        }

        // 本地不存在，放行给 warm-flow 兜底
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
    }
}
