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
import com.ha.writerfilm.publisher.dto.PublisherDto;
import com.ha.writerfilm.publisher.dto.PublisherRequest;

/**
 * 출판사 API (설계서 5.10).
 *
 * <pre>
 * GET    /api/publishers?novelId=&amp;contractFilter=ALL|ACTIVE|ENDED|NONE → PublisherDto[]
 * POST   /api/publishers {publisherName, email}      → 201 PublisherDto (409: 같은 이름)
 * PUT    /api/publishers/{id} {publisherName, email} → PublisherDto
 * DELETE /api/publishers/{id}                        → 204 (409: 계약 있음. 메일 기록·첨부는 함께 삭제)
 * </pre>
 */
@RestController
@RequestMapping("/api/publishers")
public class PublisherController {
    private final PublisherService service;

    public PublisherController(PublisherService service) {
        this.service = service;
    }

    @GetMapping
    public List<PublisherDto> list(@RequestParam(value = "novelId", required = false) Long novelId,
            @RequestParam(value = "contractFilter", required = false) String contractFilter) {
        return service.getPublishers(SecurityUtil.currentMemberId(), novelId, ContractFilter.parse(contractFilter));
    }

    @PostMapping
    public ResponseEntity<PublisherDto> create(@RequestBody PublisherRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(SecurityUtil.currentMemberId(), request));
    }

    @PutMapping("/{publisherId}")
    public PublisherDto update(@PathVariable("publisherId") Long publisherId, @RequestBody PublisherRequest request) {
        return service.update(SecurityUtil.currentMemberId(), publisherId, request);
    }

    @DeleteMapping("/{publisherId}")
    public ResponseEntity<Void> delete(@PathVariable("publisherId") Long publisherId) {
        service.delete(SecurityUtil.currentMemberId(), publisherId);
        return ResponseEntity.noContent().build();
    }
}
