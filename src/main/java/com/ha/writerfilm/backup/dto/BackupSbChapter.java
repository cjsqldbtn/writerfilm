package com.ha.writerfilm.backup.dto;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** STORYBOARD_CHAPTER (+ 항목) */
@Getter
@Setter
@NoArgsConstructor
public class BackupSbChapter {
    private Long id;
    @JsonIgnore
    private Long novelId;
    private Integer chapterOrder;
    private String title;
    private List<BackupSbItem> items = new ArrayList<>();
}
