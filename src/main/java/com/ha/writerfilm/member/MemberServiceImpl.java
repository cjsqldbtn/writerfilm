package com.ha.writerfilm.member;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.member.dto.ChangePasswordRequest;
import com.ha.writerfilm.member.dto.LoginResult;
import com.ha.writerfilm.member.dto.MemberDto;
import com.ha.writerfilm.member.dto.MemberResponse;
import com.ha.writerfilm.member.dto.SetupRequest;
import com.ha.writerfilm.security.JwtAccountCredentials;
import com.ha.writerfilm.security.JwtService;

@Service
public class MemberServiceImpl implements MemberService {
    static final String LOGIN_FAILED_MESSAGE = "아이디 또는 비밀번호가 올바르지 않습니다.";

    private final MemberMapper memberMapper;
    private final PasswordEncoder pwEncoder;
    private final JwtService jwtSvc;
    /** 존재하지 않는 아이디에도 해시 비교를 수행해 응답 시간 차이로 계정 존재 여부가 드러나지 않게 한다. */
    private final String dummyHash;

    public MemberServiceImpl(MemberMapper memberMapper, PasswordEncoder pwEncoder, JwtService jwtSvc) {
        this.memberMapper = memberMapper;
        this.pwEncoder = pwEncoder;
        this.jwtSvc = jwtSvc;
        this.dummyHash = pwEncoder.encode("writerfilm-dummy-password");
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isInitialized() {
        return memberMapper.countMembers() > 0;
    }

    @Override
    @Transactional
    public MemberResponse setup(SetupRequest request) {
        String loginId = MemberPolicy.normalizeLoginId(request.getLoginId());
        String penName = MemberPolicy.normalizePenName(request.getPenName());
        MemberPolicy.validatePassword(request.getPassword());

        // 동시에 두 요청이 들어와도 계정이 하나만 생성되도록 잠근 뒤 확인한다.
        memberMapper.lockMemberTable();
        if (memberMapper.countMembers() > 0) {
            throw ApiException.conflict("이미 계정이 설정되어 있습니다.");
        }

        MemberDto member = new MemberDto();
        member.setLoginId(loginId);
        member.setPasswordHash(pwEncoder.encode(request.getPassword()));
        member.setPenName(penName);
        member.setRole(MemberPolicy.DEFAULT_ROLE);
        memberMapper.insertMember(member);
        return MemberResponse.from(member);
    }

    @Override
    @Transactional(readOnly = true)
    public LoginResult login(JwtAccountCredentials credentials) {
        String loginId = credentials.getLoginId() == null ? "" : credentials.getLoginId().trim();
        String password = credentials.getPassword() == null ? "" : credentials.getPassword();

        MemberDto member = loginId.isEmpty() ? null : memberMapper.findByLoginId(loginId);
        boolean matched = matchesSafely(password, member == null ? dummyHash : member.getPasswordHash());
        if (member == null || !matched) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, LOGIN_FAILED_MESSAGE);
        }

        String token = jwtSvc.createToken(member.getLoginId(), member.getRole(), member.getMemberId());
        return new LoginResult(token, MemberResponse.from(member));
    }

    @Override
    @Transactional(readOnly = true)
    public MemberResponse getMe(Long memberId) {
        return MemberResponse.from(findMember(memberId));
    }

    @Override
    @Transactional
    public MemberResponse updatePenName(Long memberId, String penName) {
        MemberDto member = findMember(memberId);
        String normalized = MemberPolicy.normalizePenName(penName);
        memberMapper.updatePenName(memberId, normalized);
        member.setPenName(normalized);
        return MemberResponse.from(member);
    }

    @Override
    @Transactional
    public void changePassword(Long memberId, ChangePasswordRequest request) {
        MemberDto member = findMember(memberId);
        if (!matchesSafely(request.getCurrentPassword(), member.getPasswordHash())) {
            throw ApiException.badRequest("현재 비밀번호가 올바르지 않습니다.");
        }
        MemberPolicy.validatePassword(request.getNewPassword());
        memberMapper.updatePasswordHash(memberId, pwEncoder.encode(request.getNewPassword()));
    }

    private MemberDto findMember(Long memberId) {
        MemberDto member = memberMapper.findById(memberId);
        if (member == null) {
            throw ApiException.notFound("회원 정보를 찾을 수 없습니다.");
        }
        return member;
    }

    /** 72바이트 초과 등으로 인코더가 예외를 던져도 불일치로 처리한다. */
    private boolean matchesSafely(String raw, String hash) {
        if (raw == null || hash == null) {
            return false;
        }
        try {
            return pwEncoder.matches(raw, hash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
