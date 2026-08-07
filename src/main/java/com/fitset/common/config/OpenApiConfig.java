package com.fitset.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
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
}
