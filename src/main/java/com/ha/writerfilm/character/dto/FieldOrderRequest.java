package com.ha.writerfilm.character.dto;

import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 속성 표시 순서 변경: 작품의 전체 속성 ID를 원하는 순서로 */
@Getter
@Setter
@NoArgsConstructor
public class FieldOrderRequest {
    private List<Long> fieldIds;
}
