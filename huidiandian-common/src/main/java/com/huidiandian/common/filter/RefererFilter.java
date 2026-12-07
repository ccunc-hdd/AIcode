package com.huidiandian.common.filter;

import java.io.IOException;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 防盗链过滤器
 *
 * @author huidiandian
 */
public class RefererFilter implements Filter
{
    /**
     * 允许的域名列表
     */
    public List<String> allowedDomains;

    @Override
    public void init(FilterConfig filterConfig) throws ServletException
    {
        String domains = filterConfig.getInitParameter("allowedDomains");
        this.allowedDomains = Arrays.asList(domains.split(","));
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException
    {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String referer = req.getHeader("Referer");

        // 无 Referer 时放行：本站 <img>（布局 Logo 等）经前端代理访问时经常不带 Referer
        if (referer == null || referer.isEmpty())
        {
            chain.doFilter(request, response);
            return;
        }

        if (isAllowedReferer(req, referer))
        {
            chain.doFilter(request, response);
            return;
        }

        resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied: Referer '" + referer + "' is not allowed");
    }

    private boolean isAllowedReferer(HttpServletRequest req, String referer)
    {
        for (String domain : allowedDomains)
        {
            if (domain != null && !domain.isBlank() && referer.contains(domain.trim()))
            {
                return true;
            }
        }

        try
        {
            String refHost = URI.create(referer).getHost();
            if (refHost == null || refHost.isBlank())
            {
                return false;
            }
            // 本机 / 私网入口（如 http://192.168.x.x 打开前端，经 Vite 代理到后端）
            if (isLocalOrPrivateHost(refHost))
            {
                return true;
            }
            if (refHost.equalsIgnoreCase(req.getServerName()))
            {
                return true;
            }
            String forwardedHost = req.getHeader("X-Forwarded-Host");
            if (forwardedHost != null && !forwardedHost.isBlank())
            {
                String first = forwardedHost.split(",")[0].trim();
                if (first.equalsIgnoreCase(refHost) || first.startsWith(refHost + ":"))
                {
                    return true;
                }
            }
        }
        catch (Exception ignored)
        {
            return false;
        }
        return false;
    }

    private boolean isLocalOrPrivateHost(String host)
    {
        String h = host.toLowerCase();
        if ("localhost".equals(h) || "127.0.0.1".equals(h) || "::1".equals(h) || "0:0:0:0:0:0:0:1".equals(h))
        {
            return true;
        }
        if (h.startsWith("10.") || h.startsWith("192.168.") || h.startsWith("169.254."))
        {
            return true;
        }
        if (h.startsWith("172."))
        {
            String[] parts = h.split("\\.");
            if (parts.length > 1)
            {
                try
                {
                    int second = Integer.parseInt(parts[1]);
                    return second >= 16 && second <= 31;
                }
                catch (NumberFormatException ignored)
                {
                    return false;
                }
            }
        }
        return false;
    }

    @Override
    public void destroy()
    {

    }
}
