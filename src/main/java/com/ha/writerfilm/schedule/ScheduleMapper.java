package com.ha.writerfilm.schedule;

import java.time.LocalDate;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ha.writerfilm.schedule.domain.DayType;
import com.ha.writerfilm.schedule.dto.DayExceptionDto;
import com.ha.writerfilm.schedule.dto.DayMemoDto;
import com.ha.writerfilm.schedule.dto.DayRuleDto;

/**
 * 집필 일정(요일 규칙, 날짜 예외, 날짜별 메모) 매퍼.
 * novelId 파라미터 규칙:
 * - "조회 대상" 메서드(selectActiveRules 등): null이면 전체 공통만, 값이 있으면 전체 공통 + 해당 작품
 * - "범위 일치" 메서드(...InScope): null이면 NOVEL_ID IS NULL, 값이 있으면 NOVEL_ID = novelId
 */
@Mapper
public interface ScheduleMapper {

    // ---------- WRITING_DAY_RULE ----------

    /** 활성 요일 규칙 (전체 공통 [+ 해당 작품]) */
    List<DayRuleDto> selectActiveRules(@Param("novelId") Long novelId);

    /** 해당 범위·요일의 활성 규칙 (정상이라면 0~1건) */
    List<DayRuleDto> selectActiveRulesInScope(@Param("novelId") Long novelId, @Param("dayOfWeek") int dayOfWeek);

    DayRuleDto selectRuleById(@Param("ruleId") Long ruleId);

    int insertRule(DayRuleDto rule);

    int updateRule(@Param("ruleId") Long ruleId, @Param("dayType") DayType dayType, @Param("memo") String memo);

    /** 논리 삭제 (IS_ACTIVE = 0) */
    int deactivateRule(@Param("ruleId") Long ruleId);

    // ---------- WRITING_DAY_EXCEPTION ----------

    /** 기간 내 활성 예외 (전체 공통 [+ 해당 작품]) */
    List<DayExceptionDto> selectActiveExceptions(@Param("novelId") Long novelId, @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    /** 해당 범위에서 기간 내 활성 예외가 존재하는 날짜 (excludeId 제외) */
    List<LocalDate> selectActiveExceptionDatesInScope(@Param("novelId") Long novelId, @Param("from") LocalDate from,
            @Param("to") LocalDate to, @Param("excludeId") Long excludeId);

    DayExceptionDto selectExceptionById(@Param("exceptionId") Long exceptionId);

    int insertException(DayExceptionDto exception);

    int updateException(DayExceptionDto exception);

    /** 논리 삭제 (IS_ACTIVE = 0) */
    int deactivateException(@Param("exceptionId") Long exceptionId);

    // ---------- WRITING_DAY_MEMO ----------

    /** 기간 내 메모 (전체 공통 [+ 해당 작품]) */
    List<DayMemoDto> selectMemos(@Param("novelId") Long novelId, @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    DayMemoDto selectMemoById(@Param("memoId") Long memoId);

    int insertMemo(DayMemoDto memo);

    int updateMemoContent(@Param("memoId") Long memoId, @Param("content") String content);

    int deleteMemo(@Param("memoId") Long memoId);
}
