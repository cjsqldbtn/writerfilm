package com.ha.writerfilm.settlement;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.ha.writerfilm.settlement.dto.AmountTotals;
import com.ha.writerfilm.settlement.dto.MonthTotals;
import com.ha.writerfilm.settlement.dto.NovelTotals;
import com.ha.writerfilm.settlement.dto.PublisherTotals;
import com.ha.writerfilm.settlement.dto.SettlementSummaryDto;
import com.ha.writerfilm.settlement.dto.UpcomingPayment;

/** 연간 수익 통계 계산 (DB 없이 동작하는 순수 로직) */
public final class SettlementSummaryCalculator {
    /** 지급 예정 알림 범위 (오늘부터 며칠 뒤까지, 지난 건은 모두 포함) */
    public static final int UPCOMING_DAYS = 30;

    private SettlementSummaryCalculator() {
    }

    /**
     * @param rows     해당 연도(정산 월 기준) 정산 행. 다른 연도 행은 무시한다
     * @param pending  지급 예정 후보 (PENDING, 지급 예정일 있음). null이면 upcoming은 빈 목록
     */
    public static SettlementSummaryDto summarize(int year, List<SettlementRow> rows, List<SettlementRow> pending,
            LocalDate today) {
        String prefix = String.format("%04d-", year);
        AmountTotals totals = new AmountTotals();
        List<MonthTotals> months = new ArrayList<>(12);
        for (int m = 1; m <= 12; m++) {
            months.add(new MonthTotals(m));
        }
        Map<Long, PublisherTotals> byPublisher = new LinkedHashMap<>();
        Map<Long, NovelTotals> byNovel = new LinkedHashMap<>();

        for (SettlementRow r : rows) {
            String ym = r.getSettlementMonth();
            if (ym == null || !ym.startsWith(prefix) || ym.length() != 7) {
                continue;
            }
            int month = Integer.parseInt(ym.substring(5, 7));
            if (month < 1 || month > 12) {
                continue;
            }
            boolean paid = r.isPaid();
            totals.add(r.getGrossAmount(), r.getDeductionAmount(), r.getNetAmount(), paid);
            months.get(month - 1).add(r.getGrossAmount(), r.getDeductionAmount(), r.getNetAmount(), paid);
            byPublisher.computeIfAbsent(r.getPublisherId(), k -> new PublisherTotals(k, r.getPublisherName()))
                    .add(r.getGrossAmount(), r.getDeductionAmount(), r.getNetAmount(), paid);
            byNovel.computeIfAbsent(r.getNovelId(), k -> new NovelTotals(k, r.getNovelTitle(), r.isNovelDeletedFlag()))
                    .add(r.getGrossAmount(), r.getDeductionAmount(), r.getNetAmount(), paid);
        }

        List<PublisherTotals> publishers = new ArrayList<>(byPublisher.values());
        publishers.sort(Comparator.comparing(PublisherTotals::getNet).reversed()
                .thenComparing(PublisherTotals::getPublisherName, Comparator.nullsLast(String::compareTo)));
        List<NovelTotals> novels = new ArrayList<>(byNovel.values());
        novels.sort(Comparator.comparing(NovelTotals::getNet).reversed()
                .thenComparing(NovelTotals::getNovelTitle, Comparator.nullsLast(String::compareTo)));

        return new SettlementSummaryDto(year, totals, months, publishers, novels, upcoming(pending, today));
    }

    /** 지급 예정(PENDING) 중 예정일이 지났거나 30일 안인 건, 예정일 순 */
    public static List<UpcomingPayment> upcoming(List<SettlementRow> pending, LocalDate today) {
        if (pending == null) {
            return List.of();
        }
        LocalDate until = today.plusDays(UPCOMING_DAYS);
        return pending.stream()
                .filter(r -> !r.isPaid() && r.getPaymentDueDate() != null && !r.getPaymentDueDate().isAfter(until))
                .sorted(Comparator.comparing(SettlementRow::getPaymentDueDate)
                        .thenComparing(SettlementRow::getSettlementMonth)
                        .thenComparing(SettlementRow::getSettlementId))
                .map(r -> {
                    long days = ChronoUnit.DAYS.between(today, r.getPaymentDueDate());
                    return new UpcomingPayment(r.getSettlementId(), r.getSettlementMonth(), r.getPublisherId(),
                            r.getPublisherName(), r.getNovelId(), r.getNovelTitle(), r.getNetAmount(),
                            r.getPaymentDueDate(), days, days < 0);
                })
                .toList();
    }
}
