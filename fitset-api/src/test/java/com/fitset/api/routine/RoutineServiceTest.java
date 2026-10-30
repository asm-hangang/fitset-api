package com.fitset.api.routine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.routine.RoutineFixture;
import com.fitset.api.fixture.workout.WorkoutFixture;
import com.fitset.api.routine.dto.CreateRoutineRequest;
import com.fitset.api.routine.dto.CreateRoutineResponse;
import com.fitset.api.routine.dto.RoutineDetailResponse;
import com.fitset.api.routine.dto.RoutineListResponse;
import com.fitset.api.routine.dto.UpdateRoutineRequest;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.ExerciseRepository;
import com.fitset.core.domain.exercise.ExerciseType;
import com.fitset.core.domain.fixture.exercise.ExerciseFixture;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.RoutineRepository;
import com.fitset.core.domain.workout.RoutineLastPerformed;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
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
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class RoutineServiceTest {

    private static final Instant LAST_PERFORMED_AT = Instant.parse("2026-07-03T09:00:00Z");
    private static final Instant UPDATED_SINCE = Instant.parse("2026-07-01T00:00:00Z");
    private static final PageRequest FIRST_PAGE = PageRequest.of(0, 20);
    private static final String NEW_NAME = "하체 루틴 B";

    @Mock(answer = Answers.CALLS_REAL_METHODS) RoutineRepository routineRepository;
    @Mock WorkoutRepository workoutRepository;
    @Mock ExerciseRepository exerciseRepository;
    @InjectMocks RoutineService routineService;

    private final UUID owner = UUID.randomUUID();
    private final UUID routineId = UUID.randomUUID();
    private final UUID exerciseId = UUID.randomUUID();

    private void 종목_정보가_있다() {
        given(exerciseRepository.findAllByIdIn(Set.of(exerciseId)))
                .willReturn(List.of(ExerciseFixture.benchPressEntity(exerciseId, UUID.randomUUID())));
    }

    private Routine 저장된_루틴이_있다() {
        Routine routine = RoutineFixture.chestTemplate(owner, routineId, exerciseId);
        given(routineRepository.findByIdAndDeletedAtIsNull(routineId)).willReturn(Optional.of(routine));

        return routine;
    }

    private void 루틴이_없다() {
        given(routineRepository.findByIdAndDeletedAtIsNull(routineId)).willReturn(Optional.empty());
    }

    @Nested
    class 사용자는_루틴_목록을_조회할_수_있다 {

        private final UUID performedRoutineId = UUID.randomUUID();
        private final UUID neverPerformedRoutineId = UUID.randomUUID();

        @Test
        void 루틴이_없으면_빈_목록이다() {
            given(routineRepository.findAllByUserIdAndDeletedAtIsNullOrderByUpdatedAtDescIdDesc(owner, FIRST_PAGE))
                    .willReturn(new SliceImpl<>(List.of(), FIRST_PAGE, false));

            RoutineListResponse response = routineService.getRoutines(owner, null, 0, 20);

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        void 마지막_수행일과_종목_이름이_붙고_hasNext_가_전달된다() {
            Routine performed = RoutineFixture.chestTemplate(owner, performedRoutineId, exerciseId);
            Routine neverPerformed = RoutineFixture.chestTemplate(owner, neverPerformedRoutineId, exerciseId);
            given(routineRepository.findAllByUserIdAndDeletedAtIsNullOrderByUpdatedAtDescIdDesc(owner, FIRST_PAGE))
                    .willReturn(new SliceImpl<>(List.of(performed, neverPerformed), FIRST_PAGE, true));
            given(workoutRepository.findLastPerformedByRoutineIdIn(List.of(performedRoutineId, neverPerformedRoutineId)))
                    .willReturn(List.of(new RoutineLastPerformed(performedRoutineId, LAST_PERFORMED_AT)));
            종목_정보가_있다();

            RoutineListResponse response = routineService.getRoutines(owner, null, 0, 20);

            assertThat(response.items()).extracting(RoutineListResponse.RoutineResponse::lastPerformedAt)
                    .containsExactly(LAST_PERFORMED_AT, null);
            assertThat(response.items())
                    .extracting(RoutineListResponse.RoutineResponse::exerciseCount, RoutineListResponse.RoutineResponse::setCount)
                    .containsOnly(tuple(1, 2));
            assertThat(response.items().getFirst().exercises()).extracting(RoutineListResponse.ExerciseResponse::exerciseName)
                    .containsExactly(ExerciseFixture.BENCH_PRESS_NAME);
            assertThat(response.hasNext()).isTrue();
        }

        @Test
        void updatedSince_가_있으면_그_이후_변경분을_삭제된_루틴까지_돌려준다() {
            Routine deleted = RoutineFixture.chestTemplate(owner, performedRoutineId, exerciseId);
            deleted.delete();
            given(routineRepository.findAllByUserIdAndUpdatedAtGreaterThanOrderByUpdatedAtAscIdAsc(
                    owner, UPDATED_SINCE, FIRST_PAGE))
                    .willReturn(new SliceImpl<>(List.of(deleted), FIRST_PAGE, false));
            종목_정보가_있다();

            RoutineListResponse response = routineService.getRoutines(owner, UPDATED_SINCE, 0, 20);

            assertThat(response.items()).singleElement()
                    .satisfies(item -> {
                        assertThat(item.id()).isEqualTo(performedRoutineId);
                        assertThat(item.deletedAt()).isNotNull();
                    });
        }

        @Test
        void 페이지_크기가_범위를_벗어나면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> routineService.getRoutines(owner, null, 0, 101))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 사용자는_루틴_상세를_볼_수_있다 {

        @Test
        void 종목_이름과_종류_세트가_순서대로_붙는다() {
            저장된_루틴이_있다();
            종목_정보가_있다();

            RoutineDetailResponse response = routineService.getRoutine(owner, routineId);

            assertThat(response.id()).isEqualTo(routineId);
            assertThat(response.name()).isEqualTo(RoutineFixture.CHEST_TEMPLATE_NAME);
            assertThat(response.isAiGenerated()).isFalse();
            assertThat(response.exercises()).singleElement()
                    .satisfies(exercise -> {
                        assertThat(exercise.exerciseId()).isEqualTo(exerciseId);
                        assertThat(exercise.exerciseName()).isEqualTo(ExerciseFixture.BENCH_PRESS_NAME);
                        assertThat(exercise.exerciseType()).isEqualTo(ExerciseType.WEIGHT_AND_REPS);
                        assertThat(exercise.sets())
                                .extracting(RoutineDetailResponse.SetResponse::sortOrder, RoutineDetailResponse.SetResponse::targetReps)
                                .containsExactly(tuple(0, 10), tuple(1, 8));
                        assertThat(exercise.sets()).extracting(RoutineDetailResponse.SetResponse::defaultWeight)
                                .containsOnly(new BigDecimal("60.00"));
                    });
        }

        @Test
        void 존재하지_않는_루틴이면_ROUTINE_NOT_FOUND_예외() {
            루틴이_없다();

            assertThatThrownBy(() -> routineService.getRoutine(owner, routineId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_NOT_FOUND);
        }

        @Test
        void 소유자가_아니면_ROUTINE_FORBIDDEN_예외() {
            저장된_루틴이_있다();

            assertThatThrownBy(() -> routineService.getRoutine(UUID.randomUUID(), routineId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_FORBIDDEN);
        }
    }

    @Nested
    class 사용자는_루틴을_만들_수_있다 {

        private final CreateRoutineRequest request = RoutineFixture.chestTemplateRequest(exerciseId);

        private void 처음_보내는_요청이다() {
            given(routineRepository.findByUserIdAndClientId(owner, request.clientId())).willReturn(Optional.empty());
            given(routineRepository.save(any())).willAnswer(invocation -> {
                Routine routine = invocation.getArgument(0);
                ReflectionTestUtils.setField(routine, "id", routineId);
                return routine;
            });
        }

        private Routine 같은_clientId_로_이미_저장된_루틴이_있다() {
            Routine saved = RoutineFixture.chestTemplate(owner, routineId, exerciseId);
            given(routineRepository.findByUserIdAndClientId(owner, request.clientId())).willReturn(Optional.of(saved));

            return saved;
        }

        @Test
        void 처음_요청이면_저장하고_id_를_돌려준다() {
            처음_보내는_요청이다();

            CreateRoutineResponse response = routineService.createRoutine(owner, request);

            assertThat(response.routineId()).isEqualTo(routineId);
        }

        @Test
        void 저장_전에_종목이_있는지_확인한다() {
            처음_보내는_요청이다();

            routineService.createRoutine(owner, request);

            verify(exerciseRepository).verifyAllExistByIdIn(Set.of(exerciseId));
        }

        @Test
        void 없는_종목이_있으면_EXERCISE_NOT_FOUND_예외이고_저장하지_않는다() {
            given(routineRepository.findByUserIdAndClientId(owner, request.clientId())).willReturn(Optional.empty());
            willThrow(new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND))
                    .given(exerciseRepository).verifyAllExistByIdIn(Set.of(exerciseId));

            assertThatThrownBy(() -> routineService.createRoutine(owner, request))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
            verify(routineRepository, never()).save(any());
        }

        @Test
        void 같은_clientId_가_있으면_저장하지_않고_기존_id_를_돌려준다() {
            같은_clientId_로_이미_저장된_루틴이_있다();

            CreateRoutineResponse response = routineService.createRoutine(owner, request);

            assertThat(response.routineId()).isEqualTo(routineId);
            verify(routineRepository, never()).save(any());
        }

        @Test
        void 같은_clientId_의_루틴이_삭제됐으면_ROUTINE_DELETED_예외() {
            같은_clientId_로_이미_저장된_루틴이_있다().delete();

            assertThatThrownBy(() -> routineService.createRoutine(owner, request))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_DELETED);
            verify(routineRepository, never()).save(any());
        }
    }

    @Nested
    class 사용자는_루틴을_수정할_수_있다 {

        private final UUID newExerciseId = UUID.randomUUID();

        private UpdateRoutineRequest 새_내용(List<UpdateRoutineRequest.ExerciseRequest> exercises) {
            return new UpdateRoutineRequest(NEW_NAME, true, exercises);
        }

        private UpdateRoutineRequest.ExerciseRequest 한_세트짜리_종목(UUID exerciseId) {
            return new UpdateRoutineRequest.ExerciseRequest(exerciseId,
                    List.of(new UpdateRoutineRequest.SetRequest(new BigDecimal("100.00"), 5, null)));
        }

        @Test
        void 소유한_루틴을_새_내용으로_교체한다() {
            Routine routine = 저장된_루틴이_있다();
            UUID clientId = routine.getClientId();

            routineService.updateRoutine(owner, routineId, 새_내용(List.of(한_세트짜리_종목(newExerciseId))));

            assertThat(routine.getName()).isEqualTo(NEW_NAME);
            assertThat(routine.isAiGenerated()).isTrue();
            assertThat(routine.exerciseIds()).containsExactly(newExerciseId);
            assertThat(routine.setCount()).isEqualTo(1);
            assertThat(routine.getUserId()).isEqualTo(owner);
            assertThat(routine.getClientId()).isEqualTo(clientId);
        }

        @Test
        void 교체_전에_종목이_있는지_확인한다() {
            저장된_루틴이_있다();

            routineService.updateRoutine(owner, routineId, 새_내용(List.of(한_세트짜리_종목(newExerciseId))));

            verify(exerciseRepository).verifyAllExistByIdIn(Set.of(newExerciseId));
        }

        @Test
        void 종목이_백_개를_넘으면_INVALID_REQUEST_예외이고_루틴은_그대로다() {
            Routine routine = 저장된_루틴이_있다();
            List<UpdateRoutineRequest.ExerciseRequest> tooMany =
                    Collections.nCopies(101, 한_세트짜리_종목(newExerciseId));

            assertThatThrownBy(() -> routineService.updateRoutine(owner, routineId, 새_내용(tooMany)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThat(routine.getName()).isEqualTo(RoutineFixture.CHEST_TEMPLATE_NAME);
            assertThat(routine.exerciseIds()).containsExactly(exerciseId);
        }

        @Test
        void 존재하지_않는_루틴이면_ROUTINE_NOT_FOUND_예외() {
            루틴이_없다();

            assertThatThrownBy(() -> routineService.updateRoutine(owner, routineId, 새_내용(List.of(한_세트짜리_종목(newExerciseId)))))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_NOT_FOUND);
        }

        @Test
        void 소유자가_아니면_ROUTINE_FORBIDDEN_예외이고_루틴은_그대로다() {
            Routine routine = 저장된_루틴이_있다();

            assertThatThrownBy(() -> routineService.updateRoutine(
                    UUID.randomUUID(), routineId, 새_내용(List.of(한_세트짜리_종목(newExerciseId)))))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_FORBIDDEN);
            assertThat(routine.getName()).isEqualTo(RoutineFixture.CHEST_TEMPLATE_NAME);
        }
    }

    @Nested
    class 사용자는_루틴을_삭제할_수_있다 {

        private Workout 이_루틴으로_한_기록이_있다() {
            Workout workout = WorkoutFixture.benchWorkoutEntity(owner, routineId, UUID.randomUUID());
            given(workoutRepository.findAllByRoutineId(routineId)).willReturn(List.of(workout));

            return workout;
        }

        @Test
        void 삭제하면_deletedAt_이_찍힌다() {
            Routine routine = 저장된_루틴이_있다();

            routineService.deleteRoutine(owner, routineId);

            assertThat(routine.getDeletedAt()).isNotNull();
        }

        @Test
        void 이_루틴으로_한_기록들의_루틴_참조를_지운다() {
            저장된_루틴이_있다();
            Workout workout = 이_루틴으로_한_기록이_있다();

            routineService.deleteRoutine(owner, routineId);

            assertThat(workout.getRoutineId()).isNull();
        }

        @Test
        void 존재하지_않는_루틴이면_ROUTINE_NOT_FOUND_예외() {
            루틴이_없다();

            assertThatThrownBy(() -> routineService.deleteRoutine(owner, routineId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_NOT_FOUND);
        }

        @Test
        void 소유자가_아니면_ROUTINE_FORBIDDEN_예외이고_지우지_않는다() {
            Routine routine = 저장된_루틴이_있다();

            assertThatThrownBy(() -> routineService.deleteRoutine(UUID.randomUUID(), routineId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_FORBIDDEN);
            assertThat(routine.getDeletedAt()).isNull();
            verify(workoutRepository, never()).findAllByRoutineId(routineId);
        }
    }
}
