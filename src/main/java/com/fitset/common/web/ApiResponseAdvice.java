package com.fitset.common.web;

import com.fitset.common.response.ApiResponse;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * 응답 본문을 {@link ApiResponse} 로 감싸는 지점을 한 곳으로 모은다.
 *
 * <p>traceId + data 래핑은 전역 규칙이라 엔드포인트별 판단이 아니다. 컨트롤러마다 손으로 감싸면
 * 빠뜨려도 컴파일러가 잡지 못하고 그 응답만 조용히 포맷이 달라진다.
 *
 * <p>{@code basePackages} 로 범위를 좁혀 actuator·springdoc 응답까지 감싸지 않게 한다.
 */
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
            ServerHttpResponse response) {
        // 204 처럼 본문이 없는 응답은 빈 껍데기를 만들지 않는다.
        if (body == null) {
            return null;
        }
        return body instanceof ApiResponse<?> ? body : ApiResponse.ok(body);
    }
}
