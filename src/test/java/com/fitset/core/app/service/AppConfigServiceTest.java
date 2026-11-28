package com.fitset.core.app.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fitset.core.app.domain.AppConfig;
import com.fitset.core.app.dto.AppConfigResponse;
import com.fitset.core.app.repository.AppConfigRepository;
import com.fitset.fixture.auth.ConsentFixture;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("앱 설정 서비스")
class AppConfigServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    AppConfigRepository appConfigRepository;

    @InjectMocks
    AppConfigService appConfigService;

    @Nested
    @DisplayName("앱 설정을 조회할 때")
    class GetAppConfig {

        @Test
        @DisplayName("설정 행이 없으면 제한 없는 초기값과 동의 버전을 돌려준다")
        void returnsInitialWhenNoRow() {
            given(appConfigRepository.findFirstByOrderByIdAsc()).willReturn(Optional.empty());

            AppConfigResponse response = appConfigService.getAppConfig();

            assertThat(response.androidMinVersion()).isEqualTo("0.0.0");
            assertThat(response.iosMinVersion()).isEqualTo("0.0.0");
            assertThat(response.androidStoreUrl()).isNull();
            assertThat(response.iosStoreUrl()).isNull();
            assertThat(response.updateMessage()).isEqualTo("새 버전으로 업데이트해 주세요.");
            assertThat(response.consentVersion()).isEqualTo(ConsentFixture.VERSION);
        }

        @Test
        @DisplayName("설정 행이 있으면 저장된 값과 동의 버전을 돌려준다")
        void returnsSavedValuesWhenRowExists() {
            // given
            AppConfig config = AppConfig.initial();
            config.update(
                    "1.2.0",
                    "1.3.0",
                    "https://play.google.com/fitset",
                    "https://apps.apple.com/fitset",
                    "지금 업데이트하세요.",
                    "2026-11-01");
            given(appConfigRepository.findFirstByOrderByIdAsc()).willReturn(Optional.of(config));

            // when
            AppConfigResponse response = appConfigService.getAppConfig();

            // then
            assertThat(response.androidMinVersion()).isEqualTo("1.2.0");
            assertThat(response.iosMinVersion()).isEqualTo("1.3.0");
            assertThat(response.androidStoreUrl()).isEqualTo("https://play.google.com/fitset");
            assertThat(response.iosStoreUrl()).isEqualTo("https://apps.apple.com/fitset");
            assertThat(response.updateMessage()).isEqualTo("지금 업데이트하세요.");
            assertThat(response.consentVersion()).isEqualTo("2026-11-01");
        }
    }
}
