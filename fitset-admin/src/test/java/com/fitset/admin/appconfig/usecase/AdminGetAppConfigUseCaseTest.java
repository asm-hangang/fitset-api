package com.fitset.admin.appconfig.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fitset.admin.fixture.auth.ConsentFixture;
import com.fitset.core.domain.appconfig.AppConfig;
import com.fitset.core.domain.appconfig.repository.AppConfigRepository;
import com.fitset.core.infra.consent.ConsentProperties;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminGetAppConfigUseCaseTest {

    @Mock AppConfigRepository appConfigRepository;

    AdminGetAppConfigUseCase adminGetAppConfigUseCase;

    @BeforeEach
    void setUp() {
        adminGetAppConfigUseCase = new AdminGetAppConfigUseCase(appConfigRepository, new ConsentProperties(ConsentFixture.VERSION));
    }

    @Nested
    class 앱은_설정을_조회할_수_있다 {

        @Test
        void 설정_행이_없으면_제한_없는_초기값과_동의_버전을_돌려준다() {
            given(appConfigRepository.findFirstByOrderByIdAsc()).willReturn(Optional.empty());

            AdminGetAppConfigUseCase.Output output = adminGetAppConfigUseCase.execute();

            assertThat(output.androidMinVersion()).isEqualTo("0.0.0");
            assertThat(output.iosMinVersion()).isEqualTo("0.0.0");
            assertThat(output.androidStoreUrl()).isNull();
            assertThat(output.iosStoreUrl()).isNull();
            assertThat(output.updateMessage()).isEqualTo("새 버전으로 업데이트해 주세요.");
            assertThat(output.consentVersion()).isEqualTo(ConsentFixture.VERSION);
        }

        @Test
        void 설정_행이_있으면_저장된_값과_동의_버전을_돌려준다() {
            // given
            AppConfig config = AppConfig.initial();
            config.update("1.2.0", "1.3.0", "https://play.google.com/fitset", "https://apps.apple.com/fitset",
                    "지금 업데이트하세요.");
            given(appConfigRepository.findFirstByOrderByIdAsc()).willReturn(Optional.of(config));

            // when
            AdminGetAppConfigUseCase.Output output = adminGetAppConfigUseCase.execute();

            // then
            assertThat(output.androidMinVersion()).isEqualTo("1.2.0");
            assertThat(output.iosMinVersion()).isEqualTo("1.3.0");
            assertThat(output.androidStoreUrl()).isEqualTo("https://play.google.com/fitset");
            assertThat(output.iosStoreUrl()).isEqualTo("https://apps.apple.com/fitset");
            assertThat(output.updateMessage()).isEqualTo("지금 업데이트하세요.");
            assertThat(output.consentVersion()).isEqualTo(ConsentFixture.VERSION);
        }
    }
}
