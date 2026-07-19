package com.huidiandian.ai.service.lowcode.helper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.huidiandian.ai.domain.Prompt;
import com.huidiandian.ai.service.IPromptService;
import com.huidiandian.common.utils.StringUtils;

/**
 * 提示词版本：对原始模板内容做 SHA-256，不对变量替换后的最终 prompt 哈希。
 */
@Component
public class LowcodePromptVersionHelper {

    private static final Logger log = LoggerFactory.getLogger(LowcodePromptVersionHelper.class);

    @Autowired
    private IPromptService promptService;

    /**
     * 解析 promptVersion：优先原始模板 content 的 SHA-256；否则 promptCode + 摘要兜底。
     *
     * @param promptId 提示词 ID
     * @return 64 位十六进制哈希
     */
    public String resolvePromptVersion(String promptId) {
        if (StringUtils.isEmpty(promptId)) {
            return sha256Hex("empty-prompt-id");
        }
        try {
            Prompt prompt = promptService.selectPromptById(Long.valueOf(promptId.trim()));
            if (prompt != null && StringUtils.isNotEmpty(prompt.getContent())) {
                return sha256Hex(prompt.getContent());
            }
        } catch (Exception e) {
            log.warn("读取原始提示词模板失败，使用兜底版本: promptId={}, err={}", promptId, e.getMessage());
        }
        return sha256Hex(promptId + ":fallback");
    }

    /**
     * 对任意文本做 SHA-256（供单测与外部调用）。
     */
    public static String sha256Hex(String text) {
        if (text == null) {
            text = "";
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }
}
