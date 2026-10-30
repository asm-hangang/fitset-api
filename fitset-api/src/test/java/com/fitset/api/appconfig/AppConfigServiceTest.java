package com.fitset.api.appconfig;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fitset.api.appconfig.dto.AppConfigResponse;
import com.fitset.api.fixture.auth.ConsentFixture;
import com.fitset.core.domain.appconfig.AppConfig;
import com.fitset.core.domain.appconfig.AppConfigRepository;
import java.util.Optional;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AppConfigServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) AppConfigRepository appConfigRepository;
    @InjectMocks AppConfigService appConfigService;

    @Nested
    class 앱은_설정을_조회할_수_있다 {

        @Test
        void 설정_행이_없으면_제한_없는_초기값과_동의_버전을_돌려준다() {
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
        void 설정_행이_있으면_저장된_값과_동의_버전을_돌려준다() {
            // given
            AppConfig config = AppConfig.initial();
            config.update("1.2.0", "1.3.0", "https://play.google.com/fitset", "https://apps.apple.com/fitset",
                    "지금 업데이트하세요.", "2026-11-01");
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
