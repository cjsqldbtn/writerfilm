package com.ha.writerfilm.version;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import com.ha.writerfilm.common.text.TextCounter;

/** 원고 본문 해시 (WRITING_VERSION.CONTENT_HASH VARCHAR2(64) = SHA-256 소문자 16진수 64자) */
public final class ContentHash {

    private ContentHash() {
    }

    /** HTML 원문 그대로의 SHA-256. null은 빈 문자열로 본다. */
    public static String sha256(String content) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest((content == null ? "" : content).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256을 사용할 수 없습니다.", e);
        }
    }

    /** 태그를 제외한 본문이 공백뿐인지 */
    public static boolean isBlank(String html) {
        return TextCounter.toPlainText(html).isBlank();
    }
}
