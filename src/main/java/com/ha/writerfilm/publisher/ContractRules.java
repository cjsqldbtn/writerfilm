package com.ha.writerfilm.publisher;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.publisher.dto.ContractRequest;

/** 출판 계약 입력 검증 (PUBLISHER_CONTRACT). DB 없이 동작하는 순수 로직. */
public final class ContractRules {
    public static final BigDecimal ROYALTY_MIN = BigDecimal.ZERO;
    public static final BigDecimal ROYALTY_MAX = new BigDecimal("100");
    /** ROYALTY_RATE NUMBER(5,2) */
    public static final int ROYALTY_SCALE = 2;
    public static final LocalDate DATE_MIN = LocalDate.of(1900, 1, 1);
    public static final LocalDate DATE_MAX = LocalDate.of(2999, 12, 31);

    private ContractRules() {
    }

    /** 요청 검증 → 저장할 행 (contractId는 채우지 않음). 작품·출판사 소유권은 서비스에서 확인한다. */
    public static ContractRow validate(ContractRequest request) {
        if (request == null) {
            throw ApiException.badRequest("계약 정보가 필요합니다.");
        }
        if (request.getPublisherId() == null) {
            throw ApiException.badRequest("출판사를 선택해 주세요.");
        }
        if (request.getNovelId() == null) {
            throw ApiException.badRequest("작품을 선택해 주세요.");
        }
        ContractRow row = new ContractRow();
        row.setPublisherId(request.getPublisherId());
        row.setNovelId(request.getNovelId());
        row.setRoyaltyRate(royaltyRate(request.getRoyaltyRate()));
        row.setContractDate(contractDate(request.getContractDate()));
        row.setContractStatus(ContractStatus.parse(request.getContractStatus()).name());
        return row;
    }

    /** 수익 배분율: 0 ~ 100, 소수 둘째 자리까지 (반올림하지 않고 초과 자릿수는 400) */
    public static BigDecimal royaltyRate(BigDecimal value) {
        if (value == null) {
            throw ApiException.badRequest("수익 배분율(%)을 입력해 주세요.");
        }
        if (value.compareTo(ROYALTY_MIN) < 0 || value.compareTo(ROYALTY_MAX) > 0) {
            throw ApiException.badRequest("수익 배분율은 0 ~ 100% 사이여야 합니다.");
        }
        BigDecimal v = value.stripTrailingZeros();
        if (v.scale() > ROYALTY_SCALE) {
            throw ApiException.badRequest("수익 배분율은 소수 둘째 자리까지 입력할 수 있습니다.");
        }
        return v.setScale(ROYALTY_SCALE);
    }

    public static LocalDate contractDate(LocalDate value) {
        if (value == null) {
            throw ApiException.badRequest("계약일을 입력해 주세요.");
        }
        if (value.isBefore(DATE_MIN) || value.isAfter(DATE_MAX)) {
            throw ApiException.badRequest("계약일이 올바르지 않습니다.");
        }
        return value;
    }
}
