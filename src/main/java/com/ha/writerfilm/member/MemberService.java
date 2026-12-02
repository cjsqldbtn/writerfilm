package com.ha.writerfilm.member;

import com.ha.writerfilm.member.dto.MemberDto;

public interface MemberService {
    /**
     * 이메일로 멤버 조회
     * 
     * @param email
     * @return
     */
    public MemberDto getMemberDtoByEmail(String email);

    /**
     * 로그인 가능 여부 확인
     * 
     * @param email
     * @param password
     * @return
     */
    public boolean canLogin(String email, String password);

    /**
     * 회원가입
     * 
     * @param memberDto
     */
    public int join(MemberDto memberDto);
}
