package com.ha.writerfilm.publisher.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 출판 계약 */
@Getter
@Setter
@NoArgsConstructor
public class ContractDto {
    private Long contractId;
    private Long publisherId;
    private String publisherName;
    private Long novelId;
    private String novelTitle;
    /** 작품이 소프트 삭제됨 (계약 기록은 보존) */
    private boolean novelDeleted;
    private BigDecimal royaltyRate;
    private LocalDate contractDate;
    private String contractStatus;
    /** 이 계약의 정산 기록 수 (있으면 계약을 삭제할 수 없다) */
    private int settlementCount;
}
