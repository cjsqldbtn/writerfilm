package com.ha.writerfilm.schedule;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.security.NovelAccessValidator;
import com.ha.writerfilm.member.settings.DailyMinimum;
import com.ha.writerfilm.member.settings.MemberSettings;
import com.ha.writerfilm.member.settings.MemberSettingsService;
import com.ha.writerfilm.schedule.domain.DayType;
import com.ha.writerfilm.schedule.domain.Scope;
import com.ha.writerfilm.schedule.dto.CalendarDayResponse;
import com.ha.writerfilm.schedule.dto.CalendarDayResponse.CalendarMemo;
import com.ha.writerfilm.schedule.dto.CalendarDayResponse.OverriddenSetting;
import com.ha.writerfilm.schedule.dto.CalendarResponse;
import com.ha.writerfilm.schedule.dto.DayExceptionDto;
import com.ha.writerfilm.schedule.dto.DayMemoDto;
import com.ha.writerfilm.schedule.dto.DayRuleDto;
import com.ha.writerfilm.schedule.dto.DaySnapshotDto;
import com.ha.writerfilm.schedule.dto.ExceptionCreateRequest;
import com.ha.writerfilm.schedule.dto.ExceptionRangeRequest;
import com.ha.writerfilm.schedule.dto.ExceptionResponse;
import com.ha.writerfilm.schedule.dto.ExceptionUpdateRequest;
import com.ha.writerfilm.schedule.dto.MemoCreateRequest;
import com.ha.writerfilm.schedule.dto.MemoResponse;
import com.ha.writerfilm.schedule.dto.MemoUpdateRequest;
import com.ha.writerfilm.schedule.dto.RuleResponse;
import com.ha.writerfilm.schedule.dto.RuleUpsertRequest;
import com.ha.writerfilm.schedule.engine.DayResolver;
import com.ha.writerfilm.schedule.engine.DaySource;
import com.ha.writerfilm.schedule.engine.DayStatus;
import com.ha.writerfilm.schedule.engine.SourceType;
import com.ha.writerfilm.schedule.support.ScheduleRules;
import com.ha.writerfilm.schedule.support.SnapshotPlanner;

@Service
public class ScheduleServiceImpl implements ScheduleService {
    // DDL 컬럼 크기 (VARCHAR2 바이트 기준 가정)
    private static final int RULE_MEMO_BYTES = 200;
    private static final int EX_REASON_BYTES = 100;
    private static final int EX_MEMO_BYTES = 500;
    private static final int MEMO_CONTENT_BYTES = 2000;
    /** 스냅샷 다건 INSERT 한 번에 넣는 최대 행 수 (바인드 변수 수 제한 대비) */
    private static final int SNAPSHOT_INSERT_CHUNK = 200;

    private final ScheduleMapper mapper;
    private final NovelAccessValidator accessValidator;
    private final MemberSettingsService memberSettingsService;
    private final Clock clock;

    public ScheduleServiceImpl(ScheduleMapper mapper, NovelAccessValidator accessValidator,
            MemberSettingsService memberSettingsService, Clock clock) {
        this.mapper = mapper;
        this.accessValidator = accessValidator;
        this.memberSettingsService = memberSettingsService;
        this.clock = clock;
    }

    // ======================= 판정 엔진 (공개 API) =======================

    @Override
    @Transactional(readOnly = true)
    public Map<LocalDate, DayStatus> resolveRange(Long memberId, Long novelIdOrNull, LocalDate from, LocalDate to) {
        return resolve(memberId, novelIdOrNull, from, to).statuses();
    }

