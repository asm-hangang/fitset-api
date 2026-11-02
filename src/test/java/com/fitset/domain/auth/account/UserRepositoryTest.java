package com.fitset.domain.auth.account;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.domain.RepositoryTestSupport;
import com.fitset.domain.stats.DailySignup;
import com.fitset.fixture.user.UserFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

@DisplayName("사용자 리포지토리")
class UserRepositoryTest extends RepositoryTestSupport {

    @Nested
    @DisplayName("검색어로 사용자를 찾을 때")
    class FindPageByKeyword {

        @Test
        @DisplayName("검색어가 없으면 모두 최근 가입순으로 준다")
        void returnsAllByRecentWhenNoKeyword() {
            UUID older = userRepository.save(UserFixture.userEntity("old@fitset.app")).getId();
            UUID newer = userRepository.save(UserFixture.userEntity("new@fitset.app")).getId();

            assertThat(userRepository.findPageByKeyword(null, PageRequest.of(0, 20)).getContent())
                    .extracting(SocialUser::getId)
                    .containsExactly(newer, older);
        }

        @Test
        @DisplayName("닉네임이나 이메일에 검색어가 들어간 사람만 준다")
        void returnsOnlyMatchingNicknameOrEmail() {
            UUID byNickname = userRepository.save(UserFixture.userEntity("a@fitset.app")).getId();
            userProfileRepository.save(UserProfileFixture.profile(byNickname, "득근왕"));
            UUID byEmailWithoutProfile = userRepository.save(UserFixture.userEntity("득근@fitset.app")).getId();
            UUID unmatched = userRepository.save(UserFixture.userEntity("c@fitset.app")).getId();
            userProfileRepository.save(UserProfileFixture.profile(unmatched, "헬린이"));

            assertThat(userRepository.findPageByKeyword("득근", PageRequest.of(0, 20)).getContent())
                    .extracting(SocialUser::getId)
                    .containsExactly(byEmailWithoutProfile, byNickname);
        }
    }

    @Nested
    @DisplayName("일별 가입자를 셀 때")
    class FindDailySignupsSince {

        @Test
        @DisplayName("기준 시각 이후 가입자만 KST 오늘 날짜로 센다")
        void countsSignupsSinceAsToday() {
            Instant since = Instant.now().minus(1, ChronoUnit.HOURS);
            userRepository.save(UserFixture.userEntity("a@fitset.app"));
            userRepository.save(UserFixture.userEntity("b@fitset.app"));

            assertThat(userRepository.findDailySignupsSince(since))
                    .singleElement()
                    .isEqualTo(new DailySignup(LocalDate.now(ZoneId.of("Asia/Seoul")), 2));
            assertThat(userRepository.findDailySignupsSince(Instant.now().plus(1, ChronoUnit.HOURS))).isEmpty();
        }
    }
}
