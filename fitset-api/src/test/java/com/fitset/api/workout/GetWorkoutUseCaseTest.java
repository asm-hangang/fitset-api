package com.fitset.api.workout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.api.fixture.workout.WorkoutFixture;
import com.fitset.api.social.member.service.UserReachabilityService;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.ExerciseRepository;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.fixture.exercise.ExerciseFixture;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.social.block.BlockRepository;
import com.fitset.core.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedLikeRepository;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.social.feed.FeedSharing;
import com.fitset.core.domain.social.feed.FeedVisibility;
import com.fitset.core.domain.user.body.BodyWeightHistory;
import com.fitset.core.domain.user.body.BodyWeightHistoryRepository;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutExerciseSet;
import com.fitset.core.domain.workout.WorkoutExerciseSetRepository;
import com.fitset.core.domain.workout.WorkoutHeartRateRepository;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetWorkoutUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) WorkoutRepository workoutRepository;
    @Mock WorkoutExerciseSetRepository workoutExerciseSetRepository;
    @Mock WorkoutHeartRateRepository workoutHeartRateRepository;
    @Mock ExerciseRepository exerciseRepository;
    @Mock ExerciseMuscleRepository exerciseMuscleRepository;
    @Mock MuscleCategoryRepository muscleCategoryRepository;
    @Mock BodyWeightHistoryRepository bodyWeightHistoryRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock FeedRepository feedRepository;
    @Mock FeedLikeRepository feedLikeRepository;
    @Mock FeedCommentRepository feedCommentRepository;
    @Mock FeedCommentLikeRepository feedCommentLikeRepository;
    @Mock BlockRepository blockRepository;
    @Mock UserReachabilityService userReachabilityService;
    @InjectMocks GetWorkoutUseCase getWorkoutUseCase;

    private final UUID owner = UUID.randomUUID();
    private final UUID stranger = UUID.randomUUID();
    private final UUID workoutId = UUID.randomUUID();
    private final UUID exerciseId = UUID.randomUUID();
    private final Workout workout = WorkoutFixture.benchWorkout(owner, workoutId, null, exerciseId);
    private final Exercise bench = ExerciseFixture.benchPressEntity(exerciseId, UUID.randomUUID());

    @BeforeEach
    void 종목_근육_매핑은_기본으로_비어_있다() {
        lenient().when(exerciseMuscleRepository.findByExerciseIdIn(any())).thenReturn(new ExerciseMuscles(List.of()));
    }

    private GetWorkoutUseCase.Output 조회(UUID viewer) {
        return getWorkoutUseCase.execute(new GetWorkoutUseCase.Input(viewer, workoutId));
    }

    private void 기록이_있다() {
        given(workoutRepository.findByIdAndDeletedAtIsNull(workoutId)).willReturn(Optional.of(workout));
    }

    private void 종목_정보가_있다() {
        given(exerciseRepository.findAllByIdIn(Set.of(exerciseId))).willReturn(List.of(bench));
    }

    private void 피드가_없다() {
        given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.empty());
    }

    private Feed 피드가_있다(FeedVisibility visibility, boolean hideWeight, boolean hideHeartRate) {
        Feed feed = new Feed(workout, null, new FeedSharing(visibility, hideWeight, hideHeartRate));
        given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.of(feed));

        return feed;
    }

    private void 피드_작성자_프로필이_있다() {
        given(userProfileRepository.findAllByUserIdIn(Set.of(owner)))
                .willReturn(List.of(UserProfileFixture.profile(owner)));
    }

    @Nested
    class 사용자는_자기_운동_기록_상세를_볼_수_있다 {

        @Test
        void 존재하지_않는_기록이면_WORKOUT_NOT_FOUND_예외() {
            given(workoutRepository.findByIdAndDeletedAtIsNull(workoutId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> 조회(owner))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_NOT_FOUND);
        }

        @Test
        void 피드가_없는_기록을_남이_보면_WORKOUT_FORBIDDEN_예외() {
            기록이_있다();
            피드가_없다();

            assertThatThrownBy(() -> 조회(stranger))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_FORBIDDEN);
        }

        @Test
        void 피드가_없으면_소유자에게_종목_이름이_붙은_기록을_피드_없이_돌려준다() {
            기록이_있다();
            피드가_없다();
            종목_정보가_있다();

            GetWorkoutUseCase.Output output = 조회(owner);

            assertThat(output.id()).isEqualTo(workoutId);
            assertThat(output.feed()).isNull();
            assertThat(output.calories()).isNull();
            assertThat(output.exercises()).singleElement()
                    .satisfies(exercise -> {
                        assertThat(exercise.exerciseName()).isEqualTo(ExerciseFixture.BENCH_PRESS_NAME);
                        assertThat(exercise.sets()).extracting(GetWorkoutUseCase.Output.Exercise.Set::weight)
                                .containsExactly(new BigDecimal("60.00"), new BigDecimal("60.00"));
                    });
        }

        @Test
        void 체중_기록이_있으면_칼로리를_계산한다() {
            기록이_있다();
            피드가_없다();
            종목_정보가_있다();
            given(bodyWeightHistoryRepository.findFirstByUserIdAndMeasuredAtLessThanEqualOrderByMeasuredAtDesc(
                    owner, WorkoutFixture.STARTED_AT))
                    .willReturn(Optional.of(new BodyWeightHistory(owner, new BigDecimal("70"), WorkoutFixture.STARTED_AT)));

            // 3.5 MET x 70kg x 1시간 = 245kcal
            assertThat(조회(owner).calories()).isEqualTo(245);
        }

        @Test
        void 종목별_최고_기록인_세트에_personalRecord_가_표시된다() {
            기록이_있다();
            피드가_없다();
            종목_정보가_있다();
            WorkoutExerciseSet firstSet = workout.getExercises().getFirst().getSets().getFirst();
            given(workoutExerciseSetRepository
                    .findFirstByUserIdAndExerciseIdAndRecordValueIsNotNullAndWorkoutExerciseWorkoutDeletedAtIsNullOrderByRecordValueDescCreatedAtAscIdAsc(
                            owner, bench.getId()))
                    .willReturn(Optional.of(firstSet));

            GetWorkoutUseCase.Output output = 조회(owner);

            assertThat(output.exercises().getFirst().sets()).extracting(GetWorkoutUseCase.Output.Exercise.Set::personalRecord)
                    .containsExactly(true, false);
        }

        @Test
        void 소유자는_숨김_피드여도_최대_심박까지_본다() {
            기록이_있다();
            종목_정보가_있다();
            피드가_있다(FeedVisibility.PUBLIC, true, true);
            피드_작성자_프로필이_있다();
            given(workoutHeartRateRepository.findByWorkoutId(workoutId))
                    .willReturn(Optional.of(WorkoutFixture.heartRate(workout)));

            GetWorkoutUseCase.Output output = 조회(owner);

            assertThat(output.heartRate().maxBpm()).isEqualTo(WorkoutFixture.MAX_BPM);
            assertThat(output.exercises().getFirst().sets()).extracting(GetWorkoutUseCase.Output.Exercise.Set::weight)
                    .doesNotContainNull();
        }
    }

    @Nested
    class 사용자는_피드가_공개된_남의_기록을_볼_수_있다 {

        @Test
        void 공개_피드면_남도_볼_수_있고_피드가_함께_온다() {
            기록이_있다();
            종목_정보가_있다();
            Feed feed = FeedFixture.benchFeed(workout);
            given(feedRepository.findByWorkoutId(workoutId)).willReturn(Optional.of(feed));
            피드_작성자_프로필이_있다();

            GetWorkoutUseCase.Output output = 조회(stranger);

            assertThat(output.feed().id()).isEqualTo(feed.getId());
            assertThat(output.feed().author().userId()).isEqualTo(owner);
            assertThat(output.feed().likedByMe()).isFalse();
            assertThat(output.feed().comments()).isEmpty();
        }

        @Test
        void 비공개_피드를_남이_보면_FEED_FORBIDDEN_예외() {
            기록이_있다();
            피드가_있다(FeedVisibility.PRIVATE, false, false);

            assertThatThrownBy(() -> 조회(stranger))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_FORBIDDEN);
        }

        @Test
        void 차단_관계면_FEED_NOT_FOUND_예외() {
            기록이_있다();
            피드가_있다(FeedVisibility.PUBLIC, false, false);
            given(blockRepository.existsBetween(stranger, owner)).willReturn(true);

            assertThatThrownBy(() -> 조회(stranger))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
        }

        @Test
        void 무게를_숨긴_피드는_남에게_무게와_1RM_을_가린다() {
            기록이_있다();
            종목_정보가_있다();
            피드가_있다(FeedVisibility.PUBLIC, true, false);
            피드_작성자_프로필이_있다();

            GetWorkoutUseCase.Output output = 조회(stranger);

            assertThat(output.exercises().getFirst().sets())
                    .allSatisfy(set -> {
                        assertThat(set.weight()).isNull();
                        assertThat(set.oneRepMax()).isNull();
                    });
        }

        @Test
        void 심박을_숨긴_피드는_남에게_심박을_주지_않고_조회하지도_않는다() {
            기록이_있다();
            종목_정보가_있다();
            피드가_있다(FeedVisibility.PUBLIC, false, true);
            피드_작성자_프로필이_있다();

            GetWorkoutUseCase.Output output = 조회(stranger);

            assertThat(output.heartRate()).isNull();
            verify(workoutHeartRateRepository, never()).findByWorkoutId(any());
        }

        @Test
        void 심박을_공개한_피드라도_남에게는_최대_심박을_가린다() {
            기록이_있다();
            종목_정보가_있다();
            피드가_있다(FeedVisibility.PUBLIC, false, false);
            피드_작성자_프로필이_있다();
            given(workoutHeartRateRepository.findByWorkoutId(workoutId))
                    .willReturn(Optional.of(WorkoutFixture.heartRate(workout)));

            GetWorkoutUseCase.Output output = 조회(stranger);

            assertThat(output.heartRate().averageBpm()).isEqualTo(WorkoutFixture.AVERAGE_BPM);
            assertThat(output.heartRate().maxBpm()).isNull();
        }
    }
}
