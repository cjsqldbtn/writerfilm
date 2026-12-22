package com.ha.writerfilm.character;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ha.writerfilm.character.dto.TemplateSummaryDto;

/** CHARACTER_SHEET_TEMPLATE, CHARACTER_SHEET_TEMPLATE_FIELD. 모든 조회·변경은 MEMBER_ID로 소유자를 제한한다. */
@Mapper
public interface CharacterTemplateMapper {
    /** 양식명 중복 검사를 직렬화하기 위한 회원 행 잠금 */
    Long lockMember(@Param("memberId") Long memberId);

    List<TemplateSummaryDto> findTemplates(@Param("memberId") Long memberId);

    TemplateSummaryDto findTemplate(@Param("memberId") Long memberId, @Param("templateId") Long templateId);

    /** 같은 이름(앞뒤 공백 제거, 대소문자 무시)의 양식 수. excludeId는 제외 (null 가능) */
    int countByName(@Param("memberId") Long memberId, @Param("templateName") String templateName,
            @Param("excludeId") Long excludeId);

    int insertTemplate(TemplateInsertParam param);

    int updateTemplate(@Param("memberId") Long memberId, @Param("templateId") Long templateId,
            @Param("templateName") String templateName, @Param("description") String description);

    int deleteTemplate(@Param("memberId") Long memberId, @Param("templateId") Long templateId);

    List<TemplateFieldRow> findFields(@Param("templateId") Long templateId);

    int insertField(TemplateFieldRow row);

    int deleteFields(@Param("templateId") Long templateId);
}
