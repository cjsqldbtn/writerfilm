package com.ha.writerfilm.world;

import java.util.Locale;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.text.ByteLength;

/** 세계관 입력 검증 규칙 (VARCHAR2는 BYTE 기준이므로 UTF-8 바이트로 검사) */
public final class WorldRules {
    /** WORLD_SETTING.CATEGORY VARCHAR2(50) */
    public static final int CATEGORY_MAX_BYTES = 50;
    /** WORLD_SETTING.TITLE VARCHAR2(200) */
    public static final int TITLE_MAX_BYTES = 200;
    /** WORLD_RELATION.RELATION_TYPE VARCHAR2(50) */
    public static final int RELATION_TYPE_MAX_BYTES = 50;
    /** WORLD_SETTING.CONTENT(CLOB) 입력 상한 (글자 수) */
    public static final int CONTENT_MAX_LENGTH = 200_000;
    /** 키워드 검색어 최대 글자 수 */
    public static final int KEYWORD_MAX_LENGTH = 100;

    private WorldRules() {
    }

    public static String required(String value, int maxBytes, String label) {
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest(label + "을(를) 입력해 주세요.");
        }
        String v = value.strip();
        if (v.indexOf('\n') >= 0 || v.indexOf('\r') >= 0) {
            throw ApiException.badRequest(label + "은(는) 한 줄로 입력해 주세요.");
        }
        if (!ByteLength.fits(v, maxBytes)) {
            throw ApiException.badRequest(label + "이(가) 너무 깁니다. (최대 " + maxBytes + "바이트, 한글 약 "
                    + (maxBytes / 3) + "자)");
        }
        return v;
    }

    /** 본문: 줄바꿈 통일, 빈 본문은 null */
    public static String content(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String v = value.replace("\r\n", "\n").replace('\r', '\n').stripTrailing();
        if (v.codePointCount(0, v.length()) > CONTENT_MAX_LENGTH) {
            throw ApiException.badRequest("설정 본문은 " + CONTENT_MAX_LENGTH + "자 이하로 입력해 주세요.");
        }
        return v;
    }

    /** 검색 조건용 카테고리 (비어 있으면 null = 전체) */
    public static String categoryFilter(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    /** 검색어 (비어 있으면 null) */
    public static String keyword(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String v = value.strip();
        if (v.codePointCount(0, v.length()) > KEYWORD_MAX_LENGTH) {
            throw ApiException.badRequest("검색어는 " + KEYWORD_MAX_LENGTH + "자 이하로 입력해 주세요.");
        }
        return v;
    }

    /** LIKE 패턴용 이스케이프 ('\' 이스케이프 문자 사용) */
    public static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    /** 관계 중복 판정 키 (앞뒤 공백 제거, 대소문자 무시) */
    public static String relationTypeKey(String relationType) {
        return relationType == null ? "" : relationType.strip().toUpperCase(Locale.ROOT);
    }

    /**
     * 관계 추가 검증: 자기 자신 연결 금지, 같은 작품의 설정끼리만 연결.
     *
     * @param sourceNovelId 출발 설정의 작품
     * @param targetNovelId 대상 설정의 작품 (대상이 없으면 null)
     */
    public static void checkRelationTarget(Long sourceSettingId, Long sourceNovelId, Long targetSettingId,
            Long targetNovelId) {
        if (targetSettingId == null) {
            throw ApiException.badRequest("연결할 세계관 설정을 선택해 주세요.");
        }
        if (targetSettingId.equals(sourceSettingId)) {
            throw ApiException.badRequest("자기 자신과는 연결할 수 없습니다.");
        }
        if (targetNovelId == null) {
            throw ApiException.notFound("연결할 세계관 설정을 찾을 수 없습니다.");
        }
        if (!targetNovelId.equals(sourceNovelId)) {
            throw ApiException.badRequest("같은 작품의 세계관 설정끼리만 연결할 수 있습니다.");
        }
    }
}
