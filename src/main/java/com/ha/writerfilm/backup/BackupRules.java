package com.ha.writerfilm.backup;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.text.ByteLength;

/**
 * 복원 입력 검증 규칙. 각 모듈의 생성·수정 API와 같은 규칙을 쓴다.
 * 공개된 규칙 클래스(NovelStatus, NovelDeadlinePolicy, StoryboardPolicy, WorldRules, PresetRules,
 * CharacterFieldType/Options/ValueValidator, MemberSettingsPolicy, EditorSettingsPolicy)는 그대로 호출하고,
 * 서비스 안의 private 규칙(작품·회차 제목, 캐릭터 기본 정보, 양식명)과 출판사·계약·정산·메일 규칙(DDL 기준)은 여기서 같은 값으로 둔다.
 * VARCHAR2는 BYTE 기준이므로 UTF-8 바이트로 검사한다. DB 없이 동작하는 순수 로직.
 */
public final class BackupRules {
    /** NOVEL.TITLE, CHAPTER.TITLE VARCHAR2(200) */
    static final int TITLE_MAX_BYTES = 200;
    /** NOVEL.TARGET_WORD_COUNT NUMBER(12) (NovelRequest와 같은 상한) */
    static final long TARGET_WORD_COUNT_MAX = 999_999_999_999L;
    /** CHARACTER.NAME, CHARACTER_FIELD.FIELD_NAME, 양식명·양식 항목명 VARCHAR2(100) */
    static final int NAME_MAX_BYTES = 100;
    /** HELP_TEXT, 양식 DESCRIPTION VARCHAR2(500) */
    static final int HELP_MAX_BYTES = 500;
    /** 작품당·양식당 속성 수 상한 (CharacterServiceImpl.MAX_FIELDS) */
    static final int MAX_FIELDS = 100;
    /** CHARACTER.AGE NUMBER(5) */
    static final int AGE_MAX = 99_999;
    /** CHARACTER.HEIGHT / WEIGHT NUMBER(5,1) */
    static final BigDecimal BODY_MAX = new BigDecimal("9999.9");

    /** PUBLISHER.PUBLISHER_NAME VARCHAR2(150), EMAIL VARCHAR2(200) */
    static final int PUBLISHER_NAME_MAX_BYTES = 150;
    static final int EMAIL_MAX_BYTES = 200;
    /** PUBLISHER_CONTRACT.ROYALTY_RATE NUMBER(5,2): 0 ~ 100 (%) */
    static final BigDecimal ROYALTY_MAX = new BigDecimal("100");
    static final Set<String> CONTRACT_STATUSES = Set.of("NEGOTIATING", "ACTIVE", "ENDED", "CANCELLED");
    /** SETTLEMENT 금액 NUMBER(15,2) */
    static final BigDecimal AMOUNT_MAX = new BigDecimal("9999999999999.99");
    static final Pattern SETTLEMENT_MONTH = Pattern.compile("^[0-9]{4}-(0[1-9]|1[0-2])$");
    static final Set<String> PAYMENT_STATUSES = Set.of("PENDING", "PAID");
    /** SETTLEMENT.MEMO, PUBLISHER_MAIL.MEMO VARCHAR2(2000) */
    static final int MEMO_MAX_BYTES = 2000;
    /** PUBLISHER_MAIL: CONTACT_NAME 100, EMAIL_ADDRESS 200, SUBJECT 300 */
    static final int CONTACT_MAX_BYTES = 100;
    static final int SUBJECT_MAX_BYTES = 300;
    static final Set<String> MAIL_TYPES = Set.of("SUBMISSION", "REPLY", "CONTRACT", "REVISION", "SETTLEMENT", "ETC");
    static final Set<String> DIRECTIONS = Set.of("IN", "OUT");
    static final Set<String> PROCESS_STATUSES = Set.of("UNREAD", "CONFIRMED", "FOLLOW_UP");
    /** Oracle DATE 범위 안의 합리적인 연도 */
    static final int MIN_YEAR = 1900;
    static final int MAX_YEAR = 9999;

    private BackupRules() {
    }

    // ===================== 공통 문자열 =====================

