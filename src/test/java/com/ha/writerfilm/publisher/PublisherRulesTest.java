package com.ha.writerfilm.publisher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.publisher.dto.ContractRequest;
import com.ha.writerfilm.publisher.dto.PublisherRequest;

class PublisherRulesTest {

    private static PublisherRequest pub(String name, String email) {
        PublisherRequest r = new PublisherRequest();
        r.setPublisherName(name);
        r.setEmail(email);
        return r;
    }

    private static void bad(Runnable r) {
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ApiException.class, r::run).getStatus());
    }

    @Test
    void nameIsTrimmedAndEmailOptional() {
        PublisherRow row = PublisherRules.validate(pub("  문피아  ", "  "));
        assertEquals("문피아", row.getPublisherName());
        assertNull(row.getEmail());
        assertEquals("editor@example.co.kr",
                PublisherRules.validate(pub("A", " editor@example.co.kr ")).getEmail());
    }

    @Test
    void nameRequiredSingleLineAndByteLimited() {
        bad(() -> PublisherRules.validate(pub("  ", null)));
        bad(() -> PublisherRules.validate(pub(null, null)));
        bad(() -> PublisherRules.validate(pub("a\nb", null)));
        bad(() -> PublisherRules.validate(null));
        // 한글 50자 = 150바이트는 통과, 51자는 초과
        PublisherRules.name("가".repeat(50));
        bad(() -> PublisherRules.name("가".repeat(51)));
        PublisherRules.name("a".repeat(150));
        bad(() -> PublisherRules.name("a".repeat(151)));
    }

    @Test
    void emailFormatAndLength() {
        bad(() -> PublisherRules.validate(pub("A", "not-an-email")));
        bad(() -> PublisherRules.validate(pub("A", "a@b")));
        bad(() -> PublisherRules.validate(pub("A", "a b@c.com")));
        bad(() -> PublisherRules.validate(pub("A", "a".repeat(195) + "@b.com")));
        assertTrue(EmailRules.isValid("first.last+tag@sub.example.com"));
        assertFalse(EmailRules.isValid("a@-bad.com"));
    }

    @Test
    void nameKeyMatchesUniqueIndexExpression() {
        assertEquals("RIDI BOOKS", PublisherRules.nameKey("  Ridi Books "));
        assertEquals(PublisherRules.nameKey("리디"), PublisherRules.nameKey(" 리디"));
    }

    private static ContractRequest contract(String rate, String status) {
        ContractRequest r = new ContractRequest();
        r.setPublisherId(1L);
        r.setNovelId(2L);
        r.setRoyaltyRate(rate == null ? null : new BigDecimal(rate));
        r.setContractDate(LocalDate.of(2026, 12, 1));
        r.setContractStatus(status);
        return r;
    }

    @Test
    void contractValidation() {
        ContractRow row = ContractRules.validate(contract("70", "active"));
        assertEquals(new BigDecimal("70.00"), row.getRoyaltyRate());
        assertEquals("ACTIVE", row.getContractStatus());
        assertEquals(new BigDecimal("12.50"), ContractRules.validate(contract("12.5", "ENDED")).getRoyaltyRate());
        assertEquals(new BigDecimal("0.00"), ContractRules.royaltyRate(BigDecimal.ZERO));
        assertEquals(new BigDecimal("100.00"), ContractRules.royaltyRate(new BigDecimal("100.000")));

        bad(() -> ContractRules.validate(contract("100.01", "ACTIVE")));
        bad(() -> ContractRules.validate(contract("-1", "ACTIVE")));
        bad(() -> ContractRules.validate(contract("12.345", "ACTIVE")));
        bad(() -> ContractRules.validate(contract(null, "ACTIVE")));
        bad(() -> ContractRules.validate(contract("10", "SIGNED")));
        bad(() -> ContractRules.validate(contract("10", null)));

        ContractRequest noDate = contract("10", "ACTIVE");
        noDate.setContractDate(null);
        bad(() -> ContractRules.validate(noDate));
        ContractRequest noNovel = contract("10", "ACTIVE");
        noNovel.setNovelId(null);
        bad(() -> ContractRules.validate(noNovel));
        ContractRequest noPublisher = contract("10", "ACTIVE");
        noPublisher.setPublisherId(null);
        bad(() -> ContractRules.validate(noPublisher));
    }
}
