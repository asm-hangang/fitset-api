package com.fitset.auth.web;

import com.fitset.auth.token.JwtProvider;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authorization: Bearer 헤더의 access 토큰을 검증하고, 성공 시 사용자 식별자를
 * 요청 속성({@link #USER_ID_ATTRIBUTE})에 실어 {@link LoginUserArgumentResolver}가 꺼내 쓰게 한다.
 * TraceIdFilter 다음 순서로 동작한다.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String USER_ID_ATTRIBUTE = "fitset.auth.userId";

    private final JwtProvider jwtProvider;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        // TODO(#20): 미구현 - Bearer 토큰 추출·검증 후 USER_ID_ATTRIBUTE 세팅. 현재는 통과만.
        filterChain.doFilter(request, response);
    }
}
