package com.fitset.api.workout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.workout.WorkoutFixture;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.ExerciseRepository;
import com.fitset.core.domain.fixture.exercise.ExerciseFixture;
import com.fitset.core.domain.routine.RoutineRepository;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutHeartRateRepository;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class CreateWorkoutUseCaseTest {

    @Mock WorkoutRepository workoutRepository;
    @Mock WorkoutHeartRateRepository workoutHeartRateRepository;
    @Mock FeedRepository feedRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock RoutineRepository routineRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) ExerciseRepository exerciseRepository;
    @InjectMocks CreateWorkoutUseCase createWorkoutUseCase;

    private final UUID owner = UUID.randomUUID();
    private final UUID routineId = UUID.randomUUID();
    private final UUID exerciseId = UUID.randomUUID();
    private final UUID workoutId = UUID.randomUUID();

    private void 처음_보내는_요청이다(CreateWorkoutUseCase.Input input) {
        given(workoutRepository.findByUserIdAndClientId(owner, input.clientId())).willReturn(Optional.empty());
        given(exerciseRepository.findAllByIdIn(Set.of(exerciseId)))
                .willReturn(List.of(ExerciseFixture.benchPressEntity(exerciseId, UUID.randomUUID())));
        given(workoutRepository.save(any())).willAnswer(invocation -> {
            Workout workout = invocation.getArgument(0);
            ReflectionTestUtils.setField(workout, "id", workoutId);
            return workout;
        });
    }

    private Workout 같은_clientId_로_이미_저장된_기록이_있다(CreateWorkoutUseCase.Input input) {
        Workout saved = WorkoutFixture.benchWorkout(owner, workoutId, routineId, exerciseId);
        given(workoutRepository.findByUserIdAndClientId(owner, input.clientId())).willReturn(Optional.of(saved));

        return saved;
    }

    @Nested
    class 사용자는_운동_기록을_저장할_수_있다 {

        @Test
        void 처음_요청이면_저장하고_피드를_만들고_id_를_돌려준다() {
            CreateWorkoutUseCase.Input input = WorkoutFixture.benchWorkoutRequest(routineId, exerciseId).toInput(owner);
            처음_보내는_요청이다(input);

            CreateWorkoutUseCase.Output output = createWorkoutUseCase.execute(input);

            assertThat(output.workoutId()).isEqualTo(workoutId);
            verify(feedRepository).save(any());
        }

        @Test
        void 저장_전에_루틴과_종목이_있는지_확인한다() {
            CreateWorkoutUseCase.Input input = WorkoutFixture.benchWorkoutRequest(routineId, exerciseId).toInput(owner);
            처음_보내는_요청이다(input);

            createWorkoutUseCase.execute(input);

            verify(routineRepository).verifyExistsByIdAndDeletedAtIsNull(routineId);
            verify(exerciseRepository).getAllByIdIn(Set.of(exerciseId));
        }

        @Test
        void 심박_요약이_없으면_심박을_저장하지_않는다() {
            CreateWorkoutUseCase.Input input = WorkoutFixture.benchWorkoutRequest(routineId, exerciseId).toInput(owner);
            처음_보내는_요청이다(input);

            createWorkoutUseCase.execute(input);

            verify(workoutHeartRateRepository, never()).save(any());
        }

        @Test
        void 심박_요약이_있으면_심박도_함께_저장한다() {
            CreateWorkoutUseCase.Input input =
                    WorkoutFixture.benchWorkoutRequestWithHeartRate(exerciseId, false).toInput(owner);
            처음_보내는_요청이다(input);

            createWorkoutUseCase.execute(input);

            verify(workoutHeartRateRepository).save(any());
        }

        @Test
        void 없는_루틴이면_ROUTINE_NOT_FOUND_예외이고_저장하지_않는다() {
            CreateWorkoutUseCase.Input input = WorkoutFixture.benchWorkoutRequest(routineId, exerciseId).toInput(owner);
            given(workoutRepository.findByUserIdAndClientId(owner, input.clientId())).willReturn(Optional.empty());
            willThrow(new FitsetClientErrorException(ClientErrorCode.ROUTINE_NOT_FOUND))
                    .given(routineRepository).verifyExistsByIdAndDeletedAtIsNull(routineId);

            assertThatThrownBy(() -> createWorkoutUseCase.execute(input))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_NOT_FOUND);
            verify(workoutRepository, never()).save(any());
        }

        @Test
        void 없는_종목이_있으면_EXERCISE_NOT_FOUND_예외이고_저장하지_않는다() {
            CreateWorkoutUseCase.Input input = WorkoutFixture.benchWorkoutRequest(routineId, exerciseId).toInput(owner);
            given(workoutRepository.findByUserIdAndClientId(owner, input.clientId())).willReturn(Optional.empty());
            given(exerciseRepository.findAllByIdIn(Set.of(exerciseId))).willReturn(List.of());

            assertThatThrownBy(() -> createWorkoutUseCase.execute(input))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
            verify(workoutRepository, never()).save(any());
        }
    }

    @Nested
    class 같은_요청을_다시_보내도_기록이_중복되지_않는다 {

        @Test
        void 같은_clientId_가_있으면_저장하지_않고_기존_id_를_돌려준다() {
            CreateWorkoutUseCase.Input input = WorkoutFixture.benchWorkoutRequest(routineId, exerciseId).toInput(owner);
            같은_clientId_로_이미_저장된_기록이_있다(input);

            CreateWorkoutUseCase.Output output = createWorkoutUseCase.execute(input);

            assertThat(output.workoutId()).isEqualTo(workoutId);
            verify(workoutRepository, never()).save(any());
            verify(feedRepository, never()).save(any());
        }

        @Test
        void 같은_clientId_의_기록이_삭제됐으면_WORKOUT_DELETED_예외() {
            CreateWorkoutUseCase.Input input = WorkoutFixture.benchWorkoutRequest(routineId, exerciseId).toInput(owner);
            같은_clientId_로_이미_저장된_기록이_있다(input).delete();

            assertThatThrownBy(() -> createWorkoutUseCase.execute(input))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_DELETED);
            verify(workoutRepository, never()).save(any());
        }
    }
}
