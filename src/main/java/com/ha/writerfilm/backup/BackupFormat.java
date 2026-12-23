package com.ha.writerfilm.backup;

import java.util.List;

import com.ha.writerfilm.backup.dto.BackupFile;
import com.ha.writerfilm.common.exception.ApiException;

/** 백업 파일 형식 상수와 머리글 검사 (설계서 9 전체 백업) */
public final class BackupFormat {
    public static final String FORMAT = "writerfilm-backup";
    public static final String APP = "writerfilm";
    /** 지원하는 파일 형식 버전. 다른 버전은 거부한다 */
    public static final int VERSION = 1;

    public static final String NOTE = "writerfilm 전체 백업 파일입니다. 메일 기록의 첨부 파일 본문은 포함되지 않습니다"
            + "(파일 이름 등 메타데이터만 포함, 복원 시 첨부 파일은 만들어지지 않음). "
            + "id 값은 파일 안에서만 쓰는 참조 키이며 복원하면 모든 항목이 새 ID로 추가됩니다.";

    /** 백업에 포함하지 않는 항목 (파일과 화면 안내용) */
    public static final List<String> NOT_INCLUDED = List.of(
            "원고 버전 기록",
            "집필 로그(잔디·통계)",
            "집필 일정 규칙·예외일·캘린더 메모·일정 스냅샷",
            "내보내기 이력",
            "메일 첨부 파일 본문",
            "삭제한 작품과 그 작품의 계약·정산");

    /** 요청 전체 크기 상한 (multipart 요청 상한과 같은 100MB) */
    public static final long MAX_REQUEST_BYTES = 100L * 1024 * 1024;

    private BackupFormat() {
    }

    /** 형식 이름·버전·데이터 유무 검사. 문제가 있으면 400 */
    public static void checkHeader(BackupFile file) {
        if (file == null) {
            throw ApiException.badRequest("백업 파일 내용이 비어 있습니다.");
        }
        if (!FORMAT.equals(file.getFormat())) {
            throw ApiException.badRequest("writerfilm 백업 파일이 아닙니다. (format 값이 '" + FORMAT + "'이어야 합니다)");
        }
        if (file.getFormatVersion() == null) {
            throw ApiException.badRequest("백업 파일 형식 버전(formatVersion)이 없습니다.");
        }
        if (file.getFormatVersion() != VERSION) {
            throw ApiException.badRequest("지원하지 않는 백업 파일 버전입니다: " + file.getFormatVersion()
                    + " (지원 버전: " + VERSION + ")");
        }
        if (file.getData() == null) {
            throw ApiException.badRequest("백업 파일에 데이터(data)가 없습니다.");
        }
    }
}
