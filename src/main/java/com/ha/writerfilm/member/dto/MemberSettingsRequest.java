package com.ha.writerfilm.member.dto;

import com.ha.writerfilm.member.settings.MemberSettings;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 집필 설정 변경 요청 (PUT /api/members/me/settings). 모든 항목 필수. */
@Getter
@Setter
@NoArgsConstructor
public class MemberSettingsRequest {
    @NotNull(message = "하루 최소 집필량을 입력해 주세요.")
    @Min(value = 0, message = "하루 최소 집필량은 0 이상이어야 합니다.")
    @Max(value = 100_000, message = "하루 최소 집필량은 100000 이하여야 합니다.")
    private Integer minDailyCount;

    @NotNull(message = "글자 수 공백 포함 여부를 선택해 주세요.")
    private Boolean countSpaces;

    @NotNull(message = "마감일 당일 포함 여부를 선택해 주세요.")
    private Boolean includeDeadlineDay;

    @NotNull(message = "주말 제외 여부를 선택해 주세요.")
    private Boolean excludeWeekends;

    public MemberSettings toSettings() {
        return new MemberSettings(minDailyCount, countSpaces, includeDeadlineDay, excludeWeekends);
    }
}
