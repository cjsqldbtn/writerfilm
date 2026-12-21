package com.ha.writerfilm.writinglog;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ha.writerfilm.common.security.SecurityUtil;
import com.ha.writerfilm.writinglog.dto.WritingLogRowDto;

/** 전체 작업 확인 페이지 - 날짜별·작품별 집필 기록 조회 (설계서 5.4) */
@RestController
@RequestMapping("/api/writing-logs")
public class WritingLogController {
    private final WritingLogService writingLogService;

    public WritingLogController(WritingLogService writingLogService) {
        this.writingLogService = writingLogService;
    }

    @GetMapping
    public List<WritingLogRowDto> list(
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(value = "novelId", required = false) Long novelId) {
        return writingLogService.getDailyLogs(SecurityUtil.currentMemberId(), from, to, novelId);
    }
}
