package com.fitset.core.domain.exercise;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetInitializationException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class MediaPropertiesTest {

    @Nested
    class 미디어_base_url_이나_bucket_이_비면_기동을_막는다 {

        @Test
        void base_url_이_없으면_예외() {
            assertThatThrownBy(() -> new MediaProperties(null, "media-test"))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("미디어 base-url·bucket 이 입력되지 않았습니다");
        }

        @Test
        void base_url_이_공백이면_예외() {
            assertThatThrownBy(() -> new MediaProperties(" ", "media-test"))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("미디어 base-url·bucket 이 입력되지 않았습니다");
        }

        @Test
        void bucket_이_없으면_예외() {
            assertThatThrownBy(() -> new MediaProperties("https://cdn.test", null))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("미디어 base-url·bucket 이 입력되지 않았습니다");
        }
    }

    @Nested
    class 키를_붙여_전체_url_을_만든다 {

        @Test
        void base_url_뒤에_키를_이어_붙인다() {
            MediaProperties properties = new MediaProperties("https://cdn.test", "media-test");

            assertThat(properties.url("muscle/chest.png")).isEqualTo("https://cdn.test/muscle/chest.png");
        }
    }

    @Nested
    class 설정이_비면_스프링_기동_자체가_실패한다 {

        @Test
        void base_url_이_비면_컨텍스트가_뜨지_않는다() {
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
        void base_url_이_있으면_컨텍스트가_뜬다() {
            new ApplicationContextRunner()
                    .withConfiguration(AutoConfigurations.of(ConfigurationPropertiesAutoConfiguration.class))
                    .withUserConfiguration(MediaPropertiesConfig.class)
                    .withPropertyValues("fitset.media.base-url=https://cdn.test", "fitset.media.bucket=media-test")
                    .run(context -> assertThat(context).hasNotFailed()
                            .getBean(MediaProperties.class)
                            .extracting(MediaProperties::baseUrl)
                            .isEqualTo("https://cdn.test"));
        }
    }

    @EnableConfigurationProperties(MediaProperties.class)
    static class MediaPropertiesConfig {
    }
}
