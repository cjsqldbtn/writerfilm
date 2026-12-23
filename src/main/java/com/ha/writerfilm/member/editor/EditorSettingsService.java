package com.ha.writerfilm.member.editor;

/** 회원 에디터·자동 저장 설정 조회/변경 (설계서 6 환경 설정). 백업 복원도 이 인터페이스를 쓴다. */
public interface EditorSettingsService {

    /** 조회 (회원이 없으면 404) */
    EditorSettings get(Long memberId);

    /** 검증(400) 후 저장하고 저장된 값을 돌려준다 (회원이 없으면 404) */
    EditorSettings update(Long memberId, EditorSettings request);
}
