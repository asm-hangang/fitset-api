package com.fitset.global.security.web;

import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AdminAuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (request.getAttribute(JwtAuthenticationFilter.ADMIN_ID_ATTRIBUTE) == null) {
            throw new FitsetClientErrorException(ClientErrorCode.UNAUTHORIZED);
        }
        return true;
    }
}
