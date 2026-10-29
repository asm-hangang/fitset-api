package com.fitset.core.domain.social.follow;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.social.follow.Follow;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

class FollowRepositoryTest extends RepositoryTestSupport {

    private final UUID me = UUID.randomUUID();
    private final UUID a = UUID.randomUUID();
    private final UUID b = UUID.randomUUID();

    @Nested
    class 팔로워와_팔로잉은_최근에_맺은_순으로_준다 {

        @Test
        void 나를_팔로우한_사람만_최신순으로_온다() {
            followRepository.save(new Follow(a, me));
            followRepository.save(new Follow(b, me));
            followRepository.save(new Follow(me, a));

            assertThat(followRepository.findFollowerPage(me, List.of(), PageRequest.of(0, 20)).getContent())
                    .extracting(Follow::getFollowerId)
                    .containsExactly(b, a);
        }

        @Test
        void 내가_팔로우한_사람만_최신순으로_온다() {
            followRepository.save(new Follow(me, a));
            followRepository.save(new Follow(me, b));
            followRepository.save(new Follow(a, me));

            assertThat(followRepository.findFollowingPage(me, List.of(), PageRequest.of(0, 20)).getContent())
                    .extracting(Follow::getFolloweeId)
                    .containsExactly(b, a);
        }

        @Test
        void 제외한_사람은_팔로워_목록에서_빠진다() {
            followRepository.save(new Follow(a, me));
            followRepository.save(new Follow(b, me));

            assertThat(followRepository.findFollowerPage(me, List.of(b), PageRequest.of(0, 20)).getContent())
                    .extracting(Follow::getFollowerId)
                    .containsExactly(a);
        }

        @Test
        void 제외한_사람은_팔로잉_목록에서_빠진다() {
            followRepository.save(new Follow(me, a));
            followRepository.save(new Follow(me, b));

            assertThat(followRepository.findFollowingPage(me, List.of(b), PageRequest.of(0, 20)).getContent())
                    .extracting(Follow::getFolloweeId)
                    .containsExactly(a);
        }
    }

    @Nested
    class 추천은_프로필이_있는_사람을_팔로워_많은_순으로_준다 {

        @Test
        void 제외한_사람과_프로필_없는_사람은_빠지고_팔로워_0명도_온다() {
            UUID popular = UUID.randomUUID();
            UUID quiet = UUID.randomUUID();
            UUID noProfile = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(me, "나"));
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
    class 팔로워_수와_팔로우_여부는_고른_사람_안에서_본다 {

        @Test
        void 고른_사람별_팔로워_수를_센다() {
            followRepository.save(new Follow(me, a));
            followRepository.save(new Follow(b, a));
            followRepository.save(new Follow(me, b));

            FollowerCounts counts = followRepository.countFollowersByUserIdIn(List.of(a));

            assertThat(counts).hasSize(1);
            assertThat(counts.countOf(a)).isEqualTo(2);
        }

        @Test
        void 고른_사람_중_내가_팔로우한_사람만_준다() {
            followRepository.save(new Follow(me, a));
            followRepository.save(new Follow(b, me));
            followRepository.save(new Follow(a, b));

            assertThat(followRepository.findFolloweeIdsFollowedBy(me, List.of(a, b))).containsExactly(a);
            assertThat(followRepository.findFolloweeIdsByFollowerId(me)).containsExactly(a);
        }
    }

    @Nested
    class 탈퇴하면_내가_맺은_팔로우와_받은_팔로우를_지운다 {

        @Test
        void 나와_상관없는_팔로우는_남긴다() {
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
