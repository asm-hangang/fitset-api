package com.fitset.core.domain.auth.consent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.auth.consent.UserConsent;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class UserConsentRepositoryTest extends RepositoryTestSupport {

    private final UUID me = UUID.randomUUID();

    @Nested
    class 동의_현황은_항목마다_가장_최근_기록이다 {

        @Test
        void 같은_항목을_다시_동의하면_마지막_기록만_준다() {
            userConsentRepository.save(new UserConsent(me, ConsentType.TERMS, true, "2026-09-01"));
            userConsentRepository.save(new UserConsent(me, ConsentType.ANALYTICS, true, "2026-09-01"));
            userConsentRepository.save(new UserConsent(me, ConsentType.ANALYTICS, false, "2026-10-23"));
            userConsentRepository.save(new UserConsent(UUID.randomUUID(), ConsentType.TERMS, true, "2026-10-23"));

            assertThat(userConsentRepository.findLatestByUserId(me))
                    .extracting(UserConsent::getType, UserConsent::isAgreed, UserConsent::getVersion)
                    .containsExactlyInAnyOrder(
                            tuple(ConsentType.TERMS, true, "2026-09-01"),
                            tuple(ConsentType.ANALYTICS, false, "2026-10-23"));
        }
    }

    @Nested
    class 탈퇴하면_내_동의_기록만_지운다 {

        @Test
        void 남의_기록은_남긴다() {
            UUID other = UUID.randomUUID();
            userConsentRepository.save(new UserConsent(me, ConsentType.TERMS, true, "2026-09-01"));
            userConsentRepository.save(new UserConsent(other, ConsentType.TERMS, true, "2026-09-01"));

            userConsentRepository.deleteAllByUserId(me);

            assertThat(userConsentRepository.findLatestByUserId(me)).isEmpty();
            assertThat(userConsentRepository.findLatestByUserId(other)).hasSize(1);
        }
    }
}
