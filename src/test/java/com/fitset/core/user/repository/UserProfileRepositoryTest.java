package com.fitset.core.user.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.support.RepositoryTestSupport;
import com.fitset.core.user.domain.Nickname;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.fixture.user.UserProfileFixture;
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
    @DisplayName("프로필 존재 여부를 조회할 때")
    class GetAndVerify {

        @Test
        @DisplayName("프로필이 없으면 빈 값을 반환한다")
        void profileNotFoundWhenMineMissing() {
            assertThat(userProfileRepository.findByUserId(me)).isEmpty();
        }

        @Test
        @DisplayName("상대가 없으면 false를 반환한다")
        void userNotFoundWhenOtherMissing() {
            assertThat(userProfileRepository.existsByUserId(UUID.randomUUID())).isFalse();
        }

        @Test
        @DisplayName("있으면 true를 반환한다")
        void passesWhenExists() {
            userProfileRepository.save(UserProfileFixture.profile(me, "득근왕"));

            assertThat(userProfileRepository.existsByUserId(me)).isTrue();
        }
    }

    @Nested
    @DisplayName("닉네임 소유자를 조회할 때")
    class FindOwnerIdByNickname {
        @Test
        @DisplayName("대소문자만 다른 닉네임도 같은 소유자를 반환한다")
        void findsOwnerIgnoringCase() {
            userProfileRepository.save(UserProfileFixture.profile(me, "Lifter01"));
            assertThat(userProfileRepository.findOwnerIdByNickname(new Nickname("lifter01")))
                    .contains(me);
        }

        @Test
        @DisplayName("등록된 닉네임은 사용자 ID를 반환하고 미등록 닉네임은 비어 있다")
        void findsOnlyRegisteredOwner() {
            userProfileRepository.save(UserProfileFixture.profile(me, "득근왕"));
            assertThat(userProfileRepository.findOwnerIdByNickname(new Nickname("득근왕")))
                    .contains(me);
            assertThat(userProfileRepository.findOwnerIdByNickname(new Nickname("헬린이")))
                    .isEmpty();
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
            followerCountRepository.addFollowerCount(popular, 5);
            followerCountRepository.addFollowerCount(me, 9);

            assertThat(userProfileRepository.findRecommendedPage(List.of(me), PageRequest.of(0, 20)))
                    .extracting(UserProfile::getUserId)
                    .containsExactly(popular, tiedSmaller, tiedLarger);
        }
    }
}