    @Override
    @Transactional(readOnly = true)
    public int countWritableDays(Long memberId, Long novelIdOrNull, LocalDate from, LocalDate to) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (from.isAfter(to)) {
            return 0;
        }
        return DayResolver.countWritable(resolveRange(memberId, novelIdOrNull, from, to));
    }

    /** 판정 결과 + 판정에 사용한 예외 행 (캘린더에서 기간 휴식 묶음 정보를 붙이기 위해) */
    private record Resolution(Map<LocalDate, DayStatus> statuses, Map<Long, DayExceptionDto> exceptionsById) {
    }

    private Resolution resolve(Long memberId, Long novelIdOrNull, LocalDate from, LocalDate to) {
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (from.isAfter(to)) {
            return new Resolution(new LinkedHashMap<>(), Map.of());
        }
        List<DayRuleDto> rules = mapper.selectActiveRules(memberId, novelIdOrNull);
        List<DayExceptionDto> exceptions = mapper.selectActiveExceptions(memberId, novelIdOrNull, from, to);

        // 스냅샷은 지난 날짜(오늘 이전)에만 적용한다.
        LocalDate yesterday = LocalDate.now(clock).minusDays(1);
        LocalDate snapTo = to.isAfter(yesterday) ? yesterday : to;
        List<DaySnapshotDto> snapshots = from.isAfter(snapTo) ? List.of()
                : mapper.selectSnapshots(memberId, novelIdOrNull, from, snapTo);

        boolean excludeWeekends = memberSettingsService.get(memberId).excludeWeekends();
        Map<LocalDate, DayStatus> statuses = new DayResolver(novelIdOrNull, rules, exceptions, snapshots,
                excludeWeekends).resolveRange(from, to);

        Map<Long, DayExceptionDto> byId = new HashMap<>();
        for (DayExceptionDto e : exceptions) {
            byId.put(e.getExceptionId(), e);
        }
        return new Resolution(statuses, byId);
    }

    // ======================= 캘린더 =======================

    @Override
    @Transactional(readOnly = true)
    public CalendarResponse getCalendar(Long memberId, Long novelId, int year, int month,
            boolean includeNovelMemos) {
        if (month < 1 || month > 12) {
            throw ApiException.badRequest("월은 1~12 사이여야 합니다.");
        }
        if (year < 1900 || year > 9999) {
            throw ApiException.badRequest("연도가 올바르지 않습니다.");
        }
        accessValidator.checkOwnerIfPresent(memberId, novelId);

        YearMonth ym = YearMonth.of(year, month);
        LocalDate from = ym.atDay(1);
        LocalDate to = ym.atEndOfMonth();

        Resolution resolution = resolve(memberId, novelId, from, to);
        boolean allNovelMemos = novelId == null && includeNovelMemos;
        Map<LocalDate, List<CalendarMemo>> memosByDate = new LinkedHashMap<>();
        for (DayMemoDto m : mapper.selectMemos(memberId, novelId, from, to, allNovelMemos)) {
            memosByDate.computeIfAbsent(m.getMemoDate(), k -> new ArrayList<>())
                    .add(new CalendarMemo(m.getMemoId(), m.getNovelId(), Scope.of(m.getNovelId()), m.getContent(),
                            allNovelMemos ? m.getNovelTitle() : null));
        }

        List<CalendarDayResponse> days = new ArrayList<>(resolution.statuses().size());
        int writable = 0;
        for (DayStatus s : resolution.statuses().values()) {
            if (s.writable()) {
                writable++;
            }
            days.add(toCalendarDay(s, memosByDate.getOrDefault(s.date(), List.of()),
                    resolution.exceptionsById()));
        }
        return new CalendarResponse(year, month, novelId, writable, days.size() - writable, days);
    }

    private static CalendarDayResponse toCalendarDay(DayStatus s, List<CalendarMemo> memos,
            Map<Long, DayExceptionDto> exceptionsById) {
        DaySource src = s.source();
        List<OverriddenSetting> overridden = s.overridden().stream().map(o -> {
            DayExceptionDto g = groupedException(o, exceptionsById);
            return new OverriddenSetting(o.type(), o.scope(), o.id(), o.dayType(), o.describe(), o.reason(),
                    o.memo(), g == null ? null : g.getRangeGroupId(), g == null ? null : g.getRangeStart(),
                    g == null ? null : g.getRangeEnd());
        }).toList();
        DayExceptionDto g = groupedException(src, exceptionsById);
        return new CalendarDayResponse(s.date(), s.dayOfWeek(), s.writable(), s.kind(), s.kind().getLabel(),
                src.type(), src.scope(), src.id(), src.dayType(), src.describe(), src.reason(), src.memo(),
                g == null ? null : g.getRangeGroupId(), g == null ? null : g.getRangeStart(),
                g == null ? null : g.getRangeEnd(), s.snapshotApplied(), s.conflict(), overridden, memos,
                !memos.isEmpty());
    }

    /** 설정이 기간 휴식 묶음에 속한 날짜 예외이면 그 행, 아니면 null */
    private static DayExceptionDto groupedException(DaySource src, Map<Long, DayExceptionDto> exceptionsById) {
        if (src.type() != SourceType.DATE_EXCEPTION || src.id() == null) {
            return null;
        }
        DayExceptionDto e = exceptionsById.get(src.id());
        return e == null || e.getRangeGroupId() == null ? null : e;
    }

    // ======================= 요일 규칙 =======================

    @Override
    @Transactional(readOnly = true)
    public List<RuleResponse> getRules(Long memberId, Long novelId) {
        accessValidator.checkOwnerIfPresent(memberId, novelId);
        return mapper.selectActiveRules(memberId, novelId).stream().map(RuleResponse::from).toList();
    }

    @Override
    @Transactional
    public RuleResponse upsertRule(Long memberId, RuleUpsertRequest req) {
        accessValidator.checkOwnerIfPresent(memberId, req.getNovelId());
        String memo = ScheduleRules.trimToNull(req.getMemo());
        ScheduleRules.checkByteLength(memo, RULE_MEMO_BYTES, "메모");

        // [N3] 규칙을 바꾸기 직전에 지난 날짜의 규칙 판정 결과를 고정한다.
        freezePastSnapshots(memberId);

        // (범위, 요일)당 활성 규칙은 1건만 유지한다(설계서 7.2 서비스 계층 충돌 검증).
        List<DayRuleDto> existing = mapper.selectActiveRulesInScope(memberId, req.getNovelId(), req.getDayOfWeek());
        if (existing.isEmpty()) {
            DayRuleDto rule = new DayRuleDto(null, req.getNovelId(), req.getDayOfWeek(), req.getDayType(), memo, 1);
            rule.setMemberId(memberId);
            mapper.insertRule(rule);
            return RuleResponse.from(rule);
        }
        // 최신 1건을 수정하고, 혹시 남아 있는 중복 활성 규칙은 비활성화한다.
        DayRuleDto keep = existing.get(0);
        for (int i = 1; i < existing.size(); i++) {
            mapper.deactivateRule(memberId, existing.get(i).getRuleId());
        }
        mapper.updateRule(memberId, keep.getRuleId(), req.getDayType(), memo);
        keep.setDayType(req.getDayType());
        keep.setMemo(memo);
        return RuleResponse.from(keep);
    }

    @Override
    @Transactional
    public void deleteRule(Long memberId, Long ruleId) {
        DayRuleDto rule = mapper.selectRuleById(memberId, ruleId);
        if (rule == null || !isActive(rule.getIsActive())) {
            throw ApiException.notFound("휴식 규칙을 찾을 수 없습니다.");
        }
        // [N3] 규칙을 지우기 직전에 지난 날짜의 규칙 판정 결과를 고정한다.
        freezePastSnapshots(memberId);
        mapper.deactivateRule(memberId, ruleId);
    }

    // ======================= 날짜 예외 =======================

    @Override
    @Transactional(readOnly = true)
    public List<ExceptionResponse> getExceptions(Long memberId, Long novelId, LocalDate from, LocalDate to) {
        ScheduleRules.validatePeriod(from, to);
        accessValidator.checkOwnerIfPresent(memberId, novelId);
        return mapper.selectActiveExceptions(memberId, novelId, from, to).stream().map(ExceptionResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public ExceptionResponse createException(Long memberId, ExceptionCreateRequest req) {
        accessValidator.checkOwnerIfPresent(memberId, req.getNovelId());
        String reason = ScheduleRules.trimToNull(req.getReason());
        String memo = ScheduleRules.trimToNull(req.getMemo());
        checkExceptionText(reason, memo);

        assertNoConflict(memberId, req.getNovelId(), req.getTargetDate(), req.getTargetDate(), null);

        DayExceptionDto ex = new DayExceptionDto(null, req.getNovelId(), req.getTargetDate(), req.getDayType(),
                reason, memo, 1);
        ex.setMemberId(memberId);
        mapper.insertException(ex);
        return ExceptionResponse.from(ex);
    }

    @Override
    @Transactional
    public List<ExceptionResponse> createExceptionRange(Long memberId, ExceptionRangeRequest req) {
        accessValidator.checkOwnerIfPresent(memberId, req.getNovelId());
        List<LocalDate> dates = ScheduleRules.expandRange(req.getStartDate(), req.getEndDate());
        DayType dayType = req.getDayType() == null ? DayType.REST : req.getDayType();
        String reason = ScheduleRules.trimToNull(req.getReason());
        String memo = ScheduleRules.trimToNull(req.getMemo());
        checkExceptionText(reason, memo);

        // 범위 내 한 날짜라도 충돌하면 전체 등록을 거부하고 충돌 날짜를 알려준다.
        assertNoConflict(memberId, req.getNovelId(), req.getStartDate(), req.getEndDate(), null);

        // [B6] 한 번에 만든 날짜 행은 같은 묶음 ID를 가진다.
        Long groupId = mapper.nextRangeGroupId();
        List<ExceptionResponse> created = new ArrayList<>(dates.size());
        for (LocalDate d : dates) {
            DayExceptionDto ex = new DayExceptionDto(null, req.getNovelId(), d, dayType, reason, memo, 1);
            ex.setMemberId(memberId);
            ex.setRangeGroupId(groupId);
            ex.setRangeStart(req.getStartDate());
            ex.setRangeEnd(req.getEndDate());
            mapper.insertException(ex);
            created.add(ExceptionResponse.from(ex));
        }
        return created;
    }

    @Override
    @Transactional
    public ExceptionResponse updateException(Long memberId, Long exceptionId, ExceptionUpdateRequest req) {
        DayExceptionDto ex = loadActiveException(memberId, exceptionId);
        String reason = ScheduleRules.trimToNull(req.getReason());
        String memo = ScheduleRules.trimToNull(req.getMemo());
        checkExceptionText(reason, memo);

        assertNoConflict(memberId, ex.getNovelId(), req.getTargetDate(), req.getTargetDate(), exceptionId);

        ex.setTargetDate(req.getTargetDate());
        ex.setDayType(req.getDayType());
        ex.setReason(reason);
        ex.setMemo(memo);
        if (mapper.updateException(ex) == 0) {
            throw ApiException.notFound("예외 일정을 찾을 수 없습니다.");
        }
        // 날짜가 바뀌면 묶음의 시작/종료일도 달라질 수 있으므로 다시 읽는다.
        DayExceptionDto reloaded = mapper.selectExceptionById(memberId, exceptionId);
        return ExceptionResponse.from(reloaded != null ? reloaded : ex);
    }

    @Override
    @Transactional
    public void deleteException(Long memberId, Long exceptionId) {
        loadActiveException(memberId, exceptionId);
        mapper.deactivateException(memberId, exceptionId);
    }

    @Override
    @Transactional
    public void deleteExceptionGroup(Long memberId, Long groupId) {
        if (groupId == null || mapper.deactivateExceptionGroup(memberId, groupId) == 0) {
            throw ApiException.notFound("기간 휴식을 찾을 수 없습니다.");
        }
    }

    /** 회원 소유 활성 예외 (작품 행은 삭제되지 않은 작품만). 없으면 404 */
    private DayExceptionDto loadActiveException(Long memberId, Long exceptionId) {
        DayExceptionDto ex = mapper.selectExceptionById(memberId, exceptionId);
        if (ex == null || !isActive(ex.getIsActive())) {
            throw ApiException.notFound("예외 일정을 찾을 수 없습니다.");
        }
        return ex;
    }

    /** 같은 범위·날짜에 활성 예외는 1건만 허용 (설계서 7.2) */
    private void assertNoConflict(Long memberId, Long novelId, LocalDate from, LocalDate to, Long excludeId) {
        List<LocalDate> conflicts = mapper.selectActiveExceptionDatesInScope(memberId, novelId, from, to, excludeId);
        if (!conflicts.isEmpty()) {
            throw ApiException.conflict(ScheduleRules.conflictMessage(conflicts));
        }
    }

    private static void checkExceptionText(String reason, String memo) {
        ScheduleRules.checkByteLength(reason, EX_REASON_BYTES, "사유");
        ScheduleRules.checkByteLength(memo, EX_MEMO_BYTES, "메모");
    }

    // ======================= 날짜별 메모 =======================

    @Override
    @Transactional(readOnly = true)
    public List<MemoResponse> getMemos(Long memberId, Long novelId, LocalDate from, LocalDate to) {
        ScheduleRules.validatePeriod(from, to);
        accessValidator.checkOwnerIfPresent(memberId, novelId);
        return mapper.selectMemos(memberId, novelId, from, to, false).stream().map(MemoResponse::from).toList();
    }

    @Override
    @Transactional
    public MemoResponse createMemo(Long memberId, MemoCreateRequest req) {
        accessValidator.checkOwnerIfPresent(memberId, req.getNovelId());
        String content = requireContent(req.getContent());

        DayMemoDto memo = new DayMemoDto(null, req.getNovelId(), req.getMemoDate(), content, null, null);
        memo.setMemberId(memberId);
        mapper.insertMemo(memo);
        return MemoResponse.from(mapper.selectMemoById(memberId, memo.getMemoId()));
    }

    @Override
    @Transactional
    public MemoResponse updateMemo(Long memberId, Long memoId, MemoUpdateRequest req) {
        loadMemo(memberId, memoId);
        String content = requireContent(req.getContent());

        mapper.updateMemoContent(memberId, memoId, content);
        return MemoResponse.from(mapper.selectMemoById(memberId, memoId));
    }

    @Override
    @Transactional
    public void deleteMemo(Long memberId, Long memoId) {
        loadMemo(memberId, memoId);
        mapper.deleteMemo(memberId, memoId);
    }

    private DayMemoDto loadMemo(Long memberId, Long memoId) {
        DayMemoDto memo = mapper.selectMemoById(memberId, memoId);
        if (memo == null) {
            throw ApiException.notFound("메모를 찾을 수 없습니다.");
        }
        return memo;
    }

    private static String requireContent(String raw) {
        String content = ScheduleRules.trimToNull(raw);
        if (content == null) {
            throw ApiException.badRequest("메모 내용은 필수입니다.");
        }
        ScheduleRules.checkByteLength(content, MEMO_CONTENT_BYTES, "메모");
        return content;
    }

    private static boolean isActive(Integer isActive) {
        return isActive != null && isActive == 1;
    }

    // ======================= 지난 날짜 스냅샷 (N3) =======================

    @Override
    @Transactional
    public void freezePastSnapshots(Long memberId) {
        Objects.requireNonNull(memberId, "memberId");
        LocalDate today = LocalDate.now(clock);
        LocalDate earliest = mapper.selectEarliestWritingDate(memberId);
        SnapshotPlanner.Period period = SnapshotPlanner.period(earliest, today);
        if (period == null) {
            return; // 집필 기록이 없으면 고정할 통계가 없다.
        }

        List<DayRuleDto> rules = mapper.selectAllActiveRulesOfMember(memberId);
        List<DaySnapshotDto> existing = mapper.selectAllSnapshotsOfMember(memberId, period.from(), period.to());
        MemberSettings settings = memberSettingsService.get(memberId);
        boolean excludeWeekends = settings.excludeWeekends();

        List<Long> scopes = new ArrayList<>();
        scopes.add(null); // 전체 공통
        scopes.addAll(mapper.selectActiveNovelIds(memberId));

        List<DaySnapshotDto> missing = SnapshotPlanner.plan(memberId, scopes, rules, existing, excludeWeekends,
                settings.minDailyCount(), period.from(), period.to());
        for (int i = 0; i < missing.size(); i += SNAPSHOT_INSERT_CHUNK) {
            insertSnapshots(missing.subList(i, Math.min(missing.size(), i + SNAPSHOT_INSERT_CHUNK)));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public DailyMinimum dailyMinimum(Long memberId, LocalDate from, LocalDate to) {
        int current = memberSettingsService.get(memberId).minDailyCount();
        LocalDate yesterday = LocalDate.now(clock).minusDays(1);
        LocalDate end = to.isAfter(yesterday) ? yesterday : to;
        Map<LocalDate, Integer> past = new HashMap<>();
        if (!from.isAfter(end)) {
            for (DaySnapshotDto s : mapper.selectSnapshotMinDailyCounts(memberId, from, end)) {
                past.put(s.getTargetDate(), s.getMinDailyCount());
            }
        }
        return new DailyMinimum(current, past);
    }

    /**
     * 다건 INSERT. 동시에 다른 요청이 같은 행을 넣어 고유 인덱스(UX_DAY_SNAPSHOT) 위반이 나면 한 행씩 다시 넣고 이미 있는 행은
     * 건너뛴다(먼저 저장된 스냅샷이 당시 판정이다).
     */
    private void insertSnapshots(List<DaySnapshotDto> chunk) {
        try {
            mapper.insertSnapshotsIfAbsent(new ArrayList<>(chunk));
        } catch (DuplicateKeyException e) {
            for (DaySnapshotDto s : chunk) {
                try {
                    mapper.insertSnapshotsIfAbsent(List.of(s));
                } catch (DuplicateKeyException ignored) {
                    // 이미 다른 요청이 저장함
                }
            }
        }
    }
}
