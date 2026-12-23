package com.ha.writerfilm.backup.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** CHARACTER (+ 속성 값) */
@Getter
@Setter
@NoArgsConstructor
public class BackupCharacter {
    private Long id;
    @JsonIgnore
    private Long novelId;
    private String name;
    private Integer age;
    private BigDecimal height;
    private BigDecimal weight;
    private Integer displayOrder;
    private List<BackupCharacterValue> values = new ArrayList<>();
}
