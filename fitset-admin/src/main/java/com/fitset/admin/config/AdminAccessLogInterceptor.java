package com.fitset.admin.config;

import com.fitset.admin.auth.usecase.RecordAdminAccessUseCase;
import com.fitset.core.infra.jwt.JwtAuthenticationFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class AdminAccessLogInterceptor implements HandlerInterceptor {

    private final RecordAdminAccessUseCase recordAdminAccessUseCase;

    @Override
    public void afterCompletion(
            HttpServletRequest request, HttpServletResponse response, Object handler, @Nullable Exception ex) {
        if (!(request.getAttribute(JwtAuthenticationFilter.ADMIN_ID_ATTRIBUTE) instanceof UUID adminId)) {
            return;
        }
        String query = request.getQueryString();
        String uri = query == null ? request.getRequestURI() : request.getRequestURI() + "?" + query;
        recordAdminAccessUseCase.execute(
                new RecordAdminAccessUseCase.Input(
                        adminId, request.getMethod(), uri, response.getStatus(), request.getRemoteAddr()));
    }
}
