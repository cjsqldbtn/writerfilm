package com.ha.writerfilm.schedule.engine;

import java.time.LocalDate;
import java.util.List;

/**
 * 특정 날짜의 최종 집필 가능 여부 판정 결과.
 *
 * @param date            날짜
 * @param dayOfWeek       요일 (월=1 ~ 일=7)
 * @param writable        집필 가능(일일 목표 계산에 포함) 여부
 * @param kind            최종 일정 유형
 * @param source          최종 적용된 설정
 * @param overridden      같은 날짜에 해당하지만 우선순위가 낮아 무시된 설정(우선순위 순)
 * @param conflict        무시된 설정 중 최종 결과와 REST/WORK가 다른 설정이 있으면 true (충돌 알림용)
 * @param snapshotApplied 규칙 계층(요일 규칙·주말 옵션)을 현재 설정 대신 지난 날짜 스냅샷으로 판정했으면 true
 */
public record DayStatus(LocalDate date, int dayOfWeek, boolean writable, DayKind kind, DaySource source,
        List<DaySource> overridden, boolean conflict, boolean snapshotApplied) {

    public DayStatus {
        overridden = overridden == null ? List.of() : List.copyOf(overridden);
    }

    /** 스냅샷 미사용 판정 (v4.1 호환 생성자) */
    public DayStatus(LocalDate date, int dayOfWeek, boolean writable, DayKind kind, DaySource source,
            List<DaySource> overridden, boolean conflict) {
        this(date, dayOfWeek, writable, kind, source, overridden, conflict, false);
    }

    public boolean isRest() {
        return !writable;
    }
}
