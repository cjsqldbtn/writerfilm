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
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        MemberDto mDto = memberMapper.getMemberDtoByEmail(email);
        if (mDto == null) {
            throw new UsernameNotFoundException("User not found with email: " + email);
        }
        return new MemberDetails(mDto);
    }

}
