package com.lans.scm.hycsync.crypto;

import com.lans.scm.hycsync.exception.HycSyncException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

@Component
public class HycSecretCipher {
    public static final String PREFIX = "enc:v1:";
    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int IV_LENGTH = 12;
    private static final int TAG_BITS = 128;

    private static final int MIN_MASTER_KEY_LENGTH = 16;

    private final SecretKey secretKey;
    private final SecureRandom secureRandom = new SecureRandom();

    public HycSecretCipher(
            @Value("${hyc.sync.secret.master-key:${HYC_CRYPTO_KEY:}}") String masterKeyMaterial
    ) {
        if (masterKeyMaterial == null || masterKeyMaterial.isBlank()) {
            this.secretKey = null;
        } else if (masterKeyMaterial.trim().length() < MIN_MASTER_KEY_LENGTH) {
            throw new IllegalArgumentException(
                    "hyc.sync.secret.master-key must be at least " + MIN_MASTER_KEY_LENGTH + " characters"
            );
        } else {
            this.secretKey = new SecretKeySpec(sha256(masterKeyMaterial.trim()), "AES");
        }
    }

    private SecretKey requireSecretKey() {
        if (secretKey == null) {
            throw new HycSyncException(
                    "CRYPTO_KEY_MISSING",
                    "Configure hyc.sync.secret.master-key (or HYC_CRYPTO_KEY) before encrypting or decrypting HYC secrets"
            );
        }
        return secretKey;
    }

    public String encrypt(String plaintext) {
        if (plaintext == null || plaintext.isBlank()) {
            throw new HycSyncException("SECRET_EMPTY", "Secret plaintext must not be blank");
        }
        SecretKey key = requireSecretKey();
        try {
            byte[] iv = new byte[IV_LENGTH];
            secureRandom.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] cipherBytes = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            ByteBuffer combined = ByteBuffer.allocate(iv.length + cipherBytes.length);
            combined.put(iv);
            combined.put(cipherBytes);
            return PREFIX + Base64.getEncoder().encodeToString(combined.array());
        } catch (GeneralSecurityException ex) {
            throw new HycSyncException("SECRET_ENCRYPT_ERROR", "Failed to encrypt HYC secret", ex);
        }
    }

    public String decrypt(String encrypted) {
        if (encrypted == null || encrypted.isBlank()) {
            throw new HycSyncException("SECRET_MISSING", "Encrypted HYC secret is missing");
        }
        if (!encrypted.startsWith(PREFIX)) {
            throw new HycSyncException("SECRET_FORMAT_ERROR", "Unsupported HYC secret ciphertext format");
        }
        SecretKey key = requireSecretKey();
        try {
            byte[] combined = Base64.getDecoder().decode(encrypted.substring(PREFIX.length()));
            if (combined.length <= IV_LENGTH) {
                throw new HycSyncException("SECRET_FORMAT_ERROR", "Truncated HYC secret ciphertext");
            }
            byte[] iv = new byte[IV_LENGTH];
            byte[] cipherBytes = new byte[combined.length - IV_LENGTH];
            System.arraycopy(combined, 0, iv, 0, IV_LENGTH);
            System.arraycopy(combined, IV_LENGTH, cipherBytes, 0, cipherBytes.length);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            return new String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            throw new HycSyncException("SECRET_DECRYPT_ERROR", "Failed to decrypt HYC secret", ex);
        }
    }

    public String mask(String plaintext) {
        if (plaintext == null || plaintext.isBlank()) {
            return "";
        }
        if (plaintext.length() <= 6) {
            return "******";
        }
        return plaintext.substring(0, 2) + "****" + plaintext.substring(plaintext.length() - 2);
    }

    public boolean isMaskedPlaceholder(String candidate) {
        return candidate != null && candidate.contains("****");
    }

    private static byte[] sha256(String input) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
