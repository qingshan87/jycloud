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
 * 租户模型凭证的 AES-GCM 加密封装。
 *
 * <p>密文带算法版本前缀，AAD 绑定租户和配置编码，避免密文跨配置复用。
 */
@Component
@RequiredArgsConstructor
public class AgentModelCredentialCipher {

    private static final String VERSION_PREFIX = "v1:";
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_LENGTH = 128;

    private final AgentModelProperties properties;
    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * 加密模型 API Key。
     *
     * @param value 明文 API Key
     * @param tenantId 租户 ID
     * @param configCode 模型配置编码
     * @return 带版本前缀的密文
     */
    public String encrypt(String value, String tenantId, String configCode) {
        if (StringUtils.isAnyBlank(value, tenantId, configCode)) {
            throw new SysException("模型凭证加密参数不完整");
        }
        SecretKeySpec secretKey = secretKey();
        try {
            byte[] iv = new byte[GCM_IV_LENGTH];
            secureRandom.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH, iv));
            cipher.updateAAD(aad(tenantId, configCode));
            byte[] encrypted = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
            byte[] payload = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, payload, 0, iv.length);
            System.arraycopy(encrypted, 0, payload, iv.length, encrypted.length);
            return VERSION_PREFIX + Base64.getEncoder().encodeToString(payload);
        } catch (Exception e) {
            throw new SysException("加密模型凭证失败，请检查服务端加密配置");
        }
    }

    /**
     * 解密模型 API Key。
     *
     * @param cipherText 带版本前缀的密文
     * @param tenantId 租户 ID
     * @param configCode 模型配置编码
     * @return 明文 API Key
     */
    public String decrypt(String cipherText, String tenantId, String configCode) {
        if (StringUtils.isAnyBlank(cipherText, tenantId, configCode)
                || !cipherText.startsWith(VERSION_PREFIX)) {
            throw new SysException("模型凭证密文格式不正确");
        }
        SecretKeySpec secretKey = secretKey();
        try {
            byte[] payload = Base64.getDecoder()
                    .decode(cipherText.substring(VERSION_PREFIX.length()));
            if (payload.length <= GCM_IV_LENGTH) {
                throw new IllegalArgumentException("invalid payload");
            }
            byte[] iv = new byte[GCM_IV_LENGTH];
            byte[] encrypted = new byte[payload.length - GCM_IV_LENGTH];
            System.arraycopy(payload, 0, iv, 0, iv.length);
            System.arraycopy(payload, iv.length, encrypted, 0, encrypted.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH, iv));
            cipher.updateAAD(aad(tenantId, configCode));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new SysException("解密模型凭证失败，请检查加密密钥是否发生变更");
        }
    }

    private SecretKeySpec secretKey() {
        String secret = properties.getCredentialSecret();
        if (StringUtils.isBlank(secret)) {
            throw new SysException("模型凭证加密密钥未配置，请设置 AGENT_MODEL_CREDENTIAL_SECRET");
        }
        try {
            byte[] key = MessageDigest.getInstance("SHA-256")
                    .digest(secret.getBytes(StandardCharsets.UTF_8));
            return new SecretKeySpec(key, "AES");
        } catch (Exception e) {
            throw new SysException("初始化模型凭证加密密钥失败");
        }
    }

    private static byte[] aad(String tenantId, String configCode) {
        return (tenantId + ":" + configCode).getBytes(StandardCharsets.UTF_8);
    }
}
