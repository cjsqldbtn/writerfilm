package com.ha.writerfilm.settlement.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 정산 등록·수정 요청 (설계서 5.11) */
@Getter
@Setter
@NoArgsConstructor
public class SettlementRequest {
    private Long contractId;
    /** YYYY-MM */
    private String settlementMonth;
    private BigDecimal grossAmount;
    /** 비우면 0 */
    private BigDecimal deductionAmount;
    /** 비우면 총매출 − 공제액. 배분·공제 방식을 시스템이 고정하지 않으므로 직접 입력할 수 있다 */
    private BigDecimal netAmount;
    /** PENDING(기본) / PAID */
    private String paymentStatus;
    private LocalDate paymentDueDate;
    /** PAID인데 비우면 오늘, PENDING이면 무시(비움) */
    private LocalDate paidDate;
    private String memo;
}
