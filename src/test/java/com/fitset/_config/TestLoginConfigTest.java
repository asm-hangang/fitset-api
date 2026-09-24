package com.fitset._config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.fitset._common.exception.custom.FitsetInitializationException;
import com.fitset.auth.component.AuthTokenManager;
import com.fitset.auth.controller.TestLoginController;
import com.fitset.auth.domain.TestLoginProperties;
import com.fitset.auth.repository.UserRepository;
import com.fitset.auth.service.TestLoginService;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class TestLoginConfigTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ConfigurationPropertiesAutoConfiguration.class))
            .withUserConfiguration(TestLoginConfig.class, TestLoginService.class, TestLoginController.class)
            .withBean(UserRepository.class, () -> mock(UserRepository.class))
            .withBean(AuthTokenManager.class, () -> mock(AuthTokenManager.class));

    @Nested
    class 테스트_로그인은_dev_프로필에서만_뜬다 {

        @Test
        void dev_면_설정과_서비스와_컨트롤러가_뜬다() {
            runner.withInitializer(context -> context.getEnvironment().setActiveProfiles("dev"))
                    .withPropertyValues("fitset.test-login.provider-user-id=seed-00")
                    .run(context -> assertThat(context).hasNotFailed()
                            .hasSingleBean(TestLoginProperties.class)
                            .hasSingleBean(TestLoginService.class)
                            .hasSingleBean(TestLoginController.class));
        }

        @Test
        void dev_가_아니면_아무것도_뜨지_않는다() {
            runner.withInitializer(context -> context.getEnvironment().setActiveProfiles("prod"))
                    .withPropertyValues("fitset.test-login.provider-user-id=seed-00")
                    .run(context -> assertThat(context).hasNotFailed()
                            .doesNotHaveBean(TestLoginProperties.class)
                            .doesNotHaveBean(TestLoginService.class)
                            .doesNotHaveBean(TestLoginController.class));
        }

        @Test
        void dev_인데_테스트_계정이_비면_기동을_막는다() {
            runner.withInitializer(context -> context.getEnvironment().setActiveProfiles("dev"))
                    .run(context -> assertThat(context).hasFailed()
                            .getFailure()
                            .hasRootCauseInstanceOf(FitsetInitializationException.class));
        }
    }
}
