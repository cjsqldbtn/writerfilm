package com.ha.writerfilm.character.dto;

import java.util.List;

/**
 * 양식 적용 결과.
 *
 * @param addedCount        새로 추가된 속성 수
 * @param skippedFieldNames 작품에 같은 이름의 속성이 이미 있어 건너뛴 속성명
 * @param fields            적용 후 작품의 전체 속성 목록
 */
public record ApplyTemplateResult(int addedCount, List<String> skippedFieldNames, List<CharacterFieldDto> fields) {
}
