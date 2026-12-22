package com.ha.writerfilm.schedule.support;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.ha.writerfilm.schedule.dto.DayRuleDto;
import com.ha.writerfilm.schedule.dto.DaySnapshotDto;
import com.ha.writerfilm.schedule.engine.DayResolver;

/**
 * 지난 날짜 일정 스냅샷(v4.2 N3) 계산 (DB 비의존, 단위 테스트 대상).
 */
public final class SnapshotPlanner {
    /** 스냅샷을 고정하는 최대 과거 일수 (어제 포함 730일) */
    public static final int MAX_DAYS = 730;

    private SnapshotPlanner() {
    }

    /** 고정 대상 기간 (from~to 포함) */
    public record Period(LocalDate from, LocalDate to) {
    }

    /**
     * 고정 대상 기간: 가장 이른 집필 로그 날짜 ~ 어제, 최근 730일로 제한.
     *
     * @return 고정할 날짜가 없으면(로그 없음, 첫 로그가 오늘 이후) null
     */
    public static Period period(LocalDate earliestLogDate, LocalDate today) {
        Objects.requireNonNull(today, "today");
        if (earliestLogDate == null) {
            return null;
        }
        LocalDate to = today.minusDays(1);
        LocalDate cap = to.minusDays(MAX_DAYS - 1L);
        LocalDate from = earliestLogDate.isBefore(cap) ? cap : earliestLogDate;
        return from.isAfter(to) ? null : new Period(from, to);
    }

    /**
     * 아직 스냅샷이 없는 (범위, 날짜)의 규칙 계층 판정 결과를 만든다.
     * 이미 공통 스냅샷만 있는 날짜의 작품 범위는 화면에 보이던 것과 같도록 공통 스냅샷을 바탕으로 계산한다.
     *
     * @param scopes          대상 범위 (null = 전체 공통, 그 외 작품 ID)
     * @param rules           회원의 활성 요일 규칙 (전체 공통 + 모든 작품)
     * @param existing        기간 내 이미 저장된 스냅샷 (모든 범위)
     * @param excludeWeekends 현재 주말 제외 설정
     * @return 새로 저장할 스냅샷 (범위 순, 날짜 오름차순)
     */
    public static List<DaySnapshotDto> plan(Long memberId, Collection<Long> scopes, Collection<DayRuleDto> rules,
            Collection<DaySnapshotDto> existing, boolean excludeWeekends, LocalDate from, LocalDate to) {
        return plan(memberId, scopes, rules, existing, excludeWeekends, null, from, to);
    }

    /**
     * @param minDailyCount 현재 하루 최소 집필량 설정. 전체 공통 스냅샷 행에만 저장한다(v4.3).
     */
    public static List<DaySnapshotDto> plan(Long memberId, Collection<Long> scopes, Collection<DayRuleDto> rules,
            Collection<DaySnapshotDto> existing, boolean excludeWeekends, Integer minDailyCount, LocalDate from,
            LocalDate to) {
        List<DaySnapshotDto> result = new ArrayList<>();
        if (from.isAfter(to)) {
            return result;
        }
        Set<String> existingKeys = new HashSet<>();
        for (DaySnapshotDto s : existing) {
            existingKeys.add(key(s.getNovelId(), s.getTargetDate()));
        }
        for (Long scope : scopes) {
            DayResolver resolver = new DayResolver(scope, rules, List.of(), existing, excludeWeekends);
            for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
                if (existingKeys.contains(key(scope, d))) {
                    continue;
                }
                DayResolver.RuleLayer layer = resolver.ruleLayer(d);
                DaySnapshotDto snapshot = new DaySnapshotDto(memberId, scope, d, layer.ruleDayType(),
                        layer.ruleScope(), layer.ruleMemo(), layer.weekendExcluded());
                if (scope == null) {
                    snapshot.setMinDailyCount(minDailyCount);
                }
                result.add(snapshot);
            }
        }
        return result;
    }

    private static String key(Long novelId, LocalDate date) {
        return (novelId == null ? "-1" : novelId.toString()) + "|" + date;
    }
}
