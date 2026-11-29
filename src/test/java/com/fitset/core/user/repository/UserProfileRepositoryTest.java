package com.fitset.core.user.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.social.domain.Follow;
import com.fitset.core.support.RepositoryTestSupport;
import com.fitset.core.user.domain.Nickname;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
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
    class FindPageByNicknameStartingWith {

        @Test
        @DisplayName("닉네임이 검색어로 시작하는 사람만 가나다순으로 오고 중간에 들어간 사람은 빠진다")
        void returnsNicknamesStartingWithKeywordInOrder() {
            UUID second = UUID.randomUUID();
            UUID first = UUID.randomUUID();
            UUID blocked = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(me, "득근나"));
            userProfileRepository.save(UserProfileFixture.profile(second, "득근왕"));
            userProfileRepository.save(UserProfileFixture.profile(first, "득근단"));
            userProfileRepository.save(UserProfileFixture.profile(UUID.randomUUID(), "강득근"));
            userProfileRepository.save(UserProfileFixture.profile(blocked, "득근맨"));
            userProfileRepository.save(UserProfileFixture.profile(UUID.randomUUID(), "헬린이"));

            assertThat(userProfileRepository.findPageByNicknameStartingWith(
                            "득근", me, List.of(blocked), PageRequest.of(0, 20)))
                    .extracting(UserProfile::getUserId)
                    .containsExactly(first, second);
        }

        @Test
        @DisplayName("검색어의 % 와 _ 는 와일드카드가 아니라 글자로 찾는다")
        void treatsWildcardsAsLiterals() {
            userProfileRepository.save(UserProfileFixture.profile(UUID.randomUUID(), "득근왕"));

            assertThat(userProfileRepository.findPageByNicknameStartingWith("득_", me, List.of(), PageRequest.of(0, 20)))
                    .isEmpty();
            assertThat(userProfileRepository.findPageByNicknameStartingWith("%근", me, List.of(), PageRequest.of(0, 20)))
                    .isEmpty();
        }

        @Test
        @DisplayName("닿을 수 없는 사람이 없어도 검색된다")
        void searchesWhenNoUnreachableUser() {
            UUID other = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(other, "득근왕"));

            assertThat(userProfileRepository.findPageByNicknameStartingWith("득근", me, List.of(), PageRequest.of(0, 20)))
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

            assertThat(userProfileRepository.existsByNicknameAndUserIdNot(new Nickname("득근왕"), me))
                    .isTrue();
        }

        @Test
        @DisplayName("대소문자만 다른 닉네임도 같은 닉네임으로 본다")
        void trueWhenOnlyCaseDiffers() {
            userProfileRepository.save(UserProfileFixture.profile(UUID.randomUUID(), "Lifter01"));

            assertThat(userProfileRepository.existsByNicknameAndUserIdNot(new Nickname("lifter01"), me))
                    .isTrue();
        }

        @Test
        @DisplayName("내가 쓰는 닉네임이거나 아무도 쓰지 않으면 거짓이다")
        void falseWhenMineOrUnused() {
            userProfileRepository.save(UserProfileFixture.profile(me, "득근왕"));

            assertThat(userProfileRepository.existsByNicknameAndUserIdNot(new Nickname("득근왕"), me))
                    .isFalse();
            assertThat(userProfileRepository.existsByNicknameAndUserIdNot(new Nickname("헬린이"), me))
                    .isFalse();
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

    @Nested
    @DisplayName("추천 사용자를 조회할 때")
    class FindRecommendedPage {

        @Test
        @DisplayName("팔로워 많은 순, 같으면 사용자 id 순으로 오고 제외한 사람은 빠진다")
        void ordersByFollowerCountThenUserId() {
            UUID popular = UUID.fromString("f0000000-0000-0000-0000-000000000000");
            UUID tiedSmaller = UUID.fromString("00000000-0000-0000-0000-000000000001");
            UUID tiedLarger = UUID.fromString("00000000-0000-0000-0000-000000000002");
            userProfileRepository.save(UserProfileFixture.profile(me, "본인"));
            userProfileRepository.save(UserProfileFixture.profile(popular, "인기인"));
            userProfileRepository.save(UserProfileFixture.profile(tiedSmaller, "동점작은"));
            userProfileRepository.save(UserProfileFixture.profile(tiedLarger, "동점큰"));
            userProfileRepository.addFollowerCount(popular, 5);
            userProfileRepository.addFollowerCount(me, 9);

            assertThat(userProfileRepository.findRecommendedPage(List.of(me), PageRequest.of(0, 20)))
                    .extracting(UserProfile::getUserId)
                    .containsExactly(popular, tiedSmaller, tiedLarger);
        }
    }

    @Nested
    @DisplayName("팔로워 수를 고칠 때")
    class FollowerCount {

        private long followerCountOf(UUID userId) {
            em.flush();
            em.clear();
            return userProfileRepository.getByUserId(userId).getFollowerCount();
        }

        @Test
        @DisplayName("새 프로필은 0 에서 시작하고 더하고 뺀 만큼 바뀐다")
        void addsDelta() {
            userProfileRepository.save(UserProfileFixture.profile(me));

            userProfileRepository.addFollowerCount(me, 1);
            userProfileRepository.addFollowerCount(me, 1);
            userProfileRepository.addFollowerCount(me, -1);

            assertThat(followerCountOf(me)).isEqualTo(1);
        }

        @Test
        @DisplayName("읽어 둔 프로필을 고쳐 저장해도 그사이 바뀐 팔로워 수를 덮어쓰지 않는다")
        void profileUpdateKeepsFollowerCount() {
            userProfileRepository.saveAndFlush(UserProfileFixture.profile(me, "본인"));
            UserProfile loaded = userProfileRepository.getByUserId(me);

            userProfileRepository.addFollowerCount(me, 3);
            loaded.apply(
                    new Nickname("새이름"),
                    loaded.getProfileImageUrl(),
                    loaded.getGender(),
                    loaded.getBirthDate(),
                    loaded.getHeight(),
                    loaded.getWorkoutGoal(),
                    loaded.getLevel());

            assertThat(followerCountOf(me)).isEqualTo(3);
        }

        @Test
        @DisplayName("탈퇴하는 사람이 팔로우하던 사람들만 하나씩 줄인다")
        void subtractsFolloweesOfWithdrawingUser() {
            UUID followee = UUID.randomUUID();
            UUID stranger = UUID.randomUUID();
            List.of(followee, stranger).forEach(userId -> {
                userProfileRepository.save(UserProfileFixture.profile(userId));
                userProfileRepository.addFollowerCount(userId, 2);
            });
            followRepository.save(new Follow(me, followee));

            userProfileRepository.subtractFollowerCountOfFolloweesOf(me);

            assertThat(followerCountOf(followee)).isEqualTo(1);
            assertThat(followerCountOf(stranger)).isEqualTo(2);
        }

        @Test
        @DisplayName("보정하면 follow 집계와 어긋난 프로필만 맞추고 그 수를 돌려준다")
        void reconcilesOnlyMismatched() {
            UUID drifted = UUID.randomUUID();
            UUID stale = UUID.randomUUID();
            UUID correct = UUID.randomUUID();
            List.of(drifted, stale, correct)
                    .forEach(userId -> userProfileRepository.save(UserProfileFixture.profile(userId)));
            followRepository.save(new Follow(me, drifted));
            followRepository.save(new Follow(stale, drifted));
            followRepository.save(new Follow(me, correct));
            userProfileRepository.addFollowerCount(drifted, 5);
            userProfileRepository.addFollowerCount(stale, 4);
            userProfileRepository.addFollowerCount(correct, 1);

            int reconciled = userProfileRepository.reconcileFollowerCounts();

            assertThat(reconciled).isEqualTo(2);
            assertThat(followerCountOf(drifted)).isEqualTo(2);
            assertThat(followerCountOf(stale)).isZero();
            assertThat(followerCountOf(correct)).isEqualTo(1);
        }
    }
}
