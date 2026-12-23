package com.ha.writerfilm.publisher;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** PUBLISHER_CONTRACT (출판사 소유자 = 회원 범위로 제한) */
@Mapper
public interface ContractMapper {
    /** 회원의 계약 (publisherId, novelId는 선택 조건). 계약일 최신순 */
    List<ContractRow> findContracts(@Param("memberId") Long memberId, @Param("publisherId") Long publisherId,
            @Param("novelId") Long novelId);

    ContractRow findOne(@Param("memberId") Long memberId, @Param("contractId") Long contractId);

    /** 회원 소유 계약 행 잠금. 없으면 null */
    Long lockContract(@Param("memberId") Long memberId, @Param("contractId") Long contractId);

    int insert(ContractRow row);

    int update(ContractRow row);

    int delete(@Param("contractId") Long contractId);

    int countSettlements(@Param("contractId") Long contractId);
}
