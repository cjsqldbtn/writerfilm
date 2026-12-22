package com.ha.writerfilm.version;

/** WRITING_VERSION.VERSION_TYPE (설계서 5.5: 자동/수동/복원) */
public enum VersionType {
    /** 자동 버전: 일정 시간 간격 또는 의미 있는 변경량 기준 ({@link AutoVersionPolicy}). 보존 개수를 넘으면 오래된 것부터 정리 */
    AUTO,
    /** 수동 버전: 사용자가 원하는 시점에 생성 */
    MANUAL,
    /** 복원 버전: 과거 버전을 복원한 시점의 원고 (과거 버전은 덮어쓰지 않는다) */
    RESTORE;

    /** 사용자가 직접 삭제할 수 있는 유형. 자동 버전은 보존 정책으로만 정리한다. */
    public boolean deletableByUser() {
        return this != AUTO;
    }
}
