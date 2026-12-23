package com.ha.writerfilm.publisher;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.ha.writerfilm.publisher.dto.ContractDto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** PUBLISHER_CONTRACT 행 + 표시용 출판사명·작품명 */
@Getter
@Setter
@NoArgsConstructor
public class ContractRow {
    private Long contractId;
    private Long novelId;
    private Long publisherId;
    private BigDecimal royaltyRate;
    private LocalDate contractDate;
    private String contractStatus;

    /* 조회 전용 */
    private String publisherName;
    private String novelTitle;
    /** NOVEL.IS_DELETED (작품을 소프트 삭제해도 계약은 보존된다) */
    private Integer novelDeleted;
    /** 이 계약을 참조하는 SETTLEMENT 행 수 */
    private Integer settlementCount;

    public ContractStatus status() {
        return ContractStatus.fromDb(contractStatus);
    }

    public ContractDto toDto() {
        ContractDto d = new ContractDto();
        d.setContractId(contractId);
        d.setPublisherId(publisherId);
        d.setPublisherName(publisherName);
        d.setNovelId(novelId);
        d.setNovelTitle(novelTitle);
        d.setNovelDeleted(novelDeleted != null && novelDeleted == 1);
        d.setRoyaltyRate(royaltyRate);
        d.setContractDate(contractDate);
        d.setContractStatus(contractStatus);
        d.setSettlementCount(settlementCount == null ? 0 : settlementCount);
        return d;
    }
}
