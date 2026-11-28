package com.fitset.admin.app.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.admin.app.dto.AppConfigResponse;
import com.fitset.admin.app.dto.UpdateAppConfigRequest;
import com.fitset.core.app.domain.AppConfig;
import com.fitset.core.app.repository.AppConfigRepository;
import com.fitset.fixture.auth.ConsentFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("관리자 앱 설정 서비스")
class AdminAppConfigServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    AppConfigRepository appConfigRepository;

    @InjectMocks
    AdminAppConfigService adminAppConfigService;

    private final UpdateAppConfigRequest request = new UpdateAppConfigRequest(
            "1.2.0",
            "1.3.0",
            "https://play.google.com/fitset",
            "https://apps.apple.com/fitset",
            "지금 업데이트하세요.",
            "2026-11-01");

    @Nested
    @DisplayName("앱 설정을 조회할 때")
    class GetAppConfig {

        @Test
        @DisplayName("설정 행이 없으면 제한 없는 초기값과 동의 버전을 돌려준다")
        void returnsInitialWhenNoRow() {
            given(appConfigRepository.findFirstByOrderByIdAsc()).willReturn(Optional.empty());

            AppConfigResponse response = adminAppConfigService.getAppConfig();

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
            AppConfigResponse response = adminAppConfigService.getAppConfig();

            // then
            assertThat(response.androidMinVersion()).isEqualTo("1.2.0");
            assertThat(response.iosMinVersion()).isEqualTo("1.3.0");
            assertThat(response.androidStoreUrl()).isEqualTo("https://play.google.com/fitset");
            assertThat(response.iosStoreUrl()).isEqualTo("https://apps.apple.com/fitset");
            assertThat(response.updateMessage()).isEqualTo("지금 업데이트하세요.");
            assertThat(response.consentVersion()).isEqualTo("2026-11-01");
        }
    }

    @Nested
    @DisplayName("앱 설정을 바꿀 때")
    class UpdateAppConfig {

        @Test
        @DisplayName("설정 행이 없으면 새로 만들어 저장한다")
        void createsAndSavesWhenNoRow() {
            // given
            given(appConfigRepository.findFirstByOrderByIdAsc()).willReturn(Optional.empty());

            // when
            adminAppConfigService.updateAppConfig(request);

            // then
            ArgumentCaptor<AppConfig> captor = ArgumentCaptor.forClass(AppConfig.class);
            verify(appConfigRepository).save(captor.capture());
            AppConfig saved = captor.getValue();
            assertThat(saved.getAndroidMinVersion()).isEqualTo("1.2.0");
            assertThat(saved.getIosMinVersion()).isEqualTo("1.3.0");
            assertThat(saved.getAndroidStoreUrl()).isEqualTo("https://play.google.com/fitset");
            assertThat(saved.getIosStoreUrl()).isEqualTo("https://apps.apple.com/fitset");
            assertThat(saved.getUpdateMessage()).isEqualTo("지금 업데이트하세요.");
        }

        @Test
        @DisplayName("설정 행이 있으면 그 행을 갱신해 저장한다")
        void updatesExistingRow() {
            // given
            AppConfig existing = AppConfig.initial();
            given(appConfigRepository.findFirstByOrderByIdAsc()).willReturn(Optional.of(existing));

            // when
            adminAppConfigService.updateAppConfig(request);

            // then
            verify(appConfigRepository).save(existing);
            assertThat(existing.getAndroidMinVersion()).isEqualTo("1.2.0");
            assertThat(existing.getIosMinVersion()).isEqualTo("1.3.0");
            assertThat(existing.getUpdateMessage()).isEqualTo("지금 업데이트하세요.");
        }

        @Test
        @DisplayName("버전 형식이 틀리면 INVALID_REQUEST 예외가 발생하고 저장하지 않는다")
        void invalidRequestAndNotSavedWhenBadVersionFormat() {
            given(appConfigRepository.findFirstByOrderByIdAsc()).willReturn(Optional.of(AppConfig.initial()));

            assertThatThrownBy(() -> adminAppConfigService.updateAppConfig(
                            new UpdateAppConfigRequest("1.2", "1.3.0", null, null, "지금 업데이트하세요.", "2026-11-01")))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            verify(appConfigRepository, never()).save(any());
        }
    }
}
