package com.ha.writerfilm.mail.dto;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 메일 기록 생성·수정 요청 */
@Getter
@Setter
@NoArgsConstructor
public class MailRequest {
    private Long publisherId;
    /** NULL이면 작품 공통 기록 */
    private Long novelId;
    private String contactName;
    private String emailAddress;
    /** SUBMISSION, REPLY, CONTRACT, REVISION, SETTLEMENT, ETC */
    private String mailType;
    /** IN, OUT (선택) */
    private String direction;
    private String subject;
    /** 'YYYY-MM-DDTHH:mm[:ss]' (선택) */
    private LocalDateTime mailAt;
    /** UNREAD(기본), CONFIRMED, FOLLOW_UP */
    private String processStatus;
    private String memo;
}
