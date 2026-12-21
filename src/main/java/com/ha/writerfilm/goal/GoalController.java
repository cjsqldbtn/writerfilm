package com.ha.writerfilm.goal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.ha.writerfilm.common.security.SecurityUtil;
import com.ha.writerfilm.goal.dto.GoalResponse;

/** 작품 D-Day / 일일 목표 조회 API (설계서 5.3) */
@RestController
public class GoalController {
    private final GoalService goalService;

    public GoalController(GoalService goalService) {
        this.goalService = goalService;
    }

    @GetMapping("/api/novels/{novelId}/goal")
    public GoalResponse get(@PathVariable("novelId") Long novelId) {
        return goalService.getGoal(SecurityUtil.currentMemberId(), novelId);
    }
}
