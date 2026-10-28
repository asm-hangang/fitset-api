package com.fitset.core.domain.auth.consent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class UserConsentsTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Nested
    class 가입_동의는_네_항목을_한_번에_받는다 {

        @Test
        void 네_항목을_같은_버전으로_만든다() {
            UserConsents consents = UserConsents.of(USER_ID, "v1", true, true, true, false);

            assertThat(consents.values())
                    .extracting(UserConsent::getType, UserConsent::isAgreed, UserConsent::getVersion)
                    .containsExactly(
                            tuple(ConsentType.AGE_OVER_14, true, "v1"),
                            tuple(ConsentType.TERMS, true, "v1"),
                            tuple(ConsentType.SENSITIVE_HEALTH, true, "v1"),
                            tuple(ConsentType.ANALYTICS, false, "v1"));
        }

        @Test
        void 필수_항목을_하나라도_거부하면_CONSENT_REQUIRED_예외() {
            assertThatThrownBy(() -> UserConsents.of(USER_ID, "v1", true, true, false, true))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_REQUIRED);
        }
    }

    @Nested
    class 지난_동의와_달라진_항목만_골라낸다 {

        @Test
        void 동의_여부가_바뀐_항목만_남는다() {
            UserConsents latest = UserConsents.of(USER_ID, "v1", true, true, true, false);
            UserConsents consents = UserConsents.of(USER_ID, "v1", true, true, true, true);

            assertThat(consents.changedFrom(latest).values())
                    .extracting(UserConsent::getType)
                    .containsExactly(ConsentType.ANALYTICS);
        }

        @Test
        void 버전이_바뀌면_모든_항목이_남는다() {
            UserConsents latest = UserConsents.of(USER_ID, "v1", true, true, true, false);
            UserConsents consents = UserConsents.of(USER_ID, "v2", true, true, true, false);

            assertThat(consents.changedFrom(latest).values()).hasSize(4);
        }

        @Test
        void 지난_동의가_없으면_모든_항목이_남는다() {
            UserConsents consents = UserConsents.of(USER_ID, "v1", true, true, true, false);

            assertThat(consents.changedFrom(new UserConsents(List.of())).values()).hasSize(4);
        }
    }

    @Nested
    class 항목별_동의_여부를_답한다 {

        @Test
        void 동의한_항목은_참_거부한_항목은_거짓() {
            UserConsents consents = UserConsents.of(USER_ID, "v1", true, true, true, false);

            assertThat(consents.isAgreed(ConsentType.TERMS)).isTrue();
            assertThat(consents.isAgreed(ConsentType.ANALYTICS)).isFalse();
        }

        @Test
        void 기록이_없는_항목은_거짓() {
            assertThat(new UserConsents(List.of()).isAgreed(ConsentType.TERMS)).isFalse();
        }
    }

    @Nested
    class 현재_버전으로_동의한_기록이_없으면_다시_동의해야_한다 {

        @Test
        void 현재_버전으로_동의했으면_다시_동의하지_않는다() {
            UserConsents consents = UserConsents.of(USER_ID, "v1", true, true, true, false);

            assertThat(consents.requiresAgreementTo("v1")).isFalse();
        }

        @Test
        void 예전_버전으로만_동의했으면_다시_동의해야_한다() {
            UserConsents consents = UserConsents.of(USER_ID, "v1", true, true, true, false);

            assertThat(consents.requiresAgreementTo("v2")).isTrue();
        }

        @Test
        void 동의_기록이_없으면_다시_동의해야_한다() {
            assertThat(new UserConsents(List.of()).requiresAgreementTo("v1")).isTrue();
        }
    }
}
