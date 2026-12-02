package com.ha.writerfilm.member;

import org.springframework.web.bind.annotation.RestController;

import com.ha.writerfilm.member.dto.MemberDto;
import com.ha.writerfilm.security.JwtAccountCredentials;
import com.ha.writerfilm.security.JwtService;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PutMapping;

@RequestMapping("/member")
@RestController
public class MemberController {
    private final MemberService mSvc;
    private final JwtService jwtSvc;
    private final AuthenticationManager authManager;

    public MemberController(MemberService memberService, JwtService jwtSvc, AuthenticationManager authManager) {
        this.mSvc = memberService;
        this.jwtSvc = jwtSvc;
        this.authManager = authManager;
    }

    @GetMapping("/login")
    public ResponseEntity<?> getToken(@RequestBody JwtAccountCredentials credentials) {
        if (!mSvc.canLogin(credentials.getEmail(), credentials.getPassword())) {
            return ResponseEntity.status(401).body("로그인 실패: 이메일 또는 비밀번호가 올바르지 않습니다.");
        }
        try {
            UsernamePasswordAuthenticationToken creds = new UsernamePasswordAuthenticationToken(credentials.getEmail(),
                    credentials.getPassword());
            Authentication auth = authManager.authenticate(creds);
            String email = auth.getName();
            MemberDto member = mSvc.getMemberDtoByEmail(email);

            String jwts = jwtSvc.createToken(email, member.getRole(), member.getMemberId());
            System.out.println("(MemberController) jwts: " + jwts);

            return ResponseEntity.ok()
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwts)
                    .header(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, "Authorization")
                    .body(member.getPenName());

        } catch (Exception e) {
            System.out.println("=== 로그인 중 예외 발생! ===");
            e.printStackTrace();
            return ResponseEntity.status(401).body("로그인 실패: " + e.getMessage());
        }
    }

    @PutMapping("/join")
    public ResponseEntity<?> join(@RequestBody MemberDto memberDto) {
        // 회원가입 로직 구현
        // 예: memberService.join(memberDto);
        return ResponseEntity.ok("회원가입 성공");
    }
}
