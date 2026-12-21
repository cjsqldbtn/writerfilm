package com.ha.writerfilm.goal;

import java.time.LocalDate;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ha.writerfilm.goal.dto.GoalNovelRow;

/** 목표 계산용 읽기 전용 집계 쿼리 */
@Mapper
public interface GoalMapper {

    /**
     * 회원의 작품별 현재 글자 수와 오늘 집필 로그 합계. novelId가 있으면 해당 작품만.
     *
     * @param today    오늘 (WRITING_DATE &gt;= today)
     * @param tomorrow 내일 (WRITING_DATE &lt; tomorrow)
     */
    List<GoalNovelRow> selectGoalRows(@Param("memberId") Long memberId, @Param("novelId") Long novelId,
            @Param("today") LocalDate today, @Param("tomorrow") LocalDate tomorrow);
}
