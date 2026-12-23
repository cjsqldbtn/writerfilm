package com.ha.writerfilm.backup.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** CHARACTER_FIELD_VALUE: fieldId는 같은 작품 characterFields[].id 참조 */
@Getter
@Setter
@NoArgsConstructor
public class BackupCharacterValue {
    @JsonIgnore
    private Long characterId;
    private Long fieldId;
    private String value;
}
