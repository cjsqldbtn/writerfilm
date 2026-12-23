package com.ha.writerfilm.mail.dto;

import java.time.LocalDateTime;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 메일 기록 (목록 항목 / 상세). files는 상세 조회에서만 채운다 */
@Getter
@Setter
@NoArgsConstructor
public class MailDto {
    private Long mailId;
    private Long publisherId;
    private String publisherName;
    /** 출판사에 유효(ACTIVE) 계약이 있음 ('계약 출판사' 라벨) */
    private boolean publisherContracted;
    /** NULL이면 작품 공통 기록 */
    private Long novelId;
    private String novelTitle;
    /** 연결된 작품이 소프트 삭제됨 */
    private boolean novelDeleted;
    private String contactName;
    private String emailAddress;
    private String mailType;
    private String direction;
    private String subject;
    private LocalDateTime mailAt;
    private String processStatus;
    private String memo;
    private LocalDateTime createdAt;
    private int fileCount;
    private List<MailFileDto> files;
}
