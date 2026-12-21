package com.ha.writerfilm.member.settings;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** MEMBER 설정 컬럼 조회 결과 (NUMBER(1) 0/1 그대로). {@link #toSettings()}로 변환한다. */
@Getter
@Setter
@NoArgsConstructor
public class MemberSettingsRow {
    private Integer minDailyCount;
    private Integer countSpaces;
    private Integer includeDeadlineDay;
    private Integer excludeWeekends;

    public MemberSettings toSettings() {
        MemberSettings d = MemberSettings.DEFAULT;
        return new MemberSettings(
                minDailyCount == null ? d.minDailyCount() : minDailyCount,
                flag(countSpaces, d.countSpaces()),
                flag(includeDeadlineDay, d.includeDeadlineDay()),
                flag(excludeWeekends, d.excludeWeekends()));
    }

    private static boolean flag(Integer value, boolean defaultValue) {
        return value == null ? defaultValue : value != 0;
    }
}
