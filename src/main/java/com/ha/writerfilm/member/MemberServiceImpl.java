package com.ha.writerfilm.member;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.ha.writerfilm.member.dto.MemberDto;

@Service
public class MemberServiceImpl implements MemberService {
    private final MemberMapper memberMapper;
    private final PasswordEncoder pwEncoder;

    public MemberServiceImpl(MemberMapper memberMapper, PasswordEncoder pwEncoder) {
        this.memberMapper = memberMapper;
        this.pwEncoder = pwEncoder;
    }

    @Override
    public MemberDto getMemberDtoByEmail(String email) {
        return memberMapper.getMemberDtoByEmail(email);
    }

    @Override
    public boolean canLogin(String email, String password) {
        MemberDto memberDto = memberMapper.canLogin(email, password);
        if (memberDto != null && pwEncoder.matches(password, memberDto.getPasswordHash())) {
            return true;
        }
        return false;
    }

    @Override
    public int join(MemberDto memberDto) {
        if (memberMapper.getMemberDtoByEmail(memberDto.getLoginId()) != null) {
            throw new IllegalArgumentException("이미 존재하는 아이디입니다.");
        }
        if (memberDto.getPasswordHash() == null || memberDto.getPasswordHash().length() < 8) {
            throw new IllegalArgumentException(
                    "비밀번호는 최소 8자리 이상이어야 합니다.");
        }
        memberDto.setRole("ROLE_USER"); // 기본 역할 설정
        memberDto.setPasswordHash(pwEncoder.encode(memberDto.getPasswordHash())); // 비밀번호 해시 설정
        return memberMapper.insertMember(memberDto);
    }

}
