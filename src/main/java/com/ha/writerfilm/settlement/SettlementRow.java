package com.ha.writerfilm.settlement;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.ha.writerfilm.settlement.dto.SettlementDto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** SETTLEMENT 행 + 조회 시 조인한 계약·출판사·작품 정보 */
@Getter
@Setter
@NoArgsConstructor
public class SettlementRow {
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

    // 조회 전용 (조인)
    private Long publisherId;
    private String publisherName;
    private Long novelId;
    private String novelTitle;
    /** NOVEL.IS_DELETED (0/1) */
    private Integer novelDeleted;
    private BigDecimal royaltyRate;
    private String contractStatus;

    public boolean isPaid() {
        return SettlementRules.STATUS_PAID.equals(paymentStatus);
    }

    public boolean isNovelDeletedFlag() {
        return novelDeleted != null && novelDeleted == 1;
    }

    public SettlementDto toDto() {
        SettlementDto d = new SettlementDto();
        d.setSettlementId(settlementId);
        d.setContractId(contractId);
        d.setSettlementMonth(settlementMonth);
        d.setGrossAmount(grossAmount);
        d.setDeductionAmount(deductionAmount);
        d.setNetAmount(netAmount);
        d.setPaymentStatus(paymentStatus);
        d.setPaymentDueDate(paymentDueDate);
        d.setPaidDate(paidDate);
        d.setMemo(memo);
        d.setPublisherId(publisherId);
        d.setPublisherName(publisherName);
        d.setNovelId(novelId);
        d.setNovelTitle(novelTitle);
        d.setNovelDeleted(isNovelDeletedFlag());
        d.setRoyaltyRate(royaltyRate);
        d.setContractStatus(contractStatus);
        return d;
    }
}
