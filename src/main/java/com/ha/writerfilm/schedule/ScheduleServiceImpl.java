package com.ha.writerfilm.schedule;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.security.NovelAccessValidator;
import com.ha.writerfilm.schedule.domain.DayType;
import com.ha.writerfilm.schedule.domain.Scope;
import com.ha.writerfilm.schedule.dto.CalendarDayResponse;
import com.ha.writerfilm.schedule.dto.CalendarDayResponse.CalendarMemo;
import com.ha.writerfilm.schedule.dto.CalendarDayResponse.OverriddenSetting;
import com.ha.writerfilm.schedule.dto.CalendarResponse;
import com.ha.writerfilm.schedule.dto.DayExceptionDto;
import com.ha.writerfilm.schedule.dto.DayMemoDto;
import com.ha.writerfilm.schedule.dto.DayRuleDto;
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
import com.ha.writerfilm.schedule.support.ScheduleRules;

@Service
public class ScheduleServiceImpl implements ScheduleService {
    // DDL 컬럼 크기 (VARCHAR2 바이트 기준 가정)
    private static final int RULE_MEMO_BYTES = 200;
    private static final int EX_REASON_BYTES = 100;
    private static final int EX_MEMO_BYTES = 500;
    private static final int MEMO_CONTENT_BYTES = 2000;

    private final ScheduleMapper mapper;
    private final NovelAccessValidator accessValidator;

    public ScheduleServiceImpl(ScheduleMapper mapper, NovelAccessValidator accessValidator) {
        this.mapper = mapper;
        this.accessValidator = accessValidator;
    }

    // ======================= 판정 엔진 (공개 API) =======================

