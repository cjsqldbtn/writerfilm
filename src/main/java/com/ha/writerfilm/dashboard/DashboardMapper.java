package com.ha.writerfilm.dashboard;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ha.writerfilm.dashboard.dto.RecentWorkRow;

/** 대시보드 읽기 전용 쿼리 */
@Mapper
public interface DashboardMapper {

    /** 회원 작품의 회차 중 최근 수정(UPDATED_AT) 순 상위 limit개 */
    List<RecentWorkRow> selectRecentChapters(@Param("memberId") Long memberId, @Param("limit") int limit);
}
