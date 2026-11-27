package com.ha.writerfilm.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {
    private final JwtService jwtSvc;
    private final MemberSecurityService userDetailsSerivce;

    SecurityConfig(JwtService jwtSvc, MemberSecurityService userDetailsSerivce) {
        this.jwtSvc = jwtSvc;
        this.userDetailsSerivce = userDetailsSerivce;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable()) // CSRF 방어기능 비활성화.
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(
                        (authorizeHttpRequests) -> authorizeHttpRequests
                                .anyRequest() // 어느접근이라도
                                .permitAll() // 허용
                )
                .addFilterBefore(
                        new JwtAuthenticationFilter(jwtSvc, userDetailsSerivce),
                        UsernamePasswordAuthenticationFilter.class)
                .logout(
                        logout -> logout.disable());
        return http.build(); // build 패턴을 리턴
    }
}
