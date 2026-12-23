package com.ha.writerfilm.mail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.ha.writerfilm.common.exception.ApiException;

class MailFileStorageTest {
    @TempDir
    Path root;

    @Test
    void storesUnderMemberFolderWithUuidKey() throws Exception {
        MailFileStorage s = new MailFileStorage(root.toString());
        String key = MailFileStorage.newKey();
        s.write(7L, key, new ByteArrayInputStream("data".getBytes()));
        Path p = s.resolve(7L, key);
        assertEquals(root.toAbsolutePath().normalize().resolve("7").resolve(key), p);
        assertEquals("data", Files.readString(p));
        assertTrue(s.exists(7L, key));
        // 같은 키로 덮어쓰지 않는다
        assertThrows(ApiException.class, () -> s.write(7L, key, new ByteArrayInputStream("x".getBytes())));
        assertEquals("data", Files.readString(p));
        s.delete(7L, key);
        assertFalse(Files.exists(p));
    }

    @Test
    void rejectsTraversalAndMalformedKeys() {
        MailFileStorage s = new MailFileStorage(root.toString());
        assertThrows(IllegalStateException.class, () -> s.resolve(1L, "../../etc/passwd"));
        assertThrows(IllegalStateException.class, () -> s.resolve(1L, "..\\..\\x"));
        assertThrows(IllegalStateException.class, () -> s.resolve(1L, "ABCDEF00-0000-0000-0000-000000000000"));
        assertThrows(IllegalStateException.class, () -> s.resolve(-1L, MailFileStorage.newKey()));
        assertThrows(IllegalStateException.class, () -> s.resolve(null, MailFileStorage.newKey()));
        s.delete(1L, "../x"); // 잘못된 키 삭제는 조용히 건너뛴다
    }

    @Test
    void deleteAfterCommitWaitsForCommit() throws Exception {
        MailFileStorage s = new MailFileStorage(root.toString());
        String key = MailFileStorage.newKey();
        s.write(1L, key, new ByteArrayInputStream("x".getBytes()));
        TransactionSynchronizationManager.initSynchronization();
        try {
            s.deleteAfterCommit(1L, List.of(key));
            assertTrue(s.exists(1L, key), "커밋 전에는 지우지 않는다");
            for (TransactionSynchronization sync : TransactionSynchronizationManager.getSynchronizations()) {
                sync.afterCommit();
            }
            assertFalse(s.exists(1L, key));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void writtenFilesAreRemovedOnRollbackOnly() throws Exception {
        MailFileStorage s = new MailFileStorage(root.toString());
        String a = MailFileStorage.newKey();
        String b = MailFileStorage.newKey();
        for (int status : new int[] { TransactionSynchronization.STATUS_ROLLED_BACK,
                TransactionSynchronization.STATUS_COMMITTED }) {
            String key = status == TransactionSynchronization.STATUS_COMMITTED ? b : a;
            TransactionSynchronizationManager.initSynchronization();
            try {
                List<String> written = s.deleteUnlessCommitted(1L);
                s.write(1L, key, new ByteArrayInputStream("x".getBytes()));
                written.add(key);
                for (TransactionSynchronization sync : TransactionSynchronizationManager.getSynchronizations()) {
                    sync.afterCompletion(status);
                }
            } finally {
                TransactionSynchronizationManager.clearSynchronization();
            }
        }
        assertFalse(s.exists(1L, a), "롤백되면 지운다");
        assertTrue(s.exists(1L, b), "커밋되면 남긴다");
    }
}
