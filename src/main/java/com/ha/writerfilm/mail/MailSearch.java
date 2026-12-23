package com.ha.writerfilm.mail;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.publisher.ContractFilter;

import lombok.Getter;

/**
 * 메일 정리함 검색 조건 (mailMapper.xml search/count의 파라미터). {@link #of}가 요청 값을 검증·정규화한다.
 * 날짜 범위는 NVL(MAIL_AT, CREATED_AT) 기준, to는 그날 끝까지 포함한다.
 */
@Getter
public final class MailSearch {
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;
    public static final int MAX_QUERY_LENGTH = 100;
    /** novelId 파라미터에서 작품 공통 기록(NOVEL_ID IS NULL)을 뜻하는 값 */
    public static final String NOVEL_NONE = "none";

    private final Long memberId;
    private final Long publisherId;
    private final Long novelId;
    /** 작품 공통 기록만 */
    private final boolean commonOnly;
    private final String mailType;
    private final String processStatus;
    private final String direction;
    private final LocalDateTime fromAt;
    /** 이 시각 미만 (to 날짜 다음 날 0시) */
    private final LocalDateTime toAt;
    /** 대문자로 바꾼 검색어 (출판사명·이메일 주소·담당자·제목) */
    private final String q;
    /** ACTIVE / ENDED / NONE (null이면 조건 없음) */
    private final String contractStatus;
    private final int page;
    private final int size;

    private MailSearch(Builder b) {
        this.memberId = b.memberId;
        this.publisherId = b.publisherId;
        this.novelId = b.novelId;
        this.commonOnly = b.commonOnly;
        this.mailType = b.mailType;
        this.processStatus = b.processStatus;
        this.direction = b.direction;
        this.fromAt = b.fromAt;
        this.toAt = b.toAt;
        this.q = b.q;
        this.contractStatus = b.contractStatus;
        this.page = b.page;
        this.size = b.size;
    }

    /** ROWNUM 페이징: RN &gt; startRow AND ROWNUM &lt;= endRow */
    public int getStartRow() {
        return (page - 1) * size;
    }

    public int getEndRow() {
        return page * size;
    }

    public static MailSearch of(Long memberId, Long publisherId, String novelId, String mailType, String processStatus,
            String direction, LocalDate from, LocalDate to, String q, String contractStatus, Integer page,
            Integer size) {
        Builder b = new Builder();
        b.memberId = memberId;
        b.publisherId = publisherId;
        if (novelId != null && !novelId.isBlank()) {
            String v = novelId.strip();
            if (NOVEL_NONE.equalsIgnoreCase(v)) {
                b.commonOnly = true;
            } else {
                try {
                    b.novelId = Long.valueOf(v);
                } catch (NumberFormatException e) {
                    throw ApiException.badRequest("작품 조건이 올바르지 않습니다.");
                }
            }
        }
        b.mailType = MailRules.code(mailType, MailRules.MAIL_TYPES, "메일 구분", false);
        b.processStatus = MailRules.code(processStatus, MailRules.PROCESS_STATUSES, "처리 상태", false);
        b.direction = MailRules.code(direction, MailRules.DIRECTIONS, "수신/발신 구분", false);
        if (from != null && to != null && from.isAfter(to)) {
            throw ApiException.badRequest("시작일이 종료일보다 늦습니다.");
        }
        b.fromAt = from == null ? null : from.atStartOfDay();
        b.toAt = to == null ? null : to.plusDays(1).atStartOfDay();
        if (q != null && !q.isBlank()) {
            String v = q.strip();
            if (v.length() > MAX_QUERY_LENGTH) {
                throw ApiException.badRequest("검색어는 " + MAX_QUERY_LENGTH + "자 이하로 입력해 주세요.");
            }
            b.q = v.toUpperCase(Locale.ROOT);
        }
        ContractFilter cf = ContractFilter.parse(contractStatus);
        b.contractStatus = cf == ContractFilter.ALL ? null : cf.name();
        b.page = page == null ? 1 : page;
        if (b.page < 1) {
            throw ApiException.badRequest("페이지는 1 이상이어야 합니다.");
        }
        b.size = size == null ? DEFAULT_SIZE : size;
        if (b.size < 1 || b.size > MAX_SIZE) {
            throw ApiException.badRequest("한 페이지 크기는 1 ~ " + MAX_SIZE + " 사이여야 합니다.");
        }
        if ((long) b.page * b.size > Integer.MAX_VALUE) {
            throw ApiException.badRequest("페이지가 너무 큽니다.");
        }
        return new MailSearch(b);
    }

    private static final class Builder {
        Long memberId;
        Long publisherId;
        Long novelId;
        boolean commonOnly;
        String mailType;
        String processStatus;
        String direction;
        LocalDateTime fromAt;
        LocalDateTime toAt;
        String q;
        String contractStatus;
        int page;
        int size;
    }
}
