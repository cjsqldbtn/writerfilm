package com.ha.writerfilm.schedule.engine;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.ha.writerfilm.schedule.domain.DayType;
import com.ha.writerfilm.schedule.domain.Scope;
import com.ha.writerfilm.schedule.dto.DayExceptionDto;
import com.ha.writerfilm.schedule.dto.DayRuleDto;
import com.ha.writerfilm.schedule.dto.DaySnapshotDto;

/**
 * 날짜별 집필 가능 여부 판정 엔진 (DB/Spring 비의존 순수 클래스).
 *
 * <p>
 * 우선순위 (설계서 5.3 "휴식일 적용 우선순위"):
 * <ol>
 * <li>작품 전용 날짜 예외 (REST 또는 WORK)</li>
 * <li>전체 공통 날짜 예외 (REST 또는 WORK)</li>
 * <li>작품 전용 요일 규칙</li>
 * <li>전체 공통 요일 규칙</li>
 * <li>주말 제외 옵션 (토·일, 회원 설정) - 요일 규칙 결과가 WORK이면 적용하지 않는다</li>
 * <li>기본 집필일</li>
 * </ol>
 *
 * <p>
 * 3~5단계를 '규칙 계층'이라 한다. 지난 날짜의 규칙 계층은 규칙/설정을 바꾸기 직전에 스냅샷으로 고정되며(v4.2 N3),
 * 스냅샷이 주어진 날짜는 현재 규칙·주말 설정 대신 스냅샷으로 규칙 계층을 판정한다. 날짜 예외(1~2단계)는 스냅샷과 무관하게
 * 항상 현재 데이터를 적용한다(설계서 5.7). 스냅샷을 어느 날짜에 줄지(오늘 이전만)는 호출자가 결정한다.
 *
 * <p>
 * 요일은 DB(TO_CHAR 'D', NLS 의존)가 아닌 Java에서 계산한다(월=1 ~ 일=7, 설계서 7.2).
 */
public final class DayResolver {
    private final Long novelId;
    private final boolean excludeWeekends;
    private final Map<Integer, DayRuleDto> novelRules = new HashMap<>();
    private final Map<Integer, DayRuleDto> globalRules = new HashMap<>();
    private final Map<LocalDate, DayExceptionDto> novelExceptions = new HashMap<>();
    private final Map<LocalDate, DayExceptionDto> globalExceptions = new HashMap<>();
    private final Map<LocalDate, DaySnapshotDto> novelSnapshots = new HashMap<>();
    private final Map<LocalDate, DaySnapshotDto> globalSnapshots = new HashMap<>();

    /**
     * 지난 날짜에 고정할 규칙 계층 판정 결과 (WRITING_DAY_SNAPSHOT 한 행의 내용).
     *
     * @param ruleDayType     적용된 요일 규칙 결과 (규칙이 없으면 null)
     * @param ruleScope       적용된 규칙 범위 (규칙이 없으면 null)
     * @param ruleMemo        적용된 규칙 메모
     * @param weekendExcluded 주말 제외 옵션이 적용된 주말이면 true
     */
    public record RuleLayer(DayType ruleDayType, Scope ruleScope, String ruleMemo, boolean weekendExcluded) {
    }

    /** 주말 옵션·스냅샷 없이 판정 (v4.1 호환) */
    public DayResolver(Long novelId, Collection<DayRuleDto> rules, Collection<DayExceptionDto> exceptions) {
        this(novelId, rules, exceptions, null, false);
    }

