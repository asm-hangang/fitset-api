package com.fitset.domain.social.feed.detail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.dto.WorkoutDetailResponse;
import com.fitset.domain.exercise.Exercise;
import com.fitset.domain.exercise.ExerciseRepository;
import com.fitset.domain.social.block.BlockRepository;
import com.fitset.domain.social.feed.Feed;
import com.fitset.domain.social.feed.FeedRepository;
import com.fitset.domain.social.feed.FeedSharing;
import com.fitset.domain.social.feed.FeedVisibility;
import com.fitset.domain.training.workout.Workout;
import com.fitset.domain.training.workout.WorkoutExerciseSet;
import com.fitset.domain.training.workout.WorkoutExerciseSetRepository;
import com.fitset.domain.training.workout.WorkoutHeartRateRepository;
import com.fitset.domain.training.workout.WorkoutRepository;
import com.fitset.domain.user.body.BodyWeightHistoryRepository;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.training.workout.WorkoutFixture;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetErrorResponseException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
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

    @Mock(answer = Answers.CALLS_REAL_METHODS) WorkoutRepository workoutRepository;
    @Mock FeedRepository feedRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) BlockRepository blockRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) ExerciseRepository exerciseRepository;
    @Mock WorkoutExerciseSetRepository workoutExerciseSetRepository;
    @Mock WorkoutHeartRateRepository workoutHeartRateRepository;
    @Mock BodyWeightHistoryRepository bodyWeightHistoryRepository;
    @InjectMocks WorkoutDetailService workoutDetailService;

    @Nested
    @DisplayName("운동 기록 상세를 조회할 때")
    class GetWorkout {

        private final UUID owner = UUID.randomUUID();
        private final UUID stranger = UUID.randomUUID();
        private final UUID workoutId = UUID.randomUUID();
        private final UUID exerciseId = UUID.randomUUID();
        private final Workout workout = WorkoutFixture.benchWorkout(owner, workoutId, null, exerciseId);
        private final Exercise bench = ExerciseFixture.benchPressEntity(exerciseId, UUID.randomUUID());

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

            return feed;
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
        @DisplayName("피드가 없는 자기 기록이면 기록을 숨김 없이 돌려주고 feedId 는 비운다")
        void returnsNothingHiddenWithoutFeedToOwner() {
            workoutExists();
            noFeed();

            WorkoutDetailResponse response = getWorkout(owner);

            assertThat(response.id()).isEqualTo(workoutId);
            assertThat(response.feedId()).isNull();
            assertThat(response.exercises()).singleElement()
                    .satisfies(exercise -> {
                        assertThat(exercise.exerciseName()).isEqualTo(ExerciseFixture.BENCH_PRESS_NAME);
                        assertThat(exercise.sets()).extracting(WorkoutDetailResponse.SetResponse::weight)
                                .containsExactly(new BigDecimal("60.00"), new BigDecimal("60.00"));
                    });
        }

        @Test
        @DisplayName("공개 피드면 남도 볼 수 있고 피드는 식별자만 온다")
        void strangerSeesFeedIdWhenPublic() {
            workoutExists();
            Feed feed = feedExists(FeedVisibility.PUBLIC, false, false);

            assertThat(getWorkout(stranger).feedId()).isEqualTo(feed.getId());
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

            WorkoutDetailResponse response = getWorkout(stranger);

            assertThat(response.exercises().getFirst().sets())
                    .allSatisfy(set -> {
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

            WorkoutDetailResponse response = getWorkout(owner);

            assertThat(response.exercises().getFirst().sets())
                    .extracting(WorkoutDetailResponse.SetResponse::weight)
                    .containsExactly(new BigDecimal("60.00"), new BigDecimal("60.00"));
            assertThat(response.heartRate().maxBpm()).isEqualTo(WorkoutFixture.MAX_BPM);
        }

        @Test
        @DisplayName("종목별 최고 기록인 세트에 personalRecord 가 표시된다")
        void marksPersonalRecordSet() {
            workoutExists();
            noFeed();
            WorkoutExerciseSet firstSet = workout.getExercises().getFirst().getSets().getFirst();
            given(workoutExerciseSetRepository.findPersonalRecordIdsByUserIdAndExerciseIdIn(owner, Set.of(exerciseId)))
                    .willReturn(List.of(firstSet.getId()));

            assertThat(getWorkout(owner).exercises().getFirst().sets())
                    .extracting(WorkoutDetailResponse.SetResponse::personalRecord)
                    .containsExactly(true, false);
        }
    }
}
