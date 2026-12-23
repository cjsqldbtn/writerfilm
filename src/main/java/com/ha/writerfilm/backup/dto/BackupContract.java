package com.ha.writerfilm.backup.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** PUBLISHER_CONTRACT: novelId는 novels[].id, publisherId는 publishers[].id 참조 */
@Getter
@Setter
@NoArgsConstructor
public class BackupContract {
    private Long id;
    private Long novelId;
    private Long publisherId;
    private BigDecimal royaltyRate;
    private LocalDate contractDate;
    private String contractStatus;
}
