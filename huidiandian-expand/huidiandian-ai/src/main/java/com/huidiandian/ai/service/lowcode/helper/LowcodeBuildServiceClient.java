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

    /**
     * 解包结果：unpacked 标识是否发生内联，vueSource 为解包后源码（未解包时为原样），error 非空表示失败。
     */
    public static class UnpackResult {
        private final boolean unpacked;
        private final String vueSource;
        private final String error;

        public UnpackResult(boolean unpacked, String vueSource, String error) {
            this.unpacked = unpacked;
            this.vueSource = vueSource;
            this.error = error;
        }

        public boolean isUnpacked() {
            return unpacked;
        }

        public String getVueSource() {
            return vueSource;
        }

        public String getError() {
            return error;
        }

        public boolean isSuccess() {
            return error == null;
        }
    }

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
        String validateUrl = resolveEndpointUrl("validate");
        JSONObject body = new JSONObject();
        body.put("vueSource", vueSource);
        try {
            JSONObject resObj = post(validateUrl, body, 60000);
            if (resObj != null && Boolean.TRUE.equals(resObj.getBoolean("success"))) {
                return VALIDATE_SUCCESS;
            }
            String error = resObj != null ? resObj.getString("error") : "远程语法校验失败";
            return StringUtils.isNotEmpty(error) ? error : "远程语法校验失败";
        } catch (ServiceException se) {
            throw se;
        } catch (Exception e) {
            log.error("调用编译服务 validate 异常, URL: {}", validateUrl, e);
            throw new ServiceException("编译服务语法校验不可用：" + e.getMessage());
        }
    }

    /**
     * 调用 build-service {@code /unpack-components} 将顶层 lc-* 组件内联为平铺 Vue 源码。
     */
    public UnpackResult unpackComponents(String vueSource) {
        return unpackComponents(vueSource, null);
    }

    /**
     * 调用 build-service {@code /unpack-components}，可选传入表列元数据供解包时内联静态 columns。
     *
     * @param tableMetadata {@code { mainTableName, columns: { tableName: [...] }, relateFields?: [...] }}，可为 null
     */
    public UnpackResult unpackComponents(String vueSource, JSONObject tableMetadata) {
        if (StringUtils.isEmpty(vueSource)) {
            return new UnpackResult(false, vueSource, "Vue 源码为空");
        }
        String unpackUrl = resolveEndpointUrl("unpack-components");
        JSONObject body = new JSONObject();
        body.put("vueSource", vueSource);
        if (tableMetadata != null && !tableMetadata.isEmpty()) {
            body.put("tableMetadata", tableMetadata);
        }
        try {
            JSONObject resObj = post(unpackUrl, body, 120000);
            if (resObj == null) {
                return new UnpackResult(false, vueSource, "解包服务无响应");
            }
            if (!Boolean.TRUE.equals(resObj.getBoolean("success"))) {
                String error = resObj.getString("error");
                return new UnpackResult(false, vueSource, StringUtils.isNotEmpty(error) ? error : "解包失败");
            }
            boolean unpacked = Boolean.TRUE.equals(resObj.getBoolean("unpacked"));
            String resultSource = resObj.getString("vueSource");
            return new UnpackResult(unpacked, StringUtils.isNotEmpty(resultSource) ? resultSource : vueSource, null);
        } catch (ServiceException se) {
            throw se;
        } catch (Exception e) {
            log.error("调用编译服务 unpack-components 异常, URL: {}", unpackUrl, e);
            throw new ServiceException("组件解包服务不可用：" + e.getMessage());
        }
    }

    /**
     * W4 之后再次调用：把残留的 form/list 列 v-for 展开成可编辑静态字段。
     *
     * @return UnpackResult：unpacked 表示是否发生改写；失败时 error 非空
     */
    public UnpackResult finalizeStaticFields(String vueSource, JSONObject tableMetadata) {
        if (StringUtils.isEmpty(vueSource)) {
            return new UnpackResult(false, vueSource, "Vue 源码为空");
        }
        String url = resolveEndpointUrl("finalize-static-fields");
        JSONObject body = new JSONObject();
        body.put("vueSource", vueSource);
        if (tableMetadata != null && !tableMetadata.isEmpty()) {
            body.put("tableMetadata", tableMetadata);
        }
        try {
            JSONObject resObj = post(url, body, 120000);
            if (resObj == null) {
                return new UnpackResult(false, vueSource, "静态字段收尾服务无响应");
            }
            if (!Boolean.TRUE.equals(resObj.getBoolean("success"))) {
                String error = resObj.getString("error");
                return new UnpackResult(false, vueSource, StringUtils.isNotEmpty(error) ? error : "静态字段收尾失败");
            }
            boolean changed = Boolean.TRUE.equals(resObj.getBoolean("changed"));
            String resultSource = resObj.getString("vueSource");
            return new UnpackResult(changed, StringUtils.isNotEmpty(resultSource) ? resultSource : vueSource, null);
        } catch (ServiceException se) {
            throw se;
        } catch (Exception e) {
            log.error("调用编译服务 finalize-static-fields 异常, URL: {}", url, e);
            throw new ServiceException("静态字段收尾服务不可用：" + e.getMessage());
        }
    }

    /**
     * 统一的 JSON POST 调用，返回解析后的响应对象。
     */
    private JSONObject post(String url, JSONObject body, int readTimeoutMs) throws Exception {
        java.net.URL urlObj = new java.net.URL(url);
        java.net.HttpURLConnection conn = (java.net.HttpURLConnection) urlObj.openConnection();
        conn.setDoOutput(true);
        conn.setDoInput(true);
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json;charset=utf-8");
        conn.setRequestProperty("x-build-token", buildServiceToken);
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(readTimeoutMs);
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
            log.warn("编译服务调用失败: HTTP {}, url={}, body={}", responseCode, url, response);
            throw new ServiceException("编译服务 HTTP " + responseCode);
        }
        return JSONObject.parseObject(response);
    }

    /**
     * 基于 {@code huidiandian.buildServiceUrl}（可能以 /build 结尾）推导同级端点 URL。
     */
    private String resolveEndpointUrl(String endpoint) {
        if (StringUtils.isEmpty(buildServiceUrl)) {
            throw new ServiceException("未配置 huidiandian.buildServiceUrl");
        }
        String base = buildServiceUrl;
        if (base.endsWith("/build")) {
            base = base.substring(0, base.length() - "/build".length());
        } else if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/" + endpoint;
    }

}
