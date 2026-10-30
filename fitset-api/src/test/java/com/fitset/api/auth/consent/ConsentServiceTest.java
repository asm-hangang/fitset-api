package com.fitset.api.auth.consent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.auth.consent.dto.ConsentResponse;
import com.fitset.api.fixture.auth.ConsentFixture;
import com.fitset.core.domain.appconfig.AppConfigRepository;
import com.fitset.core.domain.auth.consent.ConsentType;
import com.fitset.core.domain.auth.consent.UserConsent;
import com.fitset.core.domain.auth.consent.UserConsentRepository;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ConsentServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock(answer = Answers.CALLS_REAL_METHODS) AppConfigRepository appConfigRepository;
    @Mock UserConsentRepository userConsentRepository;
    @InjectMocks ConsentService consentService;

    @Nested
    class 항목별_최신_동의로_현재_상태를_조립한다 {

        @Test
        void 기록이_없는_항목은_거짓이다() {
            // given
            given(userConsentRepository.findLatestByUserId(USER_ID))
                    .willReturn(List.of(new UserConsent(USER_ID, ConsentType.TERMS, true, ConsentFixture.VERSION)));

            // when
            ConsentResponse response = consentService.getConsents(USER_ID);

            // then
            assertThat(response.terms()).isTrue();
            assertThat(response.ageOver14()).isFalse();
            assertThat(response.sensitiveHealth()).isFalse();
            assertThat(response.analytics()).isFalse();
        }

        @Test
        void 현재_버전과_재동의_필요_여부를_그대로_담는다() {
            // given
            given(userConsentRepository.findLatestByUserId(USER_ID)).willReturn(List.of());

            // when
            ConsentResponse response = consentService.getConsents(USER_ID);

            // then
            assertThat(response.version()).isEqualTo(ConsentFixture.VERSION);
            assertThat(response.consentRequired()).isTrue();
        }
    }

    @Nested
    class 사용자는_현재_버전의_동의_화면에_동의할_수_있다 {

        @Test
        void 버전이_현재와_다르면_CONSENT_VERSION_OUTDATED_예외() {
            assertThatThrownBy(() -> consentService.updateConsents(USER_ID, ConsentFixture.allAgreed("2026-01-01")))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_VERSION_OUTDATED);

            verify(userConsentRepository, never()).saveAll(any());
        }

        @Test
        void 필수_항목을_거부하면_CONSENT_REQUIRED_예외() {
            assertThatThrownBy(() -> consentService.updateConsents(USER_ID, ConsentFixture.withoutSensitiveHealth()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_REQUIRED);

            verify(userConsentRepository, never()).saveAll(any());
        }

        @Test
        void 동의_기록이_없으면_네_항목을_모두_남긴다() {
            // given
            given(userConsentRepository.findLatestByUserId(USER_ID)).willReturn(List.of());

            // when
            consentService.updateConsents(USER_ID, ConsentFixture.requiredOnly());

            // then
            assertThat(saved()).extracting(UserConsent::getType, UserConsent::isAgreed, UserConsent::getVersion)
                    .containsExactly(
                            tuple(ConsentType.AGE_OVER_14, true, ConsentFixture.VERSION),
                            tuple(ConsentType.TERMS, true, ConsentFixture.VERSION),
                            tuple(ConsentType.SENSITIVE_HEALTH, true, ConsentFixture.VERSION),
                            tuple(ConsentType.ANALYTICS, false, ConsentFixture.VERSION));
        }

        @Test
        void 바뀐_항목만_이력에_더한다() {
            // given — 같은 버전에서 선택 항목만 끈다
            given(userConsentRepository.findLatestByUserId(USER_ID))
                    .willReturn(ConsentFixture.consents(USER_ID, ConsentFixture.allAgreed()));

            // when
            consentService.updateConsents(USER_ID, ConsentFixture.requiredOnly());

            // then
            assertThat(saved()).extracting(UserConsent::getType, UserConsent::isAgreed)
                    .containsExactly(tuple(ConsentType.ANALYTICS, false));
        }

        @Test
        void 버전이_올라가면_값이_같아도_모두_다시_남긴다() {
            // given
            given(userConsentRepository.findLatestByUserId(USER_ID))
                    .willReturn(ConsentFixture.consents(USER_ID, ConsentFixture.allAgreed("2026-01-01")));

            // when
            consentService.updateConsents(USER_ID, ConsentFixture.allAgreed());

            // then
            assertThat(saved()).hasSize(4)
                    .allSatisfy(consent -> assertThat(consent.getVersion()).isEqualTo(ConsentFixture.VERSION));
        }

        @SuppressWarnings("unchecked")
        private List<UserConsent> saved() {
            ArgumentCaptor<Iterable<UserConsent>> captor = ArgumentCaptor.forClass(Iterable.class);
            verify(userConsentRepository).saveAll(captor.capture());

            return (List<UserConsent>) captor.getValue();
        }
    }
}
