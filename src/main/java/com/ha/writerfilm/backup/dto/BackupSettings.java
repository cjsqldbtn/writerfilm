package com.ha.writerfilm.backup.dto;

import com.ha.writerfilm.member.editor.EditorSettings;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 회원 설정: 집필 목표·스트릭 기준(writing)과 에디터·자동 저장(editor) */
@Getter
@Setter
@NoArgsConstructor
public class BackupSettings {
    private BackupWritingSettings writing;
    private EditorSettings editor;
}
