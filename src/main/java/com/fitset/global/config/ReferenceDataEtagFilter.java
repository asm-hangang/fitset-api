package com.fitset.global.config;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Set;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.ShallowEtagHeaderFilter;

@Component
public class ReferenceDataEtagFilter extends ShallowEtagHeaderFilter {

    private static final Set<String> ETAG_PATHS = Set.of("/api/v1/exercises", "/api/v1/muscles", "/api/v1/equipments");

    public ReferenceDataEtagFilter() {
        setWriteWeakETag(true);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !HttpMethod.GET.matches(request.getMethod()) || !ETAG_PATHS.contains(request.getRequestURI());
    }
}
