package com.ha.writerfilm.mail;

import java.nio.file.Path;
import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.ha.writerfilm.mail.dto.MailFileUploadResult;

/** 메일 첨부 파일 (설계서 5.10 파일 보관 정책) */
public interface MailFileService {

    /** 여러 파일 업로드. 하나라도 검사에 실패하면 아무것도 저장하지 않는다 */
    MailFileUploadResult upload(Long memberId, Long mailId, List<MultipartFile> files);

    /** 내려받기 정보 (소유권 확인, 디스크에 파일이 없으면 404) */
    Download download(Long memberId, Long mailFileId);

    /** 행 삭제 후 커밋되면 디스크 파일 삭제 */
    void delete(Long memberId, Long mailFileId);

    record Download(Path path, String fileName, String contentType, long size) {
    }
}
