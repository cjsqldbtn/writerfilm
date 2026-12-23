package com.ha.writerfilm.backup;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.springframework.http.ContentDisposition;

/** 백업 파일명: writerfilm-backup-YYYYMMDD-HHmm.json */
public final class BackupFileNames {
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm");

    private BackupFileNames() {
    }

    public static String fileName(LocalDateTime now) {
        return "writerfilm-backup-" + STAMP.format(now) + ".json";
    }

    /** Content-Disposition: attachment; filename="..."; filename*=UTF-8''... (RFC 5987/6266) */
    public static String contentDisposition(String fileName) {
        return ContentDisposition.attachment().filename(fileName, StandardCharsets.UTF_8).build().toString();
    }
}
