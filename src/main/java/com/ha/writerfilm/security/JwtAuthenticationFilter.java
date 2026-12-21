package com.ha.writerfilm.security;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import lombok.extern.slf4j.Slf4j;

/**
 * Bearer 토큰을 검증해 SecurityContext에 인증 정보를 넣는다.
 * SecurityConfig에서만 생성한다 (@Component로 등록하면 서블릿 필터 체인에 중복 등록된다).
 */
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwtSvc;
    private final UserDetailsService userDetailsService;

    JwtAuthenticationFilter(JwtService jwtSvc, UserDetailsService userDetailsService) {
        this.jwtSvc = jwtSvc;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String token = extractBearerToken(request);

        if (token != null
                && SecurityContextHolder.getContext().getAuthentication() == null
                && jwtSvc.validateToken(token)) {
            try {
                String username = jwtSvc.getUsername(token);
                UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities());
                authentication.setDetails(
                        new WebAuthenticationDetailsSource().buildDetails(request));

                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (UsernameNotFoundException e) {
                // 토큰은 유효하지만 계정이 더 이상 없으면 미인증 상태로 진행 (보호된 API는 401)
                log.warn("토큰의 사용자를 찾을 수 없습니다.");
                SecurityContextHolder.clearContext();
            } catch (RuntimeException e) {
                // 토큰 처리 중 예상치 못한 오류는 500으로 새지 않게 미인증 상태로 진행 (공개 API는 정상 처리)
                log.warn("JWT 인증 처리 중 오류: {}", e.getClass().getSimpleName());
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }

    private String extractBearerToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }
}
