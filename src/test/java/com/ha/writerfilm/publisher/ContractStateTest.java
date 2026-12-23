package com.ha.writerfilm.publisher;

import static com.ha.writerfilm.publisher.ContractStatus.ACTIVE;
import static com.ha.writerfilm.publisher.ContractStatus.CANCELLED;
import static com.ha.writerfilm.publisher.ContractStatus.ENDED;
import static com.ha.writerfilm.publisher.ContractStatus.NEGOTIATING;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.publisher.dto.PublisherDto;

class ContractStateTest {

    @Test
    void stateClassification() {
        assertEquals(ContractFilter.NONE, ContractState.of(List.of()));
        assertEquals(ContractFilter.ACTIVE, ContractState.of(List.of(NEGOTIATING)));
        assertEquals(ContractFilter.ACTIVE, ContractState.of(List.of(ENDED, ACTIVE)));
        assertEquals(ContractFilter.ENDED, ContractState.of(List.of(ENDED, CANCELLED)));
        assertEquals(ContractFilter.ENDED, ContractState.of(List.of(CANCELLED)));
    }

    @Test
    void contractedLabelOnlyForActive() {
        assertTrue(ContractState.contracted(List.of(ENDED, ACTIVE)));
        assertFalse(ContractState.contracted(List.of(NEGOTIATING)));
        assertEquals("계약 출판사", ContractState.label(ContractFilter.ACTIVE, true));
        assertEquals("계약 협의중", ContractState.label(ContractFilter.ACTIVE, false));
        assertEquals("계약 종료", ContractState.label(ContractFilter.ENDED, false));
        assertEquals("미계약", ContractState.label(ContractFilter.NONE, false));
    }

    @Test
    void filterParsing() {
        assertEquals(ContractFilter.ALL, ContractFilter.parse(null));
        assertEquals(ContractFilter.ALL, ContractFilter.parse(" "));
        assertEquals(ContractFilter.ENDED, ContractFilter.parse("ended"));
        assertThrows(ApiException.class, () -> ContractFilter.parse("SIGNED"));
        assertTrue(ContractFilter.ALL.matches(ContractFilter.NONE));
        assertFalse(ContractFilter.ACTIVE.matches(ContractFilter.ENDED));
    }

    private static PublisherRow pub(long id, String name, int mails) {
        PublisherRow p = new PublisherRow();
        p.setPublisherId(id);
        p.setPublisherName(name);
        p.setMailCount(mails);
        return p;
    }

    private static ContractRow contract(long id, long publisherId, long novelId, String status) {
        ContractRow c = new ContractRow();
        c.setContractId(id);
        c.setPublisherId(publisherId);
        c.setNovelId(novelId);
        c.setContractStatus(status);
        c.setRoyaltyRate(new BigDecimal("50.00"));
        c.setContractDate(LocalDate.of(2026, 1, (int) id));
        c.setNovelTitle("작품" + novelId);
        c.setNovelDeleted(0);
        return c;
    }

    @Test
    void assemblerComputesStateAndFilters() {
        List<PublisherRow> pubs = List.of(pub(1, "A", 3), pub(2, "B", 0), pub(3, "C", 1), pub(4, "D", 0));
        List<ContractRow> contracts = List.of(contract(1, 1, 10, "ACTIVE"), contract(2, 1, 11, "ENDED"),
                contract(3, 2, 10, "NEGOTIATING"), contract(4, 3, 10, "CANCELLED"));

        List<PublisherDto> all = PublisherAssembler.assemble(pubs, contracts, ContractFilter.ALL);
        assertEquals(4, all.size());
        PublisherDto a = all.get(0);
        assertTrue(a.isContracted());
        assertEquals("ACTIVE", a.getContractState());
        assertEquals(2, a.getContractCount());
        assertEquals(3, a.getMailCount());
        assertEquals("A", a.getContracts().get(0).getPublisherName());
        assertFalse(all.get(1).isContracted());
        assertEquals("ACTIVE", all.get(1).getContractState());
        assertEquals("ENDED", all.get(2).getContractState());
        assertEquals("NONE", all.get(3).getContractState());
        assertEquals("미계약", all.get(3).getContractLabel());

        assertEquals(List.of(1L, 2L), ids(PublisherAssembler.assemble(pubs, contracts, ContractFilter.ACTIVE)));
        assertEquals(List.of(3L), ids(PublisherAssembler.assemble(pubs, contracts, ContractFilter.ENDED)));
        assertEquals(List.of(4L), ids(PublisherAssembler.assemble(pubs, contracts, ContractFilter.NONE)));
    }

    @Test
    void novelBasisUsesOnlyThatNovelsContracts() {
        // 작품 11 기준: A는 종료 계약만, 나머지는 미계약
        List<PublisherRow> pubs = List.of(pub(1, "A", 0), pub(2, "B", 0));
        List<ContractRow> novel11 = List.of(contract(2, 1, 11, "ENDED"));
        List<PublisherDto> list = PublisherAssembler.assemble(pubs, novel11, ContractFilter.ALL);
        assertEquals("ENDED", list.get(0).getContractState());
        assertFalse(list.get(0).isContracted());
        assertEquals("NONE", list.get(1).getContractState());
    }

    private static List<Long> ids(List<PublisherDto> list) {
        return list.stream().map(PublisherDto::getPublisherId).toList();
    }
}
