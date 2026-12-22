package com.ha.writerfilm.schedule;

import java.time.LocalDate;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ha.writerfilm.schedule.domain.DayType;
import com.ha.writerfilm.schedule.dto.DayExceptionDto;
import com.ha.writerfilm.schedule.dto.DayMemoDto;
import com.ha.writerfilm.schedule.dto.DayRuleDto;
import com.ha.writerfilm.schedule.dto.DaySnapshotDto;

/**
 * 집필 일정(요일 규칙, 날짜 예외, 날짜별 메모, 지난 날짜 스냅샷) 매퍼.
 *
 * <p>
 * 모든 조회·변경은 회원(MEMBER_ID)으로 한정하며, 작품 행은 삭제되지 않은 작품(NOVEL.IS_DELETED = 0)만 대상으로 한다(v4.2 N7, N4).
 * novelId 파라미터 규칙:
 * <ul>
 * <li>"조회 대상" 메서드(selectActiveRules 등): null이면 전체 공통만, 값이 있으면 전체 공통 + 해당 작품</li>
 * <li>"범위 일치" 메서드(...InScope): null이면 NOVEL_ID IS NULL, 값이 있으면 NOVEL_ID = novelId</li>
 * </ul>
 */
@Mapper
public interface ScheduleMapper {

    // ---------- WRITING_DAY_RULE ----------

    /** 활성 요일 규칙 (전체 공통 [+ 해당 작품]) */
    List<DayRuleDto> selectActiveRules(@Param("memberId") Long memberId, @Param("novelId") Long novelId);

    /** 회원의 모든 활성 요일 규칙 (전체 공통 + 삭제되지 않은 모든 작품) - 스냅샷 고정용 */
    List<DayRuleDto> selectAllActiveRulesOfMember(@Param("memberId") Long memberId);

    /** 해당 범위·요일의 활성 규칙 (정상이라면 0~1건) */
    List<DayRuleDto> selectActiveRulesInScope(@Param("memberId") Long memberId, @Param("novelId") Long novelId,
            @Param("dayOfWeek") int dayOfWeek);

    /** 회원 소유 규칙 단건 (작품 행은 삭제되지 않은 작품만). 없으면 null */
    DayRuleDto selectRuleById(@Param("memberId") Long memberId, @Param("ruleId") Long ruleId);

    int insertRule(DayRuleDto rule);

    int updateRule(@Param("memberId") Long memberId, @Param("ruleId") Long ruleId, @Param("dayType") DayType dayType,
            @Param("memo") String memo);

    /** 논리 삭제 (IS_ACTIVE = 0) */
    int deactivateRule(@Param("memberId") Long memberId, @Param("ruleId") Long ruleId);

    // ---------- WRITING_DAY_EXCEPTION ----------

    /** 기간 내 활성 예외 (전체 공통 [+ 해당 작품]) + 묶음 시작/종료일 */
    List<DayExceptionDto> selectActiveExceptions(@Param("memberId") Long memberId, @Param("novelId") Long novelId,
            @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** 해당 범위에서 기간 내 활성 예외가 존재하는 날짜 (excludeId 제외) */
    List<LocalDate> selectActiveExceptionDatesInScope(@Param("memberId") Long memberId,
            @Param("novelId") Long novelId, @Param("from") LocalDate from, @Param("to") LocalDate to,
            @Param("excludeId") Long excludeId);

    /** 회원 소유 예외 단건 (작품 행은 삭제되지 않은 작품만) + 묶음 시작/종료일. 없으면 null */
    DayExceptionDto selectExceptionById(@Param("memberId") Long memberId, @Param("exceptionId") Long exceptionId);

    /** 기간 휴식 묶음 ID 채번 (SEQ_DAY_EX_GROUP_ID) */
    Long nextRangeGroupId();

    int insertException(DayExceptionDto exception);

    int updateException(DayExceptionDto exception);

    /** 논리 삭제 (IS_ACTIVE = 0) */
    int deactivateException(@Param("memberId") Long memberId, @Param("exceptionId") Long exceptionId);

    /** 묶음의 활성 행 전체 논리 삭제. 반환값 = 삭제된 행 수 */
    int deactivateExceptionGroup(@Param("memberId") Long memberId, @Param("groupId") Long groupId);

    // ---------- WRITING_DAY_MEMO ----------

    /**
     * 기간 내 메모. 전체 공통 [+ 해당 작품]. novelId가 null이고 includeNovelMemos=true이면 전체 공통 + 회원의 삭제되지 않은 모든
     * 작품 메모. novelTitle은 항상 조인해서 채운다(전체 공통 메모는 null).
     */
    List<DayMemoDto> selectMemos(@Param("memberId") Long memberId, @Param("novelId") Long novelId,
            @Param("from") LocalDate from, @Param("to") LocalDate to,
            @Param("includeNovelMemos") boolean includeNovelMemos);

    /** 회원 소유 메모 단건 (작품 행은 삭제되지 않은 작품만). 없으면 null */
    DayMemoDto selectMemoById(@Param("memberId") Long memberId, @Param("memoId") Long memoId);

    int insertMemo(DayMemoDto memo);

    int updateMemoContent(@Param("memberId") Long memberId, @Param("memoId") Long memoId,
            @Param("content") String content);

    int deleteMemo(@Param("memberId") Long memberId, @Param("memoId") Long memoId);

    // ---------- WRITING_DAY_SNAPSHOT (v4.2 N3) ----------

    /** 기간 내 스냅샷 (전체 공통 [+ 해당 작품]) */
    List<DaySnapshotDto> selectSnapshots(@Param("memberId") Long memberId, @Param("novelId") Long novelId,
            @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** 회원의 기간 내 모든 스냅샷 (모든 범위) - 스냅샷 고정용 */
    List<DaySnapshotDto> selectAllSnapshotsOfMember(@Param("memberId") Long memberId, @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    /** 스냅샷 일괄 저장. 같은 (회원, 범위, 날짜) 행이 이미 있으면 건너뛴다. 반환값 = 저장된 행 수 */
    int insertSnapshotsIfAbsent(@Param("list") List<DaySnapshotDto> snapshots);

    /** 기간 내 전체 공통 스냅샷 중 하루 최소 집필량이 저장된 행 (v4.3) */
    List<DaySnapshotDto> selectSnapshotMinDailyCounts(@Param("memberId") Long memberId,
            @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** 회원의 가장 이른 집필 로그 날짜 (삭제된 작품 포함). 로그가 없으면 null */
    LocalDate selectEarliestWritingDate(@Param("memberId") Long memberId);

    /** 회원의 삭제되지 않은 작품 ID */
    List<Long> selectActiveNovelIds(@Param("memberId") Long memberId);
}
