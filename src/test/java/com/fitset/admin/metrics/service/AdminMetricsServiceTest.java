package com.fitset.admin.metrics.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.fitset.admin.metrics.domain.ExerciseStat;
import com.fitset.admin.metrics.domain.ProfileSegment;
import com.fitset.admin.metrics.domain.ProviderCount;
import com.fitset.admin.metrics.domain.UserWorkoutStat;
import com.fitset.admin.metrics.domain.WorkoutTotal;
import com.fitset.admin.metrics.dto.SocialMetricsResponse;
import com.fitset.admin.metrics.dto.UserMetricsResponse;
import com.fitset.admin.metrics.dto.WorkoutMetricsResponse;
import com.fitset.admin.metrics.repository.AdminStatsRepository;
import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.exercise.repository.ExerciseRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedCount;
import com.fitset.core.social.domain.FeedCounts;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.repository.WorkoutRepository;
import com.fitset.core.user.domain.Gender;
import com.fitset.core.user.domain.Level;
import com.fitset.core.user.domain.WorkoutGoal;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.infra.media.MediaProperties;
import java.math.BigDecimal;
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
@DisplayName("관리자 지표 서비스")
class AdminMetricsServiceTest {

    @Mock
    AdminStatsRepository adminStatsRepository;

    @Mock
    ExerciseRepository exerciseRepository;

    @Mock
    ExerciseMuscleRepository exerciseMuscleRepository;

    @Mock
    MuscleCategoryRepository muscleCategoryRepository;

    @Mock
    UserProfileRepository userProfileRepository;

    @Mock
    FeedRepository feedRepository;

    @Mock
    WorkoutRepository workoutRepository;

    @Mock
    FeedCommentRepository feedCommentRepository;

    AdminMetricsService adminMetricsService;

    @BeforeEach
    void setUp() {
        adminMetricsService = new AdminMetricsService(
                adminStatsRepository,
                exerciseRepository,
                exerciseMuscleRepository,
                muscleCategoryRepository,
                userProfileRepository,
                feedRepository,
                workoutRepository,
                feedCommentRepository,
                new MediaProperties(ExerciseFixture.CDN_BASE_URL, ExerciseFixture.MEDIA_BUCKET));
    }

    @Nested
    @DisplayName("운동 지표를 조회할 때")
    class GetWorkoutMetrics {

        @Test
        @DisplayName("인기 종목에 이름·썸네일을, 주동근에 세트 수를 붙이고 기간의 날마다 값을 채운다")
        void attachesExerciseNamesMusclesAndFillsDays() {
            // given
            UUID benchId = UUID.randomUUID();
            UUID chestId = UUID.randomUUID();
            UUID tricepsId = UUID.randomUUID();
            Exercise bench = ExerciseFixture.benchPressEntity(benchId, UUID.randomUUID());
            ExerciseMuscles muscles =
                    new ExerciseMuscles(ExerciseFixture.benchPressMuscles(benchId, chestId, tricepsId));
            given(adminStatsRepository.findWorkoutTotalBetween(any(), any()))
                    .willReturn(new WorkoutTotal(4, 2, 14400, new BigDecimal("4320.00")));
            given(adminStatsRepository.findExerciseStatsBetween(any(), any()))
                    .willReturn(List.of(new ExerciseStat(benchId, 4, 2, 8)));
            given(exerciseRepository.findAllByIdIn(List.of(benchId))).willReturn(List.of(bench));
            given(exerciseMuscleRepository.findByExerciseIdIn(List.of(benchId))).willReturn(muscles);
            given(muscleCategoryRepository.findAllByIdIn(muscles.muscleIds()))
                    .willReturn(List.of(
                            MuscleCategoryFixture.chestEntity(chestId),
                            MuscleCategoryFixture.tricepsEntity(tricepsId)));

            // when
            WorkoutMetricsResponse response = adminMetricsService.getWorkoutMetrics(7);

            // then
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
            // given
            UUID topUser = UUID.randomUUID();
            given(adminStatsRepository.findProviderCounts())
                    .willReturn(List.of(
                            new ProviderCount(AuthProvider.KAKAO, 5), new ProviderCount(AuthProvider.APPLE, 2)));
            given(adminStatsRepository.findProfileSegments())
                    .willReturn(
                            List.of(new ProfileSegment(Gender.FEMALE, Level.BEGINNER, WorkoutGoal.STRENGTH, 2000, 6)));
            given(adminStatsRepository.findTopWorkoutUsersBetween(any(), any(), any()))
                    .willReturn(List.of(new UserWorkoutStat(topUser, 9, 32400, new BigDecimal("9000.00"))));
            given(userProfileRepository.findAllByUserIdIn(List.of(topUser)))
                    .willReturn(List.of(UserProfileFixture.profile(topUser)));

            // when
            UserMetricsResponse response = adminMetricsService.getUserMetrics(30);

            // then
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
            // given
            UUID author = UUID.randomUUID();
            Workout workout = FeedFixture.benchWorkout(author);
            Feed feed = FeedFixture.benchFeed(workout);
            List<UUID> feedIds = List.of(feed.getId());
            given(adminStatsRepository.findMostLikedFeedsBetween(any(), any(), any()))
                    .willReturn(List.of(new FeedCount(feed.getId(), 12)));
            given(feedRepository.findAllByIdIn(feedIds)).willReturn(List.of(feed));
            given(feedCommentRepository.countAllByFeedIdIn(feedIds))
                    .willReturn(new FeedCounts(List.of(new FeedCount(feed.getId(), 3))));
            given(workoutRepository.findAllByIdIn(List.of(workout.getId()))).willReturn(List.of(workout));
            given(exerciseMuscleRepository.findByExerciseIdIn(any())).willReturn(new ExerciseMuscles(List.of()));
            given(muscleCategoryRepository.findAllByExerciseIdIn(any())).willReturn(List.of());
            given(userProfileRepository.findAllByUserIdIn(List.of(author)))
                    .willReturn(List.of(UserProfileFixture.profile(author)));

            // when
            SocialMetricsResponse response = adminMetricsService.getSocialMetrics(30);

            // then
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
