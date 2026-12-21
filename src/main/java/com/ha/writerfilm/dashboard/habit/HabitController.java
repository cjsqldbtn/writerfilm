package com.ha.writerfilm.dashboard.habit;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ha.writerfilm.common.security.SecurityUtil;
import com.ha.writerfilm.dashboard.habit.dto.HabitResponse;

/** 집필 습관(Git 잔디) 및 휴식일 통계 API (설계서 5.7) */
@RestController
@RequestMapping("/api/habit")
public class HabitController {
    private final HabitService habitService;

    public HabitController(HabitService habitService) {
        this.habitService = habitService;
    }

    @GetMapping
    public HabitResponse get(
            @RequestParam(value = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(value = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return habitService.getHabit(SecurityUtil.currentMemberId(), from, to);
    }
}
