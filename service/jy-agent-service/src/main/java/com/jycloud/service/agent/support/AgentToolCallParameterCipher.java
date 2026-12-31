package com.jycloud.service.agent.support;

import com.jycloud.service.agent.config.AgentModelProperties;
import com.jycloud.tool.common.exception.SysException;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * 工具调用参数 AES-GCM 加密封装。
 */
@Component
@RequiredArgsConstructor
public class AgentToolCallParameterCipher {

    private static final String VERSION_PREFIX = "v1:";
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_LENGTH = 128;

    private final AgentModelProperties properties;
    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * 加密待确认工具参数。
     *
     * @param value 原始参数
     * @param tenantId 租户ID
     * @param toolCallId 工具调用ID
     * @return 密文
     */
    public String encrypt(String value, String tenantId, String toolCallId) {
        if (StringUtils.isAnyBlank(value, tenantId, toolCallId)) {
            throw new SysException("工具调用参数加密参数不完整");
        }
        try {
            byte[] iv = new byte[GCM_IV_LENGTH];
            secureRandom.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, secretKey(), new GCMParameterSpec(GCM_TAG_LENGTH, iv));
            cipher.updateAAD(aad(tenantId, toolCallId));
            byte[] encrypted = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
            byte[] payload = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, payload, 0, iv.length);
            System.arraycopy(encrypted, 0, payload, iv.length, encrypted.length);
            return VERSION_PREFIX + Base64.getEncoder().encodeToString(payload);
        } catch (Exception e) {
            throw new SysException("加密工具调用参数失败，请检查服务端加密配置");
        }
    }

    /**
     * 解密待确认工具参数。
     *
     * @param value 密文
     * @param tenantId 租户ID
     * @param toolCallId 工具调用ID
     * @return 原始参数
     */
    public String decrypt(String value, String tenantId, String toolCallId) {
        if (StringUtils.isAnyBlank(value, tenantId, toolCallId)
                || !value.startsWith(VERSION_PREFIX)) {
            throw new SysException("工具调用参数密文格式不正确");
        }
        try {
            byte[] payload = Base64.getDecoder()
                    .decode(value.substring(VERSION_PREFIX.length()));
            if (payload.length <= GCM_IV_LENGTH) {
                throw new IllegalArgumentException("invalid payload");
            }
            byte[] iv = new byte[GCM_IV_LENGTH];
            byte[] encrypted = new byte[payload.length - GCM_IV_LENGTH];
            System.arraycopy(payload, 0, iv, 0, iv.length);
            System.arraycopy(payload, iv.length, encrypted, 0, encrypted.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), new GCMParameterSpec(GCM_TAG_LENGTH, iv));
            cipher.updateAAD(aad(tenantId, toolCallId));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new SysException("解密工具调用参数失败，请检查加密密钥是否变更");
        }
    }

    private SecretKeySpec secretKey() throws Exception {
        String secret = properties.getCredentialSecret();
        if (StringUtils.isBlank(secret)) {
            throw new SysException("工具调用加密密钥未配置");
        }
        byte[] key = MessageDigest.getInstance("SHA-256")
                .digest(secret.getBytes(StandardCharsets.UTF_8));
        return new SecretKeySpec(key, "AES");
    }

    private static byte[] aad(String tenantId, String toolCallId) {
        return (tenantId + ":" + toolCallId).getBytes(StandardCharsets.UTF_8);
    }
}
