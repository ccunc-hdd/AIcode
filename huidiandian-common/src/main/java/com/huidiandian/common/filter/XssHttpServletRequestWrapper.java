package com.huidiandian.common.filter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import com.huidiandian.common.utils.html.EscapeUtil;

/**
 * XSS过滤处理
 * <p>仅清洗 query/form 参数。JSON 请求体不可整包 HTMLFilter，否则会破坏
 * {@code vueSource}、富文本等字段中的引号转义，导致 Jackson JSON parse error。</p>
 *
 * @author huidiandian
 */
public class XssHttpServletRequestWrapper extends HttpServletRequestWrapper
{
    /**
     * @param request
     */
    public XssHttpServletRequestWrapper(HttpServletRequest request)
    {
        super(request);
    }

    @Override
    public String[] getParameterValues(String name)
    {
        String[] values = super.getParameterValues(name);
        if (values != null)
        {
            int length = values.length;
            String[] escapesValues = new String[length];
            for (int i = 0; i < length; i++)
            {
                // 防xss攻击和过滤前后空格
                escapesValues[i] = EscapeUtil.clean(values[i]).trim();
            }
            return escapesValues;
        }
        return super.getParameterValues(name);
    }
}