package com.ha.writerfilm.settlement;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.text.ByteLength;
import com.ha.writerfilm.settlement.dto.SettlementRequest;

/**
 * 정산 입력 검증 (설계서 5.11, SETTLEMENT). DB 없이 동작하는 순수 로직.
 * 금액은 NUMBER(15,2): 소수 둘째 자리까지 반올림, 정수부 13자리 이하.
 */
public final class SettlementRules {
    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_PAID = "PAID";
    public static final Set<String> STATUSES = Set.of(STATUS_PENDING, STATUS_PAID);

    /** NUMBER(15,2) 최댓값 */
    public static final BigDecimal AMOUNT_MAX = new BigDecimal("9999999999999.99");
    /** MEMO VARCHAR2(2000) (BYTE 기준) */
    public static final int MEMO_MAX_BYTES = 2000;
    /** 정산 월로 받는 연도 범위 */
    public static final int YEAR_MIN = 1990;
    public static final int YEAR_MAX = 2100;

    private static final Pattern MONTH_PATTERN = Pattern.compile("^[0-9]{4}-(0[1-9]|1[0-2])$");

    private SettlementRules() {
    }

    /**
     * 요청을 검증하고 저장할 값으로 정규화한 행을 만든다 (settlementId는 채우지 않음).
     *
     * @param today 지급 완료인데 지급일이 없을 때 쓸 오늘 날짜 (app.time-zone 기준)
     */
    public static SettlementRow validate(SettlementRequest request, LocalDate today) {
        if (request == null) {
            throw ApiException.badRequest("정산 값이 필요합니다.");
        }
        if (request.getContractId() == null) {
            throw ApiException.badRequest("계약을 선택해 주세요.");
        }
        SettlementRow row = new SettlementRow();
        row.setContractId(request.getContractId());
        row.setSettlementMonth(month(request.getSettlementMonth()));

        BigDecimal gross = amount(request.getGrossAmount(), "총매출", true);
        BigDecimal deduction = request.getDeductionAmount() == null ? BigDecimal.ZERO.setScale(2)
                : amount(request.getDeductionAmount(), "공제액", true);
        row.setGrossAmount(gross);
        row.setDeductionAmount(deduction);
        row.setNetAmount(net(request.getNetAmount(), gross, deduction));

        String status = status(request.getPaymentStatus());
        row.setPaymentStatus(status);
        row.setPaymentDueDate(request.getPaymentDueDate());
        row.setPaidDate(paidDate(status, request.getPaidDate(), today));
        row.setMemo(memo(request.getMemo()));
        return row;
    }

    /** 정산 월: YYYY-MM (01~12월), 연도 범위 검사 */
    public static String month(String value) {
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest("정산 월을 입력해 주세요.");
        }
        String v = value.strip();
        if (!MONTH_PATTERN.matcher(v).matches()) {
            throw ApiException.badRequest("정산 월은 YYYY-MM 형식이어야 합니다. (예: 2026-11)");
        }
        checkYear(Integer.parseInt(v.substring(0, 4)));
        return v;
    }

    public static void checkYear(int year) {
        if (year < YEAR_MIN || year > YEAR_MAX) {
            throw ApiException.badRequest("연도는 " + YEAR_MIN + " ~ " + YEAR_MAX + " 사이여야 합니다.");
        }
    }

    /**
     * 금액: 소수 둘째 자리 반올림 후 범위 검사.
     *
     * @param nonNegative true면 0 이상만 허용
     */
    public static BigDecimal amount(BigDecimal value, String label, boolean nonNegative) {
        if (value == null) {
            throw ApiException.badRequest(label + "을(를) 입력해 주세요.");
        }
        BigDecimal v = value.setScale(2, RoundingMode.HALF_UP);
        if (nonNegative && v.signum() < 0) {
            throw ApiException.badRequest(label + "은(는) 0 이상이어야 합니다.");
        }
        if (v.abs().compareTo(AMOUNT_MAX) > 0) {
            throw ApiException.badRequest(label + "이(가) 너무 큽니다. (최대 9,999,999,999,999.99)");
        }
        return v;
    }

    /**
     * 실수령액: 비우면 총매출 − 공제액. 직접 입력한 값은 그대로 쓴다(음수 허용: 선인세 차감 등).
     */
    public static BigDecimal net(BigDecimal value, BigDecimal gross, BigDecimal deduction) {
        if (value == null) {
            return amount(gross.subtract(deduction), "실수령액", false);
        }
        return amount(value, "실수령액", false);
    }

    /** 지급 상태: 비우면 PENDING, 대소문자 무시 */
    public static String status(String value) {
        if (value == null || value.isBlank()) {
            return STATUS_PENDING;
        }
        String v = value.strip().toUpperCase(Locale.ROOT);
        if (!STATUSES.contains(v)) {
            throw ApiException.badRequest("지급 상태는 PENDING(지급 예정), PAID(지급 완료) 중 하나여야 합니다.");
        }
        return v;
    }

    /** PAID: 지급일이 없으면 오늘 / PENDING: 지급일을 비운다 */
    public static LocalDate paidDate(String status, LocalDate paidDate, LocalDate today) {
        if (STATUS_PAID.equals(status)) {
            return paidDate != null ? paidDate : today;
        }
        return null;
    }

    /** 메모: 앞뒤 공백 제거, 비면 null, 2000바이트 이하 */
    public static String memo(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String v = value.strip();
        if (!ByteLength.fits(v, MEMO_MAX_BYTES)) {
            throw ApiException.badRequest("메모가 너무 깁니다. (최대 " + MEMO_MAX_BYTES + "바이트, 한글 약 "
                    + (MEMO_MAX_BYTES / 3) + "자)");
        }
        return v;
    }
}
