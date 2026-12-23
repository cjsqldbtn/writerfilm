package com.ha.writerfilm.backup.dto;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** CHAPTER (본문은 에디터 HTML). wordCount는 참고값이며 복원 시 현재 글자 수 기준으로 다시 센다 */
@Getter
@Setter
@NoArgsConstructor
public class BackupChapter {
    private Long id;
    @JsonIgnore
    private Long novelId;
    private Integer chapterNo;
    private String title;
    private String content;
    private Integer wordCount;
    private LocalDateTime updatedAt;
}
