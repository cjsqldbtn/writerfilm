package com.ha.writerfilm.backup.dto;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** STORYBOARD_ITEM (+ 원고 회차 연결) */
@Getter
@Setter
@NoArgsConstructor
public class BackupSbItem {
    private Long id;
    @JsonIgnore
    private Long storyboardChapterId;
    private String itemType;
    private String title;
    private String content;
    private String status;
    private Boolean needsCheck;
    private Integer displayOrder;
    private List<BackupSbLink> links = new ArrayList<>();
}
