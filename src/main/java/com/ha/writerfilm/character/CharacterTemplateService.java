package com.ha.writerfilm.character;

import java.util.List;

import com.ha.writerfilm.character.dto.SaveLayoutRequest;
import com.ha.writerfilm.character.dto.TemplateDetailDto;
import com.ha.writerfilm.character.dto.TemplateSaveRequest;
import com.ha.writerfilm.character.dto.TemplateSummaryDto;

/** 재사용 캐릭터 속성 양식 (설계서 5.8 탭 2). 양식은 회원 소유이며 여러 작품에서 재사용한다. */
public interface CharacterTemplateService {
    List<TemplateSummaryDto> getTemplates(Long memberId);

    TemplateDetailDto getTemplate(Long memberId, Long templateId);

    TemplateDetailDto createTemplate(Long memberId, TemplateSaveRequest request);

    TemplateDetailDto updateTemplate(Long memberId, Long templateId, TemplateSaveRequest request);

    TemplateDetailDto copyTemplate(Long memberId, Long templateId);

    void deleteTemplate(Long memberId, Long templateId);

    /** 작품의 현재 속성 구성을 새 양식으로 저장 */
    TemplateDetailDto saveLayoutAsTemplate(Long memberId, Long novelId, SaveLayoutRequest request);
}
