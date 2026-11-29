package com.fitset.core.auth.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.auth.domain.SocialUser;
import com.fitset.core.support.RepositoryTestSupport;
import com.fitset.fixture.user.UserFixture;
import com.fitset.fixture.user.UserProfileFixture;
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
            UUID older = userRepository
                    .save(UserFixture.userEntity("old@fitset.app"))
                    .getId();
            UUID newer = userRepository
                    .save(UserFixture.userEntity("new@fitset.app"))
                    .getId();

            assertThat(userRepository
                            .findPageByKeyword(null, PageRequest.of(0, 20))
                            .getContent())
                    .extracting(SocialUser::getId)
                    .containsExactly(newer, older);
        }

        @Test
        @DisplayName("닉네임이나 이메일에 검색어가 들어간 사람만 준다")
        void returnsOnlyMatchingNicknameOrEmail() {
            UUID byNickname =
                    userRepository.save(UserFixture.userEntity("a@fitset.app")).getId();
            userProfileRepository.save(UserProfileFixture.profile(byNickname, "득근왕"));
            UUID byEmailWithoutProfile =
                    userRepository.save(UserFixture.userEntity("득근@fitset.app")).getId();
            UUID unmatched =
                    userRepository.save(UserFixture.userEntity("c@fitset.app")).getId();
            userProfileRepository.save(UserProfileFixture.profile(unmatched, "헬린이"));

            assertThat(userRepository
                            .findPageByKeyword("득근", PageRequest.of(0, 20))
                            .getContent())
                    .extracting(SocialUser::getId)
                    .containsExactly(byEmailWithoutProfile, byNickname);
        }
    }
}
