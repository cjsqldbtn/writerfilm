package com.ha.writerfilm.settlement.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 지급 예정(PENDING) 정산 중 지급 예정일이 지났거나 30일 안에 오는 건.
 * daysUntilDue: 오늘 기준 남은 일수 (0 = 오늘, 음수 = 지남)
 */
public record UpcomingPayment(Long settlementId, String settlementMonth, Long publisherId, String publisherName,
        Long novelId, String novelTitle, BigDecimal netAmount, LocalDate paymentDueDate, long daysUntilDue,
        boolean overdue) {
}
