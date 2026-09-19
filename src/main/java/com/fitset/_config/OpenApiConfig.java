package com.fitset._config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    public static final String BEARER_SCHEME_NAME = "bearerAuth";

    @Bean
    public OpenAPI fitsetOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("FitSet API")
                        .description("갤럭시, 애플 워치 IMU 센서 기반 AI 운동 코칭 앱 백엔드 API")
                        .version("v1"))
                .components(new Components().addSecuritySchemes(BEARER_SCHEME_NAME, bearerScheme()));
    }

    @Bean
    public OpenApiCustomizer apiResponseWrapperCustomizer() {
        return openApi -> openApi.getPaths().values().stream()
                .flatMap(pathItem -> pathItem.readOperations().stream())
                .forEach(this::wrapSuccessResponses);
    }

    private void wrapSuccessResponses(Operation operation) {
        ApiResponses responses = operation.getResponses();
        // TODO: Objects.isNull 고려
        if (responses == null) {
            return;
        }
        responses.forEach((status, response) -> {
            if (!status.startsWith("2") || response.getContent() == null) {
                return;
            }
            response.getContent().values().stream()
                    .filter(mediaType -> mediaType.getSchema() != null)
                    .filter(mediaType -> !alreadyWrapped(mediaType.getSchema()))
                    .forEach(mediaType -> mediaType.setSchema(wrapped(mediaType.getSchema())));
        });
    }

    // ApiResponse 를 그대로 돌려주는 자리는 이미 감싼 모양이라, 한 번 더 감싸면 문서만 실제 응답과 어긋난다.
    private boolean alreadyWrapped(Schema<?> schema) {
        return schema.get$ref() != null && schema.get$ref().contains("/ApiResponse");
    }

    /**
     * @param data
     * @return
     */
    private Schema<?> wrapped(Schema<?> data) {
        return new ObjectSchema()
                .addProperty("traceId", new StringSchema())
                .addProperty("data", data);
    }

    private SecurityScheme bearerScheme() {
        return new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .description("로그인 응답의 accessToken 을 입력한다. 요청에 Authorization: Bearer {토큰} 으로 실린다.");
    }
}
