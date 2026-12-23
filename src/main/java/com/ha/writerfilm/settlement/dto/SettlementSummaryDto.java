package com.ha.writerfilm.settlement.dto;

import java.util.List;

/**
 * 연간 수익 통계 (정산 월의 연도 기준).
 * months는 항상 12개(1~12월), byPublisher·byNovel은 실수령액 큰 순.
 * upcoming은 연도와 관계없이 오늘 기준 지급 예정 건.
 */
public record SettlementSummaryDto(int year, AmountTotals totals, List<MonthTotals> months,
        List<PublisherTotals> byPublisher, List<NovelTotals> byNovel, List<UpcomingPayment> upcoming) {
}
