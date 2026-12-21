package com.ha.writerfilm.schedule;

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
     * from~to(포함) 각 날짜의 집필 가능 여부를 판정한다. 규칙/예외는 한 번만 조회한다.
     *
     * @param novelIdOrNull null이면 전체 공통 일정만, 값이 있으면 전체 공통 + 해당 작품 일정 적용
     * @return 날짜 오름차순 맵. from > to 이면 빈 맵.
     */
    Map<LocalDate, DayStatus> resolveRange(Long novelIdOrNull, LocalDate from, LocalDate to);

    /** from~to(포함) 중 집필 가능한 날짜 수. from > to 이면 0. */
    int countWritableDays(Long novelIdOrNull, LocalDate from, LocalDate to);

    // ===== 캘린더 =====

    CalendarResponse getCalendar(Long memberId, Long novelId, int year, int month);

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

    // ===== 날짜별 메모 =====

    List<MemoResponse> getMemos(Long memberId, Long novelId, LocalDate from, LocalDate to);

    MemoResponse createMemo(Long memberId, MemoCreateRequest req);

    MemoResponse updateMemo(Long memberId, Long memoId, MemoUpdateRequest req);

    void deleteMemo(Long memberId, Long memoId);
}
