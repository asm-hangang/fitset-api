package com.fitset.core.training.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.exercise.domain.ExerciseType;
import com.fitset.core.exercise.repository.ExerciseRepository;
import com.fitset.core.training.domain.Routine;
import com.fitset.core.training.domain.RoutineLastPerformed;
import com.fitset.core.training.dto.CreateRoutineRequest;
import com.fitset.core.training.dto.CreateRoutineResponse;
import com.fitset.core.training.dto.RoutineDetailResponse;
import com.fitset.core.training.dto.RoutineExerciseRequest;
import com.fitset.core.training.dto.RoutineListResponse;
import com.fitset.core.training.dto.UpdateRoutineRequest;
import com.fitset.core.training.repository.RoutineRepository;
import com.fitset.core.training.repository.WorkoutRepository;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.training.RoutineFixture;
import com.fitset.global.common.PageQuery;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collections;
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
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("루틴 서비스")
class RoutineServiceTest {
    @org.junit.jupiter.api.BeforeEach
    void existingReferences() {
        org.mockito.Mockito.lenient()
                .when(exerciseRepository.countByIdIn(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(i -> (long) ((java.util.Collection<?>) i.getArgument(0)).size());
    }

    private static final Instant LAST_PERFORMED_AT = Instant.parse("2026-07-03T09:00:00Z");
    private static final Instant UPDATED_SINCE = Instant.parse("2026-07-01T00:00:00Z");
    private static final PageRequest FIRST_PAGE = PageRequest.of(0, 20);
    private static final String NEW_NAME = "하체 루틴 B";

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    RoutineRepository routineRepository;

    @Mock
    WorkoutRepository workoutRepository;

    @Mock
    ExerciseRepository exerciseRepository;

    @Spy
    Clock clock = Clock.fixed(Instant.parse("2026-12-01T09:00:00Z"), ZoneOffset.UTC);

    @InjectMocks
    RoutineService routineService;

    private final UUID owner = UUID.randomUUID();
    private final UUID routineId = UUID.randomUUID();
    private final UUID exerciseId = UUID.randomUUID();

    private void exercisesExist() {
        given(exerciseRepository.findAllByIdIn(Set.of(exerciseId)))
                .willReturn(List.of(ExerciseFixture.benchPressEntity(exerciseId, UUID.randomUUID())));
    }

    private Routine savedRoutine() {
        Routine routine = RoutineFixture.chestTemplate(owner, routineId, exerciseId);
        given(routineRepository.findByIdAndDeletedAtIsNull(routineId)).willReturn(Optional.of(routine));

        return routine;
    }

    private void noRoutine() {
        given(routineRepository.findByIdAndDeletedAtIsNull(routineId)).willReturn(Optional.empty());
    }

    @Nested
    @DisplayName("루틴 목록을 조회할 때")
    class GetRoutines {

        private final UUID performedRoutineId = UUID.randomUUID();
        private final UUID neverPerformedRoutineId = UUID.randomUUID();

        @Test
        @DisplayName("루틴이 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoRoutine() {
            given(routineRepository.findActivePage(owner, FIRST_PAGE))
                    .willReturn(new SliceImpl<>(List.of(), FIRST_PAGE, false));

            RoutineListResponse response = routineService.getRoutines(owner, null, PageQuery.of(0, 20));

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        @DisplayName("마지막 수행일과 종목 이름이 붙고 hasNext 가 전달된다")
        void attachesLastPerformedAndExerciseNames() {
            Routine performed = RoutineFixture.chestTemplate(owner, performedRoutineId, exerciseId);
            Routine neverPerformed = RoutineFixture.chestTemplate(owner, neverPerformedRoutineId, exerciseId);
            given(routineRepository.findActivePage(owner, FIRST_PAGE))
                    .willReturn(new SliceImpl<>(List.of(performed, neverPerformed), FIRST_PAGE, true));
            given(workoutRepository.findLastPerformedByUserAndRoutines(
                            owner, List.of(performedRoutineId, neverPerformedRoutineId)))
                    .willReturn(List.of(new RoutineLastPerformed(performedRoutineId, LAST_PERFORMED_AT)));
            exercisesExist();

            RoutineListResponse response = routineService.getRoutines(owner, null, PageQuery.of(0, 20));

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

        @Test
        @DisplayName("updatedSince 가 있으면 그 이후 변경분을 삭제된 루틴까지 돌려준다")
        void returnsChangesSinceIncludingDeleted() {
            Routine deleted = RoutineFixture.chestTemplate(owner, performedRoutineId, exerciseId);
            deleted.deleteBy(owner, clock.instant());
            given(routineRepository.findChangesSince(owner, UPDATED_SINCE, FIRST_PAGE))
                    .willReturn(new SliceImpl<>(List.of(deleted), FIRST_PAGE, false));
            exercisesExist();

            RoutineListResponse response = routineService.getRoutines(owner, UPDATED_SINCE, PageQuery.of(0, 20));

            assertThat(response.items()).singleElement().satisfies(item -> {
                assertThat(item.id()).isEqualTo(performedRoutineId);
                assertThat(item.deletedAt()).isNotNull();
            });
        }
    }

    @Nested
    @DisplayName("루틴 상세를 조회할 때")
    class GetRoutine {

        @Test
        @DisplayName("종목 이름과 종류, 세트가 순서대로 붙는다")
        void assemblesExercisesInOrder() {
            given(routineRepository.findWithExercisesByIdAndDeletedAtIsNull(routineId))
                    .willReturn(Optional.of(RoutineFixture.chestTemplate(owner, routineId, exerciseId)));
            exercisesExist();

            RoutineDetailResponse response = routineService.getRoutine(owner, routineId);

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

        @Test
        @DisplayName("존재하지 않는 루틴이면 ROUTINE_NOT_FOUND 예외가 발생한다")
        void notFoundWhenMissing() {
            given(routineRepository.findWithExercisesByIdAndDeletedAtIsNull(routineId))
                    .willReturn(Optional.empty());

            assertThatThrownBy(() -> routineService.getRoutine(owner, routineId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_NOT_FOUND);
        }

        @Test
        @DisplayName("소유자가 아니면 ROUTINE_FORBIDDEN 예외가 발생한다")
        void forbiddenWhenNotOwner() {
            given(routineRepository.findWithExercisesByIdAndDeletedAtIsNull(routineId))
                    .willReturn(Optional.of(RoutineFixture.chestTemplate(owner, routineId, exerciseId)));

            assertThatThrownBy(() -> routineService.getRoutine(UUID.randomUUID(), routineId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_FORBIDDEN);
        }
    }

    @Nested
    @DisplayName("루틴을 만들 때")
    class CreateRoutine {

        private final CreateRoutineRequest request = RoutineFixture.chestTemplateRequest(exerciseId);

        private void firstRequest() {
            given(routineRepository.findByUserIdAndClientId(owner, request.clientId()))
                    .willReturn(Optional.empty());
            given(routineRepository.save(any())).willAnswer(invocation -> {
                Routine routine = invocation.getArgument(0);
                ReflectionTestUtils.setField(routine, "id", routineId);
                return routine;
            });
        }

        private Routine savedRoutineWithSameClientId() {
            Routine saved = RoutineFixture.chestTemplate(owner, routineId, exerciseId);
            given(routineRepository.findByUserIdAndClientId(owner, request.clientId()))
                    .willReturn(Optional.of(saved));

            return saved;
        }

        @Test
        @DisplayName("처음 요청이면 저장하고 id 를 돌려준다")
        void savesAndReturnsIdOnFirstRequest() {
            firstRequest();

            CreateRoutineResponse response = routineService.createRoutine(owner, request);

            assertThat(response.routineId()).isEqualTo(routineId);
        }

        @Test
        @DisplayName("저장 전에 종목이 있는지 확인한다")
        void verifiesExercisesBeforeSave() {
            firstRequest();

            routineService.createRoutine(owner, request);

            verify(exerciseRepository).countByIdIn(Set.of(exerciseId));
        }

        @Test
        @DisplayName("없는 종목이 있으면 EXERCISE_NOT_FOUND 예외가 발생하고 저장하지 않는다")
        void exerciseNotFoundAndNotSaved() {
            given(routineRepository.findByUserIdAndClientId(owner, request.clientId()))
                    .willReturn(Optional.empty());
            given(exerciseRepository.countByIdIn(Set.of(exerciseId))).willReturn(0L);

            assertThatThrownBy(() -> routineService.createRoutine(owner, request))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.EXERCISE_NOT_FOUND);
            verify(routineRepository, never()).save(any());
        }

        @Test
        @DisplayName("같은 clientId 가 있으면 저장하지 않고 기존 id 를 돌려준다")
        void returnsExistingIdWhenSameClientId() {
            savedRoutineWithSameClientId();

            CreateRoutineResponse response = routineService.createRoutine(owner, request);

            assertThat(response.routineId()).isEqualTo(routineId);
            verify(routineRepository, never()).save(any());
        }

        @Test
        @DisplayName("같은 clientId 의 루틴이 삭제됐으면 ROUTINE_DELETED 예외가 발생한다")
        void routineDeletedWhenSameClientIdDeleted() {
            savedRoutineWithSameClientId().deleteBy(owner, clock.instant());

            assertThatThrownBy(() -> routineService.createRoutine(owner, request))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_DELETED);
            verify(routineRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("루틴을 수정할 때")
    class UpdateRoutine {

        private final UUID newExerciseId = UUID.randomUUID();

        private UpdateRoutineRequest newContent(List<RoutineExerciseRequest> exercises) {
            return new UpdateRoutineRequest(NEW_NAME, true, exercises);
        }

        private RoutineExerciseRequest exerciseWithOneSet(UUID exerciseId) {
            return new RoutineExerciseRequest(
                    exerciseId, List.of(new RoutineExerciseRequest.SetRequest(new BigDecimal("100.00"), 5, null)));
        }

        @Test
        @DisplayName("소유한 루틴을 새 내용으로 교체한다")
        void replacesWithNewContent() {
            Routine routine = savedRoutine();
            UUID clientId = routine.getClientId();

            routineService.updateRoutine(owner, routineId, newContent(List.of(exerciseWithOneSet(newExerciseId))));

            assertThat(routine.getName()).isEqualTo(NEW_NAME);
            assertThat(routine.isAiGenerated()).isTrue();
            assertThat(routine.exerciseIds()).containsExactly(newExerciseId);
            assertThat(routine.setCount()).isEqualTo(1);
            assertThat(routine.getUserId()).isEqualTo(owner);
            assertThat(routine.getClientId()).isEqualTo(clientId);
        }

        @Test
        @DisplayName("교체 전에 종목이 있는지 확인한다")
        void verifiesExercisesBeforeReplace() {
            savedRoutine();

            routineService.updateRoutine(owner, routineId, newContent(List.of(exerciseWithOneSet(newExerciseId))));

            verify(exerciseRepository).countByIdIn(Set.of(newExerciseId));
        }

        @Test
        @DisplayName("종목이 백 개를 넘으면 INVALID_REQUEST 예외가 발생하고 루틴은 그대로다")
        void invalidRequestWhenOverHundredExercises() {
            Routine routine = savedRoutine();
            List<RoutineExerciseRequest> tooMany = Collections.nCopies(101, exerciseWithOneSet(newExerciseId));

            assertThatThrownBy(() -> routineService.updateRoutine(owner, routineId, newContent(tooMany)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThat(routine.getName()).isEqualTo(RoutineFixture.CHEST_TEMPLATE_NAME);
            assertThat(routine.exerciseIds()).containsExactly(exerciseId);
        }

        @Test
        @DisplayName("존재하지 않는 루틴이면 ROUTINE_NOT_FOUND 예외가 발생한다")
        void notFoundWhenMissing() {
            noRoutine();

            assertThatThrownBy(() -> routineService.updateRoutine(
                            owner, routineId, newContent(List.of(exerciseWithOneSet(newExerciseId)))))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_NOT_FOUND);
        }

        @Test
        @DisplayName("소유자가 아니면 ROUTINE_FORBIDDEN 예외가 발생하고 루틴은 그대로다")
        void forbiddenWhenNotOwnerAndUnchanged() {
            Routine routine = savedRoutine();

            assertThatThrownBy(() -> routineService.updateRoutine(
                            UUID.randomUUID(), routineId, newContent(List.of(exerciseWithOneSet(newExerciseId)))))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_FORBIDDEN);
            assertThat(routine.getName()).isEqualTo(RoutineFixture.CHEST_TEMPLATE_NAME);
        }
    }

    @Nested
    @DisplayName("루틴을 삭제할 때")
    class DeleteRoutine {

        @Test
        @DisplayName("삭제하면 deletedAt 이 찍힌다")
        void marksDeletedAt() {
            Routine routine = savedRoutine();

            routineService.deleteRoutine(owner, routineId);

            assertThat(routine.getDeletedAt()).isEqualTo(clock.instant());
        }

        @Test
        @DisplayName("이 루틴으로 한 기록들의 루틴 참조를 지운다")
        void unlinksWorkouts() {
            savedRoutine();
            routineService.deleteRoutine(owner, routineId);
            Instant now = clock.instant();
            verify(workoutRepository).unlinkRoutine(routineId, now);
        }

        @Test
        @DisplayName("존재하지 않는 루틴이면 ROUTINE_NOT_FOUND 예외가 발생한다")
        void notFoundWhenMissing() {
            noRoutine();

            assertThatThrownBy(() -> routineService.deleteRoutine(owner, routineId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_NOT_FOUND);
        }

        @Test
        @DisplayName("소유자가 아니면 ROUTINE_FORBIDDEN 예외가 발생하고 지우지 않는다")
        void forbiddenWhenNotOwnerAndNotDeleted() {
            Routine routine = savedRoutine();

            assertThatThrownBy(() -> routineService.deleteRoutine(UUID.randomUUID(), routineId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ROUTINE_FORBIDDEN);
            assertThat(routine.getDeletedAt()).isNull();
            verify(workoutRepository, never())
                    .unlinkRoutine(org.mockito.ArgumentMatchers.eq(routineId), org.mockito.ArgumentMatchers.any());
        }
    }
}
