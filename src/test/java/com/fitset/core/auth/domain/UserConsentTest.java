package com.fitset.core.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("사용자 동의")
class UserConsentTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Nested
    @DisplayName("필수 항목 거부 여부를 물을 때")
    class DeclinesRequired {

        @Test
        @DisplayName("필수 항목을 거부하면 declinesRequired 가 참이다")
        void trueWhenRequiredDeclined() {
            assertThat(new UserConsent(USER_ID, ConsentType.TERMS, false, "v1").declinesRequired())
                    .isTrue();
        }

        @Test
        @DisplayName("필수 항목에 동의하면 거짓이다")
        void falseWhenRequiredAgreed() {
            assertThat(new UserConsent(USER_ID, ConsentType.TERMS, true, "v1").declinesRequired())
                    .isFalse();
        }

        @Test
        @DisplayName("선택 항목은 거부해도 거짓이다")
        void falseWhenOptionalDeclined() {
            assertThat(new UserConsent(USER_ID, ConsentType.ANALYTICS, false, "v1").declinesRequired())
                    .isFalse();
        }
    }

    @Nested
    @DisplayName("같은 동의인지 견줄 때")
    class SameAs {

        @Test
        @DisplayName("동의 여부와 버전이 같으면 참이다")
        void trueWhenAgreementAndVersionSame() {
            UserConsent consent = new UserConsent(USER_ID, ConsentType.ANALYTICS, true, "v1");

            assertThat(consent.sameAs(new UserConsent(USER_ID, ConsentType.ANALYTICS, true, "v1")))
                    .isTrue();
        }

        @Test
        @DisplayName("동의 여부가 다르면 거짓이다")
        void falseWhenAgreementDiffers() {
            UserConsent consent = new UserConsent(USER_ID, ConsentType.ANALYTICS, true, "v1");

            assertThat(consent.sameAs(new UserConsent(USER_ID, ConsentType.ANALYTICS, false, "v1")))
                    .isFalse();
        }

        @Test
        @DisplayName("버전이 다르면 거짓이다")
        void falseWhenVersionDiffers() {
            UserConsent consent = new UserConsent(USER_ID, ConsentType.ANALYTICS, true, "v1");

            assertThat(consent.sameAs(new UserConsent(USER_ID, ConsentType.ANALYTICS, true, "v2")))
                    .isFalse();
        }

        @Test
        @DisplayName("비교 대상이 없으면 거짓이다")
        void falseWhenNull() {
            assertThat(new UserConsent(USER_ID, ConsentType.ANALYTICS, true, "v1").sameAs(null))
                    .isFalse();
        }
    }
}
