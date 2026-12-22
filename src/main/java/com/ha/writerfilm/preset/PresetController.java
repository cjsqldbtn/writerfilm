package com.ha.writerfilm.preset;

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
import org.springframework.web.bind.annotation.RestController;

import com.ha.writerfilm.common.security.SecurityUtil;
import com.ha.writerfilm.preset.dto.PresetDto;
import com.ha.writerfilm.preset.dto.PresetRequest;

/** 모바일 미리보기 플랫폼 프리셋 API (설계서 5.13) */
@RestController
@RequestMapping("/api/preview-presets")
public class PresetController {
    private final PresetService service;

    public PresetController(PresetService service) {
        this.service = service;
    }

    @GetMapping
    public List<PresetDto> list() {
        return service.getPresets(SecurityUtil.currentMemberId());
    }

    @PostMapping
    public ResponseEntity<PresetDto> create(@RequestBody PresetRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(SecurityUtil.currentMemberId(), request));
    }

    @PutMapping("/{presetId}")
    public PresetDto update(@PathVariable("presetId") Long presetId, @RequestBody PresetRequest request) {
        return service.update(SecurityUtil.currentMemberId(), presetId, request);
    }

    @DeleteMapping("/{presetId}")
    public ResponseEntity<Void> delete(@PathVariable("presetId") Long presetId) {
        service.delete(SecurityUtil.currentMemberId(), presetId);
        return ResponseEntity.noContent().build();
    }

    /** 기본 프리셋 지정. 바뀐 전체 목록을 돌려준다 */
    @PutMapping("/{presetId}/default")
    public List<PresetDto> setDefault(@PathVariable("presetId") Long presetId) {
        return service.setDefault(SecurityUtil.currentMemberId(), presetId);
    }
}
