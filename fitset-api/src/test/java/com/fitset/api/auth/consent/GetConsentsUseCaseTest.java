package com.fitset.api.auth.consent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fitset.api.fixture.auth.ConsentFixture;
import com.fitset.core.domain.appconfig.AppConfigRepository;
import com.fitset.core.domain.auth.consent.ConsentType;
import com.fitset.core.domain.auth.consent.UserConsent;
import com.fitset.core.domain.auth.consent.UserConsentRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetConsentsUseCaseTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    AppConfigRepository appConfigRepository;

    @Mock
    UserConsentRepository userConsentRepository;

    GetConsentsUseCase getConsentsUseCase;

    @BeforeEach
    void setUp() {
        getConsentsUseCase = new GetConsentsUseCase(appConfigRepository, userConsentRepository);
    }

    @Nested
    class 항목별_최신_동의로_현재_상태를_조립한다 {

        @Test
        void 기록이_없는_항목은_거짓이다() {
            // given
            given(userConsentRepository.findLatestByUserId(USER_ID))
                    .willReturn(List.of(new UserConsent(USER_ID, ConsentType.TERMS, true, ConsentFixture.VERSION)));

            // when
            GetConsentsUseCase.Output response = getConsentsUseCase.execute(new GetConsentsUseCase.Input(USER_ID));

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
            GetConsentsUseCase.Output response = getConsentsUseCase.execute(new GetConsentsUseCase.Input(USER_ID));

            // then
            assertThat(response.version()).isEqualTo(ConsentFixture.VERSION);
            assertThat(response.consentRequired()).isTrue();
        }
    }
}
