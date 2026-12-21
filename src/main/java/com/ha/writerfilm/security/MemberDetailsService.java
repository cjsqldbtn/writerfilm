package com.ha.writerfilm.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.ha.writerfilm.member.MemberMapper;
import com.ha.writerfilm.member.dto.MemberDto;

@Service
public class MemberDetailsService implements UserDetailsService {
    private final MemberMapper memberMapper;

    public MemberDetailsService(MemberMapper memberMapper) {
        this.memberMapper = memberMapper;
    }

    @Override
    public UserDetails loadUserByUsername(String loginId) throws UsernameNotFoundException {
        MemberDto mDto = memberMapper.findByLoginId(loginId);
        if (mDto == null) {
            throw new UsernameNotFoundException("사용자를 찾을 수 없습니다.");
        }
        return new MemberDetails(mDto);
    }

}
