package com.ha.writerfilm.backup.dto;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** PUBLISHER_MAIL_FILE 메타데이터 (안내용, 복원하지 않음) */
@Getter
@Setter
@NoArgsConstructor
public class BackupMailFile {
    @JsonIgnore
    private Long mailId;
    private String originalFileName;
    private String contentType;
    private Long fileSize;
    private LocalDateTime uploadedAt;
}
