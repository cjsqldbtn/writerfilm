package com.ha.writerfilm.member.editor;

import java.math.BigDecimal;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** MEMBER 테이블의 에디터·자동 저장 설정 컬럼 (DB변경_v4.6 Q7) */
@Mapper
public interface EditorSettingsMapper {
    /** 회원이 없으면 null */
    EditorSettings findByMemberId(@Param("memberId") Long memberId);

    int update(@Param("memberId") Long memberId, @Param("fontFamily") String fontFamily,
            @Param("fontSize") int fontSize, @Param("lineHeight") BigDecimal lineHeight,
            @Param("editorWidth") int editorWidth, @Param("autosaveDelayMs") int autosaveDelayMs);
}
