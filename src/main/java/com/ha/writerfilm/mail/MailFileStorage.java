package com.ha.writerfilm.mail;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.ha.writerfilm.common.exception.ApiException;

import lombok.extern.slf4j.Slf4j;

/**
 * 메일 첨부 파일 저장소 (설계서 5.10 파일 보관 정책). 서버 로컬 폴더 {@code app.file.root/<memberId>/<UUID>}에 보관하고
 * 공개 정적 경로로 노출하지 않는다. 저장 키는 확장자 없는 UUID 문자열이다.
 *
 * <p>
 * DB와 디스크는 한 트랜잭션으로 묶이지 않으므로 다음 순서를 지킨다.
 * <ul>
 * <li>업로드: 파일을 먼저 쓰고 행을 넣는다. 트랜잭션이 커밋되지 않으면 쓴 파일을 지운다 ({@link #deleteUnlessCommitted}).</li>
 * <li>삭제: 행을 먼저 지우고 커밋된 뒤에 파일을 지운다 ({@link #deleteAfterCommit}). 파일 삭제가 실패하면 고아 파일만 남는다.</li>
 * </ul>
 */
@Slf4j
@Component
public class MailFileStorage {
    private static final Pattern KEY = Pattern.compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");

    private final Path root;

    public MailFileStorage(@Value("${app.file.root}") String root) {
        this.root = Paths.get(root).toAbsolutePath().normalize();
    }

    public Path root() {
        return root;
    }

    public static String newKey() {
        return UUID.randomUUID().toString();
    }

    /** 저장 키 → 실제 경로. 키 형식과 저장소 루트 안쪽인지 검사한다 (경로 조작 방지) */
    public Path resolve(Long memberId, String key) {
        if (memberId == null || memberId <= 0 || key == null || !KEY.matcher(key).matches()) {
            throw new IllegalStateException("잘못된 파일 저장 키입니다.");
        }
        Path p = root.resolve(String.valueOf(memberId)).resolve(key).normalize();
        if (!p.startsWith(root) || !p.getParent().getParent().equals(root)) {
            throw new IllegalStateException("저장소 밖의 경로입니다.");
        }
        return p;
    }

    /** 새 파일로 저장한다 (같은 키가 있으면 실패). 실패하면 쓰다 만 파일을 지운다 */
    public void write(Long memberId, String key, InputStream in) {
        Path target = resolve(memberId, key);
        try {
            Files.createDirectories(target.getParent());
            Files.copy(in, target); // REPLACE_EXISTING 없음: 이미 있으면 FileAlreadyExistsException
        } catch (FileAlreadyExistsException e) {
            // UUID 충돌 (사실상 일어나지 않음). 기존 파일은 건드리지 않는다
            log.error("첨부 파일 저장 키 충돌: {}", target);
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "파일을 저장하지 못했습니다. 다시 시도해 주세요.");
        } catch (IOException e) {
            deleteQuietly(target);
            log.error("첨부 파일 저장 실패: {}", target, e);
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "파일을 저장하지 못했습니다. 잠시 후 다시 시도해 주세요.");
        }
    }

    public boolean exists(Long memberId, String key) {
        return Files.isRegularFile(resolve(memberId, key));
    }

    public void delete(Long memberId, String key) {
        try {
            deleteQuietly(resolve(memberId, key));
        } catch (IllegalStateException e) {
            log.warn("첨부 파일 삭제 건너뜀 (잘못된 키 {}): {}", key, e.getMessage());
        }
    }

    /** 현재 트랜잭션이 커밋된 뒤 파일을 지운다. 트랜잭션이 없으면 바로 지운다 */
    public void deleteAfterCommit(Long memberId, Collection<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return;
        }
        List<String> copy = List.copyOf(keys);
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            copy.forEach(k -> delete(memberId, k));
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                copy.forEach(k -> delete(memberId, k));
            }
        });
    }

    /**
     * 이번 트랜잭션에서 새로 쓴 파일을 등록한다. 트랜잭션이 커밋되지 않으면(롤백·커밋 실패) 등록된 파일을 지운다.
     * 트랜잭션이 없으면 아무것도 하지 않는 목록을 돌려준다 (호출 측이 직접 정리).
     */
    public List<String> deleteUnlessCommitted(Long memberId) {
        List<String> written = new ArrayList<>();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status != STATUS_COMMITTED) {
                        written.forEach(k -> delete(memberId, k));
                    }
                }
            });
        }
        return written;
    }

    private static void deleteQuietly(Path p) {
        try {
            Files.deleteIfExists(p);
        } catch (IOException e) {
            log.warn("첨부 파일 삭제 실패 (고아 파일로 남음): {} - {}", p, e.toString());
        }
    }
}
