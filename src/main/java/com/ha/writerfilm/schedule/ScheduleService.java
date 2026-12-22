package com.ha.writerfilm.schedule;

import com.ha.writerfilm.member.settings.DailyMinimum;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.ha.writerfilm.schedule.dto.CalendarResponse;
import com.ha.writerfilm.schedule.dto.ExceptionCreateRequest;
import com.ha.writerfilm.schedule.dto.ExceptionRangeRequest;
import com.ha.writerfilm.schedule.dto.ExceptionResponse;
import com.ha.writerfilm.schedule.dto.ExceptionUpdateRequest;
import com.ha.writerfilm.schedule.dto.MemoCreateRequest;
import com.ha.writerfilm.schedule.dto.MemoResponse;
import com.ha.writerfilm.schedule.dto.MemoUpdateRequest;
import com.ha.writerfilm.schedule.dto.RuleResponse;
import com.ha.writerfilm.schedule.dto.RuleUpsertRequest;
import com.ha.writerfilm.schedule.engine.DayStatus;

/**
 * 집필 일정(휴식일) 서비스.
 */
public interface ScheduleService {

    // ===== 다른 모듈(일일 목표, 대시보드, 스트릭)용 공개 API: 소유권 검증은 호출자가 수행 =====

    /**
     * from~to(포함) 각 날짜의 집필 가능 여부를 판정한다. 규칙/예외/스냅샷은 한 번만 조회한다.
     * 회원의 일정만 사용하고(v4.2 N7), 삭제된 작품의 일정은 무시한다. 회원 설정의 주말 제외 옵션을 적용하며,
     * 오늘 이전 날짜에 스냅샷이 있으면 규칙 계층(요일 규칙·주말 옵션)은 스냅샷을 쓴다(N3). 날짜 예외는 항상 현재 값.
     *
     * @param memberId      일정 소유 회원
     * @param novelIdOrNull null이면 전체 공통 일정만, 값이 있으면 전체 공통 + 해당 작품 일정 적용
     * @return 날짜 오름차순 맵. from > to 이면 빈 맵.
     */
    Map<LocalDate, DayStatus> resolveRange(Long memberId, Long novelIdOrNull, LocalDate from, LocalDate to);

    /** from~to(포함) 중 집필 가능한 날짜 수. from > to 이면 0. */
    int countWritableDays(Long memberId, Long novelIdOrNull, LocalDate from, LocalDate to);

    // ===== 캘린더 =====

    /** 월간 캘린더 (includeNovelMemos = false) */
    default CalendarResponse getCalendar(Long memberId, Long novelId, int year, int month) {
        return getCalendar(memberId, novelId, year, month, false);
    }

    /**
     * 월간 캘린더. 소유권 검증 포함.
     *
     * @param novelId           null이면 전체 공통 일정 기준
     * @param includeNovelMemos novelId가 null일 때 true이면 날짜별 메모에 회원의 삭제되지 않은 모든 작품 메모를 함께 담고
     *                          novelId/novelTitle을 채운다(대시보드 달력, v4.2 B1). novelId가 있으면 무시한다.
     */
    CalendarResponse getCalendar(Long memberId, Long novelId, int year, int month, boolean includeNovelMemos);

    // ===== 요일 규칙 =====

    List<RuleResponse> getRules(Long memberId, Long novelId);

    RuleResponse upsertRule(Long memberId, RuleUpsertRequest req);

    void deleteRule(Long memberId, Long ruleId);

    // ===== 날짜 예외 =====

    List<ExceptionResponse> getExceptions(Long memberId, Long novelId, LocalDate from, LocalDate to);

    ExceptionResponse createException(Long memberId, ExceptionCreateRequest req);

    List<ExceptionResponse> createExceptionRange(Long memberId, ExceptionRangeRequest req);

    ExceptionResponse updateException(Long memberId, Long exceptionId, ExceptionUpdateRequest req);

    void deleteException(Long memberId, Long exceptionId);

    /** [B6] 기간 휴식 묶음의 활성 예외를 모두 논리 삭제. 회원 소유 행이 없으면 404 */
    void deleteExceptionGroup(Long memberId, Long groupId);

    // ===== 날짜별 메모 =====

    List<MemoResponse> getMemos(Long memberId, Long novelId, LocalDate from, LocalDate to);

    MemoResponse createMemo(Long memberId, MemoCreateRequest req);

    MemoResponse updateMemo(Long memberId, Long memoId, MemoUpdateRequest req);

    void deleteMemo(Long memberId, Long memoId);

    /**
     * [N3] 요일 규칙이나 주말 제외 설정을 바꾸기 직전에 호출한다. 회원의 전체 공통 일정과 모든 작품 일정에 대해
     * 아직 스냅샷이 없는 지난 날짜(어제까지)의 규칙 판정 결과를 WRITING_DAY_SNAPSHOT에 고정한다.
     * 호출자의 트랜잭션 안에서 실행된다.
     */
    void freezePastSnapshots(Long memberId);

    /**
     * 날짜별 스트릭 집필일 기준량 (v4.3). [from, to] 중 지난 날짜는 전체 공통 스냅샷의 MIN_DAILY_COUNT, 나머지는 현재 설정.
     */
    DailyMinimum dailyMinimum(Long memberId, LocalDate from, LocalDate to);
}
