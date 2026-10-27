package com.fitset.api.auth.usecase;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.auth.ConsentType;
import com.fitset.core.domain.auth.UserConsent;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class GetConsentsUseCaseTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Nested
    class 항목별_최신_동의로_현재_상태를_조립한다 {

        @Test
        void 기록이_없는_항목은_거짓이다() {
            // given
            List<UserConsent> latest = List.of(new UserConsent(USER_ID, ConsentType.TERMS, true, "v1"));

            // when
            GetConsentsUseCase.Output response = GetConsentsUseCase.Output.of("v1", false, latest);

            // then
            assertThat(response.terms()).isTrue();
            assertThat(response.ageOver14()).isFalse();
            assertThat(response.sensitiveHealth()).isFalse();
            assertThat(response.analytics()).isFalse();
        }

        @Test
        void 현재_버전과_재동의_필요_여부를_그대로_담는다() {
            // when
            GetConsentsUseCase.Output response = GetConsentsUseCase.Output.of("v2", true, List.of());

            // then
            assertThat(response.version()).isEqualTo("v2");
            assertThat(response.consentRequired()).isTrue();
        }
    }
}
