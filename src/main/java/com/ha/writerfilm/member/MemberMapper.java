package com.ha.writerfilm.member;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ha.writerfilm.member.dto.MemberDto;

@Mapper
public interface MemberMapper {
    /** 로그인 아이디로 회원 조회 (없으면 null) */
    MemberDto findByLoginId(@Param("loginId") String loginId);

    /** @deprecated 기존 테스트(WriterfilmApplicationTests) 호환용. findByLoginId를 사용한다. */
    @Deprecated
    default MemberDto getMemberDtoByEmail(String loginId) {
        return findByLoginId(loginId);
    }

    /** 회원 PK로 조회 (없으면 null) */
    MemberDto findById(@Param("memberId") Long memberId);

    /** 등록된 계정 수 (최초 계정 설정 여부 판단) */
    int countMembers();

    /** 최초 계정 설정 동시 요청 방지용 테이블 잠금 (트랜잭션 안에서 호출) */
    void lockMemberTable();

    /** 계정 생성. 생성된 MEMBER_ID는 memberDto.memberId에 채워진다. */
    int insertMember(MemberDto memberDto);

    /** 필명 변경 */
    int updatePenName(@Param("memberId") Long memberId, @Param("penName") String penName);

    /** 비밀번호 해시 변경 */
    int updatePasswordHash(@Param("memberId") Long memberId, @Param("passwordHash") String passwordHash);
}
