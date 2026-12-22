package com.ha.writerfilm.world.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 세계관 설정 목록 항목 (본문은 앞부분 미리보기만) */
@Getter
@Setter
@NoArgsConstructor
public class WorldSettingSummaryDto {
    private Long settingId;
    private Long novelId;
    private String category;
    private String title;
    /** 본문 앞부분 (최대 200자) */
    private String contentPreview;
    /** 이 설정이 출발 또는 대상인 관계 수 */
    private Integer relationCount;
}
