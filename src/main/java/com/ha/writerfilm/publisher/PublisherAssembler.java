package com.ha.writerfilm.publisher;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.ha.writerfilm.publisher.dto.ContractDto;
import com.ha.writerfilm.publisher.dto.PublisherDto;

/** 출판사 행 + 계약 행 → 목록 DTO (계약 상태 계산·필터). DB 없이 동작하는 순수 로직. */
public final class PublisherAssembler {
    private PublisherAssembler() {
    }

    /**
     * @param publishers 회원의 출판사 (표시 순서대로)
     * @param contracts  기준 계약 (전체 또는 특정 작품의 계약). 다른 출판사의 계약은 무시된다
     * @param filter     계약 상태 필터
     */
    public static List<PublisherDto> assemble(List<PublisherRow> publishers, List<ContractRow> contracts,
            ContractFilter filter) {
        Map<Long, List<ContractRow>> byPublisher = new LinkedHashMap<>();
        for (ContractRow c : contracts) {
            byPublisher.computeIfAbsent(c.getPublisherId(), k -> new ArrayList<>()).add(c);
        }
        List<PublisherDto> result = new ArrayList<>();
        for (PublisherRow p : publishers) {
            List<ContractRow> mine = byPublisher.getOrDefault(p.getPublisherId(), List.of());
            List<ContractStatus> statuses = mine.stream().map(ContractRow::status).toList();
            ContractFilter state = ContractState.of(statuses);
            if (!filter.matches(state)) {
                continue;
            }
            boolean contracted = ContractState.contracted(statuses);
            PublisherDto d = new PublisherDto();
            d.setPublisherId(p.getPublisherId());
            d.setPublisherName(p.getPublisherName());
            d.setEmail(p.getEmail());
            d.setMailCount(p.getMailCount() == null ? 0 : p.getMailCount());
            d.setContractCount(mine.size());
            d.setContractState(state.name());
            d.setContracted(contracted);
            d.setContractLabel(ContractState.label(state, contracted));
            List<ContractDto> dtos = new ArrayList<>(mine.size());
            for (ContractRow c : mine) {
                ContractDto cd = c.toDto();
                if (cd.getPublisherName() == null) {
                    cd.setPublisherName(p.getPublisherName());
                }
                dtos.add(cd);
            }
            d.setContracts(dtos);
            result.add(d);
        }
        return result;
    }
}
