package com.fitset.core.auth.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.fitset.core.auth.domain.ConsentType;
import com.fitset.core.auth.domain.UserConsent;
import com.fitset.core.support.RepositoryTestSupport;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("사용자 동의 리포지토리")
class UserConsentRepositoryTest extends RepositoryTestSupport {

    private final UUID me = UUID.randomUUID();

    @Nested
    @DisplayName("최신 동의를 조회할 때")
    class FindLatestByUserId {

        @Test
        @DisplayName("같은 항목을 다시 동의하면 마지막 기록만 준다")
        void returnsOnlyLatestPerType() {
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
    @DisplayName("내 동의 기록을 지울 때")
    class DeleteAllByUserId {

        @Test
        @DisplayName("남의 기록은 남긴다")
        void keepsOthersRecords() {
            UUID other = UUID.randomUUID();
            userConsentRepository.save(new UserConsent(me, ConsentType.TERMS, true, "2026-09-01"));
            userConsentRepository.save(new UserConsent(other, ConsentType.TERMS, true, "2026-09-01"));

            userConsentRepository.deleteAllByUserId(me);

            assertThat(userConsentRepository.findLatestByUserId(me)).isEmpty();
            assertThat(userConsentRepository.findLatestByUserId(other)).hasSize(1);
        }
    }
}
