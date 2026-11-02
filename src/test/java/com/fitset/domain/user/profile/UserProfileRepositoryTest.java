package com.fitset.domain.user.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.domain.RepositoryTestSupport;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetErrorResponseException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

@DisplayName("사용자 프로필 리포지토리")
class UserProfileRepositoryTest extends RepositoryTestSupport {

    private final UUID me = UUID.randomUUID();

    @Nested
    @DisplayName("닉네임으로 검색할 때")
    class FindPageByNicknameContaining {

        @Test
        @DisplayName("닉네임에 검색어가 들어간 사람만 가나다순으로 온다")
        void returnsMatchingNicknamesInOrder() {
            UUID second = UUID.randomUUID();
            UUID first = UUID.randomUUID();
            UUID blocked = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(me, "득근나"));
            userProfileRepository.save(UserProfileFixture.profile(second, "득근왕"));
            userProfileRepository.save(UserProfileFixture.profile(first, "강득근"));
            userProfileRepository.save(UserProfileFixture.profile(blocked, "득근맨"));
            userProfileRepository.save(UserProfileFixture.profile(UUID.randomUUID(), "헬린이"));

            assertThat(userProfileRepository.findPageByNicknameContaining("득근", me, List.of(blocked), PageRequest.of(0, 20)))
                    .extracting(UserProfile::getUserId)
                    .containsExactly(first, second);
        }

        @Test
        @DisplayName("닿을 수 없는 사람이 없어도 검색된다")
        void searchesWhenNoUnreachableUser() {
            UUID other = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(other, "득근왕"));

            assertThat(userProfileRepository.findPageByNicknameContaining("득근", me, List.of(), PageRequest.of(0, 20)))
                    .extracting(UserProfile::getUserId)
                    .containsExactly(other);
        }
    }

    @Nested
    @DisplayName("없으면 예외를 던지는 조회를 할 때")
    class GetAndVerify {

        @Test
        @DisplayName("내 프로필이 없으면 PROFILE_NOT_FOUND 예외가 발생한다")
        void profileNotFoundWhenMineMissing() {
            assertThatThrownBy(() -> userProfileRepository.getMyProfile(me))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
        }

        @Test
        @DisplayName("상대가 없으면 USER_NOT_FOUND 예외가 발생한다")
        void userNotFoundWhenOtherMissing() {
            assertThatThrownBy(() -> userProfileRepository.verifyExistsByUserId(UUID.randomUUID()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
        }

        @Test
        @DisplayName("있으면 예외 없이 지나간다")
        void passesWhenExists() {
            userProfileRepository.save(UserProfileFixture.profile(me, "득근왕"));

            assertThatCode(() -> userProfileRepository.verifyExistsByUserId(me)).doesNotThrowAnyException();
        }
    }

    @Nested
    @DisplayName("닉네임을 다른 사람이 쓰는지 확인할 때")
    class ExistsByNicknameAndUserIdNot {

        @Test
        @DisplayName("다른 사람이 같은 닉네임을 쓰면 참이다")
        void trueWhenOtherUsesSameNickname() {
            userProfileRepository.save(UserProfileFixture.profile(UUID.randomUUID(), "득근왕"));

            assertThat(userProfileRepository.existsByNicknameAndUserIdNot(new Nickname("득근왕"), me)).isTrue();
        }

        @Test
        @DisplayName("대소문자만 다른 닉네임도 같은 닉네임으로 본다")
        void trueWhenOnlyCaseDiffers() {
            userProfileRepository.save(UserProfileFixture.profile(UUID.randomUUID(), "Lifter01"));

            assertThat(userProfileRepository.existsByNicknameAndUserIdNot(new Nickname("lifter01"), me)).isTrue();
        }

        @Test
        @DisplayName("내가 쓰는 닉네임이거나 아무도 쓰지 않으면 거짓이다")
        void falseWhenMineOrUnused() {
            userProfileRepository.save(UserProfileFixture.profile(me, "득근왕"));

            assertThat(userProfileRepository.existsByNicknameAndUserIdNot(new Nickname("득근왕"), me)).isFalse();
            assertThat(userProfileRepository.existsByNicknameAndUserIdNot(new Nickname("헬린이"), me)).isFalse();
        }

        @Test
        @DisplayName("다른 사람이 쓰는 닉네임이면 NICKNAME_DUPLICATED 예외가 발생한다")
        void duplicatedWhenOtherUsesNickname() {
            userProfileRepository.save(UserProfileFixture.profile(UUID.randomUUID(), "득근왕"));

            assertThatThrownBy(() -> userProfileRepository.verifyNicknameNotTaken(new Nickname("득근왕"), me))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.NICKNAME_DUPLICATED);
        }
    }
}
