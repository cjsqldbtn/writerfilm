package com.ha.writerfilm.backup.dto;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** PUBLISHER_MAIL 메타데이터. publisherId는 publishers[].id, novelId는 novels[].id 참조(없으면 공통 기록) */
@Getter
@Setter
@NoArgsConstructor
public class BackupMail {
    private Long id;
    private Long publisherId;
    private Long novelId;
    private String contactName;
    private String emailAddress;
    private String mailType;
    private String direction;
    private String subject;
    private LocalDateTime mailAt;
    private String processStatus;
    private String memo;
    private LocalDateTime createdAt;
    /** 첨부 파일 목록(안내용 메타데이터). 파일 본문은 포함하지 않으며 복원하지 않는다 */
    private List<BackupMailFile> attachments = new ArrayList<>();
}
