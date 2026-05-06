package com.aicompanion.infrastructure.util;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * AES-256-GCM加密服务
 * 用于加密API密钥等敏感数据
 *
 * @author AI Companion Team
 */
@Slf4j
@Service
public class EncryptionService {

    @Value("${encryption.key:}")
    private String keyBase64;

    private static final String ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH = 128;
    private static final int GCM_IV_LENGTH = 12;

    private SecretKeySpec secretKey;

    /**
     * 初始化加密密钥
     */
    @PostConstruct
    public void init() {
        if (keyBase64 == null || keyBase64.isEmpty()) {
            log.warn("Encryption key not configured, using default key for development ONLY");
            // 开发环境默认密钥（32字节）
            keyBase64 = "dGVzdC1rZXktZm9yLWRldmVsb3BtZW50LW9ubHk=";
        }

        try {
            byte[] keyBytes = Base64.getDecoder().decode(keyBase64);
            if (keyBytes.length != 32) {
                throw new IllegalArgumentException("Encryption key must be 32 bytes (256 bits)");
            }
            secretKey = new SecretKeySpec(keyBytes, ALGORITHM);
            log.info("EncryptionService initialized successfully");
        } catch (Exception e) {
            log.error("Failed to initialize encryption service", e);
            throw new RuntimeException("Failed to initialize encryption service", e);
        }
    }

    /**
     * 加密字符串
     *
     * @param plaintext 明文
     * @return Base64编码的密文（IV + 密文）
     */
    public String encrypt(String plaintext) {
        if (plaintext == null || plaintext.isEmpty()) {
            throw new IllegalArgumentException("Plaintext cannot be null or empty");
        }

        try {
            // 生成随机IV（初始化向量）
            byte[] iv = new byte[GCM_IV_LENGTH];
            new SecureRandom().nextBytes(iv);

            // 创建密码器
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH, iv));

            // 加密
            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            // 组合 IV + 密文
            ByteBuffer byteBuffer = ByteBuffer.allocate(iv.length + ciphertext.length);
            byteBuffer.put(iv);
            byteBuffer.put(ciphertext);

            // 返回Base64编码
            return Base64.getEncoder().encodeToString(byteBuffer.array());
        } catch (Exception e) {
            log.error("Encryption failed", e);
            throw new RuntimeException("Encryption failed", e);
        }
    }

    /**
     * 解密字符串
     *
     * @param encrypted Base64编码的密文
     * @return 明文
     */
    public String decrypt(String encrypted) {
        if (encrypted == null || encrypted.isEmpty()) {
            throw new IllegalArgumentException("Encrypted text cannot be null or empty");
        }

        try {
            // Base64解码
            byte[] decoded = Base64.getDecoder().decode(encrypted);

            // 提取IV和密文
            ByteBuffer byteBuffer = ByteBuffer.wrap(decoded);
            byte[] iv = new byte[GCM_IV_LENGTH];
            byteBuffer.get(iv);

            byte[] ciphertext = new byte[byteBuffer.remaining()];
            byteBuffer.get(ciphertext);

            // 创建密码器
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH, iv));

            // 解密
            byte[] plaintext = cipher.doFinal(ciphertext);
            return new String(plaintext, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("Decryption failed", e);
            throw new RuntimeException("Decryption failed", e);
        }
    }

    /**
     * 检查密钥是否已配置
     *
     * @return 是否已配置
     */
    public boolean isKeyConfigured() {
        return keyBase64 != null && !keyBase64.isEmpty() &&
                !keyBase64.equals("dGVzdC1rZXktZm9yLWRldmVsb3BtZW50LW9ubHk=");
    }
}
