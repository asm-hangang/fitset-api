package com.fitset.common.config;

import java.util.regex.Pattern;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.PathContainer;
import org.springframework.http.server.RequestPath;
import org.springframework.web.method.HandlerTypePredicate;
import org.springframework.web.servlet.config.annotation.ApiVersionConfigurer;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private static final String API_PREFIX = "/api";
    // AI 서버가 호출하는 내부 API. 앱 API 와 달리 버저닝하지 않아 /api/{version} 프리픽스에서 제외한다.
    private static final String INTERNAL_PACKAGE = "com.fitset.internal";
    private static final int VERSION_SEGMENT_INDEX = 1;
    private static final Pattern VERSION_SEGMENT = Pattern.compile("v?\\d+(\\.\\d+)*");

    @Override
    public void configureApiVersioning(ApiVersionConfigurer configurer) {
        // 버전을 필수로 두면 버저닝하지 않는 /internal/** 이 MissingApiVersionException 으로 막힌다.
        configurer.usePathSegment(VERSION_SEGMENT_INDEX, this::isVersionedPath)
                .addSupportedVersions("1")
                .setVersionRequired(false);
    }

    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer.addPathPrefix(
                API_PREFIX + "/{version}",
                HandlerTypePredicate.forBasePackage("com.fitset")
                        .and(handlerType -> !handlerType.getPackageName().startsWith(INTERNAL_PACKAGE)));
    }

    private boolean isVersionedPath(RequestPath path) {
        int segmentIndex = 0;
        for (PathContainer.Element element : path.pathWithinApplication().elements()) {
            if (element instanceof PathContainer.PathSegment segment) {
                if (segmentIndex == VERSION_SEGMENT_INDEX) {
                    return VERSION_SEGMENT.matcher(segment.value()).matches();
                }
                segmentIndex++;
            }
        }
        return false;
    }
}
