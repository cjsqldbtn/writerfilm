package com.ha.writerfilm.backup.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** WORLD_SETTING */
@Getter
@Setter
@NoArgsConstructor
public class BackupWorldSetting {
    private Long id;
    @JsonIgnore
    private Long novelId;
    private String category;
    private String title;
    private String content;
}
