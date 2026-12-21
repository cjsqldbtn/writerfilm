package com.ha.writerfilm.dashboard;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.ha.writerfilm.dashboard.dto.DashboardResponse.DeadlineItem;
import com.ha.writerfilm.dashboard.dto.DashboardResponse.NovelItem;
import com.ha.writerfilm.dashboard.dto.DashboardResponse.Summary;
import com.ha.writerfilm.dashboard.dto.DashboardResponse.TodayGoal;
import com.ha.writerfilm.goal.GoalStatus;
import com.ha.writerfilm.goal.dto.GoalResponse;
import com.ha.writerfilm.novel.NovelStatus;
import com.ha.writerfilm.schedule.dto.CalendarDayResponse;
import com.ha.writerfilm.schedule.dto.CalendarDayResponse.CalendarMemo;
import com.ha.writerfilm.schedule.dto.CalendarResponse;
import com.ha.writerfilm.schedule.dto.MemoResponse;

/** 작품별 목표 계산 결과로 대시보드 영역(요약/작품 목록/마감 임박/오늘의 목표)을 구성한다. 순수 계산. */
public final class DashboardAssembler {
    public static final int DEADLINE_LIMIT = 5;

    private DashboardAssembler() {
    }

    public static Summary summary(List<GoalResponse> goals) {
        long total = goals.stream().mapToLong(GoalResponse::currentWordCount).sum();
        long today = goals.stream().mapToLong(GoalResponse::todayWritten).sum();
        return new Summary(goals.size(), total, today);
    }

    public static List<NovelItem> novels(List<GoalResponse> goals) {
        return goals.stream()
                .map(g -> new NovelItem(g.novelId(), g.title(), g.novelStatus(), g.status(), g.currentWordCount(),
                        g.targetWordCount(), g.progressRate(), g.progressBarRate()))
                .toList();
    }

    /** 마감일이 오늘 이후(오늘 포함)이고 완료되지 않은 작품을 마감일 순으로 최대 5개 */
    public static List<DeadlineItem> deadlines(List<GoalResponse> goals, LocalDate today) {
        return goals.stream()
                .filter(g -> g.deadline() != null && !g.deadline().isBefore(today))
                .filter(DashboardAssembler::notFinished)
                .sorted(Comparator.comparing(GoalResponse::deadline).thenComparing(GoalResponse::novelId))
                .limit(DEADLINE_LIMIT)
                .map(g -> new DeadlineItem(g.novelId(), g.title(), g.deadline(), g.dDay(), g.remainingCount(),
                        g.dailyTarget(), g.todayGoal(), g.writableDaysLeft(), g.status(), g.statusLabel()))
                .toList();
    }

    /** 진행 중(IN_PROGRESS) 작품들의 오늘 목표 합계와 오늘 실제 작성량 */
    public static TodayGoal todayGoal(List<GoalResponse> goals) {
        List<GoalResponse> active = goals.stream()
                .filter(g -> g.status() == GoalStatus.IN_PROGRESS && notFinished(g))
                .toList();
        long target = active.stream().mapToLong(g -> g.todayGoal() == null ? 0L : g.todayGoal()).sum();
        boolean achieved = active.stream().allMatch(g -> !Boolean.FALSE.equals(g.todayGoalAchieved()));
        long written = goals.stream().mapToLong(GoalResponse::todayWritten).sum();
        return new TodayGoal(target, written, achieved);
    }

    /** 목표 달성(COMPLETED)했거나 작품 상태가 완결(COMPLETED)이면 마감/오늘 목표 대상에서 제외 */
    private static boolean notFinished(GoalResponse g) {
        return g.status() != GoalStatus.COMPLETED && !NovelStatus.COMPLETED.name().equals(g.novelStatus());
    }

    /**
     * 대시보드 읽기 전용 달력에 회원 작품들의 작품 전용 메모를 합친다 (v4.1: 메모가 있는 날짜는 대시보드 달력에도 배지 표시).
     * 전체 공통 메모(novelId == null)는 이미 달력에 포함되어 있으므로 무시한다. 작품 제목을 함께 표시한다.
     */
    public static CalendarResponse withNovelMemos(CalendarResponse calendar, List<MemoResponse> novelMemos,
            Map<Long, String> novelTitles) {
        Map<LocalDate, List<CalendarMemo>> byDate = new LinkedHashMap<>();
        for (MemoResponse m : novelMemos) {
            if (m.novelId() == null) {
                continue;
            }
            byDate.computeIfAbsent(m.memoDate(), k -> new ArrayList<>()).add(new CalendarMemo(m.memoId(),
                    m.novelId(), m.scope(), m.content(), novelTitles.get(m.novelId())));
        }
        if (byDate.isEmpty()) {
            return calendar;
        }
        List<CalendarDayResponse> days = calendar.days().stream().map(d -> {
            List<CalendarMemo> extra = byDate.get(d.date());
            if (extra == null) {
                return d;
            }
            List<CalendarMemo> memos = new ArrayList<>(d.memos());
            memos.addAll(extra);
            return new CalendarDayResponse(d.date(), d.dayOfWeek(), d.writable(), d.kind(), d.kindLabel(),
                    d.sourceType(), d.sourceScope(), d.sourceId(), d.sourceDayType(), d.sourceDescription(),
                    d.reason(), d.sourceMemo(), d.conflict(), d.overridden(), List.copyOf(memos), true);
        }).toList();
        return new CalendarResponse(calendar.year(), calendar.month(), calendar.novelId(), calendar.writableDays(),
                calendar.restDays(), days);
    }
}
