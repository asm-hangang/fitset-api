package com.fitset.core.social.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.social.domain.Follow;
import com.fitset.core.support.RepositoryTestSupport;
import com.fitset.core.user.domain.Nickname;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.fixture.user.UserProfileFixture;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("팔로워 수 리포지토리")
class FollowerCountRepositoryTest extends RepositoryTestSupport {

    private final UUID me = UUID.randomUUID();

    @Nested
    @DisplayName("팔로워 수를 고칠 때")
    class FollowerCount {

        private long followerCountOf(UUID userId) {
            em.flush();
            em.clear();
            return userProfileRepository.findByUserId(userId).orElseThrow().getFollowerCount();
        }

        @Test
        @DisplayName("새 프로필은 0 에서 시작하고 더하고 뺀 만큼 바뀐다")
        void addsDelta() {
            userProfileRepository.save(UserProfileFixture.profile(me));

            followerCountRepository.addFollowerCount(me, 1);
            followerCountRepository.addFollowerCount(me, 1);
            followerCountRepository.addFollowerCount(me, -1);

            assertThat(followerCountOf(me)).isEqualTo(1);
        }

        @Test
        @DisplayName("읽어 둔 프로필을 고쳐 저장해도 그사이 바뀐 팔로워 수를 덮어쓰지 않는다")
        void profileUpdateKeepsFollowerCount() {
            userProfileRepository.saveAndFlush(UserProfileFixture.profile(me, "본인"));
            UserProfile loaded = userProfileRepository.findByUserId(me).orElseThrow();

            followerCountRepository.addFollowerCount(me, 3);
            loaded.updateProfile(
                    new UserProfile.Details(
                            new Nickname("새이름"),
                            loaded.getProfileImageUrl(),
                            loaded.getGender(),
                            loaded.getBirthDate(),
                            loaded.getHeight(),
                            loaded.getWorkoutGoal(),
                            loaded.getLevel()),
                    LocalDate.of(2026, 12, 1));

            assertThat(followerCountOf(me)).isEqualTo(3);
        }

        @Test
        @DisplayName("탈퇴하는 사람이 팔로우하던 사람들만 하나씩 줄인다")
        void subtractsFolloweesOfWithdrawingUser() {
            UUID followee = UUID.randomUUID();
            UUID stranger = UUID.randomUUID();
            List.of(followee, stranger).forEach(userId -> {
                userProfileRepository.save(UserProfileFixture.profile(userId));
                followerCountRepository.addFollowerCount(userId, 2);
            });
            followRepository.save(new Follow(me, followee));

            followerCountRepository.decrementForFolloweesOf(me);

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
            followerCountRepository.addFollowerCount(drifted, 5);
            followerCountRepository.addFollowerCount(stale, 4);
            followerCountRepository.addFollowerCount(correct, 1);

            int reconciled = followerCountRepository.reconcileFollowerCounts();

            assertThat(reconciled).isEqualTo(2);
            assertThat(followerCountOf(drifted)).isEqualTo(2);
            assertThat(followerCountOf(stale)).isZero();
            assertThat(followerCountOf(correct)).isEqualTo(1);
        }
    }
}
