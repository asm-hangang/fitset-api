package com.fitset.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.info.Info;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI fitsetOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("FitSet API")
                .description("갤럭시, 애플 워치 IMU 센서 기반 AI 운동 코칭 앱 백엔드 API")
                .version("v1"));
    }

    /**
     * API 버저닝(@GetMapping version) + 경로 프리픽스가 결합되면 springdoc 은 버전 세그먼트를
     * 원시값 {@code 1} 로 렌더링한다. 규약상 정식 표기는 {@code v1} 이므로 문서 경로를 정규화한다.
     */
    @Bean
    public OpenApiCustomizer versionSegmentCustomizer() {
        return openApi -> {
            Paths normalized = new Paths();
            openApi.getPaths()
                    .forEach((path, item) -> normalized.addPathItem(path.replaceFirst("^/api/(\\d)", "/api/v$1"), item));
            openApi.setPaths(normalized);
        };
    }
}
