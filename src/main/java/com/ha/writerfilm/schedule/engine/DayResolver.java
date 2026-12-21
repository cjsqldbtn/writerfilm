package com.ha.writerfilm.schedule.engine;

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

/**
 * 날짜별 집필 가능 여부 판정 엔진 (DB/Spring 비의존 순수 클래스).
 *
 * <p>
 * 우선순위 (설계서 5.3 "휴식일 적용 우선순위"를 실제 테이블 구조에 맞춰 적용):
 * <ol>
 * <li>작품 전용 날짜 예외 (REST 또는 WORK)</li>
 * <li>전체 공통 날짜 예외 (REST 또는 WORK)</li>
 * <li>작품 전용 요일 규칙</li>
 * <li>전체 공통 요일 규칙</li>
 * <li>주말 제외 옵션 - 저장할 설정 테이블이 없어 지원하지 않음</li>
 * <li>기본 집필일</li>
 * </ol>
 * 요일은 DB(TO_CHAR 'D', NLS 의존)가 아닌 Java에서 계산한다(월=1 ~ 일=7, 설계서 7.2).
 */
public final class DayResolver {
    private final Map<Integer, DayRuleDto> novelRules = new HashMap<>();
    private final Map<Integer, DayRuleDto> globalRules = new HashMap<>();
    private final Map<LocalDate, DayExceptionDto> novelExceptions = new HashMap<>();
    private final Map<LocalDate, DayExceptionDto> globalExceptions = new HashMap<>();

    /**
     * @param novelId    대상 작품 ID (null이면 전체 공통 일정만 적용)
     * @param rules      요일 규칙 (전체 공통 + 해당 작품). 비활성/다른 작품 행은 무시한다.
     * @param exceptions 날짜 예외 (전체 공통 + 해당 작품). 비활성/다른 작품 행은 무시한다.
     */
    public DayResolver(Long novelId, Collection<DayRuleDto> rules, Collection<DayExceptionDto> exceptions) {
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
    }

    /** 한 날짜의 최종 판정 */
    public DayStatus resolve(LocalDate date) {
        Objects.requireNonNull(date, "date");
        int dow = date.getDayOfWeek().getValue();

        // 우선순위 순으로 해당되는 설정을 모은다.
        List<DaySource> candidates = new ArrayList<>(4);
        addException(candidates, novelExceptions.get(date), Scope.NOVEL);
        addException(candidates, globalExceptions.get(date), Scope.GLOBAL);
        addRule(candidates, novelRules.get(dow), Scope.NOVEL);
        addRule(candidates, globalRules.get(dow), Scope.GLOBAL);

        if (candidates.isEmpty()) {
            return new DayStatus(date, dow, true, DayKind.WRITING_DAY, DaySource.DEFAULT, List.of(), false);
        }
        DaySource winner = candidates.get(0);
        List<DaySource> overridden = candidates.subList(1, candidates.size());
        boolean conflict = overridden.stream().anyMatch(s -> s.dayType() != winner.dayType());
        DayKind kind = kindOf(winner);
        return new DayStatus(date, dow, kind.isWritable(), kind, winner, overridden, conflict);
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
        return DayKind.WRITING_DAY;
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
