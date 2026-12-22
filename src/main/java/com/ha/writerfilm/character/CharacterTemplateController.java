package com.ha.writerfilm.character;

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

import com.ha.writerfilm.character.dto.SaveLayoutRequest;
import com.ha.writerfilm.character.dto.TemplateDetailDto;
import com.ha.writerfilm.character.dto.TemplateSaveRequest;
import com.ha.writerfilm.character.dto.TemplateSummaryDto;
import com.ha.writerfilm.common.security.SecurityUtil;

/** 재사용 캐릭터 속성 양식 API (설계서 5.8 탭 2) */
@RestController
@RequestMapping("/api")
public class CharacterTemplateController {
    private final CharacterTemplateService service;

    public CharacterTemplateController(CharacterTemplateService service) {
        this.service = service;
    }

    @GetMapping("/character-templates")
    public List<TemplateSummaryDto> list() {
        return service.getTemplates(SecurityUtil.currentMemberId());
    }

    @GetMapping("/character-templates/{templateId}")
    public TemplateDetailDto get(@PathVariable("templateId") Long templateId) {
        return service.getTemplate(SecurityUtil.currentMemberId(), templateId);
    }

    @PostMapping("/character-templates")
    public ResponseEntity<TemplateDetailDto> create(@RequestBody TemplateSaveRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createTemplate(SecurityUtil.currentMemberId(), request));
    }

    @PutMapping("/character-templates/{templateId}")
    public TemplateDetailDto update(@PathVariable("templateId") Long templateId,
            @RequestBody TemplateSaveRequest request) {
        return service.updateTemplate(SecurityUtil.currentMemberId(), templateId, request);
    }

    @PostMapping("/character-templates/{templateId}/copy")
    public ResponseEntity<TemplateDetailDto> copy(@PathVariable("templateId") Long templateId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.copyTemplate(SecurityUtil.currentMemberId(), templateId));
    }

    @DeleteMapping("/character-templates/{templateId}")
    public ResponseEntity<Void> delete(@PathVariable("templateId") Long templateId) {
        service.deleteTemplate(SecurityUtil.currentMemberId(), templateId);
        return ResponseEntity.noContent().build();
    }

    /** 작품의 현재 속성 구성을 양식으로 저장 */
    @PostMapping("/novels/{novelId}/character-templates")
    public ResponseEntity<TemplateDetailDto> saveLayout(@PathVariable("novelId") Long novelId,
            @RequestBody SaveLayoutRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.saveLayoutAsTemplate(SecurityUtil.currentMemberId(), novelId, request));
    }
}
