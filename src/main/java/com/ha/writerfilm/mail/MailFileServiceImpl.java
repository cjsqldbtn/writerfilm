package com.ha.writerfilm.mail;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.mail.dto.MailFileDto;
import com.ha.writerfilm.mail.dto.MailFileUploadResult;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class MailFileServiceImpl implements MailFileService {
    private final MailMapper mapper;
    private final MailFilePolicy policy;
    private final MailFileStorage storage;

    public MailFileServiceImpl(MailMapper mapper, MailFilePolicy policy, MailFileStorage storage) {
        this.mapper = mapper;
        this.policy = policy;
        this.storage = storage;
    }

    /**
     * 1) 메일(과 출판사) 행 잠금 - 출판사·메일 삭제와 직렬화하고 첨부 개수 제한을 지킨다.
     * 2) 모든 파일을 먼저 검사한다 (하나라도 실패하면 400, 아무것도 저장하지 않음).
     * 3) 파일마다 디스크에 먼저 쓰고 행을 넣는다. 트랜잭션이 커밋되지 않으면 이번에 쓴 파일을 모두 지운다.
     */
    @Override
    @Transactional
    public MailFileUploadResult upload(Long memberId, Long mailId, List<MultipartFile> files) {
        List<MultipartFile> list = files == null ? List.of()
                : files.stream().filter(f -> f != null && !(f.isEmpty() && isBlank(f.getOriginalFilename())))
                        .toList();
        if (list.isEmpty()) {
            throw ApiException.badRequest("올릴 파일을 선택해 주세요.");
        }
        if (list.size() > MailFilePolicy.MAX_FILES_PER_UPLOAD) {
            throw ApiException.badRequest("한 번에 " + MailFilePolicy.MAX_FILES_PER_UPLOAD + "개까지 올릴 수 있습니다.");
        }
        if (mailId == null || mapper.lockMail(memberId, mailId) == null) {
            throw MailServiceImpl.notFound();
        }
        int existing = mapper.countFiles(mailId);
        if (existing + list.size() > MailFilePolicy.MAX_FILES_PER_MAIL) {
            throw ApiException.badRequest("메일 기록 하나에 첨부 파일은 " + MailFilePolicy.MAX_FILES_PER_MAIL
                    + "개까지 둘 수 있습니다. (현재 " + existing + "개)");
        }

        List<MailFilePolicy.Checked> checked = new ArrayList<>(list.size());
        for (MultipartFile f : list) {
            checked.add(policy.check(f.getOriginalFilename(), f.getContentType(), f.getSize(), head(f)));
        }

        List<String> written = storage.deleteUnlessCommitted(memberId);
        List<MailFileDto> uploaded = new ArrayList<>(list.size());
        try {
            for (int i = 0; i < list.size(); i++) {
                MailFilePolicy.Checked c = checked.get(i);
                String key = MailFileStorage.newKey();
                try (InputStream in = list.get(i).getInputStream()) {
                    storage.write(memberId, key, in);
                }
                written.add(key);
                MailFileRow row = new MailFileRow();
                row.setMailId(mailId);
                row.setOriginalFileName(c.fileName());
                row.setStoredFileKey(key);
                row.setContentType(c.contentType());
                row.setFileSize(c.size());
                mapper.insertFile(row);
                uploaded.add(row.toDto());
            }
        } catch (IOException e) {
            log.error("첨부 파일 읽기 실패 (mailId={})", mailId, e);
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "파일을 저장하지 못했습니다. 잠시 후 다시 시도해 주세요.");
        } finally {
            // 트랜잭션 없이 호출된 경우(테스트 등)에도 실패하면 쓴 파일을 지운다. 트랜잭션이 있으면 afterCompletion이 처리한다
            if (uploaded.size() < list.size() && !TransactionSynchronizationManager.isSynchronizationActive()) {
                written.forEach(k -> storage.delete(memberId, k));
            }
        }
        List<MailFileDto> all = mapper.findFiles(mailId).stream().map(MailFileRow::toDto).toList();
        return new MailFileUploadResult(uploaded, all);
    }

    @Override
    @Transactional(readOnly = true)
    public Download download(Long memberId, Long mailFileId) {
        MailFileRow row = load(memberId, mailFileId);
        Path path;
        try {
            path = storage.resolve(memberId, row.getStoredFileKey());
        } catch (IllegalStateException e) {
            log.warn("첨부 파일 저장 키 오류 (mailFileId={}): {}", mailFileId, e.getMessage());
            throw fileMissing();
        }
        if (!Files.isRegularFile(path)) {
            log.warn("첨부 파일이 저장소에 없습니다 (mailFileId={})", mailFileId);
            throw fileMissing();
        }
        long size;
        try {
            size = Files.size(path);
        } catch (IOException e) {
            throw fileMissing();
        }
        String type = row.getContentType() == null ? MailFilePolicy.OCTET_STREAM : row.getContentType();
        return new Download(path, row.getOriginalFileName(), type, size);
    }

    @Override
    @Transactional
    public void delete(Long memberId, Long mailFileId) {
        MailFileRow row = load(memberId, mailFileId);
        if (mapper.lockMail(memberId, row.getMailId()) == null || mapper.deleteFile(mailFileId) == 0) {
            throw notFound();
        }
        storage.deleteAfterCommit(memberId, List.of(row.getStoredFileKey()));
    }

    private MailFileRow load(Long memberId, Long mailFileId) {
        MailFileRow row = mailFileId == null ? null : mapper.findFile(memberId, mailFileId);
        if (row == null) {
            throw notFound();
        }
        return row;
    }

    private static byte[] head(MultipartFile f) {
        try (InputStream in = f.getInputStream()) {
            return in.readNBytes(MailFilePolicy.HEAD_BYTES);
        } catch (IOException e) {
            throw ApiException.badRequest("파일을 읽지 못했습니다: " + f.getOriginalFilename());
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static ApiException notFound() {
        return ApiException.notFound("첨부 파일을 찾을 수 없습니다.");
    }

    private static ApiException fileMissing() {
        return ApiException.notFound("첨부 파일이 서버에 없습니다. 삭제 후 다시 올려 주세요.");
    }
}
