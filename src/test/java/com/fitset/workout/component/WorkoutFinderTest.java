package com.fitset.workout.component;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.common.page.Cursor;
import com.fitset.common.page.CursorSlice;
import com.fitset.common.page.PageQuery;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutMonth;
import com.fitset.workout.entity.WorkoutEntity;
import com.fitset.exercise.ExerciseReader;
import com.fitset.workout.repository.WorkoutExerciseRepository;
import com.fitset.workout.repository.WorkoutExerciseSetRepository;
import com.fitset.workout.repository.WorkoutRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;

@ExtendWith(MockitoExtension.class)
class WorkoutFinderTest {

    @Mock
    WorkoutRepository workoutRepository;

    @Mock
    WorkoutExerciseRepository workoutExerciseRepository;

    @Mock
    WorkoutExerciseSetRepository workoutExerciseSetRepository;

    @Mock
    ExerciseReader exerciseReader;

    @InjectMocks
    WorkoutFinder workoutFinder;

    // 페이지의 엔티티를 도메인으로 조립해 반환한다.
    private static Slice<WorkoutEntity> 운동_기록_페이지(UUID ownerId, int count, boolean hasNext) {
        List<WorkoutEntity> content = IntStream.range(0, count)
                .mapToObj(index -> new WorkoutEntity(ownerId, null,
                        Instant.parse("2026-07-03T09:00:00Z").plusSeconds(index * 3600L),
                        Instant.parse("2026-07-03T10:00:00Z").plusSeconds(index * 3600L), 3300))
                .toList();
        return new SliceImpl<>(content, PageRequest.ofSize(count == 0 ? 1 : count), hasNext);
    }

    @Nested
    class 운동_기록을_식별자로_읽는다 {

        @Test
        void 존재하지_않으면_WORKOUT_NOT_FOUND_예외() {
            // given
            given(workoutRepository.findById(any())).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> workoutFinder.read(UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WORKOUT_NOT_FOUND);
        }
    }

    @Nested
    class 사용자는_본인_운동_기록_목록을_페이지로_받는다 {

        @Test
        void 커서가_없으면_첫_페이지를_limit_만큼_읽는다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(workoutRepository.findPageByUserId(eq(ownerId), any())).willReturn(운동_기록_페이지(ownerId, 2, false));

            // when
            workoutFinder.findPageOwnedBy(ownerId, null, PageQuery.of(null, 2));

            // then
            then(workoutRepository).should()
                    .findPageByUserId(eq(ownerId), argThat(pageable -> pageable.getPageSize() == 2));
        }

        @Test
        void 커서가_있으면_그_뒤부터_읽는다() {
            // given
            UUID ownerId = UUID.randomUUID();
            Cursor cursor = new Cursor(Instant.parse("2026-07-03T09:00:00Z"), UUID.randomUUID());
            given(workoutRepository.findNextPageByUserId(eq(ownerId), any(), any(), any()))
                    .willReturn(운동_기록_페이지(ownerId, 0, false));

            // when
            workoutFinder.findPageOwnedBy(ownerId, null, PageQuery.of(cursor.encode(), 2));

            // then
            then(workoutRepository).should()
                    .findNextPageByUserId(eq(ownerId), eq(cursor.sortedAt()), eq(cursor.id()),
                            argThat(pageable -> pageable.getPageSize() == 2));
        }

        @Test
        void 다음_페이지가_있는지는_슬라이스가_말한_대로_전한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(workoutRepository.findPageByUserId(eq(ownerId), any())).willReturn(운동_기록_페이지(ownerId, 2, true));

            // when
            CursorSlice<Workout> page = workoutFinder.findPageOwnedBy(ownerId, null, PageQuery.of(null, 2));

            // then
            assertThat(page.items()).hasSize(2);
            assertThat(page.hasNext()).isTrue();
        }

        @Test
        void 달을_주면_그_달_범위로_읽는다() {
            // given
            UUID ownerId = UUID.randomUUID();
            WorkoutMonth month = new WorkoutMonth("2026-07");
            given(workoutRepository.findPageByUserIdInRange(eq(ownerId), any(), any(), any()))
                    .willReturn(운동_기록_페이지(ownerId, 2, false));

            // when
            workoutFinder.findPageOwnedBy(ownerId, month, PageQuery.of(null, 2));

            // then
            then(workoutRepository).should()
                    .findPageByUserIdInRange(eq(ownerId), eq(month.startInclusive()), eq(month.endExclusive()),
                            argThat(pageable -> pageable.getPageSize() == 2));
        }

        @Test
        void 달과_커서를_함께_주면_그_달_안에서_이어_읽는다() {
            // given
            UUID ownerId = UUID.randomUUID();
            WorkoutMonth month = new WorkoutMonth("2026-07");
            Cursor cursor = new Cursor(Instant.parse("2026-07-10T09:00:00Z"), UUID.randomUUID());
            given(workoutRepository.findNextPageByUserIdInRange(eq(ownerId), any(), any(), any(), any(), any()))
                    .willReturn(운동_기록_페이지(ownerId, 0, false));

            // when
            workoutFinder.findPageOwnedBy(ownerId, month, PageQuery.of(cursor.encode(), 2));

            // then
            then(workoutRepository).should()
                    .findNextPageByUserIdInRange(eq(ownerId), eq(month.startInclusive()), eq(month.endExclusive()),
                            eq(cursor.sortedAt()), eq(cursor.id()), argThat(pageable -> pageable.getPageSize() == 2));
        }

        @Test
        void 운동_기록이_없으면_다음_커서도_없다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(workoutRepository.findPageByUserId(eq(ownerId), any())).willReturn(운동_기록_페이지(ownerId, 0, false));

            // when
            CursorSlice<Workout> page = workoutFinder.findPageOwnedBy(ownerId, null, PageQuery.of(null, 2));

            // then
            assertThat(page.items()).isEmpty();
            assertThat(page.lastCursor()).isNull();
        }
    }
}
