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
}
