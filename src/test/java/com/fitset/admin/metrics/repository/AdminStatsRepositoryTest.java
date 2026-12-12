package com.fitset.admin.metrics.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.admin.metrics.domain.DailyCount;
import com.fitset.admin.metrics.domain.DailyWorkout;
import com.fitset.admin.metrics.domain.ExerciseStat;
import com.fitset.admin.metrics.domain.ProfileSegment;
import com.fitset.admin.metrics.domain.ProviderCount;
import com.fitset.admin.metrics.domain.UserWorkoutStat;
import com.fitset.admin.metrics.domain.VisibilityCount;
import com.fitset.admin.metrics.domain.WorkoutDurationCount;
import com.fitset.admin.metrics.domain.WorkoutTimeSlot;
import com.fitset.admin.metrics.domain.WorkoutTotal;
import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedCount;
import com.fitset.core.social.domain.FeedLike;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.domain.Follow;
import com.fitset.core.support.RepositoryTestSupport;
import com.fitset.core.user.domain.Gender;
import com.fitset.core.user.domain.Level;
import com.fitset.core.user.domain.WorkoutGoal;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.fixture.user.UserFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Limit;

@DisplayName("관리자 통계 리포지토리")
class AdminStatsRepositoryTest extends RepositoryTestSupport {

    @Autowired
    AdminStatsRepository adminStatsRepository;

    private final UUID me = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private Exercise bench;

    @BeforeEach
    void setUp() {
        bench = saveBenchPress();
    }

    private UUID workoutOf(UUID userId, String startedAt) {
        Instant start = Instant.parse(startedAt);
        return workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(userId, null, bench.getId(), start, start.plusSeconds(3900)))
                .getId();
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

