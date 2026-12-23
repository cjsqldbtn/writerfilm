package com.ha.writerfilm.settlement.dto;

import java.time.LocalDate;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 지급 상태만 바꾸는 요청 (목록의 "지급 완료" 빠른 전환). 다른 값은 그대로 둔다 */
@Getter
@Setter
@NoArgsConstructor
public class PaymentStatusRequest {
    /** PENDING / PAID */
    private String paymentStatus;
    /** PAID인데 비우면 오늘, PENDING이면 무시(비움) */
    private LocalDate paidDate;
}
