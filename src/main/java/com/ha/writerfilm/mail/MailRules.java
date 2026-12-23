package com.ha.writerfilm.mail;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.text.ByteLength;
import com.ha.writerfilm.mail.dto.MailRequest;
import com.ha.writerfilm.publisher.EmailRules;

/**
 * 메일 기록 입력 검증 (설계서 5.10, PUBLISHER_MAIL). DB 없이 동작하는 순수 로직.
 * 코드 값은 DDL CHECK 제약(CK_PMAIL_TYPE, CK_PMAIL_DIRECTION, CK_PMAIL_STATUS)과 같고, 길이는 UTF-8 바이트로 검사한다.
 */
public final class MailRules {
    public static final List<String> MAIL_TYPES = List.of("SUBMISSION", "REPLY", "CONTRACT", "REVISION", "SETTLEMENT",
            "ETC");
    public static final List<String> DIRECTIONS = List.of("IN", "OUT");
    public static final List<String> PROCESS_STATUSES = List.of("UNREAD", "CONFIRMED", "FOLLOW_UP");
    public static final String DEFAULT_PROCESS_STATUS = "UNREAD";

    public static final int SUBJECT_MAX_BYTES = 300;
    public static final int MEMO_MAX_BYTES = 2000;
    public static final int CONTACT_MAX_BYTES = 100;
    public static final int EMAIL_MAX_BYTES = 200;
    public static final LocalDateTime MAIL_AT_MIN = LocalDateTime.of(1900, 1, 1, 0, 0);
    public static final LocalDateTime MAIL_AT_MAX = LocalDateTime.of(2999, 12, 31, 23, 59, 59);

    private MailRules() {
    }

    /** 요청 검증 → 저장할 행 (mailId는 채우지 않음). 출판사·작품 소유권은 서비스에서 확인한다 */
    public static MailRow validate(MailRequest request) {
        if (request == null) {
            throw ApiException.badRequest("메일 기록 정보가 필요합니다.");
        }
        if (request.getPublisherId() == null) {
            throw ApiException.badRequest("출판사를 선택해 주세요.");
        }
        MailRow row = new MailRow();
        row.setPublisherId(request.getPublisherId());
        row.setNovelId(request.getNovelId());
        row.setContactName(singleLine(request.getContactName(), CONTACT_MAX_BYTES, "담당자", false));
        row.setEmailAddress(EmailRules.optional(request.getEmailAddress(), EMAIL_MAX_BYTES, "이메일 주소"));
        row.setMailType(code(request.getMailType(), MAIL_TYPES, "메일 구분", true));
        row.setDirection(code(request.getDirection(), DIRECTIONS, "수신/발신 구분", false));
        row.setSubject(singleLine(request.getSubject(), SUBJECT_MAX_BYTES, "제목", true));
        row.setMailAt(mailAt(request.getMailAt()));
        String status = code(request.getProcessStatus(), PROCESS_STATUSES, "처리 상태", false);
        row.setProcessStatus(status == null ? DEFAULT_PROCESS_STATUS : status);
        row.setMemo(memo(request.getMemo()));
        return row;
    }

    /** 코드 값 (대소문자 무시). 비어 있으면 required일 때 400, 아니면 null */
    public static String code(String value, List<String> allowed, String label, boolean required) {
        if (value == null || value.isBlank()) {
            if (required) {
                throw ApiException.badRequest(label + "을(를) 선택해 주세요.");
            }
            return null;
        }
        String v = value.strip().toUpperCase(Locale.ROOT);
        if (!allowed.contains(v)) {
            throw ApiException.badRequest(label + " 값이 올바르지 않습니다. (" + String.join(", ", allowed) + ")");
        }
        return v;
    }

    /** 한 줄 텍스트: 앞뒤 공백 제거, 제어 문자 불가, 바이트 길이 제한. 선택 항목이 비면 null */
    public static String singleLine(String value, int maxBytes, String label, boolean required) {
        if (value == null || value.isBlank()) {
            if (required) {
                throw ApiException.badRequest(label + "을(를) 입력해 주세요.");
            }
            return null;
        }
        String v = value.strip();
        for (int i = 0; i < v.length(); i++) {
            if (Character.isISOControl(v.charAt(i))) {
                throw ApiException.badRequest(label + "은(는) 한 줄로 입력해 주세요.");
            }
        }
        if (!ByteLength.fits(v, maxBytes)) {
            throw ApiException.badRequest(label + "이(가) 너무 깁니다. (최대 " + maxBytes + "바이트, 한글 약 "
                    + (maxBytes / 3) + "자)");
        }
        return v;
    }

    /** 메모: 여러 줄 허용, 끝 공백 제거, 비면 null, 2000바이트 이하 */
    public static String memo(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String v = value.stripTrailing();
        if (!ByteLength.fits(v, MEMO_MAX_BYTES)) {
            throw ApiException.badRequest("메모가 너무 깁니다. (최대 " + MEMO_MAX_BYTES + "바이트, 한글 약 "
                    + (MEMO_MAX_BYTES / 3) + "자)");
        }
        return v;
    }

    /** 메일 일시 (선택). 초 미만은 버린다 */
    public static LocalDateTime mailAt(LocalDateTime value) {
        if (value == null) {
            return null;
        }
        if (value.isBefore(MAIL_AT_MIN) || value.isAfter(MAIL_AT_MAX)) {
            throw ApiException.badRequest("메일 일시가 올바르지 않습니다.");
        }
        return value.withNano(0);
    }
}
