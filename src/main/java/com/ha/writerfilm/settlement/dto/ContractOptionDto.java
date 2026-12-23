package com.ha.writerfilm.settlement.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 정산 입력 폼에서 고를 수 있는 계약 (삭제되지 않은 작품의 계약) */
@Getter
@Setter
@NoArgsConstructor
public class ContractOptionDto {
    private Long contractId;
    private Long publisherId;
    private String publisherName;
    private Long novelId;
    private String novelTitle;
    private BigDecimal royaltyRate;
    /** NEGOTIATING, ACTIVE, ENDED, CANCELLED */
    private String contractStatus;
    private LocalDate contractDate;
}
