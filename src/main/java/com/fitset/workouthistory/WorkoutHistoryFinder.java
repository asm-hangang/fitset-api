package com.fitset.workouthistory;

import com.fitset.common.page.Cursor;
import com.fitset.common.page.CursorSlice;
import com.fitset.common.page.PageQuery;
import com.fitset.workouthistory.domain.WorkoutHistory;
import com.fitset.workouthistory.domain.WorkoutMonth;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WorkoutHistoryFinder {

    private final WorkoutHistoryRepository workoutHistoryRepository;

    // month 가 없으면 전체 기간이다.
    public CursorSlice<WorkoutHistory> findPageOwnedBy(UUID userId, WorkoutMonth month, PageQuery query) {
        return CursorSlice.of(fetch(userId, month, query), WorkoutHistoryFinder::cursorOf);
    }

    private Slice<WorkoutHistory> fetch(UUID userId, WorkoutMonth month, PageQuery query) {
        PageRequest pageRequest = PageRequest.ofSize(query.limit());
        if (month == null) {
            return fetchAllPeriod(userId, query, pageRequest);
        }
        return fetchInMonth(userId, month, query, pageRequest);
    }

    private Slice<WorkoutHistory> fetchAllPeriod(UUID userId, PageQuery query, PageRequest pageRequest) {
        if (!query.hasCursor()) {
            return workoutHistoryRepository.findPageByUserId(userId, pageRequest);
        }
        Cursor cursor = query.cursor();
        return workoutHistoryRepository.findNextPageByUserId(userId, cursor.sortedAt(), cursor.id(), pageRequest);
    }

    private Slice<WorkoutHistory> fetchInMonth(UUID userId, WorkoutMonth month, PageQuery query, PageRequest pageRequest) {
        if (!query.hasCursor()) {
            return workoutHistoryRepository.findPageByUserIdInRange(
                    userId, month.startInclusive(), month.endExclusive(), pageRequest);
        }
        Cursor cursor = query.cursor();
        return workoutHistoryRepository.findNextPageByUserIdInRange(
                userId, month.startInclusive(), month.endExclusive(), cursor.sortedAt(), cursor.id(), pageRequest);
    }

    private static Cursor cursorOf(WorkoutHistory workoutHistory) {
        return new Cursor(workoutHistory.getStartedAt(), workoutHistory.getId());
    }
}
