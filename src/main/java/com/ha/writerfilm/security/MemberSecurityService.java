package com.ha.writerfilm.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class MemberSecurityService implements UserDetailsService {

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // MemberDto mDto = mDao.getMemberDtoByEmail(username);

        throw new UnsupportedOperationException("Unimplemented method 'loadUserByUsername'");
    }

}
