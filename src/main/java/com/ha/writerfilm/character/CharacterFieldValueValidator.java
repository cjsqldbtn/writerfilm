package com.ha.writerfilm.character;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;

import com.ha.writerfilm.common.exception.ApiException;

/**
 * 캐릭터 사용자 정의 속성 값 검증 및 정규화 (설계서 5.8). 값은 CHARACTER_FIELD_VALUE.FIELD_VALUE(CLOB)에 문자열로 저장한다.
 *
 * <ul>
 * <li>빈 값은 null(값 없음 → 행 삭제)로 정규화한다. 체크형의 false도 값 없음으로 본다.</li>
 * <li>TEXT: 한 줄, {@value #TEXT_MAX_LENGTH}자 이하 (앞뒤 공백 제거)</li>
 * <li>TEXTAREA: 여러 줄, {@value #TEXTAREA_MAX_LENGTH}자 이하 (줄바꿈은 \n으로 통일)</li>
 * <li>NUMBER: 십진수 (천 단위 쉼표 허용, 지수 표기·무한대 불가). 끝자리 0을 없앤 일반 표기로 저장</li>
 * <li>DATE: yyyy-MM-dd</li>
 * <li>SELECT: 선택지가 있으면 그중 하나. 선택지 정보가 없으면 한 줄 {@value #SELECT_MAX_LENGTH}자 이하</li>
 * <li>CHECK: true/false (1/0, Y/N 허용) → "true" 또는 값 없음</li>
 * </ul>
 */
public final class CharacterFieldValueValidator {
    static final int TEXT_MAX_LENGTH = 1000;
    static final int TEXTAREA_MAX_LENGTH = 20000;
    static final int SELECT_MAX_LENGTH = CharacterFieldOptions.MAX_OPTION_LENGTH;
    /** 숫자 정규화 결과 최대 길이 (부호·소수점 포함) */
    static final int NUMBER_MAX_LENGTH = 40;

    public static final String CHECKED = "true";

    private CharacterFieldValueValidator() {
    }

    /**
     * @param fieldName 오류 메시지에 표시할 속성명
     * @param options   선택형 선택지 (없으면 빈 목록 또는 null)
     * @return 저장할 값. null이면 값 없음
     * @throws ApiException 타입에 맞지 않는 값이면 400
     */
    public static String normalize(String fieldName, CharacterFieldType type, List<String> options, String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String label = "'" + fieldName + "'";
        switch (type) {
            case TEXT: {
                String v = raw.strip();
                if (v.indexOf('\n') >= 0 || v.indexOf('\r') >= 0) {
                    throw ApiException.badRequest(label + " 항목은 한 줄로 입력해 주세요.");
                }
                checkLength(label, v, TEXT_MAX_LENGTH);
                return v;
            }
            case TEXTAREA: {
                String v = raw.replace("\r\n", "\n").replace('\r', '\n').stripTrailing();
                checkLength(label, v, TEXTAREA_MAX_LENGTH);
                return v;
            }
            case NUMBER:
                return normalizeNumber(label, raw);
            case DATE:
                try {
                    return LocalDate.parse(raw.strip()).toString();
                } catch (DateTimeParseException e) {
                    throw ApiException.badRequest(label + " 항목은 날짜(YYYY-MM-DD)로 입력해 주세요.");
                }
            case SELECT: {
                String v = raw.strip();
                if (options != null && !options.isEmpty()) {
                    if (!options.contains(v)) {
                        throw ApiException.badRequest(label + " 항목의 선택지에 없는 값입니다: " + v);
                    }
                    return v;
                }
                if (v.indexOf('\n') >= 0 || v.indexOf('\r') >= 0) {
                    throw ApiException.badRequest(label + " 항목은 한 줄로 입력해 주세요.");
                }
                checkLength(label, v, SELECT_MAX_LENGTH);
                return v;
            }
            case CHECK: {
                String v = raw.strip().toLowerCase(Locale.ROOT);
                switch (v) {
                    case "true", "1", "y", "yes", "on":
                        return CHECKED;
                    case "false", "0", "n", "no", "off":
                        return null;
                    default:
                        throw ApiException.badRequest(label + " 항목은 체크 여부(true/false)로 입력해 주세요.");
                }
            }
            default:
                throw ApiException.badRequest("지원하지 않는 입력 타입입니다: " + type);
        }
    }

    /** 다른 타입으로 바뀐 속성의 기존 값 변환. 새 타입에 맞지 않으면 null(삭제 대상) */
    public static String convertOrNull(CharacterFieldType newType, List<String> options, String storedValue) {
        try {
            return normalize("", newType, options, storedValue);
        } catch (ApiException e) {
            return null;
        }
    }

    private static String normalizeNumber(String label, String raw) {
        String v = raw.strip().replace(",", "");
        if (!v.matches("[+-]?(\\d+(\\.\\d*)?|\\.\\d+)")) {
            throw ApiException.badRequest(label + " 항목은 숫자로 입력해 주세요.");
        }
        BigDecimal number = new BigDecimal(v);
        String plain = number.signum() == 0 ? "0" : number.stripTrailingZeros().toPlainString();
        if (plain.length() > NUMBER_MAX_LENGTH) {
            throw ApiException.badRequest(label + " 항목의 숫자가 너무 깁니다.");
        }
        return plain;
    }

    private static void checkLength(String label, String v, int max) {
        if (v.codePointCount(0, v.length()) > max) {
            throw ApiException.badRequest(label + " 항목은 " + max + "자 이하로 입력해 주세요.");
        }
    }
}
