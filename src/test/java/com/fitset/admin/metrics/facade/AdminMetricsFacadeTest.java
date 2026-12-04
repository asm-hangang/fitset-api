package com.fitset.admin.metrics.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.admin.metrics.domain.DailyCounts;
import com.fitset.admin.metrics.domain.ExerciseStat;
import com.fitset.admin.metrics.domain.ExerciseStats;
import com.fitset.admin.metrics.domain.MetricsPeriod;
import com.fitset.admin.metrics.domain.ProfileSegment;
import com.fitset.admin.metrics.domain.ProfileSegments;
import com.fitset.admin.metrics.domain.ProviderCount;
import com.fitset.admin.metrics.domain.SignupFunnel;
import com.fitset.admin.metrics.domain.SocialMetricsSnapshot;
import com.fitset.admin.metrics.domain.UserMetricsSnapshot;
import com.fitset.admin.metrics.domain.UserWorkoutStat;
import com.fitset.admin.metrics.domain.WorkoutMetricsSnapshot;
import com.fitset.admin.metrics.domain.WorkoutTotal;
import com.fitset.admin.metrics.dto.SocialMetricsResponse;
import com.fitset.admin.metrics.dto.UserMetricsResponse;
import com.fitset.admin.metrics.dto.WorkoutMetricsResponse;
import com.fitset.admin.metrics.service.AdminMetricsService;
import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedCount;
import com.fitset.core.social.domain.FeedCounts;
import com.fitset.core.social.service.CommentService;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.domain.Gender;
import com.fitset.core.user.domain.Level;
import com.fitset.core.user.domain.WorkoutGoal;
import com.fitset.core.user.service.ProfileService;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.infra.media.MediaProperties;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("관리자 지표 파사드")
class AdminMetricsFacadeTest {

    @Mock
    AdminMetricsService adminMetricsService;

    @Mock
    ExerciseService exerciseService;

    @Mock
    ProfileService profileService;

    @Mock
    FeedService feedService;

    @Mock
    CommentService commentService;

    @Mock
    WorkoutService workoutService;

    AdminMetricsFacade adminMetricsFacade;

    @BeforeEach
    void setUp() {
        adminMetricsFacade = new AdminMetricsFacade(
                adminMetricsService,
                exerciseService,
                profileService,
                feedService,
                commentService,
                workoutService,
                new MediaProperties(ExerciseFixture.CDN_BASE_URL, ExerciseFixture.MEDIA_BUCKET));
    }

    @Nested
    @DisplayName("운동 지표를 조회할 때")
    class GetWorkoutMetrics {

        @Test
        @DisplayName("인기 종목에 이름·썸네일을, 주동근에 세트 수를 붙이고 기간의 날마다 값을 채운다")
        void attachesExerciseNamesMusclesAndFillsDays() {
            UUID benchId = UUID.randomUUID();
            UUID chestId = UUID.randomUUID();
            UUID tricepsId = UUID.randomUUID();
            Exercise bench = ExerciseFixture.benchPressEntity(benchId, UUID.randomUUID());
            ExerciseMuscles muscles =
                    new ExerciseMuscles(ExerciseFixture.benchPressMuscles(benchId, chestId, tricepsId));
            WorkoutTotal total = new WorkoutTotal(4, 2, 14400, new BigDecimal("4320.00"));
            ExerciseStats exerciseStats = new ExerciseStats(List.of(new ExerciseStat(benchId, 4, 2, 8)));

            given(adminMetricsService.getWorkoutStats(7))
                    .willReturn(new WorkoutMetricsSnapshot(
                            MetricsPeriod.recentDaysUntil(Instant.now(), 7),
                            total,
                            total,
                            exerciseStats,
                            exerciseStats,
                            List.of(),
                            DailyCounts.of(List.of()),
                            List.of(),
                            List.of()));
            given(exerciseService.getExercisesByIds(List.of(benchId))).willReturn(List.of(bench));
            given(exerciseService.getExerciseMusclesByExerciseIds(List.of(benchId)))
                    .willReturn(muscles);
            given(exerciseService.getMusclesByIds(muscles.muscleIds()))
                    .willReturn(List.of(
                            MuscleCategoryFixture.chestEntity(chestId),
                            MuscleCategoryFixture.tricepsEntity(tricepsId)));

            WorkoutMetricsResponse response = adminMetricsFacade.getWorkoutMetrics(7);

            assertThat(response.daily()).hasSize(7);
            assertThat(response.current().setCount()).isEqualTo(8);
            assertThat(response.current().totalDuration()).isEqualTo(14400);
            assertThat(response.topExercises())
                    .extracting(
                            WorkoutMetricsResponse.ExerciseResponse::name,
                            WorkoutMetricsResponse.ExerciseResponse::thumbnailUrl)
                    .containsExactly(
                            tuple(ExerciseFixture.BENCH_PRESS_NAME, ExerciseFixture.BENCH_PRESS_THUMBNAIL_URL));
            assertThat(response.muscles())
                    .extracting(
                            WorkoutMetricsResponse.MuscleResponse::muscleId,
                            WorkoutMetricsResponse.MuscleResponse::setCount)
                    .containsExactly(tuple(chestId, 8L));
            assertThat(response.durations()).hasSize(5);
        }
    }

