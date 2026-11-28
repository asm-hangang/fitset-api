package com.fitset.core.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("사용자 동의 묶음")
class UserConsentsTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Nested
    @DisplayName("가입 동의를 만들 때")
    class Of {

        @Test
        @DisplayName("네 항목을 같은 버전으로 만든다")
        void createsFourWithSameVersion() {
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
        @DisplayName("필수 항목을 하나라도 거부하면 CONSENT_REQUIRED 예외가 발생한다")
        void consentRequiredWhenAnyRequiredDeclined() {
            assertThatThrownBy(() -> UserConsents.of(USER_ID, "v1", true, true, false, true))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_REQUIRED);
        }
    }

    @Nested
    @DisplayName("지난 동의와 견줄 때")
    class ChangedFrom {

        @Test
        @DisplayName("동의 여부가 바뀐 항목만 남는다")
        void keepsOnlyChangedAgreement() {
            UserConsents latest = UserConsents.of(USER_ID, "v1", true, true, true, false);
            UserConsents consents = UserConsents.of(USER_ID, "v1", true, true, true, true);

            assertThat(consents.changedFrom(latest).values())
                    .extracting(UserConsent::getType)
                    .containsExactly(ConsentType.ANALYTICS);
        }

        @Test
        @DisplayName("버전이 바뀌면 모든 항목이 남는다")
        void keepsAllWhenVersionChanged() {
            UserConsents latest = UserConsents.of(USER_ID, "v1", true, true, true, false);
            UserConsents consents = UserConsents.of(USER_ID, "v2", true, true, true, false);

            assertThat(consents.changedFrom(latest).values()).hasSize(4);
        }

        @Test
        @DisplayName("지난 동의가 없으면 모든 항목이 남는다")
        void keepsAllWhenNoPrevious() {
            UserConsents consents = UserConsents.of(USER_ID, "v1", true, true, true, false);

            assertThat(consents.changedFrom(new UserConsents(List.of())).values())
                    .hasSize(4);
        }
    }

    @Nested
    @DisplayName("항목별 동의 여부를 물을 때")
    class IsAgreed {

        @Test
        @DisplayName("동의한 항목은 참, 거부한 항목은 거짓이다")
        void trueWhenAgreedFalseWhenDeclined() {
            UserConsents consents = UserConsents.of(USER_ID, "v1", true, true, true, false);

            assertThat(consents.isAgreed(ConsentType.TERMS)).isTrue();
            assertThat(consents.isAgreed(ConsentType.ANALYTICS)).isFalse();
        }

        @Test
        @DisplayName("기록이 없는 항목은 거짓이다")
        void falseWhenNoRecord() {
            assertThat(new UserConsents(List.of()).isAgreed(ConsentType.TERMS)).isFalse();
        }
    }

    @Nested
    @DisplayName("재동의 필요 여부를 물을 때")
    class RequiresAgreementTo {

        @Test
        @DisplayName("현재 버전으로 동의했으면 다시 동의하지 않는다")
        void notRequiredWhenAgreedToCurrent() {
            UserConsents consents = UserConsents.of(USER_ID, "v1", true, true, true, false);

            assertThat(consents.requiresAgreementTo("v1")).isFalse();
        }

        @Test
        @DisplayName("예전 버전으로만 동의했으면 다시 동의해야 한다")
        void requiredWhenAgreedToOldOnly() {
            UserConsents consents = UserConsents.of(USER_ID, "v1", true, true, true, false);

            assertThat(consents.requiresAgreementTo("v2")).isTrue();
        }

        @Test
        @DisplayName("동의 기록이 없으면 다시 동의해야 한다")
        void requiredWhenNoRecord() {
            assertThat(new UserConsents(List.of()).requiresAgreementTo("v1")).isTrue();
        }
    }
}
