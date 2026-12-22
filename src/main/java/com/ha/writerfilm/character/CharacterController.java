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

import com.ha.writerfilm.character.dto.ApplyTemplateRequest;
import com.ha.writerfilm.character.dto.ApplyTemplateResult;
import com.ha.writerfilm.character.dto.CharacterDetailDto;
import com.ha.writerfilm.character.dto.CharacterFieldDto;
import com.ha.writerfilm.character.dto.CharacterFieldRequest;
import com.ha.writerfilm.character.dto.CharacterOrderRequest;
import com.ha.writerfilm.character.dto.CharacterSaveRequest;
import com.ha.writerfilm.character.dto.CharacterSummaryDto;
import com.ha.writerfilm.character.dto.FieldOrderRequest;
import com.ha.writerfilm.common.security.SecurityUtil;

/** 캐릭터 시트 및 작품별 캐릭터 속성 API (설계서 5.8 탭 1, 탭 2) */
@RestController
@RequestMapping("/api")
public class CharacterController {
    private final CharacterService service;

    public CharacterController(CharacterService service) {
        this.service = service;
    }

    // ---- 캐릭터 ----

    @GetMapping("/novels/{novelId}/characters")
    public List<CharacterSummaryDto> list(@PathVariable("novelId") Long novelId) {
        return service.getCharacters(SecurityUtil.currentMemberId(), novelId);
    }

    /** v4.5: 캐릭터 목록 순서 변경 (드래그 앤 드롭) */
    @PutMapping("/novels/{novelId}/characters/order")
    public List<CharacterSummaryDto> reorder(@PathVariable("novelId") Long novelId,
            @RequestBody CharacterOrderRequest request) {
        return service.reorderCharacters(SecurityUtil.currentMemberId(), novelId, request.getCharacterIds());
    }

    @PostMapping("/novels/{novelId}/characters")
    public ResponseEntity<CharacterDetailDto> create(@PathVariable("novelId") Long novelId,
            @RequestBody CharacterSaveRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createCharacter(SecurityUtil.currentMemberId(), novelId, request));
    }

    @GetMapping("/characters/{characterId}")
    public CharacterDetailDto get(@PathVariable("characterId") Long characterId) {
        return service.getCharacter(SecurityUtil.currentMemberId(), characterId);
    }

    @PutMapping("/characters/{characterId}")
    public CharacterDetailDto update(@PathVariable("characterId") Long characterId,
            @RequestBody CharacterSaveRequest request) {
        return service.updateCharacter(SecurityUtil.currentMemberId(), characterId, request);
    }

    @DeleteMapping("/characters/{characterId}")
    public ResponseEntity<Void> delete(@PathVariable("characterId") Long characterId) {
        service.deleteCharacter(SecurityUtil.currentMemberId(), characterId);
        return ResponseEntity.noContent().build();
    }

    // ---- 작품 속성 정의 ----

    @GetMapping("/novels/{novelId}/character-fields")
    public List<CharacterFieldDto> fields(@PathVariable("novelId") Long novelId) {
        return service.getFields(SecurityUtil.currentMemberId(), novelId);
    }

    @PostMapping("/novels/{novelId}/character-fields")
    public ResponseEntity<CharacterFieldDto> createField(@PathVariable("novelId") Long novelId,
            @RequestBody CharacterFieldRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createField(SecurityUtil.currentMemberId(), novelId, request));
    }

    @PutMapping("/novels/{novelId}/character-fields/order")
    public List<CharacterFieldDto> reorderFields(@PathVariable("novelId") Long novelId,
            @RequestBody FieldOrderRequest request) {
        return service.reorderFields(SecurityUtil.currentMemberId(), novelId, request.getFieldIds());
    }

    @PostMapping("/novels/{novelId}/character-fields/apply-template")
    public ApplyTemplateResult applyTemplate(@PathVariable("novelId") Long novelId,
            @RequestBody ApplyTemplateRequest request) {
        return service.applyTemplate(SecurityUtil.currentMemberId(), novelId, request.getTemplateId());
    }

    @PutMapping("/character-fields/{fieldId}")
    public CharacterFieldDto updateField(@PathVariable("fieldId") Long fieldId,
            @RequestBody CharacterFieldRequest request) {
        return service.updateField(SecurityUtil.currentMemberId(), fieldId, request);
    }

    @DeleteMapping("/character-fields/{fieldId}")
    public ResponseEntity<Void> deleteField(@PathVariable("fieldId") Long fieldId) {
        service.deleteField(SecurityUtil.currentMemberId(), fieldId);
        return ResponseEntity.noContent().build();
    }
}
