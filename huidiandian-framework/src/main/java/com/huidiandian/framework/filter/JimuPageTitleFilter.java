package com.huidiandian.framework.filter;

import com.alibaba.fastjson2.JSONObject;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/**
 * 积木报表 / BI 页面定制与应用上下文注入过滤器。
 *
 * <p>积木报表页面（/jmreport/**）、BI 页面（/drag/**、/jimubi/**）的页签标题、favicon 由引擎模板写死，
 * 这里统一拦截页面 HTML 响应：设计页替换页签标题并锁定标题防止页面脚本再次改写，
 * 设计、预览页统一清空 favicon（浏览器才不会回退请求 /favicon.ico）。</p>
 *
 * <p>同时把当前应用标识注入页面：设计器/预览 iframe 内的 XHR、fetch 会自动携带 X-App-Id，
 * 页内跳转、window.open、表单提交打开的报表链接会自动补 appId，保证设计、预览、导出链路
 * 始终绑定打开页面对应的应用库。注入按页面 URL 与 Referer 判定，不使用浏览器级 Cookie，
 * 避免同一浏览器并行打开多个子应用时相互串库。</p>
 */
public class JimuPageTitleFilter implements Filter {

    /** 报表设计页面页签标题 */
    private static final String REPORT_TITLE = "报表设计";

    /** BI 大屏设计页面页签标题 */
    private static final String BI_TITLE = "大屏设计";

    /** 积木引擎页签图标：替换为空图标，避免浏览器回退请求站点 /favicon.ico */
    private static final String EMPTY_ICON_LINK = "<link rel=\"icon\" href=\"data:,\">";

    private static final Pattern TITLE_PATTERN =
            Pattern.compile("<title\\b[^>]*>.*?</title>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private static final Pattern ICON_LINK_PATTERN =
            Pattern.compile("<link\\b[^>]*\\brel\\s*=\\s*[\"'](?:shortcut\\s+)?icon[\"'][^>]*>",
                    Pattern.CASE_INSENSITIVE);

    /** 应用标识白名单，防止注入到页面脚本 */
    private static final Pattern APP_ID_PATTERN = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    private static final String JMREPORT_PREFIX = "/jmreport/";

    /** 报表预览路径前缀 */
    private static final String REPORT_VIEW_PREFIX = "/jmreport/view/";

    private static final String DRAG_PREFIX = "/drag/";

    /** 大屏分享预览路径前缀 */
    private static final String BI_SHARE_VIEW_PREFIX = "/drag/share/view/";

    private static final String JIMUBI_PREFIX = "/jimubi/";

    private static final String PAGE_TYPE_PARAM = "pageType";

    private static final String VIEW_PAGE_TYPE = "view";

    private static final String COMMON_PREFIX = "/common";

    private static final String PROD_API_PREFIX = "/prod-api";

    private static final String APP_ID_COOKIE = "HD-APP-ID";

    private static final String MAIN_APP_ID = "_MAIN_";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (!(request instanceof HttpServletRequest httpRequest) || !(response instanceof HttpServletResponse)) {
            chain.doFilter(request, response);
            return;
        }
        String path = resolvePath(httpRequest);
        boolean jimuPage = isHtmlPageRequest(httpRequest, path);
        String title = jimuPage ? resolveTitle(httpRequest, path) : null;
        String appId = resolveReportAppId(httpRequest, path);
        boolean dragPageQuery = isDragPageQuery(path);
        if (!jimuPage && appId == null && !dragPageQuery) {
            chain.doFilter(request, response);
            return;
        }

        ContentCachingResponseWrapper wrapper = new ContentCachingResponseWrapper((HttpServletResponse) response);
        try {
            chain.doFilter(request, wrapper);
            String contentType = wrapper.getContentType();
            if (contentType != null && contentType.toLowerCase().contains("text/html")) {
                Charset charset = resolveCharset(contentType);
                String html = new String(wrapper.getContentAsByteArray(), charset);
                String rewritten = rewriteHtml(html, title, appId, jimuPage);
                if (!rewritten.equals(html)) {
                    wrapper.resetBuffer();
                    wrapper.getOutputStream().write(rewritten.getBytes(charset));
                }
            } else if (dragPageQuery && contentType != null
                    && contentType.toLowerCase().contains("application/json")) {
                String json = new String(wrapper.getContentAsByteArray(), StandardCharsets.UTF_8);
                String rewritten = rewriteEmptyDragPage(json, appId);
                if (!rewritten.equals(json)) {
                    wrapper.resetBuffer();
                    wrapper.getOutputStream().write(rewritten.getBytes(StandardCharsets.UTF_8));
                }
            }
        } finally {
            wrapper.copyBodyToResponse();
        }
    }

    /**
     * 判断请求是否为浏览器打开的积木页面请求（仅此类请求才改写 HTML）。
     */
    private boolean isHtmlPageRequest(HttpServletRequest request, String path) {
        if (!"GET".equalsIgnoreCase(request.getMethod()) || path == null || !isJimuPage(path)) {
            return false;
        }
        String accept = request.getHeader("Accept");
        return accept != null && accept.contains("text/html");
    }

