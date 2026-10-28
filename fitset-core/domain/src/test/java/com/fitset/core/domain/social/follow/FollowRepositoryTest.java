package com.fitset.core.domain.social.follow;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.fixture.social.FollowPersister;
import com.fitset.core.domain.fixture.user.UserPersister;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

class FollowRepositoryTest extends RepositoryTestSupport {

    @Autowired
    FollowRepository followRepository;

    private final UUID me = UUID.randomUUID();
    private final UUID a = UUID.randomUUID();
    private final UUID b = UUID.randomUUID();

    @Nested
    class 팔로워와_팔로잉은_최근에_맺은_순으로_준다 {

        @Test
        void 나를_팔로우한_사람만_최신순으로_온다() {
            FollowPersister.persistFollow(em, a, me);
            FollowPersister.persistFollow(em, b, me);
            FollowPersister.persistFollow(em, me, a);

            assertThat(followRepository.findFollowerPage(me, PageRequest.of(0, 20)).getContent())
                    .extracting(Follow::getFollowerId)
                    .containsExactly(b, a);
        }

        @Test
        void 내가_팔로우한_사람만_최신순으로_온다() {
            FollowPersister.persistFollow(em, me, a);
            FollowPersister.persistFollow(em, me, b);
            FollowPersister.persistFollow(em, a, me);

            assertThat(followRepository.findFollowingPage(me, PageRequest.of(0, 20)).getContent())
                    .extracting(Follow::getFolloweeId)
                    .containsExactly(b, a);
        }
    }

    @Nested
    class 추천은_프로필이_있는_사람을_팔로워_많은_순으로_준다 {

        @Test
        void 제외한_사람과_프로필_없는_사람은_빠지고_팔로워_0명도_온다() {
            UUID popular = UUID.randomUUID();
            UUID quiet = UUID.randomUUID();
            UUID noProfile = UUID.randomUUID();
            UserPersister.persistProfile(em, me, "나");
            UserPersister.persistProfile(em, popular, "인기인");
            UserPersister.persistProfile(em, quiet, "조용한사람");
            FollowPersister.persistFollow(em, a, popular);
            FollowPersister.persistFollow(em, b, popular);
            FollowPersister.persistFollow(em, a, noProfile);

            assertThat(followRepository.findRecommendedUserIds(List.of(me), PageRequest.of(0, 20)).getContent())
                    .containsExactly(popular, quiet);
        }
    }

    @Nested
    class 팔로워_수와_팔로우_여부는_고른_사람_안에서_본다 {

        @Test
        void 고른_사람별_팔로워_수를_센다() {
            FollowPersister.persistFollow(em, me, a);
            FollowPersister.persistFollow(em, b, a);
            FollowPersister.persistFollow(em, me, b);

            FollowerCounts counts = followRepository.countFollowersByUserIdIn(List.of(a));

            assertThat(counts).hasSize(1);
            assertThat(counts.countOf(a)).isEqualTo(2);
        }

        @Test
        void 고른_사람_중_내가_팔로우한_사람만_준다() {
            FollowPersister.persistFollow(em, me, a);
            FollowPersister.persistFollow(em, b, me);
            FollowPersister.persistFollow(em, a, b);

            assertThat(followRepository.findFolloweeIdsFollowedBy(me, List.of(a, b))).containsExactly(a);
            assertThat(followRepository.findFolloweeIdsByFollowerId(me)).containsExactly(a);
        }
    }

    @Nested
    class 탈퇴하면_내가_맺은_팔로우와_받은_팔로우를_지운다 {

        @Test
        void 나와_상관없는_팔로우는_남긴다() {
            FollowPersister.persistFollow(em, me, a);
            FollowPersister.persistFollow(em, b, me);
            FollowPersister.persistFollow(em, a, b);

            followRepository.deleteAllInvolvingUser(me);

            assertThat(followRepository.findFolloweeIdsByFollowerId(me)).isEmpty();
            assertThat(followRepository.findFollowerPage(me, PageRequest.of(0, 20))).isEmpty();
            assertThat(followRepository.findFolloweeIdsByFollowerId(a)).containsExactly(b);
        }
    }
}
