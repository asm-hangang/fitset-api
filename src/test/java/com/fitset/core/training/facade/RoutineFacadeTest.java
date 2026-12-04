package com.fitset.core.training.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.exercise.domain.ExerciseType;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.training.domain.Routine;
import com.fitset.core.training.domain.RoutineLastPerformed;
import com.fitset.core.training.dto.CreateRoutineRequest;
import com.fitset.core.training.dto.CreateRoutineResponse;
import com.fitset.core.training.dto.RoutineDetailResponse;
import com.fitset.core.training.dto.RoutineListResponse;
import com.fitset.core.training.dto.UpdateRoutineRequest;
import com.fitset.core.training.service.RoutineService;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.training.RoutineFixture;
import com.fitset.global.common.PageQuery;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;

@ExtendWith(MockitoExtension.class)
@DisplayName("루틴 파사드")
class RoutineFacadeTest {

    private static final Instant LAST_PERFORMED_AT = Instant.parse("2026-07-03T09:00:00Z");
    private static final PageRequest FIRST_PAGE = PageRequest.of(0, 20);

    @Mock
    RoutineService routineService;

    @Mock
    ExerciseService exerciseService;

    @InjectMocks
    RoutineFacade routineFacade;

    private final UUID owner = UUID.randomUUID();
    private final UUID routineId = UUID.randomUUID();
    private final UUID exerciseId = UUID.randomUUID();

    private void exercisesExist() {
        given(exerciseService.getExercisesByIds(Set.of(exerciseId)))
                .willReturn(List.of(ExerciseFixture.benchPressEntity(exerciseId, UUID.randomUUID())));
    }

    @Nested
    @DisplayName("루틴 목록을 조회할 때")
    class GetRoutines {

        private final UUID performedRoutineId = UUID.randomUUID();
        private final UUID neverPerformedRoutineId = UUID.randomUUID();

        @Test
        @DisplayName("루틴이 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoRoutine() {
            given(routineService.getRoutinePage(owner, null, PageQuery.of(0, 20)))
                    .willReturn(new SliceImpl<>(List.of(), FIRST_PAGE, false));

            RoutineListResponse response = routineFacade.getRoutines(owner, null, PageQuery.of(0, 20));

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        @DisplayName("마지막 수행일과 종목 이름이 붙고 hasNext 가 전달된다")
        void attachesLastPerformedAndExerciseNames() {
            Routine performed = RoutineFixture.chestTemplate(owner, performedRoutineId, exerciseId);
            Routine neverPerformed = RoutineFixture.chestTemplate(owner, neverPerformedRoutineId, exerciseId);
            given(routineService.getRoutinePage(owner, null, PageQuery.of(0, 20)))
                    .willReturn(new SliceImpl<>(List.of(performed, neverPerformed), FIRST_PAGE, true));
            given(routineService.getLastPerformedByRoutineIds(List.of(performedRoutineId, neverPerformedRoutineId)))
                    .willReturn(List.of(new RoutineLastPerformed(performedRoutineId, LAST_PERFORMED_AT)));
            exercisesExist();

            RoutineListResponse response = routineFacade.getRoutines(owner, null, PageQuery.of(0, 20));

            assertThat(response.items())
                    .extracting(RoutineListResponse.RoutineResponse::lastPerformedAt)
                    .containsExactly(LAST_PERFORMED_AT, null);
            assertThat(response.items())
                    .extracting(
                            RoutineListResponse.RoutineResponse::exerciseCount,
                            RoutineListResponse.RoutineResponse::setCount)
                    .containsOnly(tuple(1, 2));
            assertThat(response.items().getFirst().exercises())
                    .extracting(RoutineListResponse.ExerciseResponse::exerciseName)
                    .containsExactly(ExerciseFixture.BENCH_PRESS_NAME);
            assertThat(response.hasNext()).isTrue();
        }
    }

    @Nested
    @DisplayName("루틴 상세를 조회할 때")
    class GetRoutine {

        @Test
        @DisplayName("종목 이름과 종류, 세트가 순서대로 붙는다")
        void assemblesExercisesInOrder() {
            given(routineService.getOwnedRoutine(owner, routineId))
                    .willReturn(RoutineFixture.chestTemplate(owner, routineId, exerciseId));
            exercisesExist();

            RoutineDetailResponse response = routineFacade.getRoutine(owner, routineId);

            assertThat(response.id()).isEqualTo(routineId);
            assertThat(response.name()).isEqualTo(RoutineFixture.CHEST_TEMPLATE_NAME);
            assertThat(response.isAiGenerated()).isFalse();
            assertThat(response.exercises()).singleElement().satisfies(exercise -> {
                assertThat(exercise.exerciseId()).isEqualTo(exerciseId);
                assertThat(exercise.exerciseName()).isEqualTo(ExerciseFixture.BENCH_PRESS_NAME);
                assertThat(exercise.exerciseType()).isEqualTo(ExerciseType.WEIGHT_AND_REPS);
                assertThat(exercise.sets())
                        .extracting(
                                RoutineDetailResponse.SetResponse::sortOrder,
                                RoutineDetailResponse.SetResponse::targetReps)
                        .containsExactly(tuple(0, 10), tuple(1, 8));
                assertThat(exercise.sets())
                        .extracting(RoutineDetailResponse.SetResponse::defaultWeight)
                        .containsOnly(new BigDecimal("60.00"));
            });
        }
    }

