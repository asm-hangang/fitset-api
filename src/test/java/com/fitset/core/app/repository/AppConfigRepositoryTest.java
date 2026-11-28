package com.fitset.core.app.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.support.RepositoryTestSupport;
import com.fitset.fixture.app.AppConfigFixture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("앱 설정 리포지토리")
class AppConfigRepositoryTest extends RepositoryTestSupport {

    @Nested
    @DisplayName("현재 설정을 조회할 때")
    class GetCurrent {

        @Test
        @DisplayName("여러 행이 있어도 처음 만든 행을 고른다")
        void picksFirstCreatedRow() {
            appConfigRepository.save(AppConfigFixture.config("1.0.0", "1.0.0"));
            appConfigRepository.save(AppConfigFixture.config("2.0.0", "2.0.0"));

            assertThat(appConfigRepository.getCurrent().getAndroidMinVersion()).isEqualTo("1.0.0");
        }
    }
}
