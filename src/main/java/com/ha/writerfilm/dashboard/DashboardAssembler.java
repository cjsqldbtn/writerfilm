package com.ha.writerfilm.dashboard;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;

import com.ha.writerfilm.dashboard.dto.DashboardResponse.DeadlineItem;
import com.ha.writerfilm.dashboard.dto.DashboardResponse.NovelItem;
import com.ha.writerfilm.dashboard.dto.DashboardResponse.Summary;
import com.ha.writerfilm.dashboard.dto.DashboardResponse.NovelTodayGoal;
import com.ha.writerfilm.dashboard.dto.DashboardResponse.TodayGoal;
import com.ha.writerfilm.goal.GoalStatus;
import com.ha.writerfilm.goal.dto.GoalResponse;
import com.ha.writerfilm.novel.NovelStatus;

/**
 * 작품별 목표 계산 결과로 대시보드 영역(요약/작품 목록/마감 임박/오늘의 목표)을 구성한다. 순수 계산.
 * goals에는 삭제되지 않은 작품만 들어온다(N4). 오늘 작성량은 삭제된 작품의 집필 로그까지 포함한 값을 따로 받는다.
 */
public final class DashboardAssembler {
    /** 마감 임박(마감일 &gt;= 오늘) 표시 개수. 지연 작품은 개수 제한 없이 모두 앞에 표시한다 */
    public static final int DEADLINE_LIMIT = 5;

    private DashboardAssembler() {
    }

    /**
     * @param todayWritten 오늘 작성량 (회원의 모든 작품 총 추가 글자 수, 삭제된 작품 포함)
     */
    public static Summary summary(List<GoalResponse> goals, long totalWordCount, long todayWritten) {
        return new Summary(goals.size(), totalWordCount, todayWritten);
    }

    public static List<NovelItem> novels(List<GoalResponse> goals) {
        return goals.stream()
                .map(g -> new NovelItem(g.novelId(), g.title(), g.novelStatus(), g.status(), g.currentWordCount(),
                        g.targetWordCount(), g.progressRate(), g.progressBarRate()))
                .toList();
    }

    /**
     * 마감 영역 (B2). 순서:
     * <ol>
     * <li>지연 작품 전부 (important = true): 목표 상태 OVERDUE(마감일 &lt; 오늘, 목표 &gt; 0, 미달성)이고 작품 상태가 완결이 아님.
     * 가장 오래 지연된(마감일이 이른) 작품부터</li>
     * <li>마감 임박 (important = false): 마감일 &gt;= 오늘이고 완료되지 않은 작품을 마감일 순으로 최대 5개</li>
     * </ol>
     *
     * @param todayRestDay 작품 일정상 오늘이 집필 불가일인지 (B3). 표시되는 항목에 대해서만 호출된다
     */
    public static List<DeadlineItem> deadlines(List<GoalResponse> goals, LocalDate today,
            Predicate<GoalResponse> todayRestDay) {
        Comparator<GoalResponse> byDeadline = Comparator.comparing(GoalResponse::deadline)
                .thenComparing(GoalResponse::novelId);
        Stream<DeadlineItem> overdue = goals.stream()
                .filter(g -> g.deadline() != null && g.deadline().isBefore(today))
                .filter(g -> g.status() == GoalStatus.OVERDUE)
                .filter(DashboardAssembler::notFinished)
                .sorted(byDeadline)
                .map(g -> deadlineItem(g, true, todayRestDay.test(g)));
        Stream<DeadlineItem> upcoming = goals.stream()
                .filter(g -> g.deadline() != null && !g.deadline().isBefore(today))
                .filter(DashboardAssembler::notFinished)
                .sorted(byDeadline)
                .limit(DEADLINE_LIMIT)
                .map(g -> deadlineItem(g, false, todayRestDay.test(g)));
        return Stream.concat(overdue, upcoming).toList();
    }

    private static DeadlineItem deadlineItem(GoalResponse g, boolean important, boolean todayRestDay) {
        return new DeadlineItem(g.novelId(), g.title(), g.deadline(), g.dDay(), g.remainingCount(), g.dailyTarget(),
                g.todayGoal(), g.writableDaysLeft(), g.status(), g.statusLabel(), important, todayRestDay);
    }

    /**
     * 진행 중(IN_PROGRESS) 작품들의 오늘 목표 합계와 오늘 실제 작성량.
     *
     * @param todayWritten 오늘 작성량 (회원의 모든 작품 총 추가 글자 수, 삭제된 작품 포함)
     */
    public static TodayGoal todayGoal(List<GoalResponse> goals, long todayWritten) {
        List<GoalResponse> active = goals.stream()
                .filter(g -> g.status() == GoalStatus.IN_PROGRESS && notFinished(g))
                .toList();
        long target = active.stream().mapToLong(g -> g.todayGoal() == null ? 0L : g.todayGoal()).sum();
        boolean achieved = active.stream().allMatch(g -> !Boolean.FALSE.equals(g.todayGoalAchieved()));
        List<NovelTodayGoal> novels = active.stream()
                .map(g -> new NovelTodayGoal(g.novelId(), g.title(), g.todayGoal() == null ? 0L : g.todayGoal(),
                        g.todayNet(), g.todayRestDay(), !Boolean.FALSE.equals(g.todayGoalAchieved())))
                .toList();
        return new TodayGoal(target, todayWritten, achieved, novels);
    }

    /** 목표 달성(COMPLETED)했거나 작품 상태가 완결(COMPLETED)이면 마감/오늘 목표 대상에서 제외 */
    private static boolean notFinished(GoalResponse g) {
        return g.status() != GoalStatus.COMPLETED && !NovelStatus.COMPLETED.name().equals(g.novelStatus());
    }
}
