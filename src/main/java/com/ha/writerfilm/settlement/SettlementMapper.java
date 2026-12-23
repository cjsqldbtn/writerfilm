package com.ha.writerfilm.settlement;

import java.time.LocalDate;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ha.writerfilm.settlement.dto.ContractOptionDto;

/**
 * SETTLEMENT. 정산은 계약의 출판사(PUBLISHER.MEMBER_ID)와 작품(NOVEL.MEMBER_ID)이 모두 회원 것일 때만 보인다.
 */
@Mapper
public interface SettlementMapper {

    /** 정산 입력에 쓸 수 있는 계약 (삭제되지 않은 작품) */
    List<ContractOptionDto> findContractOptions(@Param("memberId") Long memberId);

    /** 회원 소유이고 작품이 삭제되지 않은 계약 (없으면 null) */
    ContractOptionDto findContract(@Param("memberId") Long memberId, @Param("contractId") Long contractId);

    /** 조건 조회 (정산 월 최신순, 출판사명, 작품명) */
    List<SettlementRow> findList(@Param("memberId") Long memberId, @Param("f") SettlementFilter filter);

    SettlementRow findOne(@Param("memberId") Long memberId, @Param("settlementId") Long settlementId);

    /** 지급 예정(PENDING)이고 예정일이 until 이전(포함)인 건 */
    List<SettlementRow> findPendingDue(@Param("memberId") Long memberId, @Param("until") LocalDate until);

    /** 같은 계약·같은 월의 정산 개수 (excludeId 제외) */
    int countDuplicate(@Param("contractId") Long contractId, @Param("settlementMonth") String settlementMonth,
            @Param("excludeId") Long excludeId);

    int insert(SettlementRow row);

    int update(SettlementRow row);

    int updatePaymentStatus(@Param("settlementId") Long settlementId, @Param("paymentStatus") String paymentStatus,
            @Param("paidDate") LocalDate paidDate);

    int delete(@Param("settlementId") Long settlementId);
}
