package com.ha.writerfilm.goal.dto;

import java.time.LocalDate;

import com.ha.writerfilm.goal.GoalStatus;

/**
 * 작품 D-Day / 일일 목표 응답 (설계서 5.3 관리 항목).
 *
 * @param novelStatus  NOVEL.STATUS (PLANNING/WRITING/PAUSED/COMPLETED)
 * @param todayWritten 오늘 작성량 (총 추가 글자 수)
 * @param todayNet     오늘 순증가 (추가 - 삭제)
 * @param todayRestDay 오늘이 이 작품 일정상 휴식일인지 (마감일이 없거나 지났으면 false)
 * @param status       목표 진행 상태
 */
public record GoalResponse(Long novelId, String title, String novelStatus, long targetWordCount,
        long currentWordCount, long remainingCount, long overAchievedCount, Double progressRate,
        Double progressBarRate, LocalDate deadline, Long dDay, Integer calendarDaysLeft, Integer writableDaysLeft,
        Integer restDaysLeft, Long dailyTarget, Long todayGoal, long todayWritten, long todayDeleted, long todayNet,
        boolean todayRestDay, Boolean todayGoalAchieved, GoalStatus status, String statusLabel) {
}
