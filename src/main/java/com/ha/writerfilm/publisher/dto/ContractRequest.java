package com.ha.writerfilm.publisher.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 출판 계약 생성·수정 요청 */
@Getter
@Setter
@NoArgsConstructor
public class ContractRequest {
    private Long publisherId;
    private Long novelId;
    /** 수익 배분율(%) 0 ~ 100, 소수 둘째 자리까지 */
    private BigDecimal royaltyRate;
    /** 'YYYY-MM-DD' */
    private LocalDate contractDate;
    /** NEGOTIATING, ACTIVE, ENDED, CANCELLED */
    private String contractStatus;
}
