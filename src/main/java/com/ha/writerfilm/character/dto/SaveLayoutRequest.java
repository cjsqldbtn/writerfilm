package com.ha.writerfilm.character.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 현재 작품의 속성 구성을 양식으로 저장 */
@Getter
@Setter
@NoArgsConstructor
public class SaveLayoutRequest {
    private String templateName;
    private String description;
}
