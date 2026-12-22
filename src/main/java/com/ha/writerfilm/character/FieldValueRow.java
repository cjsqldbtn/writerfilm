package com.ha.writerfilm.character;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** CHARACTER_FIELD_VALUE 행 */
@Getter
@Setter
@NoArgsConstructor
public class FieldValueRow {
    private Long valueId;
    private Long characterId;
    private Long fieldId;
    private String fieldValue;
}
