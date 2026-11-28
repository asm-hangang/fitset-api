package com.fitset.global.config;

import com.fitset.global.security.web.JwtAuthenticationFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.filter.OncePerRequestFilter;

@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final List<String> API_PATH_PREFIXES = List.of("/api/v1/", "/api/v2/");

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return API_PATH_PREFIXES.stream().noneMatch(request.getRequestURI()::startsWith);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        long startedAt = System.currentTimeMillis();
        try {
            filterChain.doFilter(request, response);
        } finally {
            String query = request.getQueryString();
            log.info(
                    "{} {} {} {}ms userId={}",
                    request.getMethod(),
                    query == null ? request.getRequestURI() : request.getRequestURI() + "?" + query,
                    response.getStatus(),
                    System.currentTimeMillis() - startedAt,
                    request.getAttribute(JwtAuthenticationFilter.USER_ID_ATTRIBUTE));
        }
    }
}
