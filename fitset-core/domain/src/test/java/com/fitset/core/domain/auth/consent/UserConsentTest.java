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

class UserConsentTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Nested
    class 필수_항목은_거부할_수_없다 {

        @Test
        void 필수_항목을_거부하면_declinesRequired_가_참() {
            assertThat(new UserConsent(USER_ID, ConsentType.TERMS, false, "v1").declinesRequired()).isTrue();
        }

        @Test
        void 필수_항목에_동의하면_거짓() {
            assertThat(new UserConsent(USER_ID, ConsentType.TERMS, true, "v1").declinesRequired()).isFalse();
        }

        @Test
        void 선택_항목은_거부해도_거짓() {
            assertThat(new UserConsent(USER_ID, ConsentType.ANALYTICS, false, "v1").declinesRequired()).isFalse();
        }
    }

    @Nested
    class 동의_여부와_버전이_같으면_같은_동의다 {

        @Test
        void 동의_여부와_버전이_같으면_참() {
            UserConsent consent = new UserConsent(USER_ID, ConsentType.ANALYTICS, true, "v1");

            assertThat(consent.sameAs(new UserConsent(USER_ID, ConsentType.ANALYTICS, true, "v1"))).isTrue();
        }

        @Test
        void 동의_여부가_다르면_거짓() {
            UserConsent consent = new UserConsent(USER_ID, ConsentType.ANALYTICS, true, "v1");

            assertThat(consent.sameAs(new UserConsent(USER_ID, ConsentType.ANALYTICS, false, "v1"))).isFalse();
        }

        @Test
        void 버전이_다르면_거짓() {
            UserConsent consent = new UserConsent(USER_ID, ConsentType.ANALYTICS, true, "v1");

            assertThat(consent.sameAs(new UserConsent(USER_ID, ConsentType.ANALYTICS, true, "v2"))).isFalse();
        }

        @Test
        void 비교_대상이_없으면_거짓() {
            assertThat(new UserConsent(USER_ID, ConsentType.ANALYTICS, true, "v1").sameAs(null)).isFalse();
        }
    }

    @Nested
    class 가입_동의는_네_항목을_한_번에_받는다 {

        @Test
        void 네_항목을_같은_버전으로_만든다() {
            List<UserConsent> consents = UserConsent.of(USER_ID, "v1", true, true, true, false);

            assertThat(consents).extracting(UserConsent::getType, UserConsent::isAgreed, UserConsent::getVersion)
                    .containsExactly(
                            tuple(ConsentType.AGE_OVER_14, true, "v1"),
                            tuple(ConsentType.TERMS, true, "v1"),
                            tuple(ConsentType.SENSITIVE_HEALTH, true, "v1"),
                            tuple(ConsentType.ANALYTICS, false, "v1"));
        }

        @Test
        void 필수_항목을_하나라도_거부하면_CONSENT_REQUIRED_예외() {
            assertThatThrownBy(() -> UserConsent.of(USER_ID, "v1", true, true, false, true))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.CONSENT_REQUIRED);
        }
    }
}
