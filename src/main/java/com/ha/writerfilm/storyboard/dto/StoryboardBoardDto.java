package com.ha.writerfilm.storyboard.dto;

import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 작품 스토리보드 전체 (needsCheckOnly=true면 챕터는 모두, 항목은 확인 필요만) */
@Getter
@Setter
@NoArgsConstructor
public class StoryboardBoardDto {
    private Long novelId;
    private boolean needsCheckOnly;
    /** 필터와 무관한 작품 전체 항목 수 */
    private int totalItemCount;
    /** 필터와 무관한 확인 필요 항목 수 */
    private int needsCheckCount;
    private List<StoryboardChapterDto> chapters = new ArrayList<>();
}
