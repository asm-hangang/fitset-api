package com.fitset.core.domain.auth.account;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.fixture.user.UserPersister;
import com.fitset.core.domain.stats.DailySignup;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

class UserRepositoryTest extends RepositoryTestSupport {

    @Autowired
    UserRepository userRepository;

    @Nested
    class 관리자는_닉네임이나_이메일로_사용자를_찾는다 {

        @Test
        void 검색어가_없으면_모두_최근_가입순으로_준다() {
            UUID older = UserPersister.persistUser(em, "old@fitset.app");
            UUID newer = UserPersister.persistUser(em, "new@fitset.app");

            assertThat(userRepository.findPageByKeyword(null, PageRequest.of(0, 20)).getContent())
                    .extracting(SocialUser::getId)
                    .containsExactly(newer, older);
        }

        @Test
        void 닉네임이나_이메일에_검색어가_들어간_사람만_준다() {
            UUID byNickname = UserPersister.persistUser(em, "a@fitset.app");
            UserPersister.persistProfile(em, byNickname, "득근왕");
            UUID byEmailWithoutProfile = UserPersister.persistUser(em, "득근@fitset.app");
            UUID unmatched = UserPersister.persistUser(em, "c@fitset.app");
            UserPersister.persistProfile(em, unmatched, "헬린이");

            assertThat(userRepository.findPageByKeyword("득근", PageRequest.of(0, 20)).getContent())
                    .extracting(SocialUser::getId)
                    .containsExactly(byEmailWithoutProfile, byNickname);
        }
    }

    @Nested
    class 일별_가입자는_KST_날짜로_접어_센다 {

        @Test
        void 기준_시각_이후_가입자만_오늘_날짜로_센다() {
            Instant since = Instant.now().minus(1, ChronoUnit.HOURS);
            UserPersister.persistUser(em, "a@fitset.app");
            UserPersister.persistUser(em, "b@fitset.app");

            assertThat(userRepository.findDailySignupsSince(since))
                    .singleElement()
                    .isEqualTo(new DailySignup(LocalDate.now(ZoneId.of("Asia/Seoul")), 2));
            assertThat(userRepository.findDailySignupsSince(Instant.now().plus(1, ChronoUnit.HOURS))).isEmpty();
        }
    }
}