            assertThat(adminStatsRepository.findDailySignupsSince(since))
                    .singleElement()
                    .isEqualTo(new DailyCount(LocalDate.now(ZoneId.of("Asia/Seoul")), 2));
            assertThat(adminStatsRepository.findDailySignupsSince(Instant.now().plus(1, ChronoUnit.HOURS)))
                    .isEmpty();
        }
    }

    @Nested
    @DisplayName("일별 운동을 셀 때")
    class FindDailyWorkoutsSince {

        @Test
        @DisplayName("지운 기록과 기준 시각 전 기록은 빠진다")
        void excludesDeletedAndBeforeSince() {
            workoutOf(me, "2026-07-02T16:00:00Z");
            workoutOf(me, "2026-07-03T09:00:00Z");
            workoutOf(other, "2026-07-03T14:59:00Z");
            workoutOf(other, "2026-07-03T15:00:00Z");
            workoutRepository
                    .findByIdAndDeletedAtIsNull(workoutOf(other, "2026-07-03T10:00:00Z"))
                    .orElseThrow()
                    .deleteBy(other, Instant.now());
            workoutOf(me, "2026-06-30T09:00:00Z");

            assertThat(adminStatsRepository.findDailyWorkoutsSince(Instant.parse("2026-07-01T00:00:00Z")))
                    .containsExactlyInAnyOrder(
                            new DailyWorkout(LocalDate.parse("2026-07-03"), 3, 2, 10800, new BigDecimal("3240.00")),
                            new DailyWorkout(LocalDate.parse("2026-07-04"), 1, 1, 3600, new BigDecimal("1080.00")));
        }
    }

    @Nested
    @DisplayName("기간의 운동 합계를 셀 때")
    class FindWorkoutTotalBetween {

        @Test
        @DisplayName("기간 안의 지우지 않은 기록만 세고 시간·볼륨을 더한다")
        void sumsWorkoutsInPeriodExceptDeleted() {
            workoutOf(me, "2026-07-03T09:00:00Z");
            workoutOf(other, "2026-07-03T10:00:00Z");
            workoutRepository
                    .findByIdAndDeletedAtIsNull(workoutOf(other, "2026-07-03T11:00:00Z"))
                    .orElseThrow()
                    .deleteBy(other, Instant.now());
            workoutOf(me, "2026-07-05T09:00:00Z");

            assertThat(adminStatsRepository.findWorkoutTotalBetween(
                            Instant.parse("2026-07-03T00:00:00Z"), Instant.parse("2026-07-04T00:00:00Z")))
                    .isEqualTo(new WorkoutTotal(2, 2, 7200, new BigDecimal("2160.00")));
        }

        @Test
        @DisplayName("기록이 없으면 0 을 돌려준다")
        void zeroWhenNoWorkouts() {
            WorkoutTotal total = adminStatsRepository.findWorkoutTotalBetween(
                    Instant.parse("2026-07-03T00:00:00Z"), Instant.parse("2026-07-04T00:00:00Z"));

            assertThat(total.workoutCount()).isZero();
            assertThat(total.totalDuration()).isZero();
            assertThat(total.totalVolume()).isEqualByComparingTo(BigDecimal.ZERO);
        }
    }

    @Nested
    @DisplayName("기록 내용을 셀 때")
    class FindWorkoutContents {

        private final Instant since = Instant.parse("2026-07-03T00:00:00Z");
        private final Instant until = Instant.parse("2026-07-05T00:00:00Z");

        @BeforeEach
        void setUp() {
            workoutOf(me, "2026-07-03T09:00:00Z");
            workoutOf(me, "2026-07-03T15:30:00Z");
            workoutOf(other, "2026-07-04T01:00:00Z");
            workoutOf(other, "2026-07-06T01:00:00Z");
        }

        @Test
        @DisplayName("세트 수를 KST 날짜별로 센다")
        void countsSetsByKstDate() {
            assertThat(adminStatsRepository.findDailySetsBetween(since, until))
                    .containsExactlyInAnyOrder(
                            new DailyCount(LocalDate.parse("2026-07-03"), 2),
                            new DailyCount(LocalDate.parse("2026-07-04"), 4));
        }

        @Test
        @DisplayName("종목별로 수행 기록 수·사용자 수·세트 수를 센다")
        void countsExerciseStats() {
            assertThat(adminStatsRepository.findExerciseStatsBetween(since, until))
                    .containsExactly(new ExerciseStat(bench.getId(), 3, 2, 6));
        }

        @Test
        @DisplayName("KST 요일·시각별로 기록 수를 센다")
        void countsByKstDayOfWeekAndHour() {
            assertThat(adminStatsRepository.findWorkoutTimeSlotsBetween(since, until))
                    .containsExactlyInAnyOrder(
                            new WorkoutTimeSlot(DayOfWeek.FRIDAY, 18, 1),
                            new WorkoutTimeSlot(DayOfWeek.SATURDAY, 0, 1),
                            new WorkoutTimeSlot(DayOfWeek.SATURDAY, 10, 1));
        }

        @Test
        @DisplayName("운동 시간을 10분 단위로 묶어 센다")
        void countsDurationsByTenMinutes() {
            assertThat(adminStatsRepository.findWorkoutDurationsBetween(since, until))
                    .containsExactly(new WorkoutDurationCount(6, 3));
        }

        @Test
        @DisplayName("기간에 운동한 사용자를 중복 없이 센다")
        void countsDistinctActiveUsers() {
            assertThat(adminStatsRepository.countActiveUsersBetween(since, until))
                    .isEqualTo(2);
            assertThat(adminStatsRepository.countActiveUsersBetween(Instant.parse("2026-07-04T00:00:00Z"), until))
                    .isEqualTo(1);
        }

        @Test
        @DisplayName("운동을 많이 한 사용자부터 돌려준다")
        void topUsersByWorkoutCount() {
            assertThat(adminStatsRepository.findTopWorkoutUsersBetween(since, until, Limit.of(1)))
                    .containsExactly(new UserWorkoutStat(me, 2, 7200, new BigDecimal("2160.00")));
        }
    }

    @Nested
    @DisplayName("사용자 분포를 셀 때")
    class FindUserDistributions {

        private final Instant since = Instant.now().minus(1, ChronoUnit.HOURS);
        private final Instant until = Instant.now().plus(1, ChronoUnit.HOURS);

        @Test
        @DisplayName("기간에 가입한 사용자 중 프로필을 만든 사람과 운동한 사람을 센다")
        void countsSignupFunnel() {
            UUID profiled =
                    userRepository.save(UserFixture.userEntity("a@fitset.app")).getId();
            UUID worked =
                    userRepository.save(UserFixture.userEntity("b@fitset.app")).getId();
            userRepository.save(UserFixture.userEntity("c@fitset.app"));
            userProfileRepository.save(UserProfileFixture.profile(profiled, "가입자하나"));
            userProfileRepository.save(UserProfileFixture.profile(worked, "가입자둘"));
            workoutOf(worked, "2026-07-03T09:00:00Z");
            workoutOf(worked, "2026-07-04T09:00:00Z");

            assertThat(adminStatsRepository.countSignupsBetween(since, until)).isEqualTo(3);
            assertThat(adminStatsRepository.countProfilesSignedUpBetween(since, until))
                    .isEqualTo(2);
            assertThat(adminStatsRepository.countWorkoutUsersSignedUpBetween(since, until))
                    .isEqualTo(1);
        }

        @Test
        @DisplayName("가입 경로와 프로필 속성별로 사용자를 센다")
        void countsProvidersAndProfileSegments() {
            UUID first =
                    userRepository.save(UserFixture.userEntity("a@fitset.app")).getId();
            UUID second =
                    userRepository.save(UserFixture.userEntity("b@fitset.app")).getId();
            userProfileRepository.save(UserProfileFixture.profile(first, "가입자하나"));
            userProfileRepository.save(UserProfileFixture.profile(second, "가입자둘"));

            assertThat(adminStatsRepository.findProviderCounts())
                    .containsExactly(new ProviderCount(AuthProvider.KAKAO, 2));
            assertThat(adminStatsRepository.findProfileSegments())
                    .containsExactly(
                            new ProfileSegment(Gender.MALE, Level.INTERMEDIATE, WorkoutGoal.HYPERTROPHY, 1998, 2));
        }
    }

    @Nested
    @DisplayName("소셜 활동을 셀 때")
    class FindSocialActivities {

        private final Instant since = Instant.now().minus(1, ChronoUnit.HOURS);
        private final Instant until = Instant.now().plus(1, ChronoUnit.HOURS);
        private final LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));

        @Test
        @DisplayName("피드·댓글·좋아요·팔로우를 KST 날짜별로 센다")
        void countsDailyActivities() {
            UUID feedId = saveBenchFeed(me, bench);
            feedCommentRepository.save(new FeedComment(feedId, other, "멋져요"));
            feedCommentRepository.save(new FeedComment(feedId, me, "고마워요"));
            feedLikeRepository.save(new FeedLike(feedId, other));
            followRepository.save(new Follow(other, me));

            assertThat(adminStatsRepository.findDailyFeedsBetween(since, until))
                    .containsExactly(new DailyCount(today, 1));
            assertThat(adminStatsRepository.findDailyCommentsBetween(since, until))
                    .containsExactly(new DailyCount(today, 2));
            assertThat(adminStatsRepository.findDailyLikesBetween(since, until))
                    .containsExactly(new DailyCount(today, 1));
            assertThat(adminStatsRepository.findDailyFollowsBetween(since, until))
                    .containsExactly(new DailyCount(today, 1));
            assertThat(adminStatsRepository.findDailyFeedsBetween(until, until.plus(1, ChronoUnit.HOURS)))
                    .isEmpty();
        }

        @Test
        @DisplayName("공개 범위별 피드 수와 좋아요가 많은 피드를 센다")
        void countsVisibilitiesAndMostLikedFeeds() {
            UUID popular = saveBenchFeed(me, bench, FeedVisibility.PUBLIC, false);
            UUID quiet = saveBenchFeed(other, bench, FeedVisibility.PRIVATE, false);
            UUID third = UUID.randomUUID();
            feedLikeRepository.save(new FeedLike(popular, other));
            feedLikeRepository.save(new FeedLike(popular, third));
            feedLikeRepository.save(new FeedLike(quiet, me));

            assertThat(adminStatsRepository.findFeedVisibilitiesBetween(since, until))
                    .containsExactlyInAnyOrder(
                            new VisibilityCount(FeedVisibility.PUBLIC, 1),
                            new VisibilityCount(FeedVisibility.PRIVATE, 1));
            assertThat(adminStatsRepository.findMostLikedFeedsBetween(since, until, Limit.of(2)))
                    .containsExactly(new FeedCount(popular, 2), new FeedCount(quiet, 1));
        }
    }
}
