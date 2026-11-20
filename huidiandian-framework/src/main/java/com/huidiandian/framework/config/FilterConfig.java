package com.huidiandian.framework.config;

import java.util.HashMap;
import java.util.Map;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.huidiandian.common.constant.Constants;
import com.huidiandian.common.filter.RefererFilter;
import com.huidiandian.common.filter.RepeatableFilter;
import com.huidiandian.common.filter.XssFilter;
import com.huidiandian.common.utils.StringUtils;
 import com.huidiandian.framework.filter.CharsetFilter;
import com.huidiandian.framework.filter.JimuPageTitleFilter;
import com.huidiandian.framework.filter.WarmFlowStaticResourceFilter;

/**
 * Filter配置
 *
 * @author huidiandian
 */
@Configuration
public class FilterConfig {
    @Value("${xss.excludes:}")
    private String excludes;

    @Value("${xss.urlPatterns:/system/*,/monitor/*,/tool/*}")
    private String urlPatterns;

    @Value("${referer.allowed-domains:localhost,127.0.0.1}")
    private String allowedDomains;

    @SuppressWarnings({ "rawtypes", "unchecked" })
    @Bean
    @ConditionalOnProperty(value = "xss.enabled", havingValue = "true")
    public FilterRegistrationBean xssFilterRegistration() {
        FilterRegistrationBean registration = new FilterRegistrationBean();
        registration.setDispatcherTypes(DispatcherType.REQUEST);
        registration.setFilter(new XssFilter());
        registration.addUrlPatterns(StringUtils.split(urlPatterns, ","));
        registration.setName("xssFilter");
        registration.setOrder(FilterRegistrationBean.HIGHEST_PRECEDENCE);
        Map<String, String> initParameters = new HashMap<String, String>();
        initParameters.put("excludes", excludes);
        registration.setInitParameters(initParameters);
        return registration;
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    @Bean
    @ConditionalOnProperty(value = "referer.enabled", havingValue = "true")
    public FilterRegistrationBean refererFilterRegistration() {
        FilterRegistrationBean registration = new FilterRegistrationBean();
        registration.setDispatcherTypes(DispatcherType.REQUEST);
        registration.setFilter(new RefererFilter());
        registration.addUrlPatterns(Constants.RESOURCE_PREFIX + "/*");
        registration.setName("refererFilter");
        registration.setOrder(FilterRegistrationBean.HIGHEST_PRECEDENCE);
        Map<String, String> initParameters = new HashMap<String, String>();
        initParameters.put("allowedDomains", allowedDomains);
        registration.setInitParameters(initParameters);
        return registration;
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    @Bean
    public FilterRegistrationBean someFilterRegistration() {
        FilterRegistrationBean registration = new FilterRegistrationBean();
        registration.setFilter(new RepeatableFilter());
        registration.addUrlPatterns("/*");
        registration.setName("repeatableFilter");
        registration.setOrder(FilterRegistrationBean.LOWEST_PRECEDENCE);
        return registration;
    }

     @SuppressWarnings({ "rawtypes", "unchecked" })
     @Bean
     public FilterRegistrationBean charsetFilterRegistration() {
         FilterRegistrationBean registration = new FilterRegistrationBean();
         registration.setFilter(new CharsetFilter());
         registration.addUrlPatterns("/warm-flow-ui/*", "/common/warm-flow-ui/*", "/prod-api/warm-flow-ui/*");
         registration.setName("charsetFilter");
         registration.setOrder(FilterRegistrationBean.HIGHEST_PRECEDENCE);
         return registration;
     }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    @Bean
    public FilterRegistrationBean warmFlowStaticResourceFilterRegistration() {
        FilterRegistrationBean registration = new FilterRegistrationBean();
        registration.setFilter(new WarmFlowStaticResourceFilter());
        registration.addUrlPatterns("/warm-flow-ui/*", "/common/warm-flow-ui/*", "/prod-api/warm-flow-ui/*");
        registration.setName("warmFlowStaticResourceFilter");
        registration.setOrder(FilterRegistrationBean.HIGHEST_PRECEDENCE + 100);
        return registration;
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    @Bean
    public FilterRegistrationBean jimuPageTitleFilterRegistration() {
        FilterRegistrationBean registration = new FilterRegistrationBean();
        registration.setFilter(new JimuPageTitleFilter());
        registration.addUrlPatterns("/*");
        registration.setName("jimuPageTitleFilter");
        registration.setOrder(FilterRegistrationBean.HIGHEST_PRECEDENCE + 200);
        return registration;
    }
}
