package com.fitset.api.auth.consent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.auth.ConsentFixture;
import com.fitset.core.domain.appconfig.AppConfigRepository;
import com.fitset.core.domain.auth.consent.ConsentType;
import com.fitset.core.domain.auth.consent.UserConsent;
import com.fitset.core.domain.auth.consent.UserConsentRepository;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UpdateConsentsUseCaseTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    AppConfigRepository appConfigRepository;

    @Mock
    UserConsentRepository userConsentRepository;

    UpdateConsentsUseCase updateConsentsUseCase;

    @BeforeEach
    void setUp() {
        updateConsentsUseCase =
                new UpdateConsentsUseCase(appConfigRepository, userConsentRepository);
    }

    @Nested
    class 사용자는_현재_버전의_동의_화면에_동의할_수_있다 {

        @Test
        void 버전이_현재와_다르면_CONSENT_VERSION_OUTDATED_예외() {
            UpdateConsentsUseCase.Input input = ConsentFixture.allAgreed("2026-01-01").toInput(USER_ID);

            assertThatThrownBy(() -> updateConsentsUseCase.execute(input))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_VERSION_OUTDATED);

            verify(userConsentRepository, never()).saveAll(any());
        }

        @Test
        void 필수_항목을_거부하면_CONSENT_REQUIRED_예외() {
            UpdateConsentsUseCase.Input input = ConsentFixture.withoutSensitiveHealth().toInput(USER_ID);

            assertThatThrownBy(() -> updateConsentsUseCase.execute(input))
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
            updateConsentsUseCase.execute(ConsentFixture.requiredOnly().toInput(USER_ID));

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
            updateConsentsUseCase.execute(ConsentFixture.requiredOnly().toInput(USER_ID));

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
            updateConsentsUseCase.execute(ConsentFixture.allAgreed().toInput(USER_ID));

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