    /** 앞뒤 공백 제거 후 필수·바이트 길이 검사 (여러 줄 허용) */
    public static String required(String value, int maxBytes, String label) {
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest(label + "을(를) 입력해 주세요.");
        }
        String v = value.strip();
        if (!ByteLength.fits(v, maxBytes)) {
            throw ApiException.badRequest(label + "이(가) 너무 깁니다. (최대 " + maxBytes + "바이트, 한글 약 "
                    + (maxBytes / 3) + "자)");
        }
        return v;
    }

    /** 비어 있으면 null, 아니면 {@link #required} */
    public static String optional(String value, int maxBytes, String label) {
        return value == null || value.isBlank() ? null : required(value, maxBytes, label);
    }

    /** 한 줄 필수 문자열 */
    public static String requiredLine(String value, int maxBytes, String label) {
        String v = required(value, maxBytes, label);
        if (v.indexOf('\n') >= 0 || v.indexOf('\r') >= 0) {
            throw ApiException.badRequest(label + "은(는) 한 줄로 입력해 주세요.");
        }
        return v;
    }

    /** 한 줄 선택 문자열 (비어 있으면 null) */
    public static String optionalLine(String value, int maxBytes, String label) {
        return value == null || value.isBlank() ? null : requiredLine(value, maxBytes, label);
    }

    /** 이름 중복 판정 키: 유니크 인덱스 UPPER(TRIM(name))와 같은 기준 */
    public static String nameKey(String name) {
        return name == null ? "" : name.strip().toUpperCase(Locale.ROOT);
    }

    static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    // ===================== 작품·회차 =====================

    /** NovelServiceImpl.validTitle과 같은 규칙 */
    public static String novelTitle(String title) {
        String trimmed = title == null ? "" : title.trim();
        if (trimmed.isEmpty()) {
            throw ApiException.badRequest("작품 제목을 입력해 주세요.");
        }
        if (!ByteLength.fits(trimmed, TITLE_MAX_BYTES)) {
            throw ApiException.badRequest("작품 제목이 너무 깁니다. (최대 200바이트, 한글 약 66자)");
        }
        return trimmed;
    }

    /** NovelRequest: 0 이상 999,999,999,999 이하. 값이 없으면 0 (DB 기본값) */
    public static long targetWordCount(Long value) {
        if (value == null) {
            return 0L;
        }
        if (value < 0) {
            throw ApiException.badRequest("목표 글자 수는 0 이상이어야 합니다.");
        }
        if (value > TARGET_WORD_COUNT_MAX) {
            throw ApiException.badRequest("목표 글자 수가 너무 큽니다.");
        }
        return value;
    }

    /** ChapterServiceImpl.validTitle과 같은 규칙 */
    public static String chapterTitle(String title) {
        String trimmed = title == null ? "" : title.trim();
        if (trimmed.isEmpty()) {
            throw ApiException.badRequest("회차 제목을 입력해 주세요.");
        }
        if (!ByteLength.fits(trimmed, TITLE_MAX_BYTES)) {
            throw ApiException.badRequest("회차 제목이 너무 깁니다. (최대 200바이트, 한글 약 66자)");
        }
        return trimmed;
    }

    /** 회차 본문 HTML: null은 빈 원고, 상한 초과는 400 */
    public static String chapterContent(String content) {
        if (content == null) {
            return "";
        }
        if (content.length() > BackupLimits.CHAPTER_CONTENT_MAX_LENGTH) {
            throw ApiException.badRequest("회차 본문이 너무 깁니다. (최대 " + BackupLimits.CHAPTER_CONTENT_MAX_LENGTH + "자)");
        }
        return content;
    }

    /** 스토리보드 항목 내용: null은 빈 내용(StoryboardServiceImpl과 같음) */
    public static String sbItemContent(String content) {
        if (content == null) {
            return "";
        }
        if (content.length() > BackupLimits.SB_ITEM_CONTENT_MAX_LENGTH) {
            throw ApiException.badRequest("스토리보드 항목 내용이 너무 깁니다. (최대 "
                    + BackupLimits.SB_ITEM_CONTENT_MAX_LENGTH + "자)");
        }
        return content;
    }

    // ===================== 캐릭터 =====================

    /** CharacterServiceImpl.validBasic의 나이 규칙 */
    public static Integer age(Integer age) {
        if (age != null && (age < 0 || age > AGE_MAX)) {
            throw ApiException.badRequest("나이는 0~" + AGE_MAX + " 사이로 입력해 주세요.");
        }
        return age;
    }

    /** CharacterServiceImpl.validBody: NUMBER(5,1), 0 ~ 9999.9 */
    public static BigDecimal body(BigDecimal value, String label) {
        if (value == null) {
            return null;
        }
        BigDecimal rounded = value.setScale(1, RoundingMode.HALF_UP);
        if (rounded.signum() < 0 || rounded.compareTo(BODY_MAX) > 0) {
            throw ApiException.badRequest(label + "은(는) 0~" + BODY_MAX.toPlainString() + " 사이로 입력해 주세요.");
        }
        return rounded;
    }

    // ===================== 출판사·계약·정산·메일 (DDL 기준) =====================

    public static String publisherName(String value) {
        return requiredLine(value, PUBLISHER_NAME_MAX_BYTES, "출판사명");
    }

    public static String email(String value, String label) {
        return optionalLine(value, EMAIL_MAX_BYTES, label);
    }

    /** 수익 배분율: 0 ~ 100, 소수 둘째 자리 */
    public static BigDecimal royaltyRate(BigDecimal value) {
        if (value == null) {
            throw ApiException.badRequest("수익 배분율을 입력해 주세요.");
        }
        BigDecimal rounded = value.setScale(2, RoundingMode.HALF_UP);
        if (rounded.signum() < 0 || rounded.compareTo(ROYALTY_MAX) > 0) {
            throw ApiException.badRequest("수익 배분율은 0 ~ 100% 사이여야 합니다.");
        }
        return rounded;
    }

    public static LocalDate requiredDate(LocalDate value, String label) {
        if (value == null) {
            throw ApiException.badRequest(label + "을(를) 입력해 주세요.");
        }
        return optionalDate(value, label);
    }

    public static LocalDate optionalDate(LocalDate value, String label) {
        if (value != null && (value.getYear() < MIN_YEAR || value.getYear() > MAX_YEAR)) {
            throw ApiException.badRequest(label + "이(가) 올바르지 않습니다.");
        }
        return value;
    }

    /** 코드 값: 비어 있으면 기본값(없으면 400), 허용 값이 아니면 400 */
    public static String code(String value, Set<String> allowed, String defaultValue, String label) {
        if (blank(value)) {
            if (defaultValue != null) {
                return defaultValue;
            }
            throw ApiException.badRequest(label + "이(가) 필요합니다.");
        }
        String v = value.strip().toUpperCase(Locale.ROOT);
        if (!allowed.contains(v)) {
            throw ApiException.badRequest(label + "은(는) " + String.join(", ", allowed.stream().sorted().toList())
                    + " 중 하나여야 합니다.");
        }
        return v;
    }

    public static String settlementMonth(String value) {
        String v = value == null ? "" : value.strip();
        if (!SETTLEMENT_MONTH.matcher(v).matches()) {
            throw ApiException.badRequest("정산 월은 YYYY-MM 형식이어야 합니다.");
        }
        return v;
    }

    /** 금액 NUMBER(15,2): 값이 없으면 0, 소수 둘째 자리로 반올림 */
    public static BigDecimal amount(BigDecimal value, String label) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2);
        }
        BigDecimal rounded = value.setScale(2, RoundingMode.HALF_UP);
        if (rounded.abs().compareTo(AMOUNT_MAX) > 0) {
            throw ApiException.badRequest(label + "이(가) 너무 큽니다.");
        }
        return rounded;
    }

    public static String memo(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String v = value.replace("\r\n", "\n").replace('\r', '\n').strip();
        if (!ByteLength.fits(v, MEMO_MAX_BYTES)) {
            throw ApiException.badRequest("메모가 너무 깁니다. (최대 " + MEMO_MAX_BYTES + "바이트, 한글 약 "
                    + (MEMO_MAX_BYTES / 3) + "자)");
        }
        return v;
    }
}
