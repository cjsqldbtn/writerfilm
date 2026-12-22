package com.ha.writerfilm.storyboard;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** STORYBOARD_CHAPTER INSERT 파라미터 (PK는 SEQ_SB_CHAPTER_ID) */
@Getter
@Setter
@NoArgsConstructor
public class SbChapterInsertParam {
    private Long storyboardChapterId;
    private Long novelId;
    private Integer chapterOrder;
    private String title;
}
