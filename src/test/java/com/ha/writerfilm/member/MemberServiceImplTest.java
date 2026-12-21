package com.ha.writerfilm.member;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.member.dto.ChangePasswordRequest;
import com.ha.writerfilm.member.dto.LoginResult;
import com.ha.writerfilm.member.dto.MemberDto;
import com.ha.writerfilm.member.dto.MemberResponse;
import com.ha.writerfilm.member.dto.SetupRequest;
import com.ha.writerfilm.security.JwtAccountCredentials;
import com.ha.writerfilm.security.JwtService;

/** DB 없이 메모리 매퍼로 서비스 규칙을 검증한다. */
class MemberServiceImplTest {

    /** 메모리 기반 MemberMapper */
    static class InMemoryMemberMapper implements MemberMapper {
        final List<MemberDto> rows = new ArrayList<>();
        long seq = 0;

        @Override
        public MemberDto findByLoginId(String loginId) {
            return rows.stream().filter(m -> m.getLoginId().equals(loginId)).findFirst().map(this::copy).orElse(null);
        }

        @Override
        public MemberDto findById(Long memberId) {
            return rows.stream().filter(m -> m.getMemberId().equals(memberId)).findFirst().map(this::copy).orElse(null);
        }

        @Override
        public int countMembers() {
            return rows.size();
        }

        @Override
        public void lockMemberTable() {
        }

        @Override
        public int insertMember(MemberDto memberDto) {
            memberDto.setMemberId(++seq);
            rows.add(copy(memberDto));
            return 1;
        }

        @Override
        public int updatePenName(Long memberId, String penName) {
            rows.stream().filter(m -> m.getMemberId().equals(memberId)).forEach(m -> m.setPenName(penName));
            return 1;
        }

        @Override
        public int updatePasswordHash(Long memberId, String passwordHash) {
            rows.stream().filter(m -> m.getMemberId().equals(memberId)).forEach(m -> m.setPasswordHash(passwordHash));
            return 1;
        }

        private MemberDto copy(MemberDto m) {
            return new MemberDto(m.getMemberId(), m.getLoginId(), m.getPasswordHash(), m.getPenName(), m.getRole());
        }
    }

    InMemoryMemberMapper mapper;
    PasswordEncoder encoder;
    JwtService jwt;
    MemberServiceImpl svc;

    @BeforeEach
    void setUp() {
        mapper = new InMemoryMemberMapper();
        encoder = new BCryptPasswordEncoder(4); // 테스트 속도용 낮은 strength
        String secret = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());
        jwt = new JwtService(secret, 60_000L);
        svc = new MemberServiceImpl(mapper, encoder, jwt);
    }

    private SetupRequest setupRequest(String loginId, String password, String penName) {
        SetupRequest r = new SetupRequest();
        r.setLoginId(loginId);
        r.setPassword(password);
        r.setPenName(penName);
        return r;
    }

    private JwtAccountCredentials creds(String loginId, String password) {
        JwtAccountCredentials c = new JwtAccountCredentials();
        c.setLoginId(loginId);
        c.setPassword(password);
        return c;
    }

    @Test
    void setupCreatesFirstAccountWithBcryptAndRoleUser() {
        assertFalse(svc.isInitialized());
        MemberResponse res = svc.setup(setupRequest("writer", "password1", " 필명 "));

        assertTrue(svc.isInitialized());
        assertEquals(1L, res.memberId());
        assertEquals("writer", res.loginId());
        assertEquals("필명", res.penName());
        MemberDto saved = mapper.rows.get(0);
        assertEquals("ROLE_USER", saved.getRole());
        assertNotEquals("password1", saved.getPasswordHash());
        assertTrue(encoder.matches("password1", saved.getPasswordHash()));
    }

    @Test
    void secondSetupIsConflict() {
        svc.setup(setupRequest("writer", "password1", "필명"));
        ApiException e = assertThrows(ApiException.class,
                () -> svc.setup(setupRequest("other", "password2", "다른")));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
        assertEquals(1, mapper.rows.size());
    }

    @Test
    void loginSuccessReturnsTokenForLoginId() {
        svc.setup(setupRequest("writer", "password1", "필명"));
        LoginResult result = svc.login(creds("writer", "password1"));

        assertTrue(jwt.validateToken(result.token()));
        assertEquals("writer", jwt.getUsername(result.token()));
        assertEquals("ROLE_USER", jwt.getRole(result.token()));
        assertEquals("필명", result.member().penName());
    }

    @Test
    void loginFailuresAre401WithGenericMessage() {
        svc.setup(setupRequest("writer", "password1", "필명"));

        ApiException wrongPw = assertThrows(ApiException.class, () -> svc.login(creds("writer", "wrongpass")));
        ApiException noUser = assertThrows(ApiException.class, () -> svc.login(creds("nobody", "password1")));

        assertEquals(HttpStatus.UNAUTHORIZED, wrongPw.getStatus());
        assertEquals(HttpStatus.UNAUTHORIZED, noUser.getStatus());
        assertEquals(wrongPw.getMessage(), noUser.getMessage());
    }

    @Test
    void updatePenName() {
        MemberResponse created = svc.setup(setupRequest("writer", "password1", "필명"));
        MemberResponse updated = svc.updatePenName(created.memberId(), " 새필명 ");
        assertEquals("새필명", updated.penName());
        assertEquals("새필명", svc.getMe(created.memberId()).penName());
    }

    @Test
    void changePasswordVerifiesCurrent() {
        MemberResponse created = svc.setup(setupRequest("writer", "password1", "필명"));

        ChangePasswordRequest bad = new ChangePasswordRequest();
        bad.setCurrentPassword("wrongpass");
        bad.setNewPassword("newpassword");
        assertThrows(ApiException.class, () -> svc.changePassword(created.memberId(), bad));

        ChangePasswordRequest ok = new ChangePasswordRequest();
        ok.setCurrentPassword("password1");
        ok.setNewPassword("newpassword");
        svc.changePassword(created.memberId(), ok);

        assertThrows(ApiException.class, () -> svc.login(creds("writer", "password1")));
        assertEquals("writer", svc.login(creds("writer", "newpassword")).member().loginId());
    }

    @Test
    void getMeForMissingMemberIs404() {
        ApiException e = assertThrows(ApiException.class, () -> svc.getMe(99L));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    }
}
