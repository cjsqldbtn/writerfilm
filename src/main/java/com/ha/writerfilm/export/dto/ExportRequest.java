package com.ha.writerfilm.export.dto;

import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 원고 내보내기 요청 (POST /api/novels/{novelId}/export). 모든 필드는 생략 가능하다.
 */
@Getter
@Setter
@NoArgsConstructor
public class ExportRequest {
    /** TXT | DOCX | PDF (기본 TXT) */
    private String format;
    /** 내보낼 회차 ID. 비우거나 생략하면 전체 회차. 요청 순서와 상관없이 회차 번호 순으로 내보낸다 */
    private List<Long> chapterIds;
    /** true면 회차별 파일로 나눠 ZIP으로 내려준다 (기본 false) */
    private Boolean splitFiles;
    /** 회차 제목 줄 포함 여부 (기본 true) */
    private Boolean includeTitles;
    /** 파일명 규칙. 생략 시 분리: "{no3}_{title}", 전체: "{novel}_전체원고" */
    private String fileNamePattern;
    /** TXT 파일 앞에 UTF-8 BOM을 붙일지 (기본 true, Windows 메모장 호환) */
    private Boolean bom;

    // ---- DOCX/PDF 조판 옵션 (TXT는 무시한다). 범위를 벗어나면 400 ----

    /** SANS | SERIF (기본 SANS). PDF는 Noto Sans KR만 임베드하므로 SERIF도 고딕으로 만든다 */
    private String fontFamily;
    /** 글자 크기 pt, 8~20 (기본 11, 0.5pt 단위로 반올림) */
    private Double fontSize;
    /** 줄 간격 배수, 1.0~3.0 (기본 1.6) */
    private Double lineSpacing;
    /** 네 방향 공통 페이지 여백 mm, 5~50 (기본 20) */
    private Integer margin;
    /** 방향별 여백 mm (지정하면 margin보다 우선) */
    private Integer marginTop;
    private Integer marginBottom;
    private Integer marginLeft;
    private Integer marginRight;
}