    /**
     * 返回设计页页签标题；预览页保持引擎自身标题，仅清空页签图标。
     */
    private String resolveTitle(HttpServletRequest request, String path) {
        if (path.startsWith(JMREPORT_PREFIX)) {
            return path.startsWith(REPORT_VIEW_PREFIX) ? null : REPORT_TITLE;
        }
        if (path.startsWith(DRAG_PREFIX) || path.startsWith(JIMUBI_PREFIX)) {
            return isBiPreview(request, path) ? null : BI_TITLE;
        }
        return null;
    }

    /**
     * 大屏预览：分享预览路径，或带 pageType=view 参数打开的大屏页面。
     */
    private boolean isBiPreview(HttpServletRequest request, String path) {
        return path.startsWith(BI_SHARE_VIEW_PREFIX)
                || VIEW_PAGE_TYPE.equalsIgnoreCase(request.getParameter(PAGE_TYPE_PARAM));
    }

    /**
     * 解析报表页面所属应用：URL 的 appId 参数优先，其次取同源 Referer，最后取应用上下文 Cookie。
     */
    private String resolveReportAppId(HttpServletRequest request, String path) {
        if (path == null || !isJimuPage(path)) {
            return null;
        }
        String requestedAppId = request.getParameter("appId");
        if (MAIN_APP_ID.equals(requestedAppId)) {
            return null;
        }
        String appId = request.getHeader("X-App-Id");
        if (!isValidAppId(appId)) {
            appId = requestedAppId;
        }
        if (!isValidAppId(appId)) {
            appId = extractAppIdFromUrl(request.getHeader("Referer"));
        }
        if (!isValidAppId(appId)) {
            appId = readAppIdCookie(request);
        }
        return isValidAppId(appId) ? appId : null;
    }

    private boolean isDragPageQuery(String path) {
        return "/drag/page/queryById".equals(path) || "/drag/page/queryPageById".equals(path);
    }

    private String rewriteEmptyDragPage(String json, String appId) {
        try {
            JSONObject body = JSONObject.parseObject(json);
            if (body == null || !Boolean.TRUE.equals(body.getBoolean("success"))
                    || !body.containsKey("result") || body.get("result") != null) {
                return json;
            }
            body.put("success", false);
            body.put("code", 404);
            body.put("message", "未找到该大屏或无权访问（应用：" + (appId == null ? "默认应用" : appId) + "）");
            return body.toJSONString();
        } catch (Exception ignored) {
            return json;
        }
    }

    private boolean isJimuPage(String path) {
        return path.startsWith(JMREPORT_PREFIX) || path.startsWith(DRAG_PREFIX) || path.startsWith(JIMUBI_PREFIX);
    }

    private boolean isValidAppId(String appId) {
        return appId != null && !MAIN_APP_ID.equals(appId) && APP_ID_PATTERN.matcher(appId).matches();
    }