    /**
     * @param novelId         대상 작품 ID (null이면 전체 공통 일정만 적용)
     * @param rules           요일 규칙 (전체 공통 + 해당 작품). 비활성/다른 작품 행은 무시한다.
     * @param exceptions      날짜 예외 (전체 공통 + 해당 작품). 비활성/다른 작품 행은 무시한다.
     * @param snapshots       지난 날짜 스냅샷 (전체 공통 + 해당 작품). 다른 작품 행은 무시한다. null 허용.
     * @param excludeWeekends 현재 회원 설정의 주말 제외 옵션 (스냅샷이 없는 날짜에 적용)
     */
    public DayResolver(Long novelId, Collection<DayRuleDto> rules, Collection<DayExceptionDto> exceptions,
            Collection<DaySnapshotDto> snapshots, boolean excludeWeekends) {
        this.novelId = novelId;
        this.excludeWeekends = excludeWeekends;
        if (rules != null) {
            for (DayRuleDto r : rules) {
                if (r == null || !isActive(r.getIsActive()) || r.getDayType() == null || r.getDayOfWeek() == null
                        || r.getDayOfWeek() < 1 || r.getDayOfWeek() > 7) {
                    continue;
                }
                Map<Integer, DayRuleDto> target = pick(novelId, r.getNovelId(), novelRules, globalRules);
                if (target != null) {
                    target.merge(r.getDayOfWeek(), r, (a, b) -> newer(a.getRuleId(), b.getRuleId()) ? b : a);
                }
            }
        }
        if (exceptions != null) {
            for (DayExceptionDto e : exceptions) {
                if (e == null || !isActive(e.getIsActive()) || e.getDayType() == null || e.getTargetDate() == null) {
                    continue;
                }
                Map<LocalDate, DayExceptionDto> target = pick(novelId, e.getNovelId(), novelExceptions,
                        globalExceptions);
                if (target != null) {
                    target.merge(e.getTargetDate(), e,
                            (a, b) -> newer(a.getExceptionId(), b.getExceptionId()) ? b : a);
                }
            }
        }
        if (snapshots != null) {
            for (DaySnapshotDto s : snapshots) {
                if (s == null || s.getTargetDate() == null) {
                    continue;
                }
                Map<LocalDate, DaySnapshotDto> target = pick(novelId, s.getNovelId(), novelSnapshots,
                        globalSnapshots);
                if (target != null) {
                    target.putIfAbsent(s.getTargetDate(), s);
                }
            }
        }
    }

    /** 한 날짜의 최종 판정 */
    public DayStatus resolve(LocalDate date) {
        Objects.requireNonNull(date, "date");
        int dow = date.getDayOfWeek().getValue();

        // 우선순위 순으로 해당되는 설정을 모은다.
        List<DaySource> candidates = new ArrayList<>(5);
        addException(candidates, novelExceptions.get(date), Scope.NOVEL);
        addException(candidates, globalExceptions.get(date), Scope.GLOBAL);
        boolean snapshotApplied = addRuleLayer(candidates, date);

        if (candidates.isEmpty()) {
            return new DayStatus(date, dow, true, DayKind.WRITING_DAY, DaySource.DEFAULT, List.of(), false,
                    snapshotApplied);
        }
        DaySource winner = candidates.get(0);
        List<DaySource> overridden = candidates.subList(1, candidates.size());
        boolean conflict = overridden.stream().anyMatch(s -> s.dayType() != winner.dayType());
        DayKind kind = kindOf(winner);
        return new DayStatus(date, dow, kind.isWritable(), kind, winner, overridden, conflict, snapshotApplied);
    }

    /**
     * 날짜 예외를 제외한 규칙 계층(요일 규칙 + 주말 옵션)의 현재 판정 결과. 스냅샷 고정에 사용한다.
     * 이미 스냅샷이 주어진 날짜는 그 스냅샷 기준으로 계산한다.
     */
    public RuleLayer ruleLayer(LocalDate date) {
        Objects.requireNonNull(date, "date");
        List<DaySource> layer = new ArrayList<>(3);
        addRuleLayer(layer, date);
        DaySource rule = null;
        boolean weekend = false;
        for (DaySource s : layer) {
            if (s.type() == SourceType.WEEKLY_RULE && rule == null) {
                rule = s;
            } else if (s.type() == SourceType.WEEKEND_OPTION) {
                weekend = true;
            }
        }
        return rule == null ? new RuleLayer(null, null, null, weekend)
                : new RuleLayer(rule.dayType(), rule.scope(), rule.memo(), weekend);
    }

