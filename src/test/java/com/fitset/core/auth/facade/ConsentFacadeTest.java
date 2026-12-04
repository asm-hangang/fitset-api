package com.fitset.core.auth.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.app.domain.AppConfig;
import com.fitset.core.app.service.AppConfigService;
import com.fitset.core.auth.domain.ConsentType;
import com.fitset.core.auth.domain.UserConsent;
import com.fitset.core.auth.domain.UserConsents;
import com.fitset.core.auth.dto.ConsentRequest;
import com.fitset.core.auth.dto.ConsentResponse;
import com.fitset.core.auth.service.ConsentService;
import com.fitset.fixture.auth.ConsentFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("동의 파사드")
class ConsentFacadeTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    ConsentService consentService;

    @Mock
    AppConfigService appConfigService;

    @InjectMocks
    ConsentFacade consentFacade;

    @BeforeEach
    void setUp() {
        given(appConfigService.getCurrentConfig()).willReturn(AppConfig.initial());
    }

    @Nested
    @DisplayName("동의 현황을 조회할 때")
    class GetConsents {

        @Test
        @DisplayName("기록이 없는 항목은 거짓이다")
        void falseWhenNoRecord() {
            given(consentService.getLatestConsents(USER_ID))
                    .willReturn(new UserConsents(
                            List.of(new UserConsent(USER_ID, ConsentType.TERMS, true, ConsentFixture.VERSION))));

            ConsentResponse response = consentFacade.getConsents(USER_ID);

            assertThat(response.terms()).isTrue();
            assertThat(response.ageOver14()).isFalse();
            assertThat(response.sensitiveHealth()).isFalse();
            assertThat(response.analytics()).isFalse();
        }

        @Test
        @DisplayName("현재 버전과 재동의 필요 여부를 그대로 담는다")
        void containsCurrentVersionAndConsentRequired() {
            given(consentService.getLatestConsents(USER_ID)).willReturn(new UserConsents(List.of()));

            ConsentResponse response = consentFacade.getConsents(USER_ID);

            assertThat(response.version()).isEqualTo(ConsentFixture.VERSION);
            assertThat(response.consentRequired()).isTrue();
        }
    }

    @Nested
    @DisplayName("동의를 갱신할 때")
    class UpdateConsents {

        @Test
        @DisplayName("버전이 현재와 다르면 CONSENT_VERSION_OUTDATED 예외가 발생하고 저장하지 않는다")
        void consentVersionOutdatedWhenDifferent() {
            assertThatThrownBy(() -> consentFacade.updateConsents(USER_ID, ConsentFixture.allAgreed("2026-01-01")))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_VERSION_OUTDATED);

            verify(consentService, never()).updateConsents(any(), any());
        }

        @Test
        @DisplayName("버전이 맞으면 동의 서비스에 갱신을 위임한다")
        void delegatesWhenVersionMatches() {
            ConsentRequest request = ConsentFixture.allAgreed();

            consentFacade.updateConsents(USER_ID, request);

            verify(consentService).updateConsents(USER_ID, request);
        }
    }
}
