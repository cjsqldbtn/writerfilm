package com.ha.writerfilm.member;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ha.writerfilm.common.security.SecurityUtil;
import com.ha.writerfilm.member.dto.ChangePasswordRequest;
import com.ha.writerfilm.member.dto.MemberResponse;
import com.ha.writerfilm.member.dto.UpdatePenNameRequest;

import jakarta.validation.Valid;

/** 로그인한 사용자 본인의 계정 관리 (설계서 9: 비밀번호 관리) */
@RestController
@RequestMapping("/api/members/me")
public class MemberController {
    private final MemberService mSvc;

    public MemberController(MemberService mSvc) {
        this.mSvc = mSvc;
    }

    @GetMapping
    public MemberResponse me() {
        return mSvc.getMe(SecurityUtil.currentMemberId());
    }

    @PutMapping
    public MemberResponse updatePenName(@Valid @RequestBody UpdatePenNameRequest request) {
        return mSvc.updatePenName(SecurityUtil.currentMemberId(), request.getPenName());
    }

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        mSvc.changePassword(SecurityUtil.currentMemberId(), request);
        return ResponseEntity.noContent().build();
    }
}