    /** from~to(포함) 날짜를 순서대로 판정. from > to 이면 빈 맵. */
    public Map<LocalDate, DayStatus> resolveRange(LocalDate from, LocalDate to) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        Map<LocalDate, DayStatus> result = new LinkedHashMap<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            result.put(d, resolve(d));
        }
        return result;
    }

    /** 판정 결과 중 집필 가능한 날짜 수 */
    public static int countWritable(Map<LocalDate, DayStatus> statuses) {
        int count = 0;
        for (DayStatus s : statuses.values()) {
            if (s.writable()) {
                count++;
            }
        }
        return count;
    }

    static DayKind kindOf(DaySource source) {
        if (source.type() == SourceType.DATE_EXCEPTION) {
            return source.dayType() == DayType.REST ? DayKind.ONE_TIME_REST : DayKind.EXCEPTION_WORK;
        }
        if (source.type() == SourceType.WEEKLY_RULE) {
            return source.dayType() == DayType.REST ? DayKind.REGULAR_REST : DayKind.WRITING_DAY;
        }
        if (source.type() == SourceType.WEEKEND_OPTION) {
            return DayKind.WEEKEND_REST;
        }
        return DayKind.WRITING_DAY;
    }

    public static boolean isWeekend(LocalDate date) {
        DayOfWeek d = date.getDayOfWeek();
        return d == DayOfWeek.SATURDAY || d == DayOfWeek.SUNDAY;
    }

    /**
     * 규칙 계층 후보(작품 규칙 → 공통 규칙 → 주말 옵션)를 우선순위 순으로 추가한다.
     *
     * <ul>
     * <li>작품 스냅샷이 있으면 작품 범위의 규칙 계층 전체를 스냅샷으로 대체한다.</li>
     * <li>없으면 작품 규칙은 현재 규칙을 쓰고, 공통 부분(공통 규칙 + 주말 옵션)은 공통 스냅샷이 있으면 스냅샷, 없으면 현재 규칙과
     * 현재 주말 설정을 쓴다.</li>
     * <li>주말 옵션은 요일 규칙 결과가 WORK이면 적용하지 않는다(WORK 요일 규칙이 주말 옵션보다 우선).</li>
     * </ul>
     *
     * @return 스냅샷을 사용했으면 true
     */
    private boolean addRuleLayer(List<DaySource> list, LocalDate date) {
        DaySnapshotDto ns = novelId != null ? novelSnapshots.get(date) : null;
        if (ns != null) {
            addSnapshot(list, ns, Scope.NOVEL);
            return true;
        }
        DayRuleDto nr = novelRules.get(date.getDayOfWeek().getValue());
        addRule(list, nr, Scope.NOVEL);

        DaySnapshotDto gs = globalSnapshots.get(date);
        if (gs != null) {
            addSnapshotRule(list, gs, Scope.GLOBAL);
            boolean novelWork = nr != null && nr.getDayType() == DayType.WORK;
            if (gs.isWeekendApplied() && !novelWork) {
                list.add(DaySource.WEEKEND);
            }
            return true;
        }
        DayRuleDto gr = globalRules.get(date.getDayOfWeek().getValue());
        addRule(list, gr, Scope.GLOBAL);
        DayRuleDto ruleWinner = nr != null ? nr : gr;
        boolean ruleWork = ruleWinner != null && ruleWinner.getDayType() == DayType.WORK;
        if (excludeWeekends && isWeekend(date) && !ruleWork) {
            list.add(DaySource.WEEKEND);
        }
        return false;
    }

    private static void addSnapshot(List<DaySource> list, DaySnapshotDto s, Scope defaultScope) {
        addSnapshotRule(list, s, defaultScope);
        if (s.isWeekendApplied() && s.getRuleDayType() != DayType.WORK) {
            list.add(DaySource.WEEKEND);
        }
    }

    private static void addSnapshotRule(List<DaySource> list, DaySnapshotDto s, Scope defaultScope) {
        if (s.getRuleDayType() != null) {
            Scope scope = s.getRuleScope() != null ? s.getRuleScope() : defaultScope;
            list.add(new DaySource(SourceType.WEEKLY_RULE, scope, null, s.getRuleDayType(), null, s.getRuleMemo()));
        }
    }

    private static void addException(List<DaySource> list, DayExceptionDto e, Scope scope) {
        if (e != null) {
            list.add(new DaySource(SourceType.DATE_EXCEPTION, scope, e.getExceptionId(), e.getDayType(),
                    e.getReason(), e.getMemo()));
        }
    }

    private static void addRule(List<DaySource> list, DayRuleDto r, Scope scope) {
        if (r != null) {
            list.add(new DaySource(SourceType.WEEKLY_RULE, scope, r.getRuleId(), r.getDayType(), null, r.getMemo()));
        }
    }

    /** 행의 범위에 따라 담을 맵 선택. 대상과 무관한 작품의 행이면 null. */
    private static <K, V> Map<K, V> pick(Long targetNovelId, Long rowNovelId, Map<K, V> novelMap,
            Map<K, V> globalMap) {
        if (rowNovelId == null) {
            return globalMap;
        }
        if (targetNovelId != null && targetNovelId.equals(rowNovelId)) {
            return novelMap;
        }
        return null;
    }

    private static boolean isActive(Integer isActive) {
        return isActive == null || isActive != 0;
    }

    /** 중복 데이터가 있으면 ID가 큰(나중에 등록된) 행을 채택한다. */
    private static boolean newer(Long current, Long candidate) {
        if (candidate == null) {
            return false;
        }
        return current == null || candidate > current;
    }
}
