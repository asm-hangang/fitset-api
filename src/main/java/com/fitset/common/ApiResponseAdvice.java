package com.fitset.common;

import com.fitset.common.dto.ApiResponse;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

@RestControllerAdvice(basePackages = "com.fitset")
public class ApiResponseAdvice implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        // 오류 응답은 GlobalExceptionHandler 가 이미 감싸서 반환한다.
        if (ApiResponse.class.isAssignableFrom(returnType.getParameterType())) {
            return false;
        }
        // String 은 StringHttpMessageConverter 가 처리해 ApiResponse 를 넣으면 ClassCastException 이 난다.
        return !StringHttpMessageConverter.class.isAssignableFrom(converterType);
    }

    @Override
    public Object beforeBodyWrite(
            Object body,
            MethodParameter returnType,
            MediaType contentType,
            Class<? extends HttpMessageConverter<?>> converterType,
            ServerHttpRequest request,
            ServerHttpResponse response
    ) {
        // 204 처럼 본문이 없는 응답은 빈 껍데기를 만들지 않는다.
        if (body == null) {
            return null;
        }
        return body instanceof ApiResponse<?> ? body : ApiResponse.ok(body);
    }
}
