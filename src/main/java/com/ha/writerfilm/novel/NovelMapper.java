package com.ha.writerfilm.novel;

import java.time.LocalDate;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ha.writerfilm.novel.dto.NovelContractDto;
import com.ha.writerfilm.novel.dto.NovelDto;

/** 모든 조회/수정은 삭제되지 않은 작품(IS_DELETED = 0)만 대상으로 한다 [N4] */
@Mapper
public interface NovelMapper {
    List<NovelDto> findByMemberId(@Param("memberId") Long memberId);

    NovelDto findById(@Param("novelId") Long novelId);

    int insert(NovelInsertParam param);

    int update(@Param("novelId") Long novelId, @Param("title") String title,
            @Param("targetWordCount") Long targetWordCount, @Param("deadline") LocalDate deadline,
            @Param("status") String status);

    /** 소프트 삭제 (IS_DELETED=1, DELETED_AT=SYSTIMESTAMP). 이미 삭제되었으면 0 */
    int softDelete(@Param("novelId") Long novelId);

    /** 회원별 작품 순서 변경을 직렬화하기 위한 회원 행 잠금 */
    Long lockMember(@Param("memberId") Long memberId);

    List<Long> findIdsByMemberId(@Param("memberId") Long memberId);

    int updateDisplayOrder(@Param("memberId") Long memberId, @Param("novelId") Long novelId,
            @Param("displayOrder") int displayOrder);

    /** 작품의 출판 계약 목록 (출판사명 포함) */
    List<NovelContractDto> findContracts(@Param("novelId") Long novelId);
}
