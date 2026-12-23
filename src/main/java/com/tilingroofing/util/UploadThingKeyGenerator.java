package com.tilingroofing.util;

import org.sqids.Sqids;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

public final class UploadThingKeyGenerator {

    private static final String DEFAULT_ALPHABET =
            "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    private UploadThingKeyGenerator() {
    }

    public static String generateKey(String appId, String fileSeed) {
        String encodedFileSeed = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(fileSeed.getBytes(StandardCharsets.UTF_8));
        return encodedAppId(appId) + encodedFileSeed;
    }

    public static String encodedAppId(String appId) {
        return Sqids.builder()
                .alphabet(shuffle(DEFAULT_ALPHABET, appId))
                .minLength(12)
                .build()
                .encode(List.of((long) Math.abs(djb2(appId))));
    }

    private static int djb2(String s) {
        int h = 5381;
        int i = s.length();
        while (i > 0) {
            h = (h * 33) ^ s.charAt(--i);
        }
        return (h & 0xbfffffff) | ((h >>> 1) & 0x40000000);
    }

    private static String shuffle(String str, String seed) {
        char[] chars = str.toCharArray();
        int seedNum = djb2(seed);
        for (int i = 0; i < chars.length; i++) {
            int j = ((seedNum % (i + 1)) + i) % chars.length;
            j = ((j % chars.length) + chars.length) % chars.length;
            char temp = chars[i];
            chars[i] = chars[j];
            chars[j] = temp;
        }
        return new String(chars);
    }
}
