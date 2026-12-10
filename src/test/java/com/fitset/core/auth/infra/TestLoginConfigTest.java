package com.fitset.core.auth.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.fitset.core.auth.controller.TestLoginController;
import com.fitset.core.auth.repository.RefreshTokenRepository;
import com.fitset.core.auth.repository.UserRepository;
import com.fitset.core.auth.service.TestLoginService;
import com.fitset.global.exception.FitsetInitializationException;
import com.fitset.global.security.token.JwtProvider;
import com.fitset.global.security.token.RefreshTokenGenerator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

@DisplayName("테스트 로그인 설정")
class TestLoginConfigTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ConfigurationPropertiesAutoConfiguration.class))
            .withUserConfiguration(TestLoginConfig.class, TestLoginService.class, TestLoginController.class)
            .withBean(UserRepository.class, () -> mock(UserRepository.class))
            .withBean(RefreshTokenRepository.class, () -> mock(RefreshTokenRepository.class))
            .withBean(JwtProvider.class, () -> mock(JwtProvider.class))
            .withBean(RefreshTokenGenerator.class, () -> mock(RefreshTokenGenerator.class));

    @Nested
    @DisplayName("테스트 로그인 빈을 띄울 때")
    class Activation {

        @Test
        @DisplayName("dev 면 설정과 서비스와 컨트롤러가 뜬다")
        void loadsBeansOnDev() {
            runner.withInitializer(context -> context.getEnvironment().setActiveProfiles("dev"))
                    .withPropertyValues("fitset.test-login.provider-user-id=seed-00", "fitset.test-login.key=test-key")
                    .run(context -> assertThat(context)
                            .hasNotFailed()
                            .hasSingleBean(TestLoginProperties.class)
                            .hasSingleBean(TestLoginService.class)
                            .hasSingleBean(TestLoginController.class));
        }

        @Test
        @DisplayName("dev 가 아니면 아무것도 뜨지 않는다")
        void loadsNothingWhenNotDev() {
            runner.withInitializer(context -> context.getEnvironment().setActiveProfiles("prod"))
                    .withPropertyValues("fitset.test-login.provider-user-id=seed-00", "fitset.test-login.key=test-key")
                    .run(context -> assertThat(context)
                            .hasNotFailed()
                            .doesNotHaveBean(TestLoginProperties.class)
                            .doesNotHaveBean(TestLoginService.class)
                            .doesNotHaveBean(TestLoginController.class));
        }

        @Test
        @DisplayName("dev 인데 키가 비면 기동을 막는다")
        void failsOnDevWithoutKey() {
            runner.withInitializer(context -> context.getEnvironment().setActiveProfiles("dev"))
                    .withPropertyValues("fitset.test-login.provider-user-id=seed-00")
                    .run(context -> assertThat(context)
                            .hasFailed()
                            .getFailure()
                            .hasRootCauseInstanceOf(FitsetInitializationException.class));
        }

        @Test
        @DisplayName("dev 인데 테스트 계정이 비면 기동을 막는다")
        void failsOnDevWithoutAccount() {
            runner.withInitializer(context -> context.getEnvironment().setActiveProfiles("dev"))
                    .run(context -> assertThat(context)
                            .hasFailed()
                            .getFailure()
                            .hasRootCauseInstanceOf(FitsetInitializationException.class));
        }
    }
}
