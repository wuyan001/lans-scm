package com.lans.scm.hycsync.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lans.scm.hycsync.exception.HycBoundaryException;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.Date;

/**
 * Chanjet message push protocol ("开放平台消息推送-接入指引"): the outer body is
 * {@code {"encryptMsg":"<base64>"}}; the cipher is AES/ECB/PKCS5Padding with the 16-char message
 * key; the plaintext carries {@code id}, {@code appKey}, {@code appId}, {@code msgType},
 * {@code time} (epoch ms) and {@code bizContent}. The platform requires
 * {@code {"result":"success"}} within one second.
 */
@Component
public class ChanjetTicketProtocol {
    public static final String CIPHER = "AES/ECB/PKCS5Padding";
    public static final String FIELD_ENCRYPT_MSG = "encryptMsg";
    public static final String FIELD_MSG_TYPE = "msgType";
    public static final String FIELD_APP_KEY = "appKey";
    public static final String FIELD_BIZ_CONTENT = "bizContent";
    public static final String FIELD_APP_TICKET = "appTicket";
    public static final String FIELD_ID = "id";
    public static final String FIELD_TIME = "time";
    public static final String MSG_APP_TICKET = "APP_TICKET";
    public static final String MSG_APP_TEST = "APP_TEST";
    public static final String REPLY_OK = "{\"result\":\"success\"}";
    public static final String REPLY_FAIL = "{\"result\":\"fail\"}";
    public static final int MIN_KEY_LENGTH = 16;

    public record TicketMessage(String id, String appKey, String msgType, Date time, String appTicket) {
        @Override public String toString() { return "TicketMessage[redacted]"; }

        public boolean isTicket() {
            return MSG_APP_TICKET.equals(msgType);
        }

        public boolean isTest() {
            return MSG_APP_TEST.equals(msgType);
        }
    }

    private final ObjectMapper objectMapper;

    public ChanjetTicketProtocol(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String decrypt(String base64CipherText, String key) {
        if (key == null || key.length() < MIN_KEY_LENGTH) {
            throw new IllegalArgumentException("message key must be at least " + MIN_KEY_LENGTH + " characters");
        }
        try {
            Cipher cipher = Cipher.getInstance(CIPHER);
            cipher.init(Cipher.DECRYPT_MODE, keySpec(key));
            return new String(cipher.doFinal(Base64.getDecoder().decode(base64CipherText.trim())), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            throw new HycBoundaryException("TICKET_DECRYPT_FAILED", "appTicket push could not be decrypted", ex);
        }
    }

    /** Inverse of {@link #decrypt}; used by tests and the local acceptance harness to simulate the platform. */
    public String encrypt(String plain, String key) {
        try {
            Cipher cipher = Cipher.getInstance(CIPHER);
            cipher.init(Cipher.ENCRYPT_MODE, keySpec(key));
            return Base64.getEncoder().encodeToString(cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /** Extracts {@code encryptMsg} from the outer body. */
    public String extractCipherText(String outerBody) {
        if (outerBody == null || outerBody.isBlank()) {
            throw new HycBoundaryException("TICKET_BODY_EMPTY", "push body is empty");
        }
        JsonNode outer;
        try {
            outer = objectMapper.readTree(outerBody);
        } catch (Exception ex) {
            throw new HycBoundaryException("TICKET_BODY_INVALID", "push body is not JSON");
        }
        JsonNode cipherText = outer == null ? null : outer.get(FIELD_ENCRYPT_MSG);
        if (cipherText == null || !cipherText.isTextual() || cipherText.asText().isBlank()) {
            throw new HycBoundaryException("TICKET_BODY_INVALID", "push body has no " + FIELD_ENCRYPT_MSG);
        }
        return cipherText.asText();
    }

    public TicketMessage parse(String plainJson) {
        JsonNode msg;
        try {
            msg = objectMapper.readTree(plainJson);
        } catch (Exception ex) {
            throw new HycBoundaryException("TICKET_BODY_INVALID", "decrypted push is not JSON");
        }
        if (msg == null || !msg.isObject()) {
            throw new HycBoundaryException("TICKET_BODY_INVALID", "decrypted push is not a JSON object");
        }
        String id = text(msg, FIELD_ID);
        String appKey = text(msg, FIELD_APP_KEY);
        String msgType = text(msg, FIELD_MSG_TYPE);
        if (appKey == null || msgType == null) {
            throw new HycBoundaryException("TICKET_BODY_INVALID", "push message lacks appKey or msgType");
        }
        Date time = null;
        JsonNode t = msg.get(FIELD_TIME);
        if (t != null && !t.isNull()) {
            try {
                time = new Date(Long.parseLong(t.asText().trim()));
            } catch (NumberFormatException ignored) {
                // a missing/unparseable time is treated as "unknown", never as a hard failure
            }
        }
        JsonNode biz = msg.get(FIELD_BIZ_CONTENT);
        String ticket = biz != null && biz.isObject() ? text(biz, FIELD_APP_TICKET) : null;
        return new TicketMessage(id, appKey, msgType, time, ticket);
    }

    private static String text(JsonNode node, String field) {
        JsonNode v = node.get(field);
        if (v == null || v.isNull()) {
            return null;
        }
        String s = v.asText();
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static SecretKeySpec keySpec(String key) {
        return new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "AES");
    }
}