    @Nested
    @DisplayName("루틴을 만들 때")
    class CreateRoutine {

        private final CreateRoutineRequest request = RoutineFixture.chestTemplateRequest(exerciseId);

        @Test
        @DisplayName("처음 요청이면 종목을 검증한 뒤 저장하고 id 를 돌려준다")
        void verifiesExercisesAndCreatesOnFirstRequest() {
            given(routineService.findByUserIdAndClientId(owner, request.clientId()))
                    .willReturn(null);
            given(routineService.createRoutine(owner, request)).willReturn(new CreateRoutineResponse(routineId));

            CreateRoutineResponse response = routineFacade.createRoutine(owner, request);

            assertThat(response.routineId()).isEqualTo(routineId);
            verify(exerciseService).verifyAllExercisesExist(Set.of(exerciseId));
        }

        @Test
        @DisplayName("없는 종목이 있으면 EXERCISE_NOT_FOUND 예외가 발생하고 저장하지 않는다")
        void exerciseNotFoundAndNotSaved() {
            given(routineService.findByUserIdAndClientId(owner, request.clientId()))
                    .willReturn(null);
            willThrow(new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND))
                    .given(exerciseService)
                    .verifyAllExercisesExist(Set.of(exerciseId));

            assertThatThrownBy(() -> routineFacade.createRoutine(owner, request))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
            verify(routineService, never()).createRoutine(any(), any());
        }

        @Test
        @DisplayName("같은 clientId 가 있으면 저장하지 않고 기존 id 를 돌려준다")
        void returnsExistingIdWhenSameClientId() {
            Routine saved = RoutineFixture.chestTemplate(owner, routineId, exerciseId);
            given(routineService.findByUserIdAndClientId(owner, request.clientId()))
                    .willReturn(saved);

            CreateRoutineResponse response = routineFacade.createRoutine(owner, request);

            assertThat(response.routineId()).isEqualTo(routineId);
            verify(exerciseService, never()).verifyAllExercisesExist(any());
            verify(routineService, never()).createRoutine(any(), any());
        }

        @Test
        @DisplayName("같은 clientId 의 루틴이 삭제됐으면 ROUTINE_DELETED 예외가 발생한다")
        void routineDeletedWhenSameClientIdDeleted() {
            Routine saved = RoutineFixture.chestTemplate(owner, routineId, exerciseId);
            saved.delete();
            given(routineService.findByUserIdAndClientId(owner, request.clientId()))
                    .willReturn(saved);

            assertThatThrownBy(() -> routineFacade.createRoutine(owner, request))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_DELETED);
            verify(routineService, never()).createRoutine(any(), any());
        }
    }

    @Nested
    @DisplayName("루틴을 수정할 때")
    class UpdateRoutine {

        private final UUID newExerciseId = UUID.randomUUID();
        private final UpdateRoutineRequest request = new UpdateRoutineRequest(
                "하체 루틴 B",
                true,
                List.of(new UpdateRoutineRequest.ExerciseRequest(
                        newExerciseId,
                        List.of(new UpdateRoutineRequest.SetRequest(new BigDecimal("100.00"), 5, null)))));

        @Test
        @DisplayName("소유권과 종목을 확인한 뒤 루틴을 교체한다")
        void verifiesOwnershipAndExercisesBeforeUpdate() {
            routineFacade.updateRoutine(owner, routineId, request);

            verify(routineService).getOwnedRoutine(owner, routineId);
            verify(exerciseService).verifyAllExercisesExist(Set.of(newExerciseId));
            verify(routineService).updateRoutine(owner, routineId, request);
        }

        @Test
        @DisplayName("없는 종목이 있으면 EXERCISE_NOT_FOUND 예외가 발생하고 수정하지 않는다")
        void exerciseNotFoundAndNotUpdated() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND))
                    .given(exerciseService)
                    .verifyAllExercisesExist(Set.of(newExerciseId));

            assertThatThrownBy(() -> routineFacade.updateRoutine(owner, routineId, request))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
            verify(routineService, never()).updateRoutine(any(), any(), any());
        }
    }
}
