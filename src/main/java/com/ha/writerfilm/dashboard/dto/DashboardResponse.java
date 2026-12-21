package com.ha.writerfilm.dashboard.dto;

import java.time.LocalDate;
import java.util.List;

import com.ha.writerfilm.dashboard.habit.dto.HabitDayResponse;
import com.ha.writerfilm.goal.GoalStatus;
import com.ha.writerfilm.schedule.dto.CalendarResponse;

/**
 * 대시보드 응답 (설계서 5.1). 모든 영역은 읽기 전용이다.
 *
 * @param today     기준일 (앱 시간대)
 * @param calendar  읽기 전용 월간 캘린더 (전체 공통 일정 + 날짜별 메모). 수정은 집필 일정 탭에서만 한다.
 */
public record DashboardResponse(LocalDate today, Summary summary, List<NovelItem> novels,
        List<DeadlineItem> deadlines, TodayGoal todayGoal, Habit habit, CalendarResponse calendar,
        List<RecentWorkRow> recentWork) {

    /**
     * 전체 요약: 전체 작품 수, 누적 집필량(현재 글자 수 합계), 오늘 작성량(총 추가 글자 수).
     * 작품 수/누적 집필량은 삭제된 작품을 제외하고, 오늘 작성량은 삭제된 작품의 집필 로그도 포함한다 (N4).
     */
    public record Summary(int novelCount, long totalWordCount, long todayWritten) {
    }

    /** 작품 목록: 작품명, 진행률, 목표 글자 수 */
    public record NovelItem(Long novelId, String title, String status, GoalStatus goalStatus,
            long currentWordCount, long targetWordCount, Double progressRate, Double progressBarRate) {
    }

    /**
     * 마감 영역 항목: D-Day, 남은 글자 수, 일일 목표. 지연 작품(important = true)이 먼저, 이어서 마감 임박 최대 5개.
     *
     * @param important    지연(OVERDUE) 작품이면 true - 중요 항목으로 강조 (B2)
     * @param todayRestDay 작품 일정(전체 공통 + 작품 전용 + 주말 옵션)상 오늘이 집필 불가일인지 (B3)
     */
    public record DeadlineItem(Long novelId, String title, LocalDate deadline, Long dDay, long remainingCount,
            Long dailyTarget, Long todayGoal, Integer writableDaysLeft, GoalStatus status, String statusLabel,
            boolean important, boolean todayRestDay) {
    }

    /**
     * 오늘의 목표.
     *
     * @param targetCount  진행 중 작품들의 오늘 목표 합계 (휴식일인 작품은 0)
     * @param writtenCount 오늘 실제 작성량 (전체 작품 총 추가 글자 수, 삭제된 작품 포함)
     * @param achieved     목표가 있는 모든 작품이 오늘 목표를 달성했는지
     * @param novels       작품별 오늘 목표와 오늘 휴식일 여부 (설계서 5.1)
     */
    public record TodayGoal(long targetCount, long writtenCount, boolean achieved, List<NovelTodayGoal> novels) {
    }

    /** 진행 중 작품 하나의 오늘 목표 (휴식일이면 todayGoal 0, todayRestDay true) */
    public record NovelTodayGoal(Long novelId, String title, long todayGoal, long todayNet, boolean todayRestDay,
            boolean achieved) {
    }

    /** 집필 습관: 현재 스트릭 + 최근 12주 잔디 */
    public record Habit(int currentStreak, int longestStreak, int minDailyCount, List<HabitDayResponse> days) {
    }
}
