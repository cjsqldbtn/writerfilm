package com.ha.writerfilm.publisher;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ha.writerfilm.common.security.SecurityUtil;
import com.ha.writerfilm.publisher.dto.ContractDto;
import com.ha.writerfilm.publisher.dto.ContractRequest;

/**
 * 출판 계약 API (설계서 5.10).
 *
 * <pre>
 * GET    /api/contracts?publisherId=&amp;novelId=  → ContractDto[]
 * POST   /api/contracts {publisherId, novelId, royaltyRate, contractDate, contractStatus} → 201 ContractDto
 * PUT    /api/contracts/{id} (같은 본문)           → ContractDto
 * DELETE /api/contracts/{id}                     → 204 (409: 정산 기록 있음)
 * </pre>
 */
@RestController
@RequestMapping("/api/contracts")
public class ContractController {
    private final ContractService service;

    public ContractController(ContractService service) {
        this.service = service;
    }

    @GetMapping
    public List<ContractDto> list(@RequestParam(value = "publisherId", required = false) Long publisherId,
            @RequestParam(value = "novelId", required = false) Long novelId) {
        return service.getContracts(SecurityUtil.currentMemberId(), publisherId, novelId);
    }

    @PostMapping
    public ResponseEntity<ContractDto> create(@RequestBody ContractRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(SecurityUtil.currentMemberId(), request));
    }

    @PutMapping("/{contractId}")
    public ContractDto update(@PathVariable("contractId") Long contractId, @RequestBody ContractRequest request) {
        return service.update(SecurityUtil.currentMemberId(), contractId, request);
    }

    @DeleteMapping("/{contractId}")
    public ResponseEntity<Void> delete(@PathVariable("contractId") Long contractId) {
        service.delete(SecurityUtil.currentMemberId(), contractId);
        return ResponseEntity.noContent().build();
    }
}
