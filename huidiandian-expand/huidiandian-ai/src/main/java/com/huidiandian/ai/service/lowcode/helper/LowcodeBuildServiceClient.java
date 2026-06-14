package com.huidiandian.ai.service.lowcode.helper;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.StringUtils;

/**
 * 低代码远程编译服务 HTTP 客户端（语法 dry-run 校验）
 */
@Component
public class LowcodeBuildServiceClient {

    private static final Logger log = LoggerFactory.getLogger(LowcodeBuildServiceClient.class);

    public static final String VALIDATE_SUCCESS = "SUCCESS";

    @Value("${huidiandian.buildServiceUrl}")
    private String buildServiceUrl;

    @Value("${huidiandian.buildServiceToken}")
    private String buildServiceToken;

    /**
     * 调用 build-service {@code /validate} 做 SFC 语法 dry-run。
     */
    public String validateVueSource(String vueSource) {
        if (StringUtils.isEmpty(vueSource)) {
            return "Vue 源码为空";
        }
        String validateUrl = resolveValidateUrl();
        JSONObject body = new JSONObject();
        body.put("vueSource", vueSource);
        try {
            java.net.URL urlObj = new java.net.URL(validateUrl);
            java.net.HttpURLConnection conn = (java.net.HttpURLConnection) urlObj.openConnection();
            conn.setDoOutput(true);
            conn.setDoInput(true);
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json;charset=utf-8");
            conn.setRequestProperty("x-build-token", buildServiceToken);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(60000);
            byte[] payload = body.toJSONString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
            try (java.io.OutputStream os = conn.getOutputStream()) {
                os.write(payload);
                os.flush();
            }
            int responseCode = conn.getResponseCode();
            StringBuilder result = new StringBuilder();
            try (java.io.BufferedReader br = new java.io.BufferedReader(
                    new java.io.InputStreamReader(
                            responseCode >= 200 && responseCode < 300 ? conn.getInputStream() : conn.getErrorStream(),
                            java.nio.charset.StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    result.append(line);
                }
            }
            String response = result.toString();
            if (responseCode < 200 || responseCode >= 300) {
                log.warn("编译服务 validate 调用失败: HTTP {}, body={}", responseCode, response);
                return "远程语法校验 HTTP " + responseCode;
            }
            JSONObject resObj = JSONObject.parseObject(response);
            if (resObj != null && Boolean.TRUE.equals(resObj.getBoolean("success"))) {
                return VALIDATE_SUCCESS;
            }
            String error = resObj != null ? resObj.getString("error") : response;
            return StringUtils.isNotEmpty(error) ? error : "远程语法校验失败";
        } catch (ServiceException se) {
            throw se;
        } catch (Exception e) {
            log.error("调用编译服务 validate 异常, URL: {}", validateUrl, e);
            throw new ServiceException("编译服务语法校验不可用：" + e.getMessage());
        }
    }

    private String resolveValidateUrl() {
        if (StringUtils.isEmpty(buildServiceUrl)) {
            throw new ServiceException("未配置 huidiandian.buildServiceUrl");
        }
        if (buildServiceUrl.endsWith("/build")) {
            return buildServiceUrl.substring(0, buildServiceUrl.length() - "/build".length()) + "/validate";
        }
        if (buildServiceUrl.endsWith("/")) {
            return buildServiceUrl + "validate";
        }
        return buildServiceUrl + "/validate";
    }

}
