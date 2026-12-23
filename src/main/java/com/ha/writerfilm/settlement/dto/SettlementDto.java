package com.ha.writerfilm.settlement.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 정산 내역 한 건 (계약의 출판사·작품·배분율 포함) */
@Getter
@Setter
@NoArgsConstructor
public class SettlementDto {
    private Long settlementId;
    private Long contractId;
    private String settlementMonth;
    private BigDecimal grossAmount;
    private BigDecimal deductionAmount;
    private BigDecimal netAmount;
    private String paymentStatus;
    private LocalDate paymentDueDate;
    private LocalDate paidDate;
    private String memo;
    private Long publisherId;
    private String publisherName;
    private Long novelId;
    private String novelTitle;
    /** 작품이 소프트 삭제됨 (정산 기록은 계속 조회·통계에 포함) */
    private boolean novelDeleted;
    private BigDecimal royaltyRate;
    private String contractStatus;
}