    private String readAppIdCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (APP_ID_COOKIE.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private String extractAppIdFromUrl(String url) {
        if (url == null || url.isEmpty()) {
            return null;
        }
        int start = url.indexOf("appId=");
        if (start < 0) {
            return null;
        }
        String sub = url.substring(start + "appId=".length());
        int end = sub.indexOf('&');
        if (end >= 0) {
            sub = sub.substring(0, end);
        }
        end = sub.indexOf('#');
        return end >= 0 ? sub.substring(0, end) : sub;
    }

    /**
     * 去除 contextPath 及部署前缀，得到引擎内部路径；静态资源（末段带扩展名）返回 null。
     */
    private String resolvePath(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath)) {
            uri = uri.substring(contextPath.length());
        }
        if (uri.startsWith(COMMON_PREFIX + "/")) {
            uri = uri.substring(COMMON_PREFIX.length());
        } else if (uri.startsWith(PROD_API_PREFIX + "/")) {
            uri = uri.substring(PROD_API_PREFIX.length());
        }
        if (uri.lastIndexOf('/') < 0) {
            return null;
        }
        String lastSegment = uri.substring(uri.lastIndexOf('/') + 1);
        return lastSegment.contains(".") ? null : uri;
    }

    private Charset resolveCharset(String contentType) {
        int index = contentType.toLowerCase().indexOf("charset=");
        if (index >= 0) {
            String charset = contentType.substring(index + "charset=".length()).trim();
            int semicolon = charset.indexOf(';');
            if (semicolon >= 0) {
                charset = charset.substring(0, semicolon);
            }
            try {
                return Charset.forName(charset);
            } catch (Exception ignored) {
                // 非法字符集时回退 UTF-8
            }
        }
        return StandardCharsets.UTF_8;
    }

    private String rewriteHtml(String html, String title, String appId, boolean jimuPage) {
        String result = html;
        if (jimuPage) {
            if (title != null) {
                result = TITLE_PATTERN.matcher(result).replaceAll("<title>" + title + "</title>");
            }
            // 已有图标链接则替换，没有（如报表预览页）则补一个，避免浏览器回退请求 /favicon.ico
            if (ICON_LINK_PATTERN.matcher(result).find()) {
                result = ICON_LINK_PATTERN.matcher(result).replaceAll(EMPTY_ICON_LINK);
            } else {
                result = injectIntoHead(result, EMPTY_ICON_LINK);
            }
        }
        if (title == null && appId == null) {
            return result;
        }
        String script = buildPageScript(title, appId);
        return injectIntoHead(result, script);
    }

    /**
     * 把片段插入 &lt;head&gt; 起始标签之后；无 head 时退化为插入 &lt;/head&gt; 之前或文档末尾。
     */
    private String injectIntoHead(String html, String snippet) {
        int headStart = indexOfHeadStart(html);
        if (headStart >= 0) {
            return html.substring(0, headStart) + snippet + html.substring(headStart);
        }
        int headEnd = html.indexOf("</head>");
        if (headEnd >= 0) {
            return html.substring(0, headEnd) + snippet + html.substring(headEnd);
        }
        return html + snippet;
    }

    /**
     * 定位 <head ...> 结束位置，脚本紧跟其后注入，确保早于引擎业务脚本执行。
     */
    private int indexOfHeadStart(String html) {
        int start = html.indexOf("<head");
        if (start < 0) {
            return -1;
        }
        int close = html.indexOf('>', start);
        return close < 0 ? -1 : close + 1;
    }

    private String buildPageScript(String title, String appId) {
        StringBuilder script = new StringBuilder("<script>(function(){");
        if (title != null) {
            script.append("var t='").append(title).append("';document.title=t;")
                    .append("try{Object.defineProperty(document,'title',{configurable:true,get:function(){return t},set:function(){}})}catch(e){}");
        }
        if (appId != null) {
            script.append(APP_CONTEXT_SCRIPT.replace("__HDD_APP_ID__", appId));
        }
        return script.append("})();</script>").toString();
    }

    /**
     * 应用上下文脚本：页内请求自动带 X-App-Id，报表跳转与导出链路自动补 appId。
     */
    private static final String APP_CONTEXT_SCRIPT = String.join("",
            "var A='__HDD_APP_ID__';",
            "function err(u,b){try{var s=String(u||'');if(s.indexOf('/drag/page/queryById')<0&&s.indexOf('/drag/page/queryPageById')<0)return;",
            "if(!b||Number(b.code)!==404)return;var d=document.getElementById('hdd-drag-error');",
            "if(!d){d=document.createElement('div');d.id='hdd-drag-error';d.style.cssText='position:fixed;inset:0;z-index:99999;display:flex;align-items:center;justify-content:center;background:#1d1f26;color:#fff;font:16px/1.6 sans-serif;padding:24px;text-align:center';document.body.appendChild(d)}",
            "d.textContent=b.message||('未找到该大屏或无权访问（应用：'+A+'）');}catch(e){}}",
            "function add(u){try{var s=String(u||'');if(!s||s.indexOf('appId=')>-1||s.indexOf('token=')<0)return u;",
            "if(s.indexOf('jmreport/')<0&&s.indexOf('drag/')<0&&s.indexOf('jimubi/')<0)return u;",
            "var i=s.indexOf('#'),b=i>-1?s.slice(0,i):s,h=i>-1?s.slice(i):'';",
            "return b+(b.indexOf('?')>-1?'&':'?')+'appId='+encodeURIComponent(A)+h;}catch(e){return u}}",
            "var p=XMLHttpRequest.prototype,so=p.setRequestHeader,oo=p.open,sd=p.send;",
            "p.open=function(){this.__hddAppId=0;this.__hddUrl=arguments[1];return oo.apply(this,arguments)};",
            "p.setRequestHeader=function(k,v){if(String(k).toLowerCase()==='x-app-id'){this.__hddAppId=1;v=A}return so.call(this,k,v)};",
            "p.send=function(){var x=this;x.addEventListener('load',function(){try{if(!x.responseType||x.responseType==='text')err(x.__hddUrl,JSON.parse(x.responseText))}catch(e){}});",
            "try{if(!this.__hddAppId)so.call(this,'X-App-Id',A)}catch(e){}return sd.apply(this,arguments)};",
            "var f=window.fetch;if(f){window.fetch=function(i,n){try{n=n||{};var h=new Headers(n.headers||(i&&i.headers)||{});",
            "h.set('X-App-Id',A);n.headers=h}catch(e){}return f.call(this,i,n)}}",
            "var w=window.open;window.open=function(u){if(typeof u==='string')u=add(u);return w.apply(window,arguments)};",
            "document.addEventListener('click',function(e){var a=e.target&&e.target.closest?e.target.closest('a[href]'):null;",
            "if(!a)return;var n=add(a.href);if(n!==a.href)a.setAttribute('href',n)},true);",
            "var fs=HTMLFormElement.prototype.submit;HTMLFormElement.prototype.submit=function(){",
            "try{var a=this.action;if(a){var n=add(a);if(n!==a)this.setAttribute('action',n)}}catch(e){}return fs.apply(this,arguments)};");

    @Override
    public void init(FilterConfig filterConfig) {
    }

    @Override
    public void destroy() {
    }
}
