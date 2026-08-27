package com.fitset.workouthistory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.fitset.common.page.Cursor;
import com.fitset.common.page.CursorSlice;
import com.fitset.common.page.PageQuery;
import com.fitset.workouthistory.domain.WorkoutHistory;
import com.fitset.workouthistory.domain.WorkoutMonth;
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
class WorkoutHistoryFinderTest {

    @Mock
    WorkoutHistoryRepository workoutHistoryRepository;

    @InjectMocks
    WorkoutHistoryFinder workoutHistoryFinder;

    private static Slice<WorkoutHistory> 세션_페이지(UUID ownerId, int count, boolean hasNext) {
        List<WorkoutHistory> content = IntStream.range(0, count)
                .mapToObj(index -> WorkoutHistory.create(ownerId, null,
                        Instant.parse("2026-07-03T09:00:00Z").plusSeconds(index * 3600L),
                        Instant.parse("2026-07-03T10:00:00Z").plusSeconds(index * 3600L), 3300))
                .toList();
        return new SliceImpl<>(content, PageRequest.ofSize(count == 0 ? 1 : count), hasNext);
    }

    @Nested
    class 사용자는_본인_세션_목록을_페이지로_받는다 {

        @Test
        void 커서가_없으면_첫_페이지를_limit_만큼_읽는다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(workoutHistoryRepository.findPageByUserId(eq(ownerId), any())).willReturn(세션_페이지(ownerId, 2, false));

            // when
            workoutHistoryFinder.findPageOwnedBy(ownerId, null, PageQuery.of(null, 2));

            // then
            then(workoutHistoryRepository).should()
                    .findPageByUserId(eq(ownerId), argThat(pageable -> pageable.getPageSize() == 2));
        }

        @Test
        void 커서가_있으면_그_뒤부터_읽는다() {
            // given
            UUID ownerId = UUID.randomUUID();
            Cursor cursor = new Cursor(Instant.parse("2026-07-03T09:00:00Z"), UUID.randomUUID());
            given(workoutHistoryRepository.findNextPageByUserId(eq(ownerId), any(), any(), any()))
                    .willReturn(세션_페이지(ownerId, 0, false));

            // when
            workoutHistoryFinder.findPageOwnedBy(ownerId, null, PageQuery.of(cursor.encode(), 2));

            // then
            then(workoutHistoryRepository).should()
                    .findNextPageByUserId(eq(ownerId), eq(cursor.sortedAt()), eq(cursor.id()),
                            argThat(pageable -> pageable.getPageSize() == 2));
        }

        @Test
        void 다음_페이지가_있는지는_슬라이스가_말한_대로_전한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(workoutHistoryRepository.findPageByUserId(eq(ownerId), any())).willReturn(세션_페이지(ownerId, 2, true));

            // when
            CursorSlice<WorkoutHistory> page = workoutHistoryFinder.findPageOwnedBy(ownerId, null, PageQuery.of(null, 2));

            // then
            assertThat(page.items()).hasSize(2);
            assertThat(page.hasNext()).isTrue();
        }

        @Test
        void 달을_주면_그_달_범위로_읽는다() {
            // given
            UUID ownerId = UUID.randomUUID();
            WorkoutMonth month = WorkoutMonth.of("2026-07");
            given(workoutHistoryRepository.findPageByUserIdInRange(eq(ownerId), any(), any(), any()))
                    .willReturn(세션_페이지(ownerId, 2, false));

            // when
            workoutHistoryFinder.findPageOwnedBy(ownerId, month, PageQuery.of(null, 2));

            // then
            then(workoutHistoryRepository).should()
                    .findPageByUserIdInRange(eq(ownerId), eq(month.startInclusive()), eq(month.endExclusive()),
                            argThat(pageable -> pageable.getPageSize() == 2));
        }

        @Test
        void 달과_커서를_함께_주면_그_달_안에서_이어_읽는다() {
            // given
            UUID ownerId = UUID.randomUUID();
            WorkoutMonth month = WorkoutMonth.of("2026-07");
            Cursor cursor = new Cursor(Instant.parse("2026-07-10T09:00:00Z"), UUID.randomUUID());
            given(workoutHistoryRepository.findNextPageByUserIdInRange(eq(ownerId), any(), any(), any(), any(), any()))
                    .willReturn(세션_페이지(ownerId, 0, false));

            // when
            workoutHistoryFinder.findPageOwnedBy(ownerId, month, PageQuery.of(cursor.encode(), 2));

            // then
            then(workoutHistoryRepository).should()
                    .findNextPageByUserIdInRange(eq(ownerId), eq(month.startInclusive()), eq(month.endExclusive()),
                            eq(cursor.sortedAt()), eq(cursor.id()), argThat(pageable -> pageable.getPageSize() == 2));
        }

        @Test
        void 세션이_없으면_다음_커서도_없다() {
            // given
            UUID ownerId = UUID.randomUUID();
            given(workoutHistoryRepository.findPageByUserId(eq(ownerId), any())).willReturn(세션_페이지(ownerId, 0, false));

            // when
            CursorSlice<WorkoutHistory> page = workoutHistoryFinder.findPageOwnedBy(ownerId, null, PageQuery.of(null, 2));

            // then
            assertThat(page.items()).isEmpty();
            assertThat(page.lastCursor()).isNull();
        }
    }
}