    @Nested
    @DisplayName("사용자 지표를 조회할 때")
    class GetUserMetrics {

        @Test
        @DisplayName("가입 경로 합을 전체 사용자로 두고 운동을 많이 한 사용자에 닉네임을 붙인다")
        void sumsProvidersAndAttachesTopUserNicknames() {
            UUID topUser = UUID.randomUUID();
            given(adminMetricsService.getUserStats(30))
                    .willReturn(new UserMetricsSnapshot(
                            MetricsPeriod.recentDaysUntil(Instant.now(), 30),
                            DailyCounts.of(List.of()),
                            List.of(),
                            0,
                            0,
                            0,
                            0,
                            0,
                            new SignupFunnel(0, 0, 0),
                            List.of(new ProviderCount(AuthProvider.KAKAO, 5), new ProviderCount(AuthProvider.APPLE, 2)),
                            new ProfileSegments(List.of(
                                    new ProfileSegment(Gender.FEMALE, Level.BEGINNER, WorkoutGoal.STRENGTH, 2000, 6))),
                            List.of(new UserWorkoutStat(topUser, 9, 32400, new BigDecimal("9000.00")))));
            given(profileService.getProfilesByUserIds(List.of(topUser)))
                    .willReturn(List.of(UserProfileFixture.profile(topUser)));

            UserMetricsResponse response = adminMetricsFacade.getUserMetrics(30);

            assertThat(response.totalUserCount()).isEqualTo(7);
            assertThat(response.profileUserCount()).isEqualTo(6);
            assertThat(response.providers())
                    .extracting(
                            UserMetricsResponse.ProviderResponse::provider,
                            UserMetricsResponse.ProviderResponse::userCount)
                    .containsExactly(
                            tuple(AuthProvider.KAKAO, 5L),
                            tuple(AuthProvider.GOOGLE, 0L),
                            tuple(AuthProvider.APPLE, 2L));
            assertThat(response.topUsers())
                    .extracting(
                            UserMetricsResponse.TopUserResponse::nickname,
                            UserMetricsResponse.TopUserResponse::workoutCount)
                    .containsExactly(tuple(UserProfileFixture.nicknameOf(topUser), 9L));
            assertThat(response.daily()).hasSize(30);
        }
    }

    @Nested
    @DisplayName("소셜 지표를 조회할 때")
    class GetSocialMetrics {

        @Test
        @DisplayName("좋아요가 많은 피드에 제목·작성자·댓글 수를 붙인다")
        void attachesTitleAuthorAndCommentCountToMostLikedFeeds() {
            UUID author = UUID.randomUUID();
            Workout workout = FeedFixture.benchWorkout(author);
            Feed feed = FeedFixture.benchFeed(workout);
            List<UUID> feedIds = List.of(feed.getId());

            given(adminMetricsService.getSocialStats(30))
                    .willReturn(new SocialMetricsSnapshot(
                            MetricsPeriod.recentDaysUntil(Instant.now(), 30),
                            DailyCounts.of(List.of()),
                            DailyCounts.of(List.of()),
                            DailyCounts.of(List.of()),
                            DailyCounts.of(List.of()),
                            List.of(),
                            List.of(new FeedCount(feed.getId(), 12))));
            given(feedService.getFeedsByIds(feedIds)).willReturn(List.of(feed));
            given(commentService.countByFeedIds(feedIds))
                    .willReturn(new FeedCounts(List.of(new FeedCount(feed.getId(), 3))));
            given(workoutService.getWorkoutsByIds(List.of(workout.getId()))).willReturn(List.of(workout));
            given(exerciseService.getExerciseMusclesByExerciseIds(any())).willReturn(new ExerciseMuscles(List.of()));
            given(exerciseService.getMusclesByExerciseIds(any())).willReturn(List.of());
            given(profileService.getProfilesByUserIds(List.of(author)))
                    .willReturn(List.of(UserProfileFixture.profile(author)));

            SocialMetricsResponse response = adminMetricsFacade.getSocialMetrics(30);

            assertThat(response.topFeeds()).singleElement().satisfies(top -> {
                assertThat(top.nickname()).isEqualTo(UserProfileFixture.nicknameOf(author));
                assertThat(top.title()).isEqualTo("금요일 저녁 운동");
                assertThat(top.likeCount()).isEqualTo(12);
                assertThat(top.commentCount()).isEqualTo(3);
            });
            assertThat(response.daily()).hasSize(30);
            assertThat(response.visibilities()).hasSize(2);
        }
    }
}
