package com.fitset._config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final String API_PATH_PREFIX = "/api/v1/";
    private static final int REQUEST_BODY_CACHE_LIMIT = 64 * 1024;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(API_PATH_PREFIX);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        ContentCachingRequestWrapper cachingRequest = new ContentCachingRequestWrapper(request, REQUEST_BODY_CACHE_LIMIT);
        ContentCachingResponseWrapper cachingResponse = new ContentCachingResponseWrapper(response);
        long startedAt = System.currentTimeMillis();
        try {
            filterChain.doFilter(cachingRequest, cachingResponse);
        } finally {
            String query = request.getQueryString();
            log.info("{} {} {} {}ms userId={} request={} response={}",
                    request.getMethod(),
                    query == null ? request.getRequestURI() : request.getRequestURI() + "?" + query,
                    cachingResponse.getStatus(),
                    System.currentTimeMillis() - startedAt,
                    request.getAttribute(JwtAuthenticationFilter.USER_ID_ATTRIBUTE),
                    cachingRequest.getContentAsString(),
                    new String(cachingResponse.getContentAsByteArray(), StandardCharsets.UTF_8));
            cachingResponse.copyBodyToResponse();
        }
    }
}
