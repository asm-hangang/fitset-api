package com.fitset.core.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.app.domain.AppConfig;
import com.fitset.core.app.repository.AppConfigRepository;
import com.fitset.core.auth.domain.ConsentType;
import com.fitset.core.auth.domain.UserConsent;
import com.fitset.core.auth.domain.UserConsents;
import com.fitset.core.auth.dto.ConsentResponse;
import com.fitset.core.auth.repository.UserConsentRepository;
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
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("동의 서비스")
class ConsentServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    UserConsentRepository userConsentRepository;

    @Mock
    AppConfigRepository appConfigRepository;

    @InjectMocks
    ConsentService consentService;

    @BeforeEach
    void setUp() {
        given(appConfigRepository.getCurrent()).willReturn(AppConfig.initial());
    }

    @Nested
    @DisplayName("동의 현황을 조회할 때")
    class GetConsents {

        @Test
        @DisplayName("기록이 없는 항목은 거짓이다")
        void falseWhenNoRecord() {
            given(userConsentRepository.findLatestByUserId(USER_ID))
                    .willReturn(new UserConsents(
                            List.of(new UserConsent(USER_ID, ConsentType.TERMS, true, ConsentFixture.VERSION))));

            ConsentResponse response = consentService.getConsents(USER_ID);

            assertThat(response.terms()).isTrue();
            assertThat(response.ageOver14()).isFalse();
            assertThat(response.sensitiveHealth()).isFalse();
            assertThat(response.analytics()).isFalse();
        }

        @Test
        @DisplayName("현재 버전과 재동의 필요 여부를 그대로 담는다")
        void containsCurrentVersionAndConsentRequired() {
            given(userConsentRepository.findLatestByUserId(USER_ID)).willReturn(new UserConsents(List.of()));

            ConsentResponse response = consentService.getConsents(USER_ID);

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
            assertThatThrownBy(() -> consentService.updateConsents(USER_ID, ConsentFixture.allAgreed("2026-01-01")))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_VERSION_OUTDATED);

            verify(userConsentRepository, never()).saveAll(any());
        }

        @Test
        @DisplayName("필수 항목을 거부하면 CONSENT_REQUIRED 예외가 발생한다")
        void consentRequiredWhenRequiredDeclined() {
            assertThatThrownBy(() -> consentService.updateConsents(USER_ID, ConsentFixture.withoutSensitiveHealth()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_REQUIRED);

            verify(userConsentRepository, never()).saveAll(any());
        }

        @Test
        @DisplayName("동의 기록이 없으면 네 항목을 모두 남긴다")
        void savesAllFourWhenNoRecord() {
            given(userConsentRepository.findLatestByUserId(USER_ID)).willReturn(new UserConsents(List.of()));

            consentService.updateConsents(USER_ID, ConsentFixture.requiredOnly());

            assertThat(saved())
                    .extracting(UserConsent::getType, UserConsent::isAgreed, UserConsent::getVersion)
                    .containsExactly(
                            tuple(ConsentType.AGE_OVER_14, true, ConsentFixture.VERSION),
                            tuple(ConsentType.TERMS, true, ConsentFixture.VERSION),
                            tuple(ConsentType.SENSITIVE_HEALTH, true, ConsentFixture.VERSION),
                            tuple(ConsentType.ANALYTICS, false, ConsentFixture.VERSION));
        }

        @Test
        @DisplayName("바뀐 항목만 이력에 더한다")
        void appendsOnlyChanged() {
            given(userConsentRepository.findLatestByUserId(USER_ID))
                    .willReturn(new UserConsents(ConsentFixture.consents(USER_ID, ConsentFixture.allAgreed())));

            consentService.updateConsents(USER_ID, ConsentFixture.requiredOnly());

            assertThat(saved())
                    .extracting(UserConsent::getType, UserConsent::isAgreed)
                    .containsExactly(tuple(ConsentType.ANALYTICS, false));
        }

        @Test
        @DisplayName("버전이 올라가면 값이 같아도 모두 다시 남긴다")
        void savesAllAgainWhenVersionBumped() {
            given(userConsentRepository.findLatestByUserId(USER_ID))
                    .willReturn(
                            new UserConsents(ConsentFixture.consents(USER_ID, ConsentFixture.allAgreed("2026-01-01"))));

            consentService.updateConsents(USER_ID, ConsentFixture.allAgreed());

            assertThat(saved()).hasSize(4).allSatisfy(consent -> assertThat(consent.getVersion())
                    .isEqualTo(ConsentFixture.VERSION));
        }

        @SuppressWarnings("unchecked")
        private List<UserConsent> saved() {
            ArgumentCaptor<Iterable<UserConsent>> captor = ArgumentCaptor.forClass(Iterable.class);
            verify(userConsentRepository).saveAll(captor.capture());

            return (List<UserConsent>) captor.getValue();
        }
    }
}
