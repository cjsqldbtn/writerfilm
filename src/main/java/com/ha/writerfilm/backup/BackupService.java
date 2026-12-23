package com.ha.writerfilm.backup;

import com.ha.writerfilm.backup.dto.BackupFile;
import com.ha.writerfilm.backup.dto.BackupPreviewResult;
import com.ha.writerfilm.backup.dto.BackupRestoreResult;

/** 전체 백업 및 복원 (설계서 6 환경 설정 > 백업 및 복원, 9 전체 백업). 모든 작업은 로그인한 회원의 데이터로 제한된다. */
public interface BackupService {

    /** 회원의 전체 데이터를 백업 파일 구조로 만든다 */
    BackupFile export(Long memberId);

    /** 내려받을 파일명 (writerfilm-backup-YYYYMMDD-HHmm.json) */
    String exportFileName();

    /** 파일을 검증하고 복원될 항목 수와 이름 충돌을 돌려준다. DB에 쓰지 않는다 */
    BackupPreviewResult preview(Long memberId, BackupFile file);

    /**
     * 추가 복원 (하나의 트랜잭션). 기존 데이터는 바꾸거나 지우지 않고 모든 항목을 새로 추가한다.
     *
     * @param restoreSettings true면 집필 설정과 에디터 설정도 파일 값으로 바꾼다
     */
    BackupRestoreResult restore(Long memberId, BackupFile file, boolean restoreSettings);
}
