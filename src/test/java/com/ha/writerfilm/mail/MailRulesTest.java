package com.ha.writerfilm.mail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.mail.dto.MailRequest;

class MailRulesTest {

    private static MailRequest req() {
        MailRequest r = new MailRequest();
        r.setPublisherId(1L);
        r.setMailType("submission");
        r.setSubject("  투고 원고 송부  ");
        return r;
    }

    private static void bad(Runnable r) {
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ApiException.class, r::run).getStatus());
    }

    @Test
    void defaultsAndNormalization() {
        MailRequest r = req();
        r.setContactName("  ");
        r.setEmailAddress(" Editor@Example.com ");
        r.setDirection("in");
        r.setMailAt(LocalDateTime.of(2026, 12, 22, 10, 30, 15, 123_000_000));
        r.setMemo("첫 줄\n둘째 줄  \n");
        MailRow row = MailRules.validate(r);
        assertEquals("SUBMISSION", row.getMailType());
        assertEquals("투고 원고 송부", row.getSubject());
        assertNull(row.getContactName());
        assertEquals("Editor@Example.com", row.getEmailAddress());
        assertEquals("IN", row.getDirection());
        assertEquals("UNREAD", row.getProcessStatus());
        assertEquals(0, row.getMailAt().getNano());
        assertEquals("첫 줄\n둘째 줄", row.getMemo());
        assertNull(row.getNovelId());
    }

    @Test
    void enumsFollowCheckConstraints() {
        for (String t : MailRules.MAIL_TYPES) {
            MailRequest r = req();
            r.setMailType(t);
            MailRules.validate(r);
        }
        MailRequest badType = req();
        badType.setMailType("NEWSLETTER");
        bad(() -> MailRules.validate(badType));
        MailRequest noType = req();
        noType.setMailType(null);
        bad(() -> MailRules.validate(noType));
        MailRequest badDir = req();
        badDir.setDirection("BOTH");
        bad(() -> MailRules.validate(badDir));
        MailRequest badStatus = req();
        badStatus.setProcessStatus("DONE");
        bad(() -> MailRules.validate(badStatus));
        MailRequest followUp = req();
        followUp.setProcessStatus("follow_up");
        assertEquals("FOLLOW_UP", MailRules.validate(followUp).getProcessStatus());
    }

    @Test
    void lengthsAreByteBased() {
        MailRequest r = req();
        r.setSubject("가".repeat(100)); // 300바이트
        MailRules.validate(r);
        r.setSubject("가".repeat(101));
        bad(() -> MailRules.validate(r));

        MailRequest c = req();
        c.setContactName("가".repeat(34)); // 102바이트
        bad(() -> MailRules.validate(c));

        MailRequest m = req();
        m.setMemo("가".repeat(667)); // 2001바이트
        bad(() -> MailRules.validate(m));
        m.setMemo("가".repeat(666));
        MailRules.validate(m);

        MailRequest e = req();
        e.setEmailAddress("x@y");
        bad(() -> MailRules.validate(e));

        MailRequest multiLineSubject = req();
        multiLineSubject.setSubject("a\nb");
        bad(() -> MailRules.validate(multiLineSubject));

        MailRequest noPublisher = req();
        noPublisher.setPublisherId(null);
        bad(() -> MailRules.validate(noPublisher));
        MailRequest noSubject = req();
        noSubject.setSubject(" ");
        bad(() -> MailRules.validate(noSubject));
    }

    @Test
    void searchConditionParsing() {
        MailSearch s = MailSearch.of(1L, null, "none", "reply", null, "out", LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31), "  Ridi ", "ended", 2, 10);
        assertTrue(s.isCommonOnly());
        assertNull(s.getNovelId());
        assertEquals("REPLY", s.getMailType());
        assertEquals("OUT", s.getDirection());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 0), s.getFromAt());
        assertEquals(LocalDateTime.of(2027, 1, 1, 0, 0), s.getToAt(), "to 날짜는 그날 끝까지 포함");
        assertEquals("RIDI", s.getQ());
        assertEquals("ENDED", s.getContractStatus());
        assertEquals(10, s.getStartRow());
        assertEquals(20, s.getEndRow());

        MailSearch d = MailSearch.of(1L, 5L, "42", null, null, null, null, null, " ", "ALL", null, null);
        assertEquals(42L, d.getNovelId());
        assertFalse(d.isCommonOnly());
        assertNull(d.getQ());
        assertNull(d.getContractStatus());
        assertEquals(1, d.getPage());
        assertEquals(MailSearch.DEFAULT_SIZE, d.getSize());

        bad(() -> MailSearch.of(1L, null, "abc", null, null, null, null, null, null, null, null, null));
        bad(() -> MailSearch.of(1L, null, null, null, null, null, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1),
                null, null, null, null));
        bad(() -> MailSearch.of(1L, null, null, null, null, null, null, null, null, null, 0, 10));
        bad(() -> MailSearch.of(1L, null, null, null, null, null, null, null, null, null, 1, 101));
        bad(() -> MailSearch.of(1L, null, null, "X", null, null, null, null, null, null, null, null));
        bad(() -> MailSearch.of(1L, null, null, null, null, null, null, null, null, "SIGNED", null, null));
        bad(() -> MailSearch.of(1L, null, null, null, null, null, null, null, "a".repeat(101), null, null, null));
    }
}
