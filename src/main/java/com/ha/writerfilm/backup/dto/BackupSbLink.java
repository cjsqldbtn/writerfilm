package com.ha.writerfilm.backup.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** STORYBOARD_ITEM_CHAPTER: chapterId는 같은 작품 chapters[].id 참조 */
@Getter
@Setter
@NoArgsConstructor
public class BackupSbLink {
    @JsonIgnore
    private Long itemId;
    private Long chapterId;
    private String linkRole;
}
