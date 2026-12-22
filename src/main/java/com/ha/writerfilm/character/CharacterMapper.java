package com.ha.writerfilm.character;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ha.writerfilm.character.dto.CharacterFieldDto;
import com.ha.writerfilm.character.dto.CharacterSummaryDto;

/** CHARACTER, CHARACTER_FIELD, CHARACTER_FIELD_VALUE */
@Mapper
public interface CharacterMapper {
    /** 속성 추가·순서 변경·양식 적용을 직렬화하기 위한 작품 행 잠금. 삭제된 작품이면 null */
    Long lockNovel(@Param("novelId") Long novelId);

    // ---- 캐릭터 ----
    List<CharacterSummaryDto> findCharacters(@Param("novelId") Long novelId);

    CharacterSummaryDto findCharacter(@Param("characterId") Long characterId);

    /** 캐릭터 행 잠금 (값 저장 직렬화) */
    Long lockCharacter(@Param("characterId") Long characterId);

    int insertCharacter(CharacterSummaryDto row);

    int updateCharacter(CharacterSummaryDto row);

    /** v4.5: 캐릭터 목록 순서 */
    int updateCharacterOrder(@Param("novelId") Long novelId, @Param("characterId") Long characterId,
            @Param("displayOrder") int displayOrder);

    int deleteCharacter(@Param("characterId") Long characterId);

    // ---- 속성 값 ----
    List<FieldValueRow> findValuesByCharacter(@Param("characterId") Long characterId);

    List<FieldValueRow> findValuesByField(@Param("fieldId") Long fieldId);

    int updateValue(@Param("characterId") Long characterId, @Param("fieldId") Long fieldId,
            @Param("value") String value);

    int insertValue(@Param("characterId") Long characterId, @Param("fieldId") Long fieldId,
            @Param("value") String value);

    int deleteValue(@Param("characterId") Long characterId, @Param("fieldId") Long fieldId);

    int updateValueById(@Param("valueId") Long valueId, @Param("value") String value);

    int deleteValueById(@Param("valueId") Long valueId);

    // ---- 속성 정의 ----
    /** 작품의 속성 목록 (표시 순서) + 값이 입력된 캐릭터 수 */
    List<CharacterFieldDto> findFields(@Param("novelId") Long novelId);

    CharacterFieldDto findField(@Param("fieldId") Long fieldId);

    int nextDisplayOrder(@Param("novelId") Long novelId);

    int insertField(CharacterFieldDto row);

    int updateField(@Param("fieldId") Long fieldId, @Param("fieldName") String fieldName,
            @Param("fieldType") String fieldType, @Param("required") boolean required,
            @Param("helpText") String helpText, @Param("optionsData") String optionsData);

    int updateDisplayOrder(@Param("novelId") Long novelId, @Param("fieldId") Long fieldId,
            @Param("displayOrder") int displayOrder);

    int deleteField(@Param("fieldId") Long fieldId);
}
