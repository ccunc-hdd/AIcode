package com.huidiandian.lowcode.helper;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.huidiandian.common.config.Config;
import com.huidiandian.common.core.datasource.DynamicDataSourceContextHolder;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.file.FileUploadUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.system.service.ISysConfigService;

/**
 * 富文本外链图片转存：保存前把白名单域名的外链图片下载到本地上传目录，并把 img 的 src 替换为本地地址。
 * 下载失败或域名不在白名单时保留原外链，不阻塞数据保存。
 */
@Component
public class RichTextImageTransferHelper {

    private static final Logger log = LoggerFactory.getLogger(RichTextImageTransferHelper.class);

    /**
     * 转存白名单配置键，逗号分隔域名；未配置时使用默认值，配置为 - 可关闭转存
     */
    private static final String WHITELIST_CONFIG_KEY = "sys.lowcode.richTextImageWhitelist";

    /**
     * 默认白名单：微信公众号正文图与头像图
     */
    private static final List<String> DEFAULT_WHITELIST = Arrays.asList("mmbiz.qpic.cn", "mmbiz.qlogo.cn");

    /**
     * 单个富文本字段单次最多转存的图片数，避免保存耗时过长
     */
    private static final int MAX_TRANSFER_PER_FIELD = 50;

    /**
     * 单张图片最大字节数
     */
    private static final long MAX_IMAGE_SIZE = 20L * 1024 * 1024;

    private static final Pattern IMG_TAG = Pattern.compile("<img\\b[^>]*>", Pattern.CASE_INSENSITIVE);

    private static final Pattern SRC_ATTR = Pattern.compile(
            "(?<![-\\w])src\\s*=\\s*(\"([^\"]*)\"|'([^']*)')", Pattern.CASE_INSENSITIVE);

    private static final Pattern DATA_SRC_ATTR = Pattern.compile(
            "\\s+data-src\\s*=\\s*(\"([^\"]*)\"|'([^']*)')", Pattern.CASE_INSENSITIVE);

    @Autowired
    private ISysConfigService configService;

    /**
     * 把富文本中的白名单外链图片转存到本地，返回替换后的 html
     *
     * @param html 富文本内容
     * @return 替换后的富文本内容；入参为空或无匹配时原样返回
     */
    public String transfer(String html) {
        if (StringUtils.isEmpty(html) || !IMG_TAG.matcher(html).find()) {
            return html;
        }
        List<String> whitelist = loadWhitelist();
        if (whitelist.isEmpty()) {
            return html;
        }
        return transfer(html, whitelist);
    }

