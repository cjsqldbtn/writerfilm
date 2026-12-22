package com.ha.writerfilm.novel.dto;

import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 작품 목록 순서 변경: 회원의 전체 작품 ID를 원하는 순서로 (v4.5) */
@Getter
@Setter
@NoArgsConstructor
public class NovelOrderRequest {
    private List<Long> novelIds;
}
