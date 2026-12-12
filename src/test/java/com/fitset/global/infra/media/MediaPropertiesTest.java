package com.fitset.global.infra.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.global.exception.FitsetInitializationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

@DisplayName("미디어 설정값")
class MediaPropertiesTest {

    @Nested
    @DisplayName("base-url 과 bucket 을 검증할 때")
    class Validation {

        @Test
        @DisplayName("base-url 이 없으면 예외가 발생한다")
        void throwsWhenBaseUrlMissing() {
            assertThatThrownBy(() -> new MediaProperties(null, "media-test"))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("미디어 base-url·bucket 이 입력되지 않았습니다");
        }

        @Test
        @DisplayName("base-url 이 공백이면 예외가 발생한다")
        void throwsWhenBaseUrlBlank() {
            assertThatThrownBy(() -> new MediaProperties(" ", "media-test"))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("미디어 base-url·bucket 이 입력되지 않았습니다");
        }

        @Test
        @DisplayName("bucket 이 없으면 예외가 발생한다")
        void throwsWhenBucketMissing() {
            assertThatThrownBy(() -> new MediaProperties("https://cdn.test", null))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("미디어 base-url·bucket 이 입력되지 않았습니다");
        }
    }

    @Nested
    @DisplayName("전체 url 을 만들 때")
    class Url {

        @Test
        @DisplayName("base-url 뒤에 키를 이어 붙인다")
        void appendsKeyToBaseUrl() {
            MediaProperties properties = new MediaProperties("https://cdn.test", "media-test");

            assertThat(properties.url("muscle/chest.png")).isEqualTo("https://cdn.test/muscle/chest.png");
        }
    }

    @Nested
    @DisplayName("스프링 컨텍스트를 띄울 때")
    @Tag("integration")
    class ContextStartup {

        @Test
        @DisplayName("base-url 이 비면 컨텍스트가 뜨지 않는다")
        void failsContextWhenBaseUrlBlank() {
            new ApplicationContextRunner()
                    .withConfiguration(AutoConfigurations.of(ConfigurationPropertiesAutoConfiguration.class))
                    .withUserConfiguration(MediaPropertiesConfig.class)
                    .withPropertyValues("fitset.media.base-url=", "fitset.media.bucket=media-test")
                    .run(context -> assertThat(context)
                            .hasFailed()
                            .getFailure()
                            .hasRootCauseInstanceOf(FitsetInitializationException.class)
                            .hasRootCauseMessage("미디어 base-url·bucket 이 입력되지 않았습니다"));
        }

        @Test
        @DisplayName("base-url 이 있으면 컨텍스트가 뜬다")
        void loadsContextWithBaseUrl() {
            new ApplicationContextRunner()
                    .withConfiguration(AutoConfigurations.of(ConfigurationPropertiesAutoConfiguration.class))
                    .withUserConfiguration(MediaPropertiesConfig.class)
                    .withPropertyValues("fitset.media.base-url=https://cdn.test", "fitset.media.bucket=media-test")
                    .run(context -> assertThat(context)
                            .hasNotFailed()
                            .getBean(MediaProperties.class)
                            .extracting(MediaProperties::baseUrl)
                            .isEqualTo("https://cdn.test"));
        }
    }

    @EnableConfigurationProperties(MediaProperties.class)
    static class MediaPropertiesConfig {}
}
