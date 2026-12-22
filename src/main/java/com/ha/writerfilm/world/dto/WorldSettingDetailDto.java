package com.ha.writerfilm.world.dto;

import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class WorldSettingDetailDto {
    private Long settingId;
    private Long novelId;
    private String category;
    private String title;
    private String content;
    /** 이 설정과 연결된 관계 (출발·대상 양방향) */
    private List<WorldRelationDto> relations = new ArrayList<>();
}
