package com.ha.writerfilm.schedule.dto;

import java.time.LocalDate;
import java.util.List;

import com.ha.writerfilm.schedule.domain.DayType;
import com.ha.writerfilm.schedule.domain.Scope;
import com.ha.writerfilm.schedule.engine.DayKind;
import com.ha.writerfilm.schedule.engine.SourceType;

/**
 * 캘린더 하루 셀.
 *
 * @param sourceType        최종 적용 설정 종류 (DATE_EXCEPTION / WEEKLY_RULE / WEEKEND_OPTION / DEFAULT)
 * @param sourceScope       최종 적용 설정 범위 (DEFAULT, WEEKEND_OPTION이면 null)
 * @param sourceId          RULE_ID 또는 EXCEPTION_ID (스냅샷에서 온 규칙, 주말 옵션, 기본값이면 null)
 * @param sourceDescription 예: "작품 전용 일회성 휴식"
 * @param rangeGroupId      최종 적용 설정이 기간 휴식 묶음에 속한 예외일 때 묶음 ID (그 외 null)
 * @param rangeStart        묶음 시작일 (그 외 null)
 * @param rangeEnd          묶음 종료일 (그 외 null)
 * @param snapshotApplied   지난 날짜라 현재 규칙 대신 저장된 스냅샷(당시 요일 규칙·주말 옵션)으로 판정했으면 true
 * @param conflict          충돌 여부 (무시된 설정 중 결과가 다른 설정 존재)
 * @param overridden        우선순위에 밀려 무시된 설정 목록 (충돌 알림/최종 결과 미리보기)
 */
public record CalendarDayResponse(LocalDate date, int dayOfWeek, boolean writable, DayKind kind, String kindLabel,
        SourceType sourceType, Scope sourceScope, Long sourceId, DayType sourceDayType, String sourceDescription,
        String reason, String sourceMemo, Long rangeGroupId, LocalDate rangeStart, LocalDate rangeEnd,
        boolean snapshotApplied, boolean conflict, List<OverriddenSetting> overridden, List<CalendarMemo> memos,
        boolean hasMemo) {

    public record OverriddenSetting(SourceType sourceType, Scope scope, Long id, DayType dayType,
            String description, String reason, String memo, Long rangeGroupId, LocalDate rangeStart,
            LocalDate rangeEnd) {
    }

    /**
     * @param novelId    작품 전용 메모의 작품 ID (전체 공통이면 null)
     * @param novelTitle 작품 제목 (includeNovelMemos=true로 여러 작품 메모를 함께 보여줄 때만 채움, 그 외 null)
     */
    public record CalendarMemo(Long memoId, Long novelId, Scope scope, String content, String novelTitle) {
    }
}
