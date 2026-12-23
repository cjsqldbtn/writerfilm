package com.ha.writerfilm.mail.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 처리 상태만 바꾸는 요청 */
@Getter
@Setter
@NoArgsConstructor
public class MailStatusRequest {
    /** UNREAD, CONFIRMED, FOLLOW_UP */
    private String processStatus;
}
