package com.ha.writerfilm.schedule;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ha.writerfilm.common.security.SecurityUtil;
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

import jakarta.validation.Valid;

/**
 * 집필 일정 달력 & 휴식일 API (설계서 5.1, 5.3, v4.1 캘린더 탭 위임).
 * novelId 생략 = 전체 작품 공통 범위.
 */
@RestController
@RequestMapping("/api/schedule")
public class ScheduleController {
    private final ScheduleService scheduleService;

    public ScheduleController(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    // ---------- 캘린더 (읽기 모델) ----------

    /**
     * @param includeNovelMemos novelId 생략 시 true이면 회원의 모든 작품 메모도 함께 표시(작품 ID·제목 포함, v4.2 B1)
     */
    @GetMapping("/calendar")
    public CalendarResponse calendar(@RequestParam("year") int year, @RequestParam("month") int month,
            @RequestParam(name = "novelId", required = false) Long novelId,
            @RequestParam(name = "includeNovelMemos", required = false, defaultValue = "false")
            boolean includeNovelMemos) {
        return scheduleService.getCalendar(SecurityUtil.currentMemberId(), novelId, year, month,
                includeNovelMemos);
    }

    // ---------- 요일 규칙 ----------

    @GetMapping("/rules")
    public List<RuleResponse> rules(@RequestParam(name = "novelId", required = false) Long novelId) {
        return scheduleService.getRules(SecurityUtil.currentMemberId(), novelId);
    }

    @PutMapping("/rules")
    public RuleResponse upsertRule(@Valid @RequestBody RuleUpsertRequest req) {
        return scheduleService.upsertRule(SecurityUtil.currentMemberId(), req);
    }

    @DeleteMapping("/rules/{ruleId}")
    public ResponseEntity<Void> deleteRule(@PathVariable("ruleId") Long ruleId) {
        scheduleService.deleteRule(SecurityUtil.currentMemberId(), ruleId);
        return ResponseEntity.noContent().build();
    }

    // ---------- 날짜 예외 ----------

    @GetMapping("/exceptions")
    public List<ExceptionResponse> exceptions(
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(name = "novelId", required = false) Long novelId) {
        return scheduleService.getExceptions(SecurityUtil.currentMemberId(), novelId, from, to);
    }

    @PostMapping("/exceptions")
    public ResponseEntity<ExceptionResponse> createException(@Valid @RequestBody ExceptionCreateRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(scheduleService.createException(SecurityUtil.currentMemberId(), req));
    }

    @PostMapping("/exceptions/range")
    public ResponseEntity<List<ExceptionResponse>> createExceptionRange(
            @Valid @RequestBody ExceptionRangeRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(scheduleService.createExceptionRange(SecurityUtil.currentMemberId(), req));
    }

    @PutMapping("/exceptions/{exceptionId}")
    public ExceptionResponse updateException(@PathVariable("exceptionId") Long exceptionId,
            @Valid @RequestBody ExceptionUpdateRequest req) {
        return scheduleService.updateException(SecurityUtil.currentMemberId(), exceptionId, req);
    }

    @DeleteMapping("/exceptions/{exceptionId}")
    public ResponseEntity<Void> deleteException(@PathVariable("exceptionId") Long exceptionId) {
        scheduleService.deleteException(SecurityUtil.currentMemberId(), exceptionId);
        return ResponseEntity.noContent().build();
    }

    /** 기간 휴식 묶음 전체 삭제 (v4.2 B6) */
    @DeleteMapping("/exceptions/groups/{groupId}")
    public ResponseEntity<Void> deleteExceptionGroup(@PathVariable("groupId") Long groupId) {
        scheduleService.deleteExceptionGroup(SecurityUtil.currentMemberId(), groupId);
        return ResponseEntity.noContent().build();
    }

    // ---------- 날짜별 메모 ----------

    @GetMapping("/memos")
    public List<MemoResponse> memos(@RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(name = "novelId", required = false) Long novelId) {
        return scheduleService.getMemos(SecurityUtil.currentMemberId(), novelId, from, to);
    }

    @PostMapping("/memos")
    public ResponseEntity<MemoResponse> createMemo(@Valid @RequestBody MemoCreateRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(scheduleService.createMemo(SecurityUtil.currentMemberId(), req));
    }

    @PutMapping("/memos/{memoId}")
    public MemoResponse updateMemo(@PathVariable("memoId") Long memoId, @Valid @RequestBody MemoUpdateRequest req) {
        return scheduleService.updateMemo(SecurityUtil.currentMemberId(), memoId, req);
    }

    @DeleteMapping("/memos/{memoId}")
    public ResponseEntity<Void> deleteMemo(@PathVariable("memoId") Long memoId) {
        scheduleService.deleteMemo(SecurityUtil.currentMemberId(), memoId);
        return ResponseEntity.noContent().build();
    }
}
