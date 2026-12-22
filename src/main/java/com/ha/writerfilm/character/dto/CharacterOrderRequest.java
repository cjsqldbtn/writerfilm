package com.ha.writerfilm.character.dto;

import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 캐릭터 목록 순서 변경: 작품의 전체 캐릭터 ID를 원하는 순서로 (v4.5) */
@Getter
@Setter
@NoArgsConstructor
public class CharacterOrderRequest {
    private List<Long> characterIds;
}
