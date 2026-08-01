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
    private static final int VERSION_SEGMENT_INDEX = 1;
    private static final Pattern VERSION_SEGMENT = Pattern.compile("v?\\d+(\\.\\d+)*");

    @Override
    public void configureApiVersioning(ApiVersionConfigurer configurer) {
        configurer.usePathSegment(VERSION_SEGMENT_INDEX, this::isVersionedPath).addSupportedVersions("1");
    }

    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer.addPathPrefix(API_PREFIX + "/{version}", HandlerTypePredicate.forBasePackage("com.fitset"));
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
