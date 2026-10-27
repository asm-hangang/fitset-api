package com.fitset.api.routine.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.BDDMockito.given;

import com.fitset.api.fixture.routine.RoutineFixture;
import com.fitset.api.routine.usecase.output.ExerciseSummaryOutput;
import com.fitset.api.routine.usecase.output.RoutineOutput;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.repository.ExerciseRepository;
import com.fitset.core.domain.fixture.exercise.ExerciseFixture;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.repository.RoutineRepository;
import com.fitset.core.domain.workout.RoutineLastPerformed;
import com.fitset.core.domain.workout.repository.WorkoutRepository;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;

@ExtendWith(MockitoExtension.class)
class GetRoutinesUseCaseTest {

    private static final Instant LAST_PERFORMED_AT = Instant.parse("2026-07-03T09:00:00Z");
    private static final Instant UPDATED_SINCE = Instant.parse("2026-07-01T00:00:00Z");
    private static final PageRequest FIRST_PAGE = PageRequest.of(0, 20);

    @Mock RoutineRepository routineRepository;
    @Mock WorkoutRepository workoutRepository;
    @Mock ExerciseRepository exerciseRepository;
    @InjectMocks GetRoutinesUseCase getRoutinesUseCase;

    private final UUID owner = UUID.randomUUID();
    private final UUID exerciseId = UUID.randomUUID();
    private final UUID performedRoutineId = UUID.randomUUID();
    private final UUID neverPerformedRoutineId = UUID.randomUUID();

    private GetRoutinesUseCase.Output 조회(Instant updatedSince, int page, int limit) {
        return getRoutinesUseCase.execute(new GetRoutinesUseCase.Input(owner, updatedSince, page, limit));
    }

    private void 종목_정보가_있다() {
        given(exerciseRepository.findAllByIdIn(Set.of(exerciseId)))
                .willReturn(List.of(ExerciseFixture.benchPressEntity(exerciseId, UUID.randomUUID())));
    }

    @Nested
    class 사용자는_루틴_목록을_조회할_수_있다 {

        @Test
        void 루틴이_없으면_빈_목록이다() {
            given(routineRepository.findAllByUserIdAndDeletedAtIsNullOrderByUpdatedAtDescIdDesc(owner, FIRST_PAGE))
                    .willReturn(new SliceImpl<>(List.of(), FIRST_PAGE, false));

            GetRoutinesUseCase.Output output = 조회(null, 0, 20);

            assertThat(output.items()).isEmpty();
            assertThat(output.hasNext()).isFalse();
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

            GetRoutinesUseCase.Output output = 조회(null, 0, 20);

            assertThat(output.items()).extracting(RoutineOutput::lastPerformedAt)
                    .containsExactly(LAST_PERFORMED_AT, null);
            assertThat(output.items()).extracting(RoutineOutput::exerciseCount, RoutineOutput::setCount)
                    .containsOnly(tuple(1, 2));
            assertThat(output.items().getFirst().exercises()).extracting(ExerciseSummaryOutput::exerciseName)
                    .containsExactly(ExerciseFixture.BENCH_PRESS_NAME);
            assertThat(output.hasNext()).isTrue();
        }

        @Test
        void updatedSince_가_있으면_그_이후_변경분을_삭제된_루틴까지_돌려준다() {
            Routine deleted = RoutineFixture.chestTemplate(owner, performedRoutineId, exerciseId);
            deleted.delete();
            given(routineRepository.findAllByUserIdAndUpdatedAtGreaterThanOrderByUpdatedAtAscIdAsc(
                    owner, UPDATED_SINCE, FIRST_PAGE))
                    .willReturn(new SliceImpl<>(List.of(deleted), FIRST_PAGE, false));
            종목_정보가_있다();

            GetRoutinesUseCase.Output output = 조회(UPDATED_SINCE, 0, 20);

            assertThat(output.items()).singleElement()
                    .satisfies(item -> {
                        assertThat(item.id()).isEqualTo(performedRoutineId);
                        assertThat(item.deletedAt()).isNotNull();
                    });
        }

        @Test
        void 페이지_크기가_범위를_벗어나면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> 조회(null, 0, 101))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
