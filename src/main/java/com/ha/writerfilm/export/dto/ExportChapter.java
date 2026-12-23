package com.ha.writerfilm.export.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 내보내기용 회차. 목록 조회 시 content는 비어 있고, 파일을 쓸 때 회차별로 본문(HTML)을 읽어 채운다 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ExportChapter {
    private Long chapterId;
    private Integer chapterNo;
    private String title;
    private String content;
    /** 본문 HTML 글자 수 (목록 조회 시에만 채움). DOCX/PDF 크기 제한 검사에 쓴다 */
    private Long contentLength;

    public ExportChapter(Long chapterId, Integer chapterNo, String title, String content) {
        this(chapterId, chapterNo, title, content, null);
    }
}
