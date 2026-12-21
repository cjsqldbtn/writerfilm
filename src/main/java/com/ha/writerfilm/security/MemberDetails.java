package com.ha.writerfilm.security;

import java.util.Collection;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.ha.writerfilm.member.dto.MemberDto;

public class MemberDetails implements UserDetails {
    private final MemberDto mDto;

    public MemberDetails(MemberDto mDto) {
        this.mDto = mDto;
    }

    public Long getMemberId() {
        return mDto.getMemberId();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(mDto.getRole()));
    }

    @Override
    public @Nullable String getPassword() {
        return mDto.getPasswordHash();
    }

    @Override
    public String getUsername() {
        return mDto.getLoginId();
    }

}
