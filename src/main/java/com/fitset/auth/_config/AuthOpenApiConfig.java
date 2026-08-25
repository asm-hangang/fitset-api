package com.fitset.auth._config;

import com.fitset._config.OpenApiConfig;
import com.fitset._resolver.LoginUser;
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
        SpringDocUtils.getConfig().addAnnotationsToIgnore(LoginUser.class);
    }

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
