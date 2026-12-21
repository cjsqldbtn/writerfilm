package com.ha.writerfilm.common.text;

import java.nio.charset.StandardCharsets;

/**
 * VARCHAR2(n) 컬럼은 기본(BYTE) 길이 기준이므로 한글 입력 시 글자 수 검증만으로는 ORA-12899가 날 수 있다.
 * DB 문자셋을 가장 보수적인 UTF-8(한글 3바이트)로 가정해 바이트 길이를 검증한다.
 */
public final class ByteLength {

    private ByteLength() {
    }

    public static int utf8(String s) {
        return s == null ? 0 : s.getBytes(StandardCharsets.UTF_8).length;
    }

    public static boolean fits(String s, int maxBytes) {
        return utf8(s) <= maxBytes;
    }
}
