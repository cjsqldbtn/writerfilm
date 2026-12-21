package com.ha.writerfilm.dashboard;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ha.writerfilm.dashboard.dto.RecentWorkRow;

/** 대시보드 읽기 전용 쿼리 */
@Mapper
public interface DashboardMapper {

    /** 회원 작품(삭제된 작품 제외)의 회차 중 최근 수정(UPDATED_AT) 순 상위 limit개 */
    List<RecentWorkRow> selectRecentChapters(@Param("memberId") Long memberId, @Param("limit") int limit);

    /** 누적 집필량: 회원의 모든 작품(삭제된 작품 포함, 설계서 5.1) 회차 글자 수 합계 */
    long selectTotalWordCount(@Param("memberId") Long memberId);
}
