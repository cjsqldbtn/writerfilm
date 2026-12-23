package com.ha.writerfilm.member.editor;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 회원별 에디터·자동 저장 설정 (MEMBER 컬럼, DB변경_v4.6 Q7, 설계서 6 "에디터 설정", "자동 저장 설정").
 * 요청·응답·조회 결과에 같은 형태를 쓴다. 저장 전에는 {@link EditorSettingsPolicy#validate}로 검증·정규화한다.
 */
@Getter
@Setter
@NoArgsConstructor
public class EditorSettings {
    /** EDITOR_FONT_FAMILY: SANS(고딕) / SERIF(명조) / MONO(고정폭) */
    private String fontFamily;
    /** EDITOR_FONT_SIZE: 글자 크기(px, 12~28) */
    private Integer fontSize;
    /** EDITOR_LINE_HEIGHT: 줄 간격(배, 1.2~3.0, 소수 둘째 자리) */
    private BigDecimal lineHeight;
    /** EDITOR_WIDTH: 본문 최대 폭(px, 560~1200) */
    private Integer editorWidth;
    /** AUTOSAVE_DELAY_MS: 입력이 멈춘 뒤 자동 저장까지 대기 시간(ms, 500~10000) */
    private Integer autosaveDelayMs;

    public EditorSettings(String fontFamily, Integer fontSize, BigDecimal lineHeight, Integer editorWidth,
            Integer autosaveDelayMs) {
        this.fontFamily = fontFamily;
        this.fontSize = fontSize;
        this.lineHeight = lineHeight;
        this.editorWidth = editorWidth;
        this.autosaveDelayMs = autosaveDelayMs;
    }

    /** DDL 기본값 (기존 하드코딩 값: 16px, 줄 간격 1.9, 폭 740px, 1.5초) */
    public static EditorSettings defaults() {
        return new EditorSettings(EditorSettingsPolicy.FONT_SERIF, 16, new BigDecimal("1.90"), 740, 1500);
    }
}
