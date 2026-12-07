package com.lans.scm.util;

import java.util.Base64;
import java.util.UUID;

public class UUIDUtils {

    public static String generateUuid(int number){
        String uuid = UUID.randomUUID().toString().replaceAll("-","");
        String uuid_short = uuid.substring(32-number).toUpperCase();
            return  uuid_short;
    }
    // "加密"
    public static String encodeBase64(String text) {
        return Base64.getEncoder().encodeToString(text.getBytes());
    }

    // "解密"
    public static String decodeBase64(String encoded) {
        return new String(Base64.getDecoder().decode(encoded));
    }
}
