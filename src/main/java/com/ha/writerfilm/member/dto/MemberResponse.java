package com.ha.writerfilm.member.dto;

/** 회원 정보 응답 (비밀번호 해시는 절대 포함하지 않는다) */
public record MemberResponse(Long memberId, String loginId, String penName) {
    public static MemberResponse from(MemberDto dto) {
        return new MemberResponse(dto.getMemberId(), dto.getLoginId(), dto.getPenName());
    }
}
