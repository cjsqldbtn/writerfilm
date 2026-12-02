package com.ha.writerfilm.member;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ha.writerfilm.member.dto.MemberDto;

@Mapper
public interface MemberMapper {
    /**
     * 이메일로 멤버 조회
     * 
     * @param email
     * @return
     */
    MemberDto getMemberDtoByEmail(@Param("email") String email);

    /**
     * 로그인 가능 여부 확인
     * 
     * @param email
     * @param password
     * @return
     */
    MemberDto canLogin(@Param("email") String email, @Param("password") String password);

    /**
     * 회원가입
     * 
     * @param memberDto
     */
    int insertMember(@Param("memberDto") MemberDto memberDto);
}
