package com.fitset.auth.config;

import com.fitset.auth.web.LoginUser;
import com.fitset.common.config.OpenApiConfig;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import java.util.Arrays;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.HandlerMethod;

@Configuration
public class AuthOpenApiConfig {

    static {
        // 토큰에서 채우는 값이라 요청 파라미터가 아니다.
        SpringDocUtils.getConfig().addAnnotationsToIgnore(LoginUser.class);
    }

    /**
     * 인증 필요 여부는 {@link LoginUser} 파라미터 유무로 정해지므로, 문서의 자물쇠도 같은 기준으로 붙인다.
     * 엔드포인트마다 애너테이션을 다는 방식은 빠뜨렸을 때 문서와 실제 동작이 조용히 어긋난다.
     */
    @Bean
    public OperationCustomizer loginUserSecurityCustomizer() {
        SecurityRequirement requirement =
                new SecurityRequirement().addList(OpenApiConfig.BEARER_SCHEME_NAME);
        return (operation, handlerMethod) -> {
            if (requiresLogin(handlerMethod)) {
                operation.addSecurityItem(requirement);
            }
            return operation;
        };
    }

    private boolean requiresLogin(HandlerMethod handlerMethod) {
        return Arrays.stream(handlerMethod.getMethodParameters())
                .anyMatch(parameter -> parameter.hasParameterAnnotation(LoginUser.class));
    }
}
