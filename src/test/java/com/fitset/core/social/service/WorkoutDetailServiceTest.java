package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.exercise.repository.ExerciseRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedReactionCounts;
import com.fitset.core.social.domain.FeedSharing;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.dto.WorkoutDetailResponse;
import com.fitset.core.social.dto.WorkoutDetailV2Response;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FeedCommentLikeRepository;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutExerciseSet;
import com.fitset.core.training.repository.WorkoutExerciseSetRepository;
import com.fitset.core.training.repository.WorkoutHeartRateRepository;
import com.fitset.core.training.repository.WorkoutRepository;
import com.fitset.core.user.domain.BodyWeightHistory;
import com.fitset.core.user.repository.BodyWeightHistoryRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("운동 기록 상세 서비스")
class WorkoutDetailServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    WorkoutRepository workoutRepository;

    @Mock
    FeedRepository feedRepository;

    @Mock
    FeedLikeRepository feedLikeRepository;

    @Mock
    FeedReactionCountReader feedReactionCountReader;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    BlockRepository blockRepository;

    @Mock
    FeedCommentRepository feedCommentRepository;

    @Mock
    FeedCommentLikeRepository feedCommentLikeRepository;

    @Mock
    UserProfileRepository userProfileRepository;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    ExerciseRepository exerciseRepository;

    @Mock
    ExerciseMuscleRepository exerciseMuscleRepository;

    @Mock
    MuscleCategoryRepository muscleCategoryRepository;

    @Mock
    WorkoutExerciseSetRepository workoutExerciseSetRepository;

    @Mock
    WorkoutHeartRateRepository workoutHeartRateRepository;

    @Mock
    BodyWeightHistoryRepository bodyWeightHistoryRepository;

    @InjectMocks
    WorkoutDetailService workoutDetailService;

    private void exerciseMusclesEmptyByDefault() {
        lenient().when(exerciseMuscleRepository.findByExerciseIdIn(any())).thenReturn(new ExerciseMuscles(List.of()));
    }

    @Nested
    @DisplayName("운동 기록 상세를 조회할 때")
    class GetWorkout {

        private final UUID owner = UUID.randomUUID();
        private final UUID stranger = UUID.randomUUID();
        private final UUID workoutId = UUID.randomUUID();
        private final UUID exerciseId = UUID.randomUUID();
        private final Workout workout = WorkoutFixture.benchWorkout(owner, workoutId, null, exerciseId);
        private final Exercise bench = ExerciseFixture.benchPressEntity(exerciseId, UUID.randomUUID());

        @BeforeEach
        void setUp() {
            exerciseMusclesEmptyByDefault();
        }

        private WorkoutDetailResponse getWorkout(UUID loginUserId) {
            return workoutDetailService.getWorkout(loginUserId, workoutId);
        }

        private void workoutExists() {
            given(workoutRepository.findByIdAndDeletedAtIsNull(workoutId)).willReturn(Optional.of(workout));
            lenient().when(exerciseRepository.findAllByIdIn(Set.of(exerciseId))).thenReturn(List.of(bench));
        }

        private void heartRateExists() {
            given(workoutHeartRateRepository.findByWorkoutId(workoutId))
                    .willReturn(Optional.of(WorkoutFixture.heartRate(workout)));
        }

        private void noFeed() {
            given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.empty());
        }

        private Feed feedExists(FeedVisibility visibility, boolean hideWeight, boolean hideHeartRate) {
            Feed feed = new Feed(workout, null, new FeedSharing(visibility, hideWeight, hideHeartRate));
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
            given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.of(feed));
            lenient()
                    .when(feedReactionCountReader.readAll(List.of(feed.getId())))
                    .thenReturn(FeedReactionCounts.of(List.of(), List.of()));

            return feed;
        }

        private void authorProfileExists() {
            given(userProfileRepository.findAllByUserIdIn(Set.of(owner)))
                    .willReturn(List.of(UserProfileFixture.profile(owner)));
        }

        @Test
        @DisplayName("존재하지 않는 기록이면 WORKOUT_NOT_FOUND 예외가 발생한다")
        void notFoundWhenWorkoutMissing() {
            given(workoutRepository.findByIdAndDeletedAtIsNull(workoutId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> getWorkout(owner))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_NOT_FOUND);
        }

        @Test
        @DisplayName("피드가 없는 기록을 남이 보면 WORKOUT_FORBIDDEN 예외가 발생한다")
        void forbiddenWhenStrangerViewsWithoutFeed() {
            workoutExists();
            noFeed();

            assertThatThrownBy(() -> getWorkout(stranger))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_FORBIDDEN);
        }

        @Test
        @DisplayName("피드가 없는 자기 기록이면 종목 이름이 붙은 기록을 숨김 없이 피드 없이 돌려준다")
        void returnsNothingHiddenWithoutFeedToOwner() {
            workoutExists();
            noFeed();

            WorkoutDetailResponse response = getWorkout(owner);

            assertThat(response.id()).isEqualTo(workoutId);
            assertThat(response.feed()).isNull();
            assertThat(response.calories()).isNull();
            assertThat(response.exercises()).singleElement().satisfies(exercise -> {
                assertThat(exercise.exerciseName()).isEqualTo(ExerciseFixture.BENCH_PRESS_NAME);
                assertThat(exercise.sets())
                        .extracting(WorkoutDetailResponse.SetResponse::weight)
                        .containsExactly(new BigDecimal("60.00"), new BigDecimal("60.00"));
            });
        }

        @Test
        @DisplayName("체중 기록이 있으면 칼로리를 계산한다")
        void calculatesCaloriesWhenBodyWeightExists() {
            workoutExists();
            noFeed();
            given(bodyWeightHistoryRepository.findFirstByUserIdAndMeasuredAtLessThanEqualOrderByMeasuredAtDesc(
                            owner, WorkoutFixture.STARTED_AT))
                    .willReturn(
                            Optional.of(new BodyWeightHistory(owner, new BigDecimal("70"), WorkoutFixture.STARTED_AT)));

            // 3.5 MET x 70kg x 1시간 = 245kcal
            assertThat(getWorkout(owner).calories()).isEqualTo(245);
        }

        @Test
        @DisplayName("종목별 최고 기록인 세트에 personalRecord 가 표시된다")
        void marksPersonalRecordSet() {
            workoutExists();
            noFeed();
            WorkoutExerciseSet firstSet =
                    workout.getExercises().getFirst().getSets().getFirst();
            given(workoutExerciseSetRepository.findPersonalRecordIdsByUserIdAndExerciseIdIn(owner, Set.of(exerciseId)))
                    .willReturn(List.of(firstSet.getId()));

            WorkoutDetailResponse response = getWorkout(owner);

            assertThat(response.exercises().getFirst().sets())
                    .extracting(WorkoutDetailResponse.SetResponse::personalRecord)
                    .containsExactly(true, false);
        }

        @Test
        @DisplayName("소유자는 최대 심박까지 본다")
        void ownerSeesMaxHeartRate() {
            workoutExists();
            noFeed();
            heartRateExists();

            assertThat(getWorkout(owner).heartRate().maxBpm()).isEqualTo(WorkoutFixture.MAX_BPM);
        }

        @Test
        @DisplayName("공개 피드면 남도 볼 수 있고 피드가 함께 온다")
        void strangerSeesFeedWhenPublic() {
            workoutExists();
            Feed feed = feedExists(FeedVisibility.PUBLIC, false, false);
            authorProfileExists();

            WorkoutDetailResponse.FeedResponse response = getWorkout(stranger).feed();

            assertThat(response.id()).isEqualTo(feed.getId());
            assertThat(response.author().userId()).isEqualTo(owner);
            assertThat(response.likedByMe()).isFalse();
            assertThat(response.comments()).isEmpty();
        }

        @Test
        @DisplayName("비공개 피드를 남이 보면 FEED_FORBIDDEN 예외가 발생한다")
        void feedForbiddenWhenStrangerViewsPrivate() {
            workoutExists();
            feedExists(FeedVisibility.PRIVATE, false, false);

            assertThatThrownBy(() -> getWorkout(stranger))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_FORBIDDEN);
        }

        @Test
        @DisplayName("차단 관계면 FEED_NOT_FOUND 예외가 발생한다")
        void feedNotFoundWhenBlocked() {
            workoutExists();
            feedExists(FeedVisibility.PUBLIC, false, false);
            given(blockRepository.existsBetween(stranger, owner)).willReturn(true);

            assertThatThrownBy(() -> getWorkout(stranger))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
        }

        @Test
        @DisplayName("무게와 심박을 숨긴 피드는 남에게 무게·1RM 을 가리고 심박은 조회하지도 않는다")
        void marksHiddenForStranger() {
            workoutExists();
            feedExists(FeedVisibility.PUBLIC, true, true);
            authorProfileExists();

            WorkoutDetailResponse response = getWorkout(stranger);

            assertThat(response.exercises().getFirst().sets()).allSatisfy(set -> {
                assertThat(set.weight()).isNull();
                assertThat(set.oneRepMax()).isNull();
            });
            assertThat(response.heartRate()).isNull();
            verify(workoutHeartRateRepository, never()).findByWorkoutId(any());
        }

        @Test
        @DisplayName("심박을 숨기지 않아도 남에게는 최대 심박을 가린다")
        void hidesMaxHeartRateFromStranger() {
            workoutExists();
            feedExists(FeedVisibility.PUBLIC, false, false);
            authorProfileExists();
            heartRateExists();

            WorkoutDetailResponse response = getWorkout(stranger);

            assertThat(response.heartRate().averageBpm()).isEqualTo(WorkoutFixture.AVERAGE_BPM);
            assertThat(response.heartRate().maxBpm()).isNull();
        }

        @Test
        @DisplayName("소유자에게는 숨긴 피드도 숨김으로 표시하지 않는다")
        void marksNothingHiddenForOwner() {
            workoutExists();
            feedExists(FeedVisibility.PUBLIC, true, true);
            authorProfileExists();

            heartRateExists();

            WorkoutDetailResponse response = getWorkout(owner);

            assertThat(response.exercises().getFirst().sets())
                    .extracting(WorkoutDetailResponse.SetResponse::weight)
                    .containsExactly(new BigDecimal("60.00"), new BigDecimal("60.00"));
            assertThat(response.heartRate().maxBpm()).isEqualTo(WorkoutFixture.MAX_BPM);
        }
    }

    @Nested
    @DisplayName("v2 운동 기록 상세를 조회할 때")
    class GetWorkoutV2 {

        private final UUID owner = UUID.randomUUID();
        private final UUID stranger = UUID.randomUUID();
        private final UUID workoutId = UUID.randomUUID();
        private final UUID exerciseId = UUID.randomUUID();
        private final Workout workout = WorkoutFixture.benchWorkout(owner, workoutId, null, exerciseId);
        private final Exercise bench = ExerciseFixture.benchPressEntity(exerciseId, UUID.randomUUID());

        private WorkoutDetailV2Response getWorkoutV2(UUID loginUserId) {
            return workoutDetailService.getWorkoutV2(loginUserId, workoutId);
        }

        private void workoutExists() {
            given(workoutRepository.findByIdAndDeletedAtIsNull(workoutId)).willReturn(Optional.of(workout));
            lenient().when(exerciseRepository.findAllByIdIn(Set.of(exerciseId))).thenReturn(List.of(bench));
        }

        private void heartRateExists() {
            given(workoutHeartRateRepository.findByWorkoutId(workoutId))
                    .willReturn(Optional.of(WorkoutFixture.heartRate(workout)));
        }

        private void noFeed() {
            given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.empty());
        }

        private Feed feedExists(FeedVisibility visibility, boolean hideWeight, boolean hideHeartRate) {
            Feed feed = new Feed(workout, null, new FeedSharing(visibility, hideWeight, hideHeartRate));
            ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
            given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.of(feed));

            return feed;
        }

        @Test
        @DisplayName("존재하지 않는 기록이면 WORKOUT_NOT_FOUND 예외가 발생한다")
        void notFoundWhenWorkoutMissing() {
            given(workoutRepository.findByIdAndDeletedAtIsNull(workoutId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> getWorkoutV2(owner))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_NOT_FOUND);
        }

        @Test
        @DisplayName("피드가 없는 기록을 남이 보면 WORKOUT_FORBIDDEN 예외가 발생한다")
        void forbiddenWhenStrangerViewsWithoutFeed() {
            workoutExists();
            noFeed();

            assertThatThrownBy(() -> getWorkoutV2(stranger))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_FORBIDDEN);
        }

        @Test
        @DisplayName("피드가 없는 자기 기록이면 기록을 숨김 없이 돌려주고 feedId 는 비운다")
        void returnsNothingHiddenWithoutFeedToOwner() {
            workoutExists();
            noFeed();

            WorkoutDetailV2Response response = getWorkoutV2(owner);

            assertThat(response.id()).isEqualTo(workoutId);
            assertThat(response.feedId()).isNull();
            assertThat(response.exercises()).singleElement().satisfies(exercise -> {
                assertThat(exercise.exerciseName()).isEqualTo(ExerciseFixture.BENCH_PRESS_NAME);
                assertThat(exercise.sets())
                        .extracting(WorkoutDetailV2Response.SetResponse::weight)
                        .containsExactly(new BigDecimal("60.00"), new BigDecimal("60.00"));
            });
        }

        @Test
        @DisplayName("공개 피드면 남도 볼 수 있고 피드는 식별자만 온다")
        void strangerSeesFeedIdWhenPublic() {
            workoutExists();
            Feed feed = feedExists(FeedVisibility.PUBLIC, false, false);

            assertThat(getWorkoutV2(stranger).feedId()).isEqualTo(feed.getId());
        }

        @Test
        @DisplayName("피드 글·댓글·좋아요는 조회하지 않는다")
        void doesNotReadFeedContent() {
            workoutExists();
            feedExists(FeedVisibility.PUBLIC, false, false);

            getWorkoutV2(stranger);

            verifyNoInteractions(
                    feedCommentRepository,
                    feedCommentLikeRepository,
                    feedLikeRepository,
                    feedReactionCountReader,
                    userProfileRepository,
                    exerciseMuscleRepository,
                    muscleCategoryRepository);
        }

        @Test
        @DisplayName("비공개 피드를 남이 보면 FEED_FORBIDDEN 예외가 발생한다")
        void feedForbiddenWhenStrangerViewsPrivate() {
            workoutExists();
            feedExists(FeedVisibility.PRIVATE, false, false);

            assertThatThrownBy(() -> getWorkoutV2(stranger))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_FORBIDDEN);
        }

        @Test
        @DisplayName("차단 관계면 FEED_NOT_FOUND 예외가 발생한다")
        void feedNotFoundWhenBlocked() {
            workoutExists();
            feedExists(FeedVisibility.PUBLIC, false, false);
            given(blockRepository.existsBetween(stranger, owner)).willReturn(true);

            assertThatThrownBy(() -> getWorkoutV2(stranger))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
        }

        @Test
        @DisplayName("무게와 심박을 숨긴 피드는 남에게 무게·1RM 을 가리고 심박은 조회하지도 않는다")
        void marksHiddenForStranger() {
            workoutExists();
            feedExists(FeedVisibility.PUBLIC, true, true);

            WorkoutDetailV2Response response = getWorkoutV2(stranger);

            assertThat(response.exercises().getFirst().sets()).allSatisfy(set -> {
                assertThat(set.weight()).isNull();
                assertThat(set.oneRepMax()).isNull();
            });
            assertThat(response.heartRate()).isNull();
            verify(workoutHeartRateRepository, never()).findByWorkoutId(any());
        }

        @Test
        @DisplayName("소유자에게는 숨긴 피드도 가리지 않고 최대 심박까지 보여 준다")
        void marksNothingHiddenForOwner() {
            workoutExists();
            feedExists(FeedVisibility.PUBLIC, true, true);
            heartRateExists();

            WorkoutDetailV2Response response = getWorkoutV2(owner);

            assertThat(response.exercises().getFirst().sets())
                    .extracting(WorkoutDetailV2Response.SetResponse::weight)
                    .containsExactly(new BigDecimal("60.00"), new BigDecimal("60.00"));
            assertThat(response.heartRate().maxBpm()).isEqualTo(WorkoutFixture.MAX_BPM);
        }

        @Test
        @DisplayName("종목별 최고 기록인 세트에 personalRecord 가 표시된다")
        void marksPersonalRecordSet() {
            workoutExists();
            noFeed();
            WorkoutExerciseSet firstSet =
                    workout.getExercises().getFirst().getSets().getFirst();
            given(workoutExerciseSetRepository.findPersonalRecordIdsByUserIdAndExerciseIdIn(owner, Set.of(exerciseId)))
                    .willReturn(List.of(firstSet.getId()));

            assertThat(getWorkoutV2(owner).exercises().getFirst().sets())
                    .extracting(WorkoutDetailV2Response.SetResponse::personalRecord)
                    .containsExactly(true, false);
        }
    }
}
