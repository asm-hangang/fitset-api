package com.fitset.global.config;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Set;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.ShallowEtagHeaderFilter;

@Component
public class ReferenceDataEtagFilter extends ShallowEtagHeaderFilter {

    private static final Set<String> ETAG_PATHS = Set.of("/api/v1/exercises", "/api/v1/muscles", "/api/v1/equipments");

    // 톰캣은 강한 ETag 가 붙은 응답을 압축하지 않는다. 강한 ETag 를 쓰면 server.compression 이
    // 이 세 경로에서만 통째로 꺼진다. If-None-Match 는 약한 비교라 304 는 그대로 동작한다.
    public ReferenceDataEtagFilter() {
        setWriteWeakETag(true);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !HttpMethod.GET.matches(request.getMethod()) || !ETAG_PATHS.contains(request.getRequestURI());
    }
}
