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

    /** 전체 요약: 전체 작품 수, 누적 집필량(현재 글자 수 합계), 오늘 작성량(총 추가 글자 수) */
    public record Summary(int novelCount, long totalWordCount, long todayWritten) {
    }

    /** 작품 목록: 작품명, 진행률, 목표 글자 수 */
    public record NovelItem(Long novelId, String title, String status, GoalStatus goalStatus,
            long currentWordCount, long targetWordCount, Double progressRate, Double progressBarRate) {
    }

    /** 마감 임박: D-Day, 남은 글자 수, 일일 목표 */
    public record DeadlineItem(Long novelId, String title, LocalDate deadline, Long dDay, long remainingCount,
            Long dailyTarget, Long todayGoal, Integer writableDaysLeft, GoalStatus status, String statusLabel) {
    }

    /**
     * 오늘의 목표.
     *
     * @param targetCount  진행 중 작품들의 오늘 목표 합계 (휴식일인 작품은 0)
     * @param writtenCount 오늘 실제 작성량 (전체 작품 총 추가 글자 수)
     * @param achieved     목표가 있는 모든 작품이 오늘 목표를 달성했는지
     */
    public record TodayGoal(long targetCount, long writtenCount, boolean achieved) {
    }

    /** 집필 습관: 현재 스트릭 + 최근 12주 잔디 */
    public record Habit(int currentStreak, int longestStreak, int minDailyCount, List<HabitDayResponse> days) {
    }
}
