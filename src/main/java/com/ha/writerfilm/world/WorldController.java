package com.ha.writerfilm.world;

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
import com.ha.writerfilm.world.dto.WorldCategoryDto;
import com.ha.writerfilm.world.dto.WorldRelationDto;
import com.ha.writerfilm.world.dto.WorldRelationRequest;
import com.ha.writerfilm.world.dto.WorldSettingDetailDto;
import com.ha.writerfilm.world.dto.WorldSettingRequest;
import com.ha.writerfilm.world.dto.WorldSettingSummaryDto;

/** 세계관 시트 API (설계서 5.9) */
@RestController
@RequestMapping("/api")
public class WorldController {
    private final WorldService service;

    public WorldController(WorldService service) {
        this.service = service;
    }

    @GetMapping("/novels/{novelId}/world-settings")
    public List<WorldSettingSummaryDto> list(@PathVariable("novelId") Long novelId,
            @RequestParam(name = "category", required = false) String category,
            @RequestParam(name = "keyword", required = false) String keyword) {
        return service.getSettings(SecurityUtil.currentMemberId(), novelId, category, keyword);
    }

    @GetMapping("/novels/{novelId}/world-categories")
    public List<WorldCategoryDto> categories(@PathVariable("novelId") Long novelId) {
        return service.getCategories(SecurityUtil.currentMemberId(), novelId);
    }

    @PostMapping("/novels/{novelId}/world-settings")
    public ResponseEntity<WorldSettingDetailDto> create(@PathVariable("novelId") Long novelId,
            @RequestBody WorldSettingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createSetting(SecurityUtil.currentMemberId(), novelId, request));
    }

    @GetMapping("/world-settings/{settingId}")
    public WorldSettingDetailDto get(@PathVariable("settingId") Long settingId) {
        return service.getSetting(SecurityUtil.currentMemberId(), settingId);
    }

    @PutMapping("/world-settings/{settingId}")
    public WorldSettingDetailDto update(@PathVariable("settingId") Long settingId,
            @RequestBody WorldSettingRequest request) {
        return service.updateSetting(SecurityUtil.currentMemberId(), settingId, request);
    }

    @DeleteMapping("/world-settings/{settingId}")
    public ResponseEntity<Void> delete(@PathVariable("settingId") Long settingId) {
        service.deleteSetting(SecurityUtil.currentMemberId(), settingId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/world-settings/{settingId}/relations")
    public ResponseEntity<WorldRelationDto> createRelation(@PathVariable("settingId") Long settingId,
            @RequestBody WorldRelationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createRelation(SecurityUtil.currentMemberId(), settingId, request));
    }

    @DeleteMapping("/world-relations/{relationId}")
    public ResponseEntity<Void> deleteRelation(@PathVariable("relationId") Long relationId) {
        service.deleteRelation(SecurityUtil.currentMemberId(), relationId);
        return ResponseEntity.noContent().build();
    }
}
