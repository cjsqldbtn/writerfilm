package com.ha.writerfilm.security;

import java.util.ArrayList;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.ha.writerfilm.member.MemberMapper;
import com.ha.writerfilm.member.dto.MemberDto;

@Service
public class MemberSecurityService implements UserDetailsService {
    final MemberMapper mDao;

    MemberSecurityService(MemberMapper mDao) {
        this.mDao = mDao;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        MemberDto mDto = mDao.getMemberDtoByEmail(username);
        if (mDto.getMemberId() == null) {
            throw new UsernameNotFoundException("User not found with email: " + username);
        }

        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_USER")); // 기본 권한 부여

        return new User(mDto.getLoginId(), mDto.getPasswordHash(), authorities);

    }

}
