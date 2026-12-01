package com.ha.writerfilm.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {
    private final JwtService jwtSvc;
    private final MemberDetailsService userDetailsSerivce;

    SecurityConfig(JwtService jwtSvc, MemberDetailsService userDetailsSerivce) {
        this.jwtSvc = jwtSvc;
        this.userDetailsSerivce = userDetailsSerivce;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable()) // CSRF 방어기능 비활성화.
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(
                        (authorizeHttpRequests) -> authorizeHttpRequests
                                .requestMatchers("/api/admin").hasRole("ADMIN") // ADMIN 권한만 접근 가능
                                .requestMatchers("/api/auth/**").permitAll() // /api/auth/** 경로는 인증 없이 접근 가능
                                .anyRequest().authenticated() // 그 외의 경로는 인증 필요
                )
                .addFilterBefore(
                        new JwtAuthenticationFilter(jwtSvc, userDetailsSerivce),
                        UsernamePasswordAuthenticationFilter.class)
                .logout(
                        logout -> logout.disable());
        return http.build(); // build 패턴을 리턴
    }
}