    @Override
    @Transactional(readOnly = true)
    public Map<LocalDate, DayStatus> resolveRange(Long novelIdOrNull, LocalDate from, LocalDate to) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (from.isAfter(to)) {
            return new LinkedHashMap<>();
        }
        List<DayRuleDto> rules = mapper.selectActiveRules(novelIdOrNull);
        List<DayExceptionDto> exceptions = mapper.selectActiveExceptions(novelIdOrNull, from, to);
        return new DayResolver(novelIdOrNull, rules, exceptions).resolveRange(from, to);
    }

    @Override
    @Transactional(readOnly = true)
    public int countWritableDays(Long novelIdOrNull, LocalDate from, LocalDate to) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (from.isAfter(to)) {
            return 0;
        }
        return DayResolver.countWritable(resolveRange(novelIdOrNull, from, to));
    }

    // ======================= 캘린더 =======================

    @Override
    @Transactional(readOnly = true)
    public CalendarResponse getCalendar(Long memberId, Long novelId, int year, int month) {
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

        Map<LocalDate, DayStatus> statuses = resolveRange(novelId, from, to);
        Map<LocalDate, List<CalendarMemo>> memosByDate = new LinkedHashMap<>();
        for (DayMemoDto m : mapper.selectMemos(novelId, from, to)) {
            memosByDate.computeIfAbsent(m.getMemoDate(), k -> new ArrayList<>())
                    .add(new CalendarMemo(m.getMemoId(), m.getNovelId(), Scope.of(m.getNovelId()), m.getContent(),
                            null));
        }

        List<CalendarDayResponse> days = new ArrayList<>(statuses.size());
        int writable = 0;
        for (DayStatus s : statuses.values()) {
            if (s.writable()) {
                writable++;
            }
            days.add(toCalendarDay(s, memosByDate.getOrDefault(s.date(), List.of())));
        }
        return new CalendarResponse(year, month, novelId, writable, days.size() - writable, days);
    }

    private static CalendarDayResponse toCalendarDay(DayStatus s, List<CalendarMemo> memos) {
        DaySource src = s.source();
        List<OverriddenSetting> overridden = s.overridden().stream()
                .map(o -> new OverriddenSetting(o.type(), o.scope(), o.id(), o.dayType(), o.describe(), o.reason(),
                        o.memo()))
                .toList();
        return new CalendarDayResponse(s.date(), s.dayOfWeek(), s.writable(), s.kind(), s.kind().getLabel(),
                src.type(), src.scope(), src.id(), src.dayType(), src.describe(), src.reason(), src.memo(),
                s.conflict(), overridden, memos, !memos.isEmpty());
    }

    // ======================= 요일 규칙 =======================

    @Override
    @Transactional(readOnly = true)
    public List<RuleResponse> getRules(Long memberId, Long novelId) {
        accessValidator.checkOwnerIfPresent(memberId, novelId);
        return mapper.selectActiveRules(novelId).stream().map(RuleResponse::from).toList();
    }

    @Override
    @Transactional
    public RuleResponse upsertRule(Long memberId, RuleUpsertRequest req) {
        accessValidator.checkOwnerIfPresent(memberId, req.getNovelId());
        String memo = ScheduleRules.trimToNull(req.getMemo());
        ScheduleRules.checkByteLength(memo, RULE_MEMO_BYTES, "메모");

        // (범위, 요일)당 활성 규칙은 1건만 유지한다(설계서 7.2 서비스 계층 충돌 검증).
        List<DayRuleDto> existing = mapper.selectActiveRulesInScope(req.getNovelId(), req.getDayOfWeek());
        if (existing.isEmpty()) {
            DayRuleDto rule = new DayRuleDto(null, req.getNovelId(), req.getDayOfWeek(), req.getDayType(), memo, 1);
            mapper.insertRule(rule);
            return RuleResponse.from(rule);
        }
        // 최신 1건을 수정하고, 혹시 남아 있는 중복 활성 규칙은 비활성화한다.
        DayRuleDto keep = existing.get(0);
        for (int i = 1; i < existing.size(); i++) {
            mapper.deactivateRule(existing.get(i).getRuleId());
        }
        mapper.updateRule(keep.getRuleId(), req.getDayType(), memo);
        keep.setDayType(req.getDayType());
        keep.setMemo(memo);
        return RuleResponse.from(keep);
    }

    @Override
    @Transactional
    public void deleteRule(Long memberId, Long ruleId) {
        DayRuleDto rule = mapper.selectRuleById(ruleId);
        if (rule == null || !isActive(rule.getIsActive())) {
            throw ApiException.notFound("휴식 규칙을 찾을 수 없습니다.");
        }
        accessValidator.checkOwnerIfPresent(memberId, rule.getNovelId());
        mapper.deactivateRule(ruleId);
    }

    // ======================= 날짜 예외 =======================

    @Override
    @Transactional(readOnly = true)
    public List<ExceptionResponse> getExceptions(Long memberId, Long novelId, LocalDate from, LocalDate to) {
        ScheduleRules.validatePeriod(from, to);
        accessValidator.checkOwnerIfPresent(memberId, novelId);
        return mapper.selectActiveExceptions(novelId, from, to).stream().map(ExceptionResponse::from).toList();
    }

    @Override
    @Transactional
    public ExceptionResponse createException(Long memberId, ExceptionCreateRequest req) {
        accessValidator.checkOwnerIfPresent(memberId, req.getNovelId());
        String reason = ScheduleRules.trimToNull(req.getReason());
        String memo = ScheduleRules.trimToNull(req.getMemo());
        checkExceptionText(reason, memo);

        assertNoConflict(req.getNovelId(), req.getTargetDate(), req.getTargetDate(), null);

        DayExceptionDto ex = new DayExceptionDto(null, req.getNovelId(), req.getTargetDate(), req.getDayType(),
                reason, memo, 1);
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
        assertNoConflict(req.getNovelId(), req.getStartDate(), req.getEndDate(), null);

        List<ExceptionResponse> created = new ArrayList<>(dates.size());
        for (LocalDate d : dates) {
            DayExceptionDto ex = new DayExceptionDto(null, req.getNovelId(), d, dayType, reason, memo, 1);
            mapper.insertException(ex);
            created.add(ExceptionResponse.from(ex));
        }
        return created;
    }

    @Override
    @Transactional
    public ExceptionResponse updateException(Long memberId, Long exceptionId, ExceptionUpdateRequest req) {
        DayExceptionDto ex = loadActiveException(exceptionId);
        accessValidator.checkOwnerIfPresent(memberId, ex.getNovelId());
        String reason = ScheduleRules.trimToNull(req.getReason());
        String memo = ScheduleRules.trimToNull(req.getMemo());
        checkExceptionText(reason, memo);

        assertNoConflict(ex.getNovelId(), req.getTargetDate(), req.getTargetDate(), exceptionId);

        ex.setTargetDate(req.getTargetDate());
        ex.setDayType(req.getDayType());
        ex.setReason(reason);
        ex.setMemo(memo);
        if (mapper.updateException(ex) == 0) {
            throw ApiException.notFound("예외 일정을 찾을 수 없습니다.");
        }
        return ExceptionResponse.from(ex);
    }

    @Override
    @Transactional
    public void deleteException(Long memberId, Long exceptionId) {
        DayExceptionDto ex = loadActiveException(exceptionId);
        accessValidator.checkOwnerIfPresent(memberId, ex.getNovelId());
        mapper.deactivateException(exceptionId);
    }

    private DayExceptionDto loadActiveException(Long exceptionId) {
        DayExceptionDto ex = mapper.selectExceptionById(exceptionId);
        if (ex == null || !isActive(ex.getIsActive())) {
            throw ApiException.notFound("예외 일정을 찾을 수 없습니다.");
        }
        return ex;
    }

    /** 같은 범위·날짜에 활성 예외는 1건만 허용 (설계서 7.2) */
    private void assertNoConflict(Long novelId, LocalDate from, LocalDate to, Long excludeId) {
        List<LocalDate> conflicts = mapper.selectActiveExceptionDatesInScope(novelId, from, to, excludeId);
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
        return mapper.selectMemos(novelId, from, to).stream().map(MemoResponse::from).toList();
    }

    @Override
    @Transactional
    public MemoResponse createMemo(Long memberId, MemoCreateRequest req) {
        accessValidator.checkOwnerIfPresent(memberId, req.getNovelId());
        String content = requireContent(req.getContent());

        DayMemoDto memo = new DayMemoDto(null, req.getNovelId(), req.getMemoDate(), content, null, null);
        mapper.insertMemo(memo);
        return MemoResponse.from(mapper.selectMemoById(memo.getMemoId()));
    }

    @Override
    @Transactional
    public MemoResponse updateMemo(Long memberId, Long memoId, MemoUpdateRequest req) {
        DayMemoDto memo = loadMemo(memoId);
        accessValidator.checkOwnerIfPresent(memberId, memo.getNovelId());
        String content = requireContent(req.getContent());

        mapper.updateMemoContent(memoId, content);
        return MemoResponse.from(mapper.selectMemoById(memoId));
    }

    @Override
    @Transactional
    public void deleteMemo(Long memberId, Long memoId) {
        DayMemoDto memo = loadMemo(memoId);
        accessValidator.checkOwnerIfPresent(memberId, memo.getNovelId());
        mapper.deleteMemo(memoId);
    }

    private DayMemoDto loadMemo(Long memoId) {
        DayMemoDto memo = mapper.selectMemoById(memoId);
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
}
