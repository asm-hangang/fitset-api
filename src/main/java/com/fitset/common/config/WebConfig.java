package com.fitset.common.config;

import com.fitset.common.web.InternalApi;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.HandlerTypePredicate;
import org.springframework.web.servlet.config.annotation.ApiVersionConfigurer;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private static final String VERSIONED_PREFIX = "/api/v";
    private static final String BASE_PACKAGE = "com.fitset";
    private static final int VERSION_SEGMENT_INDEX = 1;

    @Override
    public void configureApiVersioning(ApiVersionConfigurer configurer) {
        configurer.usePathSegment(VERSION_SEGMENT_INDEX,
                        path -> path.pathWithinApplication().value().startsWith(VERSIONED_PREFIX))
                .addSupportedVersions("1")
                .setVersionRequired(false);
    }

    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer.addPathPrefix(
                VERSIONED_PREFIX + "{version}",
                HandlerTypePredicate.forAnnotation(RestController.class)
                        .and(HandlerTypePredicate.forBasePackage(BASE_PACKAGE))
                        .and(HandlerTypePredicate.forAnnotation(InternalApi.class).negate()));
    }
}
