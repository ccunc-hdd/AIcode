package com.huidiandian.framework.filter;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;
import java.nio.file.Files;

/**
 * warm-flow-ui 静态资源过滤器。
 * 在 DispatcherServlet 之前拦截请求，避免 warm-flow 插件（已排除 vue3-ui 资源包）返回 404/500。
 * 加载顺序：开发目录本地文件 → classpath:/static/warm-flow-ui/（生产 JAR）。
 */
public class WarmFlowStaticResourceFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(WarmFlowStaticResourceFilter.class);
    private static final String WARM_FLOW_URI_PREFIX = "/warm-flow-ui/";
    private static final String COMMON_WARM_FLOW_URI_PREFIX = "/common/warm-flow-ui/";
    private static final String PROD_API_WARM_FLOW_URI_PREFIX = "/prod-api/warm-flow-ui/";
    private static final String CLASSPATH_STATIC_PREFIX = "static/warm-flow-ui/";
    private static final String HTML_MIME = "text/html;charset=UTF-8";

    /** 相对于工作目录的开发态静态资源路径（热更新优先） */
    private File baseDir;

    @Override
    public void init(FilterConfig filterConfig) {
        baseDir = new File("huidiandian-admin/src/main/resources/static/warm-flow-ui/");
        log.info("WarmFlowStaticResourceFilter 初始化完成, 开发目录: {}, 是否存在: {}",
                baseDir.getAbsolutePath(), baseDir.exists());
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        String relativePath = extractRelativePath(httpRequest.getRequestURI());

        if (relativePath == null) {
            chain.doFilter(request, response);
            return;
        }

        File localFile = new File(baseDir, relativePath);
        if (localFile.exists() && localFile.isFile()) {
            serveFile(httpResponse, localFile, relativePath);
            return;
        }

        if (serveClasspathResource(httpResponse, relativePath)) {
            return;
        }

        chain.doFilter(request, response);
    }

    private String extractRelativePath(String requestURI) {
        String prefix = null;
        if (requestURI.contains(WARM_FLOW_URI_PREFIX)) {
            prefix = WARM_FLOW_URI_PREFIX;
        } else if (requestURI.contains(COMMON_WARM_FLOW_URI_PREFIX)) {
            prefix = COMMON_WARM_FLOW_URI_PREFIX;
        } else if (requestURI.contains(PROD_API_WARM_FLOW_URI_PREFIX)) {
            prefix = PROD_API_WARM_FLOW_URI_PREFIX;
        }
        if (prefix == null) {
            return null;
        }
        String relativePath = requestURI.substring(requestURI.indexOf(prefix) + prefix.length());
        if (relativePath.isEmpty() || relativePath.contains("..")) {
            return null;
        }
        return relativePath;
    }

    private void serveFile(HttpServletResponse httpResponse, File localFile, String relativePath)
            throws IOException {
        httpResponse.setContentType(resolveMimeType(relativePath, Files.probeContentType(localFile.toPath())));
        httpResponse.setContentLengthLong(localFile.length());
        Files.copy(localFile.toPath(), httpResponse.getOutputStream());
        httpResponse.getOutputStream().flush();
        log.debug("warm-flow-ui 开发目录资源: {}", relativePath);
    }

    private boolean serveClasspathResource(HttpServletResponse httpResponse, String relativePath)
            throws IOException {
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        String classpathLocation = CLASSPATH_STATIC_PREFIX + relativePath;
        URL resourceUrl = classLoader.getResource(classpathLocation);
        if (resourceUrl == null) {
            return false;
        }
        URLConnection connection = resourceUrl.openConnection();
        httpResponse.setContentType(resolveMimeType(relativePath, connection.getContentType()));
        long contentLength = connection.getContentLengthLong();
        if (contentLength >= 0) {
            httpResponse.setContentLengthLong(contentLength);
        }
        try (InputStream inputStream = connection.getInputStream()) {
            inputStream.transferTo(httpResponse.getOutputStream());
        }
        httpResponse.getOutputStream().flush();
        log.debug("warm-flow-ui classpath 资源: {}", relativePath);
        return true;
    }

    private String resolveMimeType(String relativePath, String detectedMimeType) {
        if (detectedMimeType != null && !detectedMimeType.isBlank() && !"content/unknown".equals(detectedMimeType)) {
            return "text/html".equals(detectedMimeType) ? HTML_MIME : detectedMimeType;
        }
        String fileName = relativePath.toLowerCase();
        if (fileName.endsWith(".js")) {
            return "application/javascript";
        }
        if (fileName.endsWith(".css")) {
            return "text/css";
        }
        if (fileName.endsWith(".html") || fileName.endsWith(".htm")) {
            return HTML_MIME;
        }
        if (fileName.endsWith(".json")) {
            return "application/json";
        }
        if (fileName.endsWith(".png")) {
            return "image/png";
        }
        if (fileName.endsWith(".jpg") || fileName.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (fileName.endsWith(".gif")) {
            return "image/gif";
        }
        if (fileName.endsWith(".svg")) {
            return "image/svg+xml";
        }
        if (fileName.endsWith(".ico")) {
            return "image/x-icon";
        }
        if (fileName.endsWith(".woff2")) {
            return "font/woff2";
        }
        if (fileName.endsWith(".woff")) {
            return "font/woff";
        }
        if (fileName.endsWith(".ttf")) {
            return "font/ttf";
        }
        return "application/octet-stream";
    }

    @Override
    public void destroy() {
    }
}
