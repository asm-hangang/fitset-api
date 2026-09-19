package com.fitset.workouttemplate.component;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;

import com.fitset.common.page.Cursor;
import com.fitset.common.page.CursorSlice;
import com.fitset.common.page.PageQuery;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import com.fitset.workouttemplate.entity.WorkoutTemplateEntity;
import com.fitset.workouttemplate.repository.WorkoutExerciseSetTemplateRepository;
import com.fitset.workouttemplate.repository.WorkoutExerciseTemplateRepository;
import com.fitset.workouttemplate.repository.WorkoutTemplateRepository;
import java.time.Instant;
import java.util.List;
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
class WorkoutTemplateFinderTest {

    @Mock
    WorkoutTemplateRepository workoutTemplateRepository;

    @Mock
    WorkoutExerciseTemplateRepository workoutExerciseTemplateRepository;

    @Mock
    WorkoutExerciseSetTemplateRepository workoutExerciseSetTemplateRepository;

    @InjectMocks
    WorkoutTemplateFinder workoutTemplateFinder;

    // 영속 전 엔티티는 id·updatedAt 이 null 이라, 커서를 만드는 값만 목으로 채운다.
    private static WorkoutTemplateEntity 루틴_행(UUID ownerId, String name) {
        WorkoutTemplateEntity entity = mock(WorkoutTemplateEntity.class);
        lenient().when(entity.getId()).thenReturn(UUID.randomUUID());
        lenient().when(entity.getUserId()).thenReturn(ownerId);
        lenient().when(entity.getName()).thenReturn(name);
        lenient().when(entity.getUpdatedAt()).thenReturn(Instant.parse("2026-07-03T09:00:00Z"));
        return entity;
    }

    private static Slice<WorkoutTemplateEntity> 루틴_페이지(UUID ownerId, int count, boolean hasNext) {
        List<WorkoutTemplateEntity> content = IntStream.range(0, count)
                .mapToObj(index -> 루틴_행(ownerId, "루틴 " + index))
                .toList();
        return new SliceImpl<>(content, PageRequest.ofSize(count == 0 ? 1 : count), hasNext);
    }

    private void 하위_행_없음() {
        given(workoutExerciseTemplateRepository.findByWorkoutTemplateIdInOrderByOrderIndexAsc(anyCollection()))
                .willReturn(List.of());
        given(workoutExerciseSetTemplateRepository.findByWorkoutTemplateIds(anyCollection()))
                .willReturn(List.of());
    }

    @Nested
    class 사용자는_본인_루틴_목록을_페이지로_받는다 {

        @Test
        void 커서가_없으면_첫_페이지를_limit_만큼_읽는다() {
            // given
            UUID ownerId = UUID.randomUUID();
            Slice<WorkoutTemplateEntity> found = 루틴_페이지(ownerId, 2, false);
            given(workoutTemplateRepository.findPageByUserId(eq(ownerId), any())).willReturn(found);
            하위_행_없음();

            // when
            workoutTemplateFinder.findPageOwnedBy(ownerId, PageQuery.of(null, 2));

            // then
            then(workoutTemplateRepository).should()
                    .findPageByUserId(eq(ownerId), argThat(pageable -> pageable.getPageSize() == 2));
        }

        @Test
        void 커서가_있으면_그_뒤부터_읽는다() {
            // given
            UUID ownerId = UUID.randomUUID();
            Cursor cursor = new Cursor(Instant.parse("2026-07-03T09:00:00Z"), UUID.randomUUID());
            given(workoutTemplateRepository.findNextPageByUserId(eq(ownerId), any(), any(), any()))
                    .willReturn(루틴_페이지(ownerId, 0, false));

            // when
            workoutTemplateFinder.findPageOwnedBy(ownerId, PageQuery.of(cursor.encode(), 2));

            // then
            then(workoutTemplateRepository).should()
                    .findNextPageByUserId(eq(ownerId), eq(cursor.sortedAt()), eq(cursor.id()),
                            argThat(pageable -> pageable.getPageSize() == 2));
        }

        @Test
        void 다음_페이지가_있는지는_슬라이스가_말한_대로_전한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            Slice<WorkoutTemplateEntity> found = 루틴_페이지(ownerId, 2, true);
            given(workoutTemplateRepository.findPageByUserId(eq(ownerId), any())).willReturn(found);
            하위_행_없음();

            // when
            CursorSlice<WorkoutTemplate> page = workoutTemplateFinder.findPageOwnedBy(ownerId, PageQuery.of(null, 2));

            // then
            assertThat(page.items()).hasSize(2);
            assertThat(page.hasNext()).isTrue();
        }

        @Test
        void 루틴이_없으면_다음_커서도_없다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(workoutTemplateRepository.findPageByUserId(eq(ownerId), any()))
                    .willReturn(루틴_페이지(ownerId, 0, false));

            // when
            CursorSlice<WorkoutTemplate> page = workoutTemplateFinder.findPageOwnedBy(ownerId, PageQuery.of(null, 2));

            // then
            assertThat(page.items()).isEmpty();
            assertThat(page.lastCursor()).isNull();
        }
    }
}