    /**
     * 按指定白名单转存外链图片，返回替换后的 html
     */
    private String transfer(String html, List<String> whitelist) {
        Matcher matcher = IMG_TAG.matcher(html);
        StringBuffer sb = new StringBuffer(html.length());
        // 同一字段内的重复图片只下载一次
        Map<String, String> transferred = new HashMap<>(16);
        int transferCount = 0;
        boolean limitWarned = false;
        while (matcher.find()) {
            String tag = matcher.group();
            String replacement = tag;
            String remoteUrl = resolveSrc(tag);
            if (StringUtils.isNotEmpty(remoteUrl) && matchWhitelist(remoteUrl, whitelist)) {
                if (transferCount >= MAX_TRANSFER_PER_FIELD) {
                    if (!limitWarned) {
                        log.warn("富文本外链图片超过单次转存上限 {}，超出部分保留原地址", MAX_TRANSFER_PER_FIELD);
                        limitWarned = true;
                    }
                } else {
                    String localUrl = transferred.get(remoteUrl);
                    if (localUrl == null) {
                        localUrl = download(remoteUrl);
                        if (localUrl != null) {
                            transferred.put(remoteUrl, localUrl);
                        }
                    }
                    if (localUrl != null) {
                        transferCount++;
                        replacement = replaceSrc(tag, localUrl);
                    }
                }
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    /**
     * 读取白名单配置，未配置时返回默认值
     */
    private List<String> loadWhitelist() {
        String configValue = null;
        try {
            configValue = configService.selectConfigByKey(WHITELIST_CONFIG_KEY);
        } catch (Exception e) {
            log.debug("读取富文本外链图片白名单失败，使用默认值: {}", e.getMessage());
        }
        if (StringUtils.isEmpty(configValue)) {
            return DEFAULT_WHITELIST;
        }
        return Arrays.stream(configValue.split(","))
                .map(String::trim)
                .filter(StringUtils::isNotEmpty)
                .map(s -> s.toLowerCase(Locale.ROOT))
                .collect(Collectors.toList());
    }

    /**
     * 取 img 的图片地址，src 为空白或 data 占位图时回退到懒加载属性 data-src
     */
    private String resolveSrc(String tag) {
        Matcher srcMatcher = SRC_ATTR.matcher(tag);
        String src = srcMatcher.find() ? attrValue(srcMatcher) : null;
        if (StringUtils.isNotEmpty(src) && !src.startsWith("data:")) {
            return src.trim();
        }
        Matcher dataSrcMatcher = DATA_SRC_ATTR.matcher(tag);
        if (dataSrcMatcher.find()) {
            String dataSrc = attrValue(dataSrcMatcher);
            return StringUtils.isNotEmpty(dataSrc) ? dataSrc.trim() : null;
        }
        return null;
    }

    private String attrValue(Matcher matcher) {
        return matcher.group(2) != null ? matcher.group(2) : matcher.group(3);
    }

    /**
     * 域名白名单匹配，支持子域名
     */
    private boolean matchWhitelist(String url, List<String> whitelist) {
        String lowerUrl = url.toLowerCase(Locale.ROOT);
        if (!lowerUrl.startsWith("http://") && !lowerUrl.startsWith("https://")) {
            return false;
        }
        String host;
        try {
            host = new URL(url).getHost();
        } catch (Exception e) {
            return false;
        }
        if (StringUtils.isEmpty(host)) {
            return false;
        }
        String lowerHost = host.toLowerCase(Locale.ROOT);
        for (String domain : whitelist) {
            if (lowerHost.equals(domain) || lowerHost.endsWith("." + domain)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 下载图片并落到本地上传目录
     *
     * @return 本地访问地址；下载失败返回 null
     */
    private String download(String url) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(10 * 1000);
            conn.setReadTimeout(30 * 1000);
            // 不跟随跳转，避免白名单域名把请求带到任意地址
            conn.setInstanceFollowRedirects(false);
            // 微信图床校验 Referer：带页面 Referer 只能拿到占位图，这里不设置 Referer 头
            conn.setRequestProperty("User-Agent", "Mozilla/5.0");
            int status = conn.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) {
                log.warn("富文本外链图片转存失败，HTTP {}: {}", status, url);
                return null;
            }
            String contentType = conn.getContentType();
            if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
                log.warn("富文本外链图片转存跳过，非图片类型 {}: {}", contentType, url);
                return null;
            }
            byte[] bytes;
            try (InputStream in = conn.getInputStream()) {
                bytes = readLimited(in);
            }
            if (bytes == null) {
                log.warn("富文本外链图片转存跳过，超过大小上限 {} 字节: {}", MAX_IMAGE_SIZE, url);
                return null;
            }
            String extension = resolveExtension(bytes, contentType);
            String baseDir = getUploadBaseDir();
            String fileName = DateUtils.datePath() + "/" + IdUtils.fastSimpleUUID() + "." + extension;
            File dest = FileUploadUtils.getAbsoluteFile(baseDir, fileName);
            Files.write(dest.toPath(), bytes);
            return FileUploadUtils.getPathFileName(baseDir, fileName);
        } catch (Exception e) {
            log.warn("富文本外链图片转存失败 {}: {}", url, e.getMessage());
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    /**
     * 读取输入流并对超限内容提前中断
     */
    private byte[] readLimited(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int len;
        long total = 0;
        while ((len = in.read(buffer)) != -1) {
            total += len;
            if (total > MAX_IMAGE_SIZE) {
                return null;
            }
            out.write(buffer, 0, len);
        }
        return out.toByteArray();
    }

    /**
     * 按文件头判断真实格式，比 Content-Type 可靠（微信图床 tp=webp 时可能返回 png）
     */
    private String resolveExtension(byte[] bytes, String contentType) {
        if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (bytes.length >= 4 && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G') {
            return "png";
        }
        if (bytes.length >= 3 && bytes[0] == 'G' && bytes[1] == 'I' && bytes[2] == 'F') {
            return "gif";
        }
        if (bytes.length >= 12 && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return "webp";
        }
        if (bytes.length >= 2 && bytes[0] == 'B' && bytes[1] == 'M') {
            return "bmp";
        }
        String lower = contentType == null ? "" : contentType.toLowerCase(Locale.ROOT);
        if (lower.contains("png")) {
            return "png";
        }
        if (lower.contains("gif")) {
            return "gif";
        }
        if (lower.contains("webp")) {
            return "webp";
        }
        return "jpg";
    }

    /**
     * 上传目录与通用上传接口保持一致（含应用隔离子目录）
     */
    private String getUploadBaseDir() {
        String baseDir = Config.getUploadPath();
        String appId = DynamicDataSourceContextHolder.getDataSourceType();
        if (StringUtils.isNotEmpty(appId) && !"master".equals(appId)) {
            baseDir += "/" + appId;
        }
        return baseDir;
    }

    /**
     * 替换 img 的 src 为本地地址，并移除懒加载属性避免前端再次提升为外链
     */
    private String replaceSrc(String tag, String localUrl) {
        StringBuilder sb = new StringBuilder(tag);
        Matcher srcMatcher = SRC_ATTR.matcher(sb);
        if (srcMatcher.find()) {
            sb.replace(srcMatcher.start(), srcMatcher.end(), "src=\"" + localUrl + "\"");
        } else {
            sb.insert(4, " src=\"" + localUrl + "\"");
        }
        return DATA_SRC_ATTR.matcher(sb).replaceAll("");
    }
}
