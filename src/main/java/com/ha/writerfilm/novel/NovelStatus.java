package com.ha.writerfilm.novel;

import java.util.Arrays;
import java.util.stream.Collectors;

import com.ha.writerfilm.common.exception.ApiException;

/**
 * 작품 상태 (NOVEL.STATUS, VARCHAR2(30)). DDL에 CHECK 제약이 없으므로 애플리케이션에서 아래 값만 허용한다.
 * <ul>
 * <li>PLANNING - 기획 중 (생성 시 기본값)</li>
 * <li>WRITING - 연재/집필 중</li>
 * <li>PAUSED - 휴재/일시 중단</li>
 * <li>COMPLETED - 완결</li>
 * </ul>
 */
public enum NovelStatus {
    PLANNING, WRITING, PAUSED, COMPLETED;

    public static NovelStatus parse(String value) {
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest("작품 상태가 필요합니다.");
        }
        try {
            return NovelStatus.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("작품 상태는 " + allowed() + " 중 하나여야 합니다.");
        }
    }

    private static String allowed() {
        return Arrays.stream(values()).map(Enum::name).collect(Collectors.joining(", "));
    }
}
