package com.ha.writerfilm.storyboard;

import java.util.Arrays;
import java.util.stream.Collectors;

import com.ha.writerfilm.common.exception.ApiException;

/** 스토리보드 코드 값(VARCHAR2(30), DDL에 CHECK 제약 없음) 파싱. 허용 값이 아니면 400. */
final class StoryboardCodes {

    private StoryboardCodes() {
    }

    /** 값이 비어 있으면 defaultValue를 쓰고, defaultValue도 null이면 400 */
    static <E extends Enum<E>> E parse(Class<E> type, String value, String label, E defaultValue) {
        if (value == null || value.isBlank()) {
            if (defaultValue != null) {
                return defaultValue;
            }
            throw ApiException.badRequest(label + "이(가) 필요합니다.");
        }
        try {
            return Enum.valueOf(type, value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            String allowed = Arrays.stream(type.getEnumConstants()).map(Enum::name)
                    .collect(Collectors.joining(", "));
            throw ApiException.badRequest(label + "은(는) " + allowed + " 중 하나여야 합니다.");
        }
    }
}
