package com.ha.writerfilm.dashboard.habit;

import java.time.LocalDate;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ha.writerfilm.dashboard.habit.dto.DailyTotalRow;

/** 집필 습관용 읽기 전용 집계 쿼리 */
@Mapper
public interface HabitMapper {

    /** 회원의 모든 작품(삭제된 작품 포함) 집필 로그를 날짜별로 합산. 범위 [from, toExclusive) */
    List<DailyTotalRow> selectDailyTotals(@Param("memberId") Long memberId, @Param("from") LocalDate from,
            @Param("toExclusive") LocalDate toExclusive);

    /** 회원의 집필 대상 작품(PLANNING, WRITING, 삭제되지 않은 작품) ID 목록 - 습관 통계 휴식일 판정용 */
    List<Long> selectActiveNovelIds(@Param("memberId") Long memberId);
}
