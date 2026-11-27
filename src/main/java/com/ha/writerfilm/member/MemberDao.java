package com.ha.writerfilm.member;

import org.springframework.stereotype.Repository;

import com.ha.writerfilm.member.dto.MemberDto;

@Repository
public interface MemberDao {
    /**
     * 이메일로 멤버 조회
     * 
     * @param email
     * @return
     */
    MemberDto getMemberDtoByEmail(String email);
}
