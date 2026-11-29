package com.fitset.core.social.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.social.domain.Follow;
import com.fitset.core.support.RepositoryTestSupport;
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

            assertThat(followRepository
                            .findFollowerPage(me, List.of(), PageRequest.of(0, 20))
                            .getContent())
                    .extracting(Follow::getFollowerId)
                    .containsExactly(b, a);
        }

        @Test
        @DisplayName("내가 팔로우한 사람만 최신순으로 온다")
        void returnsOnlyMyFollowingsLatestFirst() {
            followRepository.save(new Follow(me, a));
            followRepository.save(new Follow(me, b));
            followRepository.save(new Follow(a, me));

            assertThat(followRepository
                            .findFollowingPage(me, List.of(), PageRequest.of(0, 20))
                            .getContent())
                    .extracting(Follow::getFolloweeId)
                    .containsExactly(b, a);
        }

        @Test
        @DisplayName("제외한 사람은 팔로워 목록에서 빠진다")
        void excludesExcludedFromFollowers() {
            followRepository.save(new Follow(a, me));
            followRepository.save(new Follow(b, me));

            assertThat(followRepository
                            .findFollowerPage(me, List.of(b), PageRequest.of(0, 20))
                            .getContent())
                    .extracting(Follow::getFollowerId)
                    .containsExactly(a);
        }

        @Test
        @DisplayName("제외한 사람은 팔로잉 목록에서 빠진다")
        void excludesExcludedFromFollowings() {
            followRepository.save(new Follow(me, a));
            followRepository.save(new Follow(me, b));

            assertThat(followRepository
                            .findFollowingPage(me, List.of(b), PageRequest.of(0, 20))
                            .getContent())
                    .extracting(Follow::getFolloweeId)
                    .containsExactly(a);
        }
    }

    @Nested
    @DisplayName("한 팔로우를 지울 때")
    class DeleteByFollowerIdAndFolloweeId {

        @Test
        @DisplayName("지운 행 수를 돌려주고 없으면 0 이다")
        void returnsDeletedCount() {
            followRepository.save(new Follow(me, a));

            assertThat(followRepository.deleteByFollowerIdAndFolloweeId(me, a)).isEqualTo(1);
            assertThat(followRepository.deleteByFollowerIdAndFolloweeId(me, a)).isZero();
        }
    }

    @Nested
    @DisplayName("고른 사람 안에서 팔로우 여부를 볼 때")
    class FindFollowedIn {

        @Test
        @DisplayName("고른 사람 중 내가 팔로우한 사람만 준다")
        void returnsOnlyFollowedByMeAmongSelected() {
            followRepository.save(new Follow(me, a));
            followRepository.save(new Follow(b, me));
            followRepository.save(new Follow(a, b));

            assertThat(followRepository.findFolloweeIdsFollowedBy(me, List.of(a, b)))
                    .containsExactly(a);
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
            assertThat(followRepository.findFollowerPage(me, List.of(), PageRequest.of(0, 20)))
                    .isEmpty();
            assertThat(followRepository.findFolloweeIdsByFollowerId(a)).containsExactly(b);
        }
    }
}
