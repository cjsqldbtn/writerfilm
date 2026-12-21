package com.ha.writerfilm.member;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ha.writerfilm.member.dto.LoginResult;
import com.ha.writerfilm.member.dto.MemberResponse;
import com.ha.writerfilm.member.dto.SetupRequest;
import com.ha.writerfilm.member.dto.SetupStatusResponse;
import com.ha.writerfilm.security.JwtAccountCredentials;

import jakarta.validation.Valid;

/** 인증 없이 접근 가능한 API (설계서 1.2: 회원가입 없음, 최초 계정 설정 방식) */
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final MemberService mSvc;

    public AuthController(MemberService mSvc) {
        this.mSvc = mSvc;
    }

    @GetMapping("/setup-status")
    public SetupStatusResponse setupStatus() {
        return new SetupStatusResponse(mSvc.isInitialized());
    }

    @PostMapping("/setup")
    public ResponseEntity<MemberResponse> setup(@Valid @RequestBody SetupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(mSvc.setup(request));
    }

    @PostMapping("/login")
    public ResponseEntity<MemberResponse> login(@Valid @RequestBody JwtAccountCredentials credentials) {
        LoginResult result = mSvc.login(credentials);
        return ResponseEntity.ok()
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + result.token())
                .header(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, HttpHeaders.AUTHORIZATION)
                .body(result.member());
    }
}
