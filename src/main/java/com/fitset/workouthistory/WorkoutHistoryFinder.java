package com.fitset.workouthistory;

import com.fitset.common.page.Cursor;
import com.fitset.common.page.CursorSlice;
import com.fitset.common.page.PageQuery;
import com.fitset.workouthistory.domain.WorkoutHistory;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WorkoutHistoryFinder {

    private final WorkoutHistoryRepository workoutHistoryRepository;

    public CursorSlice<WorkoutHistory> findPageOwnedBy(UUID userId, PageQuery query) {
        return CursorSlice.of(fetch(userId, query), WorkoutHistoryFinder::cursorOf);
    }

    private Slice<WorkoutHistory> fetch(UUID userId, PageQuery query) {
        PageRequest pageRequest = PageRequest.ofSize(query.limit());
        if (!query.hasCursor()) {
            return workoutHistoryRepository.findPageByUserId(userId, pageRequest);
        }
        Cursor cursor = query.cursor();
        return workoutHistoryRepository.findNextPageByUserId(userId, cursor.sortedAt(), cursor.id(), pageRequest);
    }

    private static Cursor cursorOf(WorkoutHistory workoutHistory) {
        return new Cursor(workoutHistory.getStartedAt(), workoutHistory.getId());
    }
}
