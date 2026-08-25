package com.fitset.workouttemplate;

import com.fitset.common.page.Cursor;
import com.fitset.common.page.CursorSlice;
import com.fitset.common.page.PageQuery;
import com.fitset.workouttemplate.domain.WorkoutTemplate;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WorkoutTemplateFinder {

    private final WorkoutTemplateRepository workoutTemplateRepository;

    public CursorSlice<WorkoutTemplate> findPageOwnedBy(UUID userId, PageQuery query) {
        return CursorSlice.of(fetch(userId, query), WorkoutTemplateFinder::cursorOf);
    }

    private Slice<WorkoutTemplate> fetch(UUID userId, PageQuery query) {
        PageRequest pageRequest = PageRequest.ofSize(query.limit());
        if (!query.hasCursor()) {
            return workoutTemplateRepository.findPageByUserId(userId, pageRequest);
        }
        Cursor cursor = query.cursor();
        return workoutTemplateRepository.findNextPageByUserId(userId, cursor.sortedAt(), cursor.id(), pageRequest);
    }

    private static Cursor cursorOf(WorkoutTemplate workoutTemplate) {
        return new Cursor(workoutTemplate.getUpdatedAt(), workoutTemplate.getId());
    }
}
