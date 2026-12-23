package com.ha.writerfilm.backup.dto;


import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** PUBLISHER */
@Getter
@Setter
@NoArgsConstructor
public class BackupPublisher {
    private Long id;
    private String publisherName;
    private String email;
}
