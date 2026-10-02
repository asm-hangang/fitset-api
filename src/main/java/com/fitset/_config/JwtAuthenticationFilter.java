package com.fitset._config;

import com.fitset.auth.jwt.JwtProvider;
import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.custom.FitsetErrorResponseException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String USER_ID_ATTRIBUTE = "fitset.auth.userId";
    public static final String ADMIN_ID_ATTRIBUTE = "fitset.auth.adminId";
    private static final String ADMIN_PATH_PREFIX = "/api/v1/admin/";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtProvider jwtProvider;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(BEARER_PREFIX)
    ) {
            String token = header.substring(BEARER_PREFIX.length());
            try {
                if (request.getRequestURI().startsWith(ADMIN_PATH_PREFIX)) {
                    request.setAttribute(ADMIN_ID_ATTRIBUTE, jwtProvider.parseAdminId(token));
                } else {
                    request.setAttribute(USER_ID_ATTRIBUTE, jwtProvider.parseUserId(token));
                }
            } catch (FitsetErrorResponseException ignored) {
                // 유효하지 않은 토큰이면 인증 컨텍스트를 세우지 않고, 리졸버가 401로 처리하게 둔다.
            }
        }
        filterChain.doFilter(request, response);
    }
}
