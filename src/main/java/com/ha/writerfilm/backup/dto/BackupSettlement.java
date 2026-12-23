package com.ha.writerfilm.backup.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** SETTLEMENT: contractId는 contracts[].id 참조 */
@Getter
@Setter
@NoArgsConstructor
public class BackupSettlement {
    private Long id;
    private Long contractId;
    private String settlementMonth;
    private BigDecimal grossAmount;
    private BigDecimal deductionAmount;
    private BigDecimal netAmount;
    private String paymentStatus;
    private LocalDate paymentDueDate;
    private LocalDate paidDate;
    private String memo;
}
