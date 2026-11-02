package com.fitset.domain.social.follow;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.domain.RepositoryTestSupport;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

@DisplayName("팔로우 리포지토리")
class FollowRepositoryTest extends RepositoryTestSupport {

    private final UUID me = UUID.randomUUID();
    private final UUID a = UUID.randomUUID();
    private final UUID b = UUID.randomUUID();

    @Nested
    @DisplayName("팔로워·팔로잉 페이지를 조회할 때")
    class FindFollowerAndFollowingPage {

        @Test
        @DisplayName("나를 팔로우한 사람만 최신순으로 온다")
        void returnsOnlyMyFollowersLatestFirst() {
            followRepository.save(new Follow(a, me));
            followRepository.save(new Follow(b, me));
            followRepository.save(new Follow(me, a));

            assertThat(followRepository.findFollowerPage(me, List.of(), PageRequest.of(0, 20)).getContent())
                    .extracting(Follow::getFollowerId)
                    .containsExactly(b, a);
        }

        @Test
        @DisplayName("내가 팔로우한 사람만 최신순으로 온다")
        void returnsOnlyMyFollowingsLatestFirst() {
            followRepository.save(new Follow(me, a));
            followRepository.save(new Follow(me, b));
            followRepository.save(new Follow(a, me));

            assertThat(followRepository.findFollowingPage(me, List.of(), PageRequest.of(0, 20)).getContent())
                    .extracting(Follow::getFolloweeId)
                    .containsExactly(b, a);
        }

        @Test
        @DisplayName("제외한 사람은 팔로워 목록에서 빠진다")
        void excludesExcludedFromFollowers() {
            followRepository.save(new Follow(a, me));
            followRepository.save(new Follow(b, me));

            assertThat(followRepository.findFollowerPage(me, List.of(b), PageRequest.of(0, 20)).getContent())
                    .extracting(Follow::getFollowerId)
                    .containsExactly(a);
        }

        @Test
        @DisplayName("제외한 사람은 팔로잉 목록에서 빠진다")
        void excludesExcludedFromFollowings() {
            followRepository.save(new Follow(me, a));
            followRepository.save(new Follow(me, b));

            assertThat(followRepository.findFollowingPage(me, List.of(b), PageRequest.of(0, 20)).getContent())
                    .extracting(Follow::getFolloweeId)
                    .containsExactly(a);
        }
    }

    @Nested
    @DisplayName("추천 사용자를 조회할 때")
    class FindRecommendedUserIds {

        @Test
        @DisplayName("제외한 사람과 프로필 없는 사람은 빠지고 팔로워 0 명도 온다")
        void excludesExcludedAndNoProfileIncludesZeroFollowers() {
            UUID popular = UUID.randomUUID();
            UUID quiet = UUID.randomUUID();
            UUID noProfile = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(me, "본인"));
            userProfileRepository.save(UserProfileFixture.profile(popular, "인기인"));
            userProfileRepository.save(UserProfileFixture.profile(quiet, "조용한사람"));
            followRepository.save(new Follow(a, popular));
            followRepository.save(new Follow(b, popular));
            followRepository.save(new Follow(a, noProfile));

            assertThat(followRepository.findRecommendedUserIds(List.of(me), PageRequest.of(0, 20)).getContent())
                    .containsExactly(popular, quiet);
        }
    }

    @Nested
    @DisplayName("고른 사람 안에서 팔로워 수와 팔로우 여부를 볼 때")
    class CountAndFindFollowedIn {

        @Test
        @DisplayName("고른 사람별 팔로워 수를 센다")
        void countsFollowersPerSelectedUser() {
            followRepository.save(new Follow(me, a));
            followRepository.save(new Follow(b, a));
            followRepository.save(new Follow(me, b));

            FollowerCounts counts = followRepository.countFollowersByUserIdIn(List.of(a));

            assertThat(counts).hasSize(1);
            assertThat(counts.countOf(a)).isEqualTo(2);
        }

        @Test
        @DisplayName("고른 사람 중 내가 팔로우한 사람만 준다")
        void returnsOnlyFollowedByMeAmongSelected() {
            followRepository.save(new Follow(me, a));
            followRepository.save(new Follow(b, me));
            followRepository.save(new Follow(a, b));

            assertThat(followRepository.findFolloweeIdsFollowedBy(me, List.of(a, b))).containsExactly(a);
            assertThat(followRepository.findFolloweeIdsByFollowerId(me)).containsExactly(a);
        }
    }

    @Nested
    @DisplayName("사용자가 얽힌 팔로우를 지울 때")
    class DeleteAllInvolvingUser {

        @Test
        @DisplayName("나와 상관없는 팔로우는 남긴다")
        void keepsUnrelatedFollows() {
            followRepository.save(new Follow(me, a));
            followRepository.save(new Follow(b, me));
            followRepository.save(new Follow(a, b));

            followRepository.deleteAllInvolvingUser(me);

            assertThat(followRepository.findFolloweeIdsByFollowerId(me)).isEmpty();
            assertThat(followRepository.findFollowerPage(me, List.of(), PageRequest.of(0, 20))).isEmpty();
            assertThat(followRepository.findFolloweeIdsByFollowerId(a)).containsExactly(b);
        }
    }
}
