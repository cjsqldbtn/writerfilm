package com.ha.writerfilm.goal;

import java.time.LocalDate;
import java.util.List;

import com.ha.writerfilm.goal.dto.GoalResponse;

/** D-Day 및 일일 목표 (설계서 5.3) */
public interface GoalService {

    /** 작품 하나의 목표 현황 (소유권 검증 포함) */
    GoalResponse getGoal(Long memberId, Long novelId);

    /** 회원의 전체 작품 목표 현황 (대시보드용, NOVEL_ID 내림차순) */
    List<GoalResponse> getGoals(Long memberId, LocalDate today);
}
