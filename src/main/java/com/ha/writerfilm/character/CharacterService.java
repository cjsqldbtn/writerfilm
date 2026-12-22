package com.ha.writerfilm.character;

import java.util.List;

import com.ha.writerfilm.character.dto.ApplyTemplateResult;
import com.ha.writerfilm.character.dto.CharacterDetailDto;
import com.ha.writerfilm.character.dto.CharacterFieldDto;
import com.ha.writerfilm.character.dto.CharacterFieldRequest;
import com.ha.writerfilm.character.dto.CharacterSaveRequest;
import com.ha.writerfilm.character.dto.CharacterSummaryDto;

/** 캐릭터 시트 및 작품별 사용자 정의 속성 (설계서 5.8) */
public interface CharacterService {
    List<CharacterSummaryDto> getCharacters(Long memberId, Long novelId);

    /** v4.5: 캐릭터 목록 순서 변경. characterIds는 작품의 캐릭터 전체를 원하는 순서로 */
    List<CharacterSummaryDto> reorderCharacters(Long memberId, Long novelId, List<Long> characterIds);

    CharacterDetailDto getCharacter(Long memberId, Long characterId);

    CharacterDetailDto createCharacter(Long memberId, Long novelId, CharacterSaveRequest request);

    CharacterDetailDto updateCharacter(Long memberId, Long characterId, CharacterSaveRequest request);

    void deleteCharacter(Long memberId, Long characterId);

    List<CharacterFieldDto> getFields(Long memberId, Long novelId);

    CharacterFieldDto createField(Long memberId, Long novelId, CharacterFieldRequest request);

    CharacterFieldDto updateField(Long memberId, Long fieldId, CharacterFieldRequest request);

    void deleteField(Long memberId, Long fieldId);

    List<CharacterFieldDto> reorderFields(Long memberId, Long novelId, List<Long> fieldIds);

    /** 양식의 항목을 작품 전용 속성으로 복사한다. 같은 이름의 속성이 이미 있으면 건너뛴다. */
    ApplyTemplateResult applyTemplate(Long memberId, Long novelId, Long templateId);
}
