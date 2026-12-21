package com.ha.writerfilm.member;

import com.ha.writerfilm.member.dto.ChangePasswordRequest;
import com.ha.writerfilm.member.dto.LoginResult;
import com.ha.writerfilm.member.dto.MemberResponse;
import com.ha.writerfilm.member.dto.SetupRequest;
import com.ha.writerfilm.security.JwtAccountCredentials;

public interface MemberService {
    /** 최초 계정이 설정되었는지 여부 */
    boolean isInitialized();

    /** 최초 1회 계정 생성 (이미 계정이 있으면 409) */
    MemberResponse setup(SetupRequest request);

    /** 로그인: 성공 시 JWT와 회원 정보, 실패 시 401 */
    LoginResult login(JwtAccountCredentials credentials);

    /** 내 정보 조회 */
    MemberResponse getMe(Long memberId);

    /** 필명 변경 */
    MemberResponse updatePenName(Long memberId, String penName);

    /** 비밀번호 변경 (현재 비밀번호 확인) */
    void changePassword(Long memberId, ChangePasswordRequest request);
}
