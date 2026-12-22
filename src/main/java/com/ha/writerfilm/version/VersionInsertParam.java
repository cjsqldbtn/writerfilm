package com.ha.writerfilm.version;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class VersionInsertParam {
    private Long versionId;
    private Long chapterId;
    private String content;
    private Integer wordCount;
    private VersionType versionType;
    private String versionMemo;
    private String contentHash;
}
