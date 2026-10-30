package com.fitset.admin.appconfig;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.admin.appconfig.dto.AppConfigResponse;
import com.fitset.admin.appconfig.dto.UpdateAppConfigRequest;
import com.fitset.admin.fixture.auth.ConsentFixture;
import com.fitset.core.domain.appconfig.AppConfig;
import com.fitset.core.domain.appconfig.AppConfigRepository;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.util.Optional;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminAppConfigServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) AppConfigRepository appConfigRepository;
    @InjectMocks AdminAppConfigService adminAppConfigService;

    private final UpdateAppConfigRequest request = new UpdateAppConfigRequest(
            "1.2.0", "1.3.0", "https://play.google.com/fitset", "https://apps.apple.com/fitset", "지금 업데이트하세요.",
            "2026-11-01");

    @Nested
    class 관리자는_앱_설정을_조회할_수_있다 {

        @Test
        void 설정_행이_없으면_제한_없는_초기값과_동의_버전을_돌려준다() {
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
        void 설정_행이_있으면_저장된_값과_동의_버전을_돌려준다() {
            // given
            AppConfig config = AppConfig.initial();
            config.update("1.2.0", "1.3.0", "https://play.google.com/fitset", "https://apps.apple.com/fitset",
                    "지금 업데이트하세요.", "2026-11-01");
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
    class 관리자는_앱_설정을_바꿀_수_있다 {

        @Test
        void 설정_행이_없으면_새로_만들어_저장한다() {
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
        void 설정_행이_있으면_그_행을_갱신해_저장한다() {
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
        void 버전_형식이_틀리면_INVALID_REQUEST_예외이고_저장하지_않는다() {
            given(appConfigRepository.findFirstByOrderByIdAsc()).willReturn(Optional.of(AppConfig.initial()));

            assertThatThrownBy(() -> adminAppConfigService.updateAppConfig(new UpdateAppConfigRequest(
                    "1.2", "1.3.0", null, null, "지금 업데이트하세요.", "2026-11-01")))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            verify(appConfigRepository, never()).save(any());
        }
    }
}
