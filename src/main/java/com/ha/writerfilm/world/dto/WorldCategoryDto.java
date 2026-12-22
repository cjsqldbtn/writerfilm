package com.ha.writerfilm.world.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 작품에서 사용 중인 카테고리와 설정 수 */
@Getter
@Setter
@NoArgsConstructor
public class WorldCategoryDto {
    private String category;
    private Integer count;
}
