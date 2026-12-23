package com.ha.writerfilm.mail.dto;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 메일 첨부 파일 메타데이터 (서버 저장 키는 내보내지 않는다. 내려받기는 GET /api/mail-files/{mailFileId}) */
@Getter
@Setter
@NoArgsConstructor
public class MailFileDto {
    private Long mailFileId;
    private Long mailId;
    private String originalFileName;
    private String contentType;
    private long fileSize;
    private LocalDateTime uploadedAt;
}
