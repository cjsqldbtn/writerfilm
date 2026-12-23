package com.ha.writerfilm.backup.dto;


import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** MEMBER 집필 설정 (MemberSettings와 같은 값) */
@Getter
@Setter
@NoArgsConstructor
public class BackupWritingSettings {
    private Integer minDailyCount;
    private Boolean countSpaces;
    private Boolean includeDeadlineDay;
    private Boolean excludeWeekends;
}
